package com.movieplatform.controller;

import com.movieplatform.dto.common.ApiResponse;
import com.movieplatform.dto.common.CursorPageResponse;
import com.movieplatform.dto.response.OperationsResponses;
import com.movieplatform.enums.CursorDirection;
import com.movieplatform.service.AuditLogService;
import com.movieplatform.service.StaffFilmService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/staff")
@RequiredArgsConstructor
public class StaffDashboardController {

    private final StaffFilmService staffFilmService;
    private final AuditLogService auditLogService;

    @GetMapping("/dashboard/kpis")
    public ApiResponse<OperationsResponses.DashboardKpiResponse> getKpis() {
        return ApiResponse.ok(staffFilmService.getOperationalKpis());
    }

    @GetMapping("/audit-logs")
    public ApiResponse<CursorPageResponse<OperationsResponses.AuditLogResponse>> getAuditLogs(
            @RequestParam(required = false) String cursor,
            @RequestParam(required = false) Integer size,
            @RequestParam(defaultValue = "NEXT") CursorDirection direction) {
        return ApiResponse.ok(auditLogService.getAuditLogs(cursor, size, direction));
    }
}
