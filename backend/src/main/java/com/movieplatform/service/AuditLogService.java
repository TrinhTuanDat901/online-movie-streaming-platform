package com.movieplatform.service;

import com.movieplatform.dto.common.CursorPageResponse;
import com.movieplatform.dto.response.OperationsResponses;
import com.movieplatform.enums.CursorDirection;

import java.util.List;
import java.util.UUID;

public interface AuditLogService {
    void record(UUID staffUserId, String actionType, String targetEntity, UUID targetEntityId, String reason);
    CursorPageResponse<OperationsResponses.AuditLogResponse> getAuditLogs(String cursor, Integer size, CursorDirection direction);
    List<OperationsResponses.AuditLogResponse> getRecentLogs();
}
