package com.movieplatform.service;

import com.movieplatform.dto.common.CursorPageResponse;
import com.movieplatform.dto.request.DomainRequests;
import com.movieplatform.dto.response.OperationsResponses;
import com.movieplatform.enums.CursorDirection;
import com.movieplatform.enums.IssueCategory;
import com.movieplatform.enums.IssueStatus;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.UUID;

public interface IssueReportService {
    OperationsResponses.IssueReportResponse createReport(DomainRequests.CreateIssueReportRequest req, Jwt optionalJwt);
    CursorPageResponse<OperationsResponses.IssueReportResponse> listIssues(
            IssueStatus status, IssueCategory category, String cursor, Integer size, CursorDirection direction);
    OperationsResponses.IssueReportResponse triageIssue(UUID issueId, UUID staffId);
    OperationsResponses.IssueReportResponse resolveOrRejectIssue(UUID issueId, DomainRequests.ResolveIssueRequest req, UUID staffId);
    int bulkResolveBySource(UUID sourceId, DomainRequests.ResolveIssueRequest req, UUID staffId);
}
