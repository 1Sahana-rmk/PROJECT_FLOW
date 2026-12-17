package com.projectflow.projectflow.dashboard.dto;

import java.util.List;
import java.util.Map;

public record DashboardResponse(ProjectStats projects, TaskStats tasks, TeamStats team,
                                List<RecentProject> recentProjects, List<RecentActivity> recentActivities) {
    public record ProjectStats(long total, long active, long completed) {}
    public record TaskStats(long total, long pending, long inProgress, long completed) {}
    public record TeamStats(long totalMembers, Map<String, Long> byRole) {}
    public record RecentProject(Long id, String name, String status, String deadline, int progress) {}
    public record RecentActivity(Long id, Long projectId, String projectName, String userName,
                                 String action, String description, String createdAt) {}
}
