package com.movieplatform.controller;

import com.movieplatform.dto.common.ApiResponse;
import com.movieplatform.dto.common.CursorPageResponse;
import com.movieplatform.dto.request.DomainRequests;
import com.movieplatform.dto.response.OperationsResponses;
import com.movieplatform.entity.User;
import com.movieplatform.enums.CursorDirection;
import com.movieplatform.enums.IssueCategory;
import com.movieplatform.enums.IssueStatus;
import com.movieplatform.service.IssueReportService;
import com.movieplatform.service.ProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/staff/issue-reports")
@RequiredArgsConstructor
public class StaffIssueController {

    private final IssueReportService issueReportService;
    private final ProfileService profileService;

    @GetMapping
    public ApiResponse<CursorPageResponse<OperationsResponses.IssueReportResponse>> listIssues(
            @RequestParam(required = false) IssueStatus status,
            @RequestParam(required = false) IssueCategory category,
            @RequestParam(required = false) String cursor,
            @RequestParam(required = false) Integer size,
            @RequestParam(defaultValue = "NEXT") CursorDirection direction) {
        return ApiResponse.ok(issueReportService.listIssues(status, category, cursor, size, direction));
    }

    @PatchMapping("/{id}/triage")
    public ApiResponse<OperationsResponses.IssueReportResponse> triageIssue(
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok("Đã nhận xử lý phiếu báo lỗi", issueReportService.triageIssue(id, staff.getId()));
    }

    @PatchMapping("/{id}/resolve")
    public ApiResponse<OperationsResponses.IssueReportResponse> resolveIssue(
            @PathVariable UUID id,
            @Valid @RequestBody DomainRequests.ResolveIssueRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok("Đã cập nhật kết quả xử lý báo lỗi",
                issueReportService.resolveOrRejectIssue(id, req, staff.getId()));
    }

    @PostMapping("/bulk-resolve/{sourceId}")
    public ApiResponse<Integer> bulkResolve(
            @PathVariable UUID sourceId,
            @Valid @RequestBody DomainRequests.ResolveIssueRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        int count = issueReportService.bulkResolveBySource(sourceId, req, staff.getId());
        return ApiResponse.ok("Đã xử lý hàng loạt " + count + " phiếu báo lỗi", count);
    }
}
