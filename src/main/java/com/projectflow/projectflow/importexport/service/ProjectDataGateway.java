package com.projectflow.projectflow.importexport.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/** Everything Member 6 needs from other members' modules. Only its Jpa implementation touches their classes. */
public interface ProjectDataGateway {
    record UserRow(Long id, String email, String fullName) {}
    record ProjectRow(Long id, String name, String description, LocalDate deadline, String status,
                      Long ownerId, LocalDateTime createdAt) {}
    record TaskRow(Long id, Long projectId, String name, String description, String priority,
                   String status, LocalDate deadline) {}
    record MemberRow(Long projectId, UserRow user, String role) {}
    record ActivityRow(Long id, Long projectId, String userName, String action, String description,
                       LocalDateTime createdAt) {}

    Optional<UserRow> findUserByEmail(String email);
    Optional<ProjectRow> findProject(Long projectId);
    /** Projects the user owns or is a member of. */
    List<ProjectRow> projectsAccessibleTo(Long userId);
    List<TaskRow> tasksOf(Collection<Long> projectIds);
    List<MemberRow> membersOf(Collection<Long> projectIds);
    Map<Long, List<String>> assigneeEmails(Collection<Long> taskIds);
    List<ActivityRow> recentActivities(Collection<Long> projectIds, int limit);
    boolean ownerHasProjectNamed(Long ownerId, String name);

    Long createProject(String name, String description, LocalDate deadline, String status, Long ownerId);
    Long createTask(Long projectId, String name, String description, String priority, String status,
                    LocalDate deadline, Long createdBy);
    void addMember(Long projectId, Long userId, String role);
    void addAssignee(Long taskId, Long userId);
    void logActivity(Long userId, Long projectId, String action, String description);
}
