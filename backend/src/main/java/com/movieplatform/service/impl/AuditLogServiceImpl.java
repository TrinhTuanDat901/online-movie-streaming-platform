package com.movieplatform.service.impl;

import com.movieplatform.dto.common.CursorCodec;
import com.movieplatform.dto.common.CursorPageResponse;
import com.movieplatform.dto.common.CursorPayload;
import com.movieplatform.dto.response.OperationsResponses;
import com.movieplatform.entity.AuditLog;
import com.movieplatform.entity.User;
import com.movieplatform.enums.CursorDirection;
import com.movieplatform.repository.AuditLogRepository;
import com.movieplatform.repository.UserRepository;
import com.movieplatform.service.AuditLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuditLogServiceImpl implements AuditLogService {

    private static final String SORT_KEY = "created_at";

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;
    private final CursorCodec cursorCodec;

    @Override
    @Transactional
    public void record(UUID staffUserId, String actionType, String targetEntity, UUID targetEntityId, String reason) {
        if (staffUserId == null) return;
        User staff = userRepository.findById(staffUserId).orElse(null);
        if (staff == null) return;

        String cleanReason = (reason == null || reason.isBlank()) ? "Thao tác quản trị hệ thống" : reason.trim();
        AuditLog logEntry = AuditLog.builder()
                .staffUser(staff)
                .actionType(actionType)
                .targetEntity(targetEntity)
                .targetEntityId(targetEntityId)
                .reason(cleanReason.length() > 1000 ? cleanReason.substring(0, 1000) : cleanReason)
                .build();
        auditLogRepository.save(logEntry);
    }

    @Override
    @Transactional(readOnly = true)
    public CursorPageResponse<OperationsResponses.AuditLogResponse> getAuditLogs(
            String cursor, Integer size, CursorDirection direction) {
        int pageSize = cursorCodec.resolvePageSize(size, CursorCodec.FALLBACK_ADMIN_PAGE_SIZE);
        CursorDirection dir = cursorCodec.resolveDirection(direction);
        CursorPayload payload = cursorCodec.decode(cursor, SORT_KEY);
        Limit limit = Limit.of(pageSize + 1);

        List<AuditLog> fetched;
        if (dir == CursorDirection.PREV && payload != null) {
            LocalDateTime cursorAt = cursorCodec.asDateTime(payload);
            fetched = auditLogRepository.findKeysetPrev(cursorAt, payload.id(), limit);
        } else {
            LocalDateTime cursorAt = payload != null ? cursorCodec.asDateTime(payload) : null;
            UUID cursorId = payload != null ? payload.id() : null;
            fetched = auditLogRepository.findKeysetNext(cursorAt, cursorId, limit);
        }

        return cursorCodec.buildPage(
                fetched, pageSize, payload != null, dir, SORT_KEY,
                AuditLog::getCreatedAt, AuditLog::getId, this::mapLog);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OperationsResponses.AuditLogResponse> getRecentLogs() {
        return auditLogRepository.findTop20ByOrderByCreatedAtDesc().stream()
                .map(this::mapLog)
                .toList();
    }

    private OperationsResponses.AuditLogResponse mapLog(AuditLog log) {
        return OperationsResponses.AuditLogResponse.builder()
                .id(log.getId())
                .staffUserId(log.getStaffUser().getId())
                .staffName(log.getStaffUser().getFullName())
                .staffEmail(log.getStaffUser().getEmail())
                .actionType(log.getActionType())
                .targetEntity(log.getTargetEntity())
                .targetEntityId(log.getTargetEntityId())
                .reason(log.getReason())
                .createdAt(log.getCreatedAt())
                .build();
    }
}
