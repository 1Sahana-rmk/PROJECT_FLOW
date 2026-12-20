package com.projectflow.projectflow.importexport.service;

import com.projectflow.projectflow.activity.entity.ActivityLog;
import com.projectflow.projectflow.activity.repository.ActivityLogRepository;
import com.projectflow.projectflow.project.entity.Project;
import com.projectflow.projectflow.project.repository.ProjectRepository;
import com.projectflow.projectflow.task.entity.Task;
import com.projectflow.projectflow.task.entity.TaskAssignee;
import com.projectflow.projectflow.task.repository.TaskAssigneeRepository;
import com.projectflow.projectflow.task.repository.TaskRepository;
import com.projectflow.projectflow.team.entity.TeamMember;
import com.projectflow.projectflow.team.repository.TeamMemberRepository;
import com.projectflow.projectflow.user.entity.User;
import com.projectflow.projectflow.user.repository.UserRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

/** THE ONLY FILE to adapt when the other members' real entities arrive. */
@Component
public class JpaProjectDataGateway implements ProjectDataGateway {
    private final UserRepository users;
    private final ProjectRepository projects;
    private final TaskRepository tasks;
    private final TaskAssigneeRepository assignees;
    private final TeamMemberRepository team;
    private final ActivityLogRepository activities;

    public JpaProjectDataGateway(UserRepository users, ProjectRepository projects, TaskRepository tasks,
                                 TaskAssigneeRepository assignees, TeamMemberRepository team,
                                 ActivityLogRepository activities) {
        this.users = users;
        this.projects = projects;
        this.tasks = tasks;
        this.assignees = assignees;
        this.team = team;
        this.activities = activities;
    }

    private static UserRow row(User u) { return new UserRow(u.getId(), u.getEmail(), u.getFullName()); }

    private static ProjectRow row(Project p) {
        return new ProjectRow(p.getId(), p.getName(), p.getDescription(), p.getDeadline(), p.getStatus(),
                p.getOwnerId(), p.getCreatedAt());
    }

    private Map<Long, User> usersById(Collection<Long> ids) {
        return users.findAllById(ids).stream().collect(Collectors.toMap(User::getId, Function.identity()));
    }

    public Optional<UserRow> findUserByEmail(String email) {
        return users.findByEmailIgnoreCase(email).map(JpaProjectDataGateway::row);
    }

    public Optional<ProjectRow> findProject(Long projectId) {
        return projects.findById(projectId).map(JpaProjectDataGateway::row);
    }

    public List<ProjectRow> projectsAccessibleTo(Long userId) {
        Set<Long> ids = new HashSet<>();
        projects.findByOwnerId(userId).forEach(p -> ids.add(p.getId()));
        team.findByUserId(userId).forEach(m -> ids.add(m.getProjectId()));
        return projects.findAllById(ids).stream().map(JpaProjectDataGateway::row).toList();
    }

    public List<TaskRow> tasksOf(Collection<Long> projectIds) {
        if (projectIds.isEmpty()) return List.of();
        return tasks.findByProjectIdIn(projectIds).stream()
                .sorted(Comparator.comparing(Task::getId))
                .map(t -> new TaskRow(t.getId(), t.getProjectId(), t.getName(), t.getDescription(),
                        t.getPriority(), t.getStatus(), t.getDeadline()))
                .toList();
    }

    public List<MemberRow> membersOf(Collection<Long> projectIds) {
        if (projectIds.isEmpty()) return List.of();
        List<TeamMember> found = team.findByProjectIdIn(projectIds);
        Map<Long, User> byId = usersById(found.stream().map(TeamMember::getUserId).toList());
        return found.stream()
                .filter(m -> byId.containsKey(m.getUserId()))
                .map(m -> new MemberRow(m.getProjectId(), row(byId.get(m.getUserId())), m.getRole()))
                .toList();
    }

    public Map<Long, List<String>> assigneeEmails(Collection<Long> taskIds) {
        if (taskIds.isEmpty()) return Map.of();
        List<TaskAssignee> found = assignees.findByTaskIdIn(taskIds);
        Map<Long, User> byId = usersById(found.stream().map(TaskAssignee::getUserId).toList());
        return found.stream().filter(a -> byId.containsKey(a.getUserId()))
                .collect(Collectors.groupingBy(TaskAssignee::getTaskId,
                        Collectors.mapping(a -> byId.get(a.getUserId()).getEmail(), Collectors.toList())));
    }

    public List<ActivityRow> recentActivities(Collection<Long> projectIds, int limit) {
        if (projectIds.isEmpty()) return List.of();
        var found = activities.findByProjectIdInOrderByCreatedAtDescIdDesc(projectIds, PageRequest.of(0, limit));
        Map<Long, User> byId = usersById(found.stream().map(ActivityLog::getUserId).toList());
        return found.stream()
                .map(a -> new ActivityRow(a.getId(), a.getProjectId(),
                        byId.containsKey(a.getUserId()) ? byId.get(a.getUserId()).getFullName() : "Unknown user",
                        a.getAction(), a.getDescription(), a.getCreatedAt()))
                .toList();
    }

    public boolean ownerHasProjectNamed(Long ownerId, String name) {
        return projects.existsByOwnerIdAndNameIgnoreCase(ownerId, name);
    }

    public Long createProject(String name, String description, LocalDate deadline, String status, Long ownerId) {
        LocalDateTime now = LocalDateTime.now();
        return projects.save(new Project(name, description, deadline, status, ownerId, now, now)).getId();
    }

    public Long createTask(Long projectId, String name, String description, String priority, String status,
                           LocalDate deadline, Long createdBy) {
        LocalDateTime now = LocalDateTime.now();
        return tasks.save(new Task(projectId, name, description, priority, status, deadline, createdBy, now, now)).getId();
    }

    public void addMember(Long projectId, Long userId, String role) {
        team.save(new TeamMember(userId, projectId, role, LocalDateTime.now()));
    }

    public void addAssignee(Long taskId, Long userId) {
        assignees.save(new TaskAssignee(taskId, userId, LocalDateTime.now()));
    }

    public void logActivity(Long userId, Long projectId, String action, String description) {
        activities.save(new ActivityLog(userId, projectId, action, description, LocalDateTime.now()));
    }
}
