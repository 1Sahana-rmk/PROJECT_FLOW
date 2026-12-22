package com.projectflow.projectflow.controller;

import com.projectflow.projectflow.dto.ActivityLogResponse;
import com.projectflow.projectflow.service.ActivityLogService;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/activities")
@CrossOrigin(origins = "*")
public class ActivityLogController {

    private final ActivityLogService activityLogService;

    public ActivityLogController(
            ActivityLogService activityLogService) {

        this.activityLogService = activityLogService;
    }

    // Get all activities of a project
    @GetMapping
    public List<ActivityLogResponse> getProjectActivities(
            @PathVariable Long projectId) {

        return activityLogService.getProjectActivities(projectId);
    }
}