package com.movieplatform.controller;

import com.movieplatform.dto.common.ApiResponse;
import com.movieplatform.dto.request.DomainRequests;
import com.movieplatform.dto.response.OperationsResponses;
import com.movieplatform.service.IssueReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/issue-reports")
@RequiredArgsConstructor
public class IssueReportController {

    private final IssueReportService issueReportService;

    @PostMapping
    public ApiResponse<OperationsResponses.IssueReportResponse> createReport(
            @Valid @RequestBody DomainRequests.CreateIssueReportRequest req,
            Authentication authentication) {
        Jwt jwt = (authentication instanceof JwtAuthenticationToken jwtAuth) ? jwtAuth.getToken() : null;
        return ApiResponse.ok("Đã gửi báo lỗi tới đội ngũ kỹ thuật. Cảm ơn phản hồi của bạn!",
                issueReportService.createReport(req, jwt));
    }
}
