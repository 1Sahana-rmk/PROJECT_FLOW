
package com.projectflow.projectflow.service;

import com.projectflow.projectflow.dto.TaskRequest;
import com.projectflow.projectflow.dto.TaskResponse;
import com.projectflow.projectflow.entity.*;
import com.projectflow.projectflow.exception.ProjectNotFoundException;
import com.projectflow.projectflow.exception.TaskNotFoundException;
import com.projectflow.projectflow.repository.ProjectRepository;
import com.projectflow.projectflow.repository.TaskRepository;
import com.projectflow.projectflow.repository.UserRepository;
import com.projectflow.projectflow.repository.TeamMemberRepository;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final TeamMemberRepository teamMemberRepository;

    // Constructor injection
    public TaskService(
            TaskRepository taskRepository,
            ProjectRepository projectRepository,
            UserRepository userRepository,
            TeamMemberRepository teamMemberRepository) {

        this.taskRepository = taskRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.teamMemberRepository = teamMemberRepository;
    }

    // Get currently logged-in user
    private User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new IllegalStateException("User not found"));
    }

    // Verify project ownership
    private Project verifyProjectOwnership(
            Long projectId, User user) {

        return projectRepository
                .findByIdAndOwnerId(projectId, user.getId())
                .orElseThrow(() ->
                        new ProjectNotFoundException("Project not found"));
    }

    // Create a new task
    @Transactional
    public TaskResponse createTask(
            Long projectId, TaskRequest request) {

        User user = getCurrentUser();

        Project project = verifyProjectOwnership(projectId, user);

        Task task = new Task();

        task.setName(request.getName());
        task.setDescription(request.getDescription());
        task.setPriority(request.getPriority());

        task.setStatus(request.getStatus() != null
                ? request.getStatus() : TaskStatus.PENDING);

        task.setDeadline(request.getDeadline());
        task.setProject(project);
        task.setCreatedBy(user);

        return convertToResponse(taskRepository.save(task));
    }

    // Get all tasks belonging to a project
    @Transactional(readOnly = true)
    public List<TaskResponse> getTasksByProject(Long projectId) {

        User user = getCurrentUser();

        verifyProjectOwnership(projectId, user);

        return taskRepository.findByProjectId(projectId)
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    // Get task by ID
    @Transactional(readOnly = true)
    public TaskResponse getTaskById(Long taskId) {

        User user = getCurrentUser();

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() ->
                        new TaskNotFoundException("Task not found"));

        verifyProjectOwnership(
                task.getProject().getId(), user);

        return convertToResponse(task);
    }

    // Update task
    @Transactional
    public TaskResponse updateTask(
            Long taskId, TaskRequest request) {

        User user = getCurrentUser();

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() ->
                        new TaskNotFoundException("Task not found"));

        verifyProjectOwnership(
                task.getProject().getId(), user);

        task.setName(request.getName());
        task.setDescription(request.getDescription());
        task.setPriority(request.getPriority());

        task.setStatus(request.getStatus() != null
                ? request.getStatus() : task.getStatus());

        task.setDeadline(request.getDeadline());

        return convertToResponse(taskRepository.save(task));
    }

    // Delete task
    @Transactional
    public void deleteTask(Long taskId) {

        User user = getCurrentUser();

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() ->
                        new TaskNotFoundException("Task not found"));

        verifyProjectOwnership(
                task.getProject().getId(), user);

        taskRepository.delete(task);
    }

    // Search and filter tasks
    @Transactional(readOnly = true)
    public List<TaskResponse> searchAndFilterTasks(
            Long projectId,
            String keyword,
            TaskStatus status) {

        User user = getCurrentUser();

        verifyProjectOwnership(projectId, user);

        return taskRepository.findByProjectId(projectId)
                .stream()

                .filter(task -> keyword == null || keyword.isBlank()
                        || task.getName().toLowerCase()
                        .contains(keyword.toLowerCase())
                        || (task.getDescription() != null
                        && task.getDescription().toLowerCase()
                        .contains(keyword.toLowerCase())))

                .filter(task -> status == null
                        || task.getStatus() == status)

                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    // Assign a user to a task
    @Transactional
    public TaskResponse assignUserToTask(
            Long taskId, Long userId) {

        User currentUser = getCurrentUser();

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() ->
                        new TaskNotFoundException("Task not found"));

        Project project = verifyProjectOwnership(
                task.getProject().getId(), currentUser);

        User assignee = userRepository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        // Allow project owner or registered project member
        boolean isOwner = project.getOwner().getId().equals(userId);

        boolean isMember =
                teamMemberRepository.existsByProjectIdAndUserId(
                        project.getId(), userId);

        if (!isOwner && !isMember) {
            throw new IllegalArgumentException(
                    "User is not a member of this project");
        }

        // Prevent duplicate assignments
        if (task.getAssignees().contains(assignee)) {
            throw new IllegalArgumentException(
                    "User is already assigned to this task");
        }

        task.getAssignees().add(assignee);

        return convertToResponse(taskRepository.save(task));
    }

    // Remove an assigned user from a task
    @Transactional
    public TaskResponse removeUserFromTask(
            Long taskId, Long userId) {

        User currentUser = getCurrentUser();

        Task task = taskRepository.findById(taskId)
                .orElseThrow(() ->
                        new TaskNotFoundException("Task not found"));

        verifyProjectOwnership(
                task.getProject().getId(), currentUser);

        User assignee = userRepository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        if (!task.getAssignees().contains(assignee)) {
            throw new IllegalArgumentException(
                    "User is not assigned to this task");
        }

        task.getAssignees().remove(assignee);

        return convertToResponse(taskRepository.save(task));
    }

    // Convert Task entity into response DTO
    private TaskResponse convertToResponse(Task task) {

        TaskResponse response = new TaskResponse();

        response.setId(task.getId());
        response.setName(task.getName());
        response.setDescription(task.getDescription());
        response.setPriority(task.getPriority());
        response.setStatus(task.getStatus());
        response.setDeadline(task.getDeadline());

        response.setProjectId(task.getProject().getId());
        response.setCreatedBy(task.getCreatedBy().getName());

        response.setAssigneeIds(
                task.getAssignees().stream()
                        .map(User::getId)
                        .collect(Collectors.toSet()));

        response.setCreatedAt(task.getCreatedAt());
        response.setUpdatedAt(task.getUpdatedAt());

        return response;
    }
}
