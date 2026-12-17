package com.projectflow.projectflow.dashboard.service;

import com.projectflow.projectflow.dashboard.dto.DashboardResponse;
import com.projectflow.projectflow.dashboard.dto.DashboardResponse.*;
import com.projectflow.projectflow.importexport.service.DataException;
import com.projectflow.projectflow.importexport.service.ProjectDataGateway;
import com.projectflow.projectflow.importexport.service.ProjectDataGateway.*;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {
    private static final int RECENT_PROJECTS = 5;
    private static final int RECENT_ACTIVITIES = 10;
    private final ProjectDataGateway data;

    public DashboardService(ProjectDataGateway data) { this.data = data; }

    @Transactional(readOnly = true)
    public DashboardResponse dashboardFor(String currentEmail) {
        var me = data.findUserByEmail(currentEmail)
                .orElseThrow(() -> new DataException(401, "User not found"));
        List<ProjectRow> projects = data.projectsAccessibleTo(me.id());
        Map<Long, ProjectRow> byId = projects.stream().collect(Collectors.toMap(ProjectRow::id, p -> p));
        List<TaskRow> tasks = data.tasksOf(byId.keySet());
        List<MemberRow> members = data.membersOf(byId.keySet());

        Map<Long, List<TaskRow>> tasksByProject = tasks.stream().collect(Collectors.groupingBy(TaskRow::projectId));
        var recent = projects.stream()
                .sorted(Comparator.comparing(ProjectRow::createdAt).thenComparing(ProjectRow::id).reversed())
                .limit(RECENT_PROJECTS)
                .map(p -> new RecentProject(p.id(), p.name(), p.status(),
                        p.deadline() == null ? null : p.deadline().toString(),
                        progress(tasksByProject.getOrDefault(p.id(), List.of()))))
                .toList();

        var activities = data.recentActivities(byId.keySet(), RECENT_ACTIVITIES).stream()
                .map(a -> new RecentActivity(a.id(), a.projectId(), byId.get(a.projectId()).name(),
                        a.userName(), a.action(), a.description(), a.createdAt().toString()))
                .toList();

        Map<String, Long> byRole = members.stream()
                .collect(Collectors.groupingBy(MemberRow::role, TreeMap::new, Collectors.counting()));
        long people = members.stream().map(m -> m.user().id()).distinct().count();

        return new DashboardResponse(
                new ProjectStats(projects.size(),
                        projects.stream().filter(p -> "Active".equals(p.status())).count(),
                        projects.stream().filter(p -> "Completed".equals(p.status())).count()),
                new TaskStats(tasks.size(), count(tasks, "Pending"), count(tasks, "In Progress"), count(tasks, "Completed")),
                new TeamStats(people, byRole),
                recent, activities);
    }

    private static long count(List<TaskRow> tasks, String status) {
        return tasks.stream().filter(t -> status.equals(t.status())).count();
    }

    /** Completed / total, rounded to a whole percent; 0 when there are no tasks. */
    static int progress(List<TaskRow> tasks) {
        return tasks.isEmpty() ? 0 : (int) Math.round(100.0 * count(tasks, "Completed") / tasks.size());
    }
}
