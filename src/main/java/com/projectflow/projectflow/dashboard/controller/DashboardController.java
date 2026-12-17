package com.projectflow.projectflow.dashboard.controller;

import com.projectflow.projectflow.common.response.ApiResponse;
import com.projectflow.projectflow.dashboard.dto.DashboardResponse;
import com.projectflow.projectflow.dashboard.service.DashboardService;
import java.security.Principal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DashboardController {
    private final DashboardService service;

    public DashboardController(DashboardService service) { this.service = service; }

    @GetMapping("/api/dashboard")
    public ApiResponse<DashboardResponse> dashboard(Principal principal) {
        // principal name = logged-in user's email
        return ApiResponse.ok("Dashboard loaded", service.dashboardFor(principal.getName()));
    }
}
