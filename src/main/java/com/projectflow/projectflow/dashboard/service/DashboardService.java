package com.projectflow.projectflow.dashboard.service;

import com.projectflow.projectflow.dashboard.dto.DashboardResponse;
import com.projectflow.projectflow.dashboard.dto.DashboardResponse.*;
import com.projectflow.projectflow.importexport.service.DataException;
import com.projectflow.projectflow.importexport.service.ProjectDataGateway;
import com.projectflow.projectflow.importexport.service.ProjectDataGateway.*;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {
    private static final System.Logger LOG = System.getLogger(DashboardService.class.getName());
    private static final int RECENT_PROJECTS = 5;
    private static final int RECENT_ACTIVITIES = 10;
    private static final List<String> PROJECT_STATUSES = List.of("Active", "Completed");
    private static final List<String> TASK_STATUSES = List.of("Pending", "In Progress", "Completed");
    private static final List<String> ROLE_ORDER = List.of("Owner", "Project Lead", "Member", "Viewer");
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
                .sorted(Comparator.comparing(ProjectRow::createdAt, Comparator.nullsFirst(Comparator.<LocalDateTime>naturalOrder()))
                        .thenComparing(ProjectRow::id).reversed())
                .limit(RECENT_PROJECTS)
                .map(p -> new RecentProject(p.id(), p.name(), p.status(),
                        p.deadline() == null ? null : p.deadline().toString(),
                        progress(tasksByProject.getOrDefault(p.id(), List.of()))))
                .toList();

        var activities = data.recentActivities(byId.keySet(), RECENT_ACTIVITIES).stream()
                .filter(a -> a.projectId() != null && byId.containsKey(a.projectId()))
                .filter(a -> a.createdAt() != null)
                .map(a -> new RecentActivity(a.id(), a.projectId(), byId.get(a.projectId()).name(),
                        a.userName(), a.action(), a.description(), a.createdAt().toString()))
                .toList();

        // One count per person everywhere: a person with several roles is counted once,
        // under their highest role, so the role counts always add up to totalMembers.
        Map<String, Long> byRole = teamByRole(members);
        long people = byRole.values().stream().mapToLong(Long::longValue).sum();

        warnAboutUnrecognisedStatuses(projects, tasks);

        return new DashboardResponse(
                new ProjectStats(projects.size(),
                        projects.stream().filter(p -> sameText(p.status(), "Active")).count(),
                        projects.stream().filter(p -> sameText(p.status(), "Completed")).count()),
                new TaskStats(tasks.size(), count(tasks, "Pending"), count(tasks, "In Progress"), count(tasks, "Completed")),
                new TeamStats(people, byRole),
                recent, activities);
    }

    /** Statuses that match none of the known values are counted in the totals only; say so in the log instead of hiding it. */
    private static void warnAboutUnrecognisedStatuses(List<ProjectRow> projects, List<TaskRow> tasks) {
        Set<String> unknown = new TreeSet<>();
        projects.stream().map(ProjectRow::status).filter(s -> !matchesAny(s, PROJECT_STATUSES))
                .forEach(s -> unknown.add("project:" + s));
        tasks.stream().map(TaskRow::status).filter(s -> !matchesAny(s, TASK_STATUSES))
                .forEach(s -> unknown.add("task:" + s));
        if (!unknown.isEmpty())
            LOG.log(System.Logger.Level.WARNING, "Dashboard: unrecognised status values (counted only in totals): {0}", unknown);
    }

    static Map<String, Long> teamByRole(List<MemberRow> members) {
        Map<Long, String> highest = new HashMap<>();
        for (MemberRow m : members) {
            if (m.user() == null || m.user().id() == null || m.role() == null) continue;
            String role = canonicalRole(m.role());
            highest.merge(m.user().id(), role, (a, b) -> rank(a) <= rank(b) ? a : b);
        }
        return highest.values().stream()
                .collect(Collectors.groupingBy(r -> r, TreeMap::new, Collectors.counting()));
    }

    private static String canonicalRole(String role) {
        for (String known : ROLE_ORDER) if (sameText(role, known)) return known;
        return role.trim();
    }

    private static int rank(String role) {
        int i = ROLE_ORDER.indexOf(role);
        return i < 0 ? ROLE_ORDER.size() : i;
    }

    /** Ignores letter case, surrounding spaces and the separators space, underscore and hyphen: "IN_PROGRESS" matches "In Progress". */
    static boolean sameText(String actual, String expected) {
        return normalise(actual).equals(normalise(expected));
    }

    private static boolean matchesAny(String actual, List<String> expected) {
        return expected.stream().anyMatch(e -> sameText(actual, e));
    }

    private static String normalise(String s) {
        return s == null ? "" : s.trim().toLowerCase(Locale.ROOT).replaceAll("[\\s_-]+", " ");
    }

    private static long count(List<TaskRow> tasks, String status) {
        return tasks.stream().filter(t -> sameText(t.status(), status)).count();
    }

    /** Completed / total, rounded to a whole percent; 0 when there are no tasks. */
    static int progress(List<TaskRow> tasks) {
        return tasks.isEmpty() ? 0 : (int) Math.round(100.0 * count(tasks, "Completed") / tasks.size());
    }
}
