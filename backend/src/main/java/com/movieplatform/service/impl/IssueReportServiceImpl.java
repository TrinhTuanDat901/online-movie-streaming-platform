package com.movieplatform.service.impl;

import com.movieplatform.dto.common.CursorCodec;
import com.movieplatform.dto.common.CursorPageResponse;
import com.movieplatform.dto.common.CursorPayload;
import com.movieplatform.dto.request.DomainRequests;
import com.movieplatform.dto.response.OperationsResponses;
import com.movieplatform.entity.*;
import com.movieplatform.enums.CursorDirection;
import com.movieplatform.enums.IssueCategory;
import com.movieplatform.enums.IssueStatus;
import com.movieplatform.exception.AppException;
import com.movieplatform.exception.ErrorCode;
import com.movieplatform.repository.*;
import com.movieplatform.service.AuditLogService;
import com.movieplatform.service.IssueReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class IssueReportServiceImpl implements IssueReportService {

    private final IssueReportRepository issueReportRepository;
    private final FilmRepository filmRepository;
    private final EpisodeRepository episodeRepository;
    private final StreamingSourceRepository streamingSourceRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;
    private final CursorCodec cursorCodec;

    private static final String ISSUE_SORT_KEY = "created";

    @Override
    @Transactional
    public OperationsResponses.IssueReportResponse createReport(DomainRequests.CreateIssueReportRequest req, Jwt optionalJwt) {
        Film film = filmRepository.findByIdAndIsDeletedFalse(req.getFilmId())
                .orElseThrow(() -> new AppException(ErrorCode.FILM_NOT_FOUND));
        Episode episode = req.getEpisodeId() != null ? episodeRepository.findById(req.getEpisodeId()).orElse(null) : null;
        StreamingSource source = req.getStreamingSourceId() != null
                ? streamingSourceRepository.findById(req.getStreamingSourceId()).orElse(null) : null;
        User reporter = optionalJwt != null
                ? userRepository.findByKeycloakId(optionalJwt.getSubject()).orElse(null) : null;

        String cleanNote = req.getNote() != null ? req.getNote().replaceAll("<[^>]*>", "").trim() : null;
        IssueReport report = IssueReport.builder()
                .reporter(reporter)
                .film(film)
                .episode(episode)
                .streamingSource(source)
                .issueCategory(req.getIssueCategory())
                .note(cleanNote)
                .status(IssueStatus.OPEN)
                .build();
        return mapReport(issueReportRepository.save(report));
    }

    @Override
    @Transactional(readOnly = true)
    public CursorPageResponse<OperationsResponses.IssueReportResponse> listIssues(
            IssueStatus status, IssueCategory category, String cursor, Integer size, CursorDirection direction) {
        int pageSize = cursorCodec.resolvePageSize(size, CursorCodec.FALLBACK_ADMIN_PAGE_SIZE);
        CursorDirection dir = cursorCodec.resolveDirection(direction);
        CursorPayload payload = cursorCodec.decode(cursor, ISSUE_SORT_KEY);
        LocalDateTime cursorAt = payload != null ? cursorCodec.asDateTime(payload) : null;
        UUID cursorId = payload != null ? payload.id() : null;

        List<IssueReport> fetched = (dir == CursorDirection.PREV && payload != null)
                ? issueReportRepository.findKeysetPrev(status, category, cursorAt, cursorId, Limit.of(pageSize + 1))
                : issueReportRepository.findKeysetNext(status, category, cursorAt, cursorId, Limit.of(pageSize + 1));

        return cursorCodec.buildPage(
                fetched, pageSize, payload != null, dir, ISSUE_SORT_KEY,
                IssueReport::getCreatedAt, IssueReport::getId, this::mapReport
        );
    }

    @Override
    @Transactional
    public OperationsResponses.IssueReportResponse triageIssue(UUID issueId, UUID staffId) {
        IssueReport report = issueReportRepository.findById(issueId)
                .orElseThrow(() -> new AppException(ErrorCode.ISSUE_NOT_FOUND));
        if (report.getStatus() == IssueStatus.RESOLVED || report.getStatus() == IssueStatus.REJECTED) {
            throw new AppException(ErrorCode.INVALID_ISSUE_TRANSITION);
        }
        report.assignInProgress();
        IssueReport saved = issueReportRepository.save(report);
        auditLogService.record(staffId, "TRIAGE_ISSUE", "ISSUE_REPORT", issueId,
                "Tiếp nhận xử lý báo lỗi cho phim " + report.getFilm().getViTitle());
        return mapReport(saved);
    }

    @Override
    @Transactional
    public OperationsResponses.IssueReportResponse resolveOrRejectIssue(
            UUID issueId, DomainRequests.ResolveIssueRequest req, UUID staffId) {
        IssueReport report = issueReportRepository.findById(issueId)
                .orElseThrow(() -> new AppException(ErrorCode.ISSUE_NOT_FOUND));
        if (report.getStatus() == IssueStatus.RESOLVED || report.getStatus() == IssueStatus.REJECTED) {
            throw new AppException(ErrorCode.INVALID_ISSUE_TRANSITION);
        }
        if (req.getStatus() != IssueStatus.RESOLVED && req.getStatus() != IssueStatus.REJECTED) {
            throw new AppException(ErrorCode.INVALID_ISSUE_TRANSITION);
        }
        User staff = userRepository.findById(staffId).orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        String note = req.getResolutionNote().trim();

        if (req.getStatus() == IssueStatus.RESOLVED) {
            report.resolve(note, staff);
        } else {
            report.reject(note, staff);
        }
        IssueReport saved = issueReportRepository.save(report);
        auditLogService.record(staffId, req.getStatus() == IssueStatus.RESOLVED ? "RESOLVE_ISSUE" : "REJECT_ISSUE",
                "ISSUE_REPORT", saved.getId(), note);
        return mapReport(saved);
    }

    @Override
    @Transactional
    public int bulkResolveBySource(UUID sourceId, DomainRequests.ResolveIssueRequest req, UUID staffId) {
        User staff = userRepository.findById(staffId).orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        List<IssueReport> openReports = issueReportRepository.findByStreamingSourceIdAndStatusIn(
                sourceId, List.of(IssueStatus.OPEN, IssueStatus.IN_PROGRESS));
        String note = req.getResolutionNote().trim();
        for (IssueReport r : openReports) {
            if (req.getStatus() == IssueStatus.REJECTED) {
                r.reject(note, staff);
            } else {
                r.resolve(note, staff);
            }
        }
        issueReportRepository.saveAll(openReports);
        if (!openReports.isEmpty()) {
            auditLogService.record(staffId, "BULK_RESOLVE_ISSUES", "STREAMING_SOURCE", sourceId,
                    "Xử lý hàng loạt " + openReports.size() + " phiếu báo lỗi: " + note);
        }
        return openReports.size();
    }

    private OperationsResponses.IssueReportResponse mapReport(IssueReport r) {
        return OperationsResponses.IssueReportResponse.builder()
                .id(r.getId())
                .reporterUserId(r.getReporter() != null ? r.getReporter().getId() : null)
                .reporterEmail(r.getReporter() != null ? r.getReporter().getEmail() : "Khách vãng lai")
                .reporterName(r.getReporter() != null ? r.getReporter().getFullName() : "Khách vãng lai")
                .filmId(r.getFilm().getId())
                .filmSlug(r.getFilm().getSlug())
                .filmViTitle(r.getFilm().getViTitle())
                .episodeId(r.getEpisode() != null ? r.getEpisode().getId() : null)
                .episodeNumber(r.getEpisode() != null ? r.getEpisode().getEpisodeNumber() : null)
                .episodeTitle(r.getEpisode() != null ? r.getEpisode().getTitle() : null)
                .streamingSourceId(r.getStreamingSource() != null ? r.getStreamingSource().getId() : null)
                .serverLabel(r.getStreamingSource() != null ? r.getStreamingSource().getServerLabel() : null)
                .audioVersion(r.getStreamingSource() != null ? r.getStreamingSource().getAudioVersion().name() : null)
                .streamUrl(r.getStreamingSource() != null ? r.getStreamingSource().getStreamUrl() : null)
                .issueCategory(r.getIssueCategory())
                .note(r.getNote())
                .status(r.getStatus())
                .resolutionNote(r.getResolutionNote())
                .resolvedByStaffId(r.getResolvedByStaff() != null ? r.getResolvedByStaff().getId() : null)
                .resolvedByStaffName(r.getResolvedByStaff() != null ? r.getResolvedByStaff().getFullName() : null)
                .createdAt(r.getCreatedAt())
                .resolvedAt(r.getResolvedAt())
                .build();
    }
}
