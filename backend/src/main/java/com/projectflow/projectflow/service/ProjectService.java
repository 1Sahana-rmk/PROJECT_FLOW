
package com.projectflow.projectflow.service;

import com.projectflow.projectflow.dto.ProjectRequest;
import com.projectflow.projectflow.dto.ProjectResponse;
import com.projectflow.projectflow.entity.Project;
import com.projectflow.projectflow.entity.ProjectStatus;
import com.projectflow.projectflow.entity.TaskStatus;
import com.projectflow.projectflow.entity.User;
import com.projectflow.projectflow.repository.ProjectRepository;
import com.projectflow.projectflow.repository.TaskRepository;
import com.projectflow.projectflow.repository.UserRepository;
import com.projectflow.projectflow.exception.DuplicateProjectNameException;
import com.projectflow.projectflow.exception.ProjectNotFoundException;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final TaskRepository taskRepository;

    public ProjectService(
            ProjectRepository projectRepository,
            UserRepository userRepository,
            TaskRepository taskRepository) {

        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.taskRepository = taskRepository;
    }

    // Get the logged-in user
    private User getCurrentUser() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String email = authentication.getName();

        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalStateException("Authenticated user not found"));
    }

    // Create Project
    @Transactional
    public ProjectResponse createProject(ProjectRequest request) {

        User owner = getCurrentUser();

        if (projectRepository.existsByNameAndOwnerId(
                request.getName(), owner.getId())) {
            throw new DuplicateProjectNameException(
                    "You already have a project with this name");
        }

        Project project = new Project();

        project.setName(request.getName());
        project.setDescription(request.getDescription());
        project.setStartDate(request.getStartDate());
        project.setDueDate(request.getDueDate());
        project.setStatus(ProjectStatus.PENDING);
        project.setOwner(owner);

        Project savedProject = projectRepository.save(project);

        return convertToResponse(savedProject);
    }

    // Get all projects belonging to the logged-in user
    @Transactional(readOnly = true)
    public List<ProjectResponse> getAllProjects() {

        User owner = getCurrentUser();

        return projectRepository.findAllByOwnerId(owner.getId())
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    // Get one project by ID belonging to the logged-in user
    @Transactional(readOnly = true)
    public ProjectResponse getProjectById(Long projectId) {

        User owner = getCurrentUser();

        Project project = projectRepository
                .findByIdAndOwnerId(projectId, owner.getId())
                .orElseThrow(() ->
                        new ProjectNotFoundException(
                                "Project not found with ID: " + projectId));

        return convertToResponse(project);
    }

    // Update an existing project
    @Transactional
    public ProjectResponse updateProject(
            Long projectId, ProjectRequest request) {

        User owner = getCurrentUser();

        Project project = projectRepository
                .findByIdAndOwnerId(projectId, owner.getId())
                .orElseThrow(() ->
                        new ProjectNotFoundException(
                                "Project not found with ID: " + projectId));

        if (request.getName() != null &&
                !request.getName().equals(project.getName()) &&
                projectRepository.existsByNameAndOwnerId(
                        request.getName(), owner.getId())) {

            throw new DuplicateProjectNameException(
                    "You already have a project with this name");
        }

        if (request.getName() != null) {
            project.setName(request.getName());
        }

        project.setDescription(request.getDescription());
        project.setStartDate(request.getStartDate());
        project.setDueDate(request.getDueDate());

        if (request.getStatus() != null) {
            project.setStatus(request.getStatus());
        }

        return convertToResponse(project);
    }

    // Delete a project belonging to the logged-in user
    @Transactional
    public void deleteProject(Long projectId) {

        User owner = getCurrentUser();

        Project project = projectRepository
                .findByIdAndOwnerId(projectId, owner.getId())
                .orElseThrow(() ->
                        new ProjectNotFoundException(
                                "Project not found with ID: " + projectId));

        projectRepository.delete(project);
    }

    // Search projects by name
    @Transactional(readOnly = true)
    public List<ProjectResponse> searchProjects(String keyword) {

        if (keyword == null || keyword.isBlank()) {
            throw new IllegalArgumentException(
                    "Search keyword cannot be empty");
        }

        User owner = getCurrentUser();

        return projectRepository
                .findByOwnerIdAndNameContainingIgnoreCase(
                        owner.getId(), keyword.trim())
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    // Filter projects by status
    @Transactional(readOnly = true)
    public List<ProjectResponse> filterProjectsByStatus(
            ProjectStatus status) {

        if (status == null) {
            throw new IllegalArgumentException(
                    "Project status is required");
        }

        User owner = getCurrentUser();

        return projectRepository
                .findAllByOwnerIdAndStatus(owner.getId(), status)
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    // Convert Project entity into ProjectResponse
    // Calculate dynamic progress based on completed tasks
    private ProjectResponse convertToResponse(Project project) {

        ProjectResponse response = new ProjectResponse();

        response.setId(project.getId());
        response.setName(project.getName());
        response.setDescription(project.getDescription());
        response.setStartDate(project.getStartDate());
        response.setDueDate(project.getDueDate());
        response.setStatus(project.getStatus());
        response.setOwnerName(project.getOwner().getName());
        response.setCreatedAt(project.getCreatedAt());
        response.setUpdatedAt(project.getUpdatedAt());

        // Count total tasks in this project
        long totalTasks =
                taskRepository.countByProjectId(project.getId());

        // Count completed tasks in this project
        long completedTasks =
                taskRepository.countByProjectIdAndStatus(
                        project.getId(), TaskStatus.COMPLETED);

        // Calculate project progress percentage
        double progress = totalTasks == 0
                ? 0.0
                : (completedTasks * 100.0) / totalTasks;

        response.setProgress(progress);

        return response;
    }
}
