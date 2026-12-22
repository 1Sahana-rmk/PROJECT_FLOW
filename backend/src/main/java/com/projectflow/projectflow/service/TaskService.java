package com.projectflow.projectflow.service;

import com.projectflow.projectflow.dto.TaskRequest;
import com.projectflow.projectflow.dto.TaskResponse;

import com.projectflow.projectflow.entity.Task;
import com.projectflow.projectflow.entity.TaskStatus;
import com.projectflow.projectflow.entity.Project;
import com.projectflow.projectflow.entity.TeamMember;
import com.projectflow.projectflow.entity.User;

import com.projectflow.projectflow.exception.ProjectAccessDeniedException;
import com.projectflow.projectflow.exception.ProjectNotFoundException;

import com.projectflow.projectflow.repository.TaskRepository;
import com.projectflow.projectflow.repository.ProjectRepository;
import com.projectflow.projectflow.repository.TeamMemberRepository;
import com.projectflow.projectflow.repository.UserRepository;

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
    private final TeamMemberRepository teamMemberRepository;
    private final UserRepository userRepository;

    public TaskService(
            TaskRepository taskRepository,
            ProjectRepository projectRepository,
            TeamMemberRepository teamMemberRepository,
            UserRepository userRepository) {

        this.taskRepository = taskRepository;
        this.projectRepository = projectRepository;
        this.teamMemberRepository = teamMemberRepository;
        this.userRepository = userRepository;
    }

    // Get logged-in user
    private User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new IllegalStateException("Authenticated user not found"));
    }

    // Check project access
    private Project getAccessibleProject(Long projectId, User user) {

        Project project = projectRepository.findById(projectId)
                .orElseThrow(() ->
                        new ProjectNotFoundException("Project not found"));

        boolean isOwner =
                project.getOwner().getId().equals(user.getId());

        boolean isMember =
                teamMemberRepository.existsByProjectIdAndUserId(
                        projectId, user.getId());

        if (!isOwner && !isMember) {
            throw new ProjectAccessDeniedException(
                    "You are not authorized to access this project");
        }

        return project;
    }

    // Create task
    @Transactional
    public TaskResponse createTask(Long projectId, TaskRequest request) {

        User currentUser = getCurrentUser();

        Project project = getAccessibleProject(projectId, currentUser);

        if (request.getTitle() == null || request.getTitle().isBlank()) {
            throw new IllegalArgumentException("Task title cannot be empty");
        }

        Task task = new Task();

        task.setTitle(request.getTitle().trim());
        task.setDescription(request.getDescription());
        task.setDueDate(request.getDueDate());
        task.setProject(project);

        if (request.getStatus() != null) {
            task.setStatus(parseStatus(request.getStatus()));
        }

        if (request.getAssignedToId() != null) {
            task.setAssignedTo(
                    validateMember(projectId, request.getAssignedToId()));
        }

        return convertToResponse(taskRepository.save(task));
    }

    // Get all project tasks
    @Transactional(readOnly = true)
    public List<TaskResponse> getProjectTasks(Long projectId) {

        User currentUser = getCurrentUser();

        getAccessibleProject(projectId, currentUser);

        return taskRepository.findAllByProjectId(projectId)
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    // Get task by ID
    @Transactional(readOnly = true)
    public TaskResponse getTask(Long projectId, Long taskId) {

        User currentUser = getCurrentUser();

        getAccessibleProject(projectId, currentUser);

        Task task = findTask(projectId, taskId);

        return convertToResponse(task);
    }

    // Update task
    @Transactional
    public TaskResponse updateTask(
            Long projectId, Long taskId, TaskRequest request) {

        User currentUser = getCurrentUser();

        getAccessibleProject(projectId, currentUser);

        Task task = findTask(projectId, taskId);

        if (request.getTitle() != null) {

            if (request.getTitle().isBlank()) {
                throw new IllegalArgumentException(
                        "Task title cannot be empty");
            }

            task.setTitle(request.getTitle().trim());
        }

        if (request.getDescription() != null) {
            task.setDescription(request.getDescription());
        }

        if (request.getDueDate() != null) {
            task.setDueDate(request.getDueDate());
        }

        if (request.getStatus() != null) {
            task.setStatus(parseStatus(request.getStatus()));
        }

        if (request.getAssignedToId() != null) {
            task.setAssignedTo(
                    validateMember(projectId, request.getAssignedToId()));
        }

        return convertToResponse(task);
    }

    // Update task status
    @Transactional
    public TaskResponse updateTaskStatus(
            Long projectId, Long taskId, String status) {

        User currentUser = getCurrentUser();

        getAccessibleProject(projectId, currentUser);

        Task task = findTask(projectId, taskId);

        task.setStatus(parseStatus(status));

        return convertToResponse(task);
    }

    // Assign or unassign task
    @Transactional
    public TaskResponse assignTask(
            Long projectId, Long taskId, Long userId) {

        User currentUser = getCurrentUser();

        getAccessibleProject(projectId, currentUser);

        Task task = findTask(projectId, taskId);

        if (userId == null) {
            task.setAssignedTo(null);
        } else {
            task.setAssignedTo(validateMember(projectId, userId));
        }

        return convertToResponse(task);
    }

    // Delete task
    @Transactional
    public void deleteTask(Long projectId, Long taskId) {

        User currentUser = getCurrentUser();

        Project project = getAccessibleProject(projectId, currentUser);

        if (!project.getOwner().getId().equals(currentUser.getId())) {
            throw new ProjectAccessDeniedException(
                    "Only the project owner can delete tasks");
        }

        Task task = findTask(projectId, taskId);

        taskRepository.delete(task);
    }

    // Find task
    private Task findTask(Long projectId, Long taskId) {

        return taskRepository.findByIdAndProjectId(taskId, projectId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Task not found"));
    }

    // Validate project team member
    private User validateMember(Long projectId, Long userId) {

        TeamMember member = teamMemberRepository
                .findByProjectIdAndUserId(projectId, userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Assigned user is not a member of this project"));

        return member.getUser();
    }

    // Convert string into TaskStatus
    private TaskStatus parseStatus(String status) {

        try {
            return TaskStatus.valueOf(status.trim().toUpperCase());
        } catch (Exception exception) {
            throw new IllegalArgumentException(
                    "Invalid task status. Use TODO, IN_PROGRESS, COMPLETED or BLOCKED");
        }
    }

    // Convert Task entity into response DTO
    private TaskResponse convertToResponse(Task task) {

        TaskResponse response = new TaskResponse();

        response.setId(task.getId());
        response.setTitle(task.getTitle());
        response.setDescription(task.getDescription());
        response.setDueDate(task.getDueDate());
        response.setStatus(task.getStatus().name());
        response.setProjectId(task.getProject().getId());

        if (task.getAssignedTo() != null) {
            response.setAssignedToId(task.getAssignedTo().getId());
            response.setAssignedToName(task.getAssignedTo().getName());
        }

        response.setCreatedAt(task.getCreatedAt());
        response.setUpdatedAt(task.getUpdatedAt());

        return response;
    }
}