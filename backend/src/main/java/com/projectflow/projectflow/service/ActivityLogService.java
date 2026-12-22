package com.projectflow.projectflow.service;

import com.projectflow.projectflow.entity.ActivityLog;
import com.projectflow.projectflow.entity.Project;
import com.projectflow.projectflow.entity.User;

import com.projectflow.projectflow.dto.ActivityLogResponse;

import com.projectflow.projectflow.repository.ActivityLogRepository;
import com.projectflow.projectflow.repository.ProjectRepository;
import com.projectflow.projectflow.repository.UserRepository;
import com.projectflow.projectflow.repository.TeamMemberRepository;

import com.projectflow.projectflow.exception.ProjectAccessDeniedException;
import com.projectflow.projectflow.exception.ProjectNotFoundException;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ActivityLogService {

    private final ActivityLogRepository activityLogRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final TeamMemberRepository teamMemberRepository;

    public ActivityLogService(
            ActivityLogRepository activityLogRepository,
            ProjectRepository projectRepository,
            UserRepository userRepository,
            TeamMemberRepository teamMemberRepository) {

        this.activityLogRepository = activityLogRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.teamMemberRepository = teamMemberRepository;
    }

    // Get logged-in user
    private User getCurrentUser() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        String email = authentication.getName();

        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Authenticated user not found"));
    }

    // Check project access
    private Project getAccessibleProject(
            Long projectId, User currentUser) {

        Project project = projectRepository.findById(projectId)
                .orElseThrow(() ->
                        new ProjectNotFoundException(
                                "Project not found"));

        boolean isOwner =
                project.getOwner().getId().equals(currentUser.getId());

        boolean isMember =
                teamMemberRepository.existsByProjectIdAndUserId(
                        projectId, currentUser.getId());

        if (!isOwner && !isMember) {
            throw new ProjectAccessDeniedException(
                    "You are not authorized to view this project activity");
        }

        return project;
    }

    // Record activity
    @Transactional
    public void recordActivity(
            Project project,
            User user,
            String action,
            String description) {

        ActivityLog activityLog = new ActivityLog();

        activityLog.setProject(project);
        activityLog.setUser(user);
        activityLog.setAction(action);
        activityLog.setDescription(description);

        activityLogRepository.save(activityLog);
    }

    // Get all activities of a project
    @Transactional(readOnly = true)
    public List<ActivityLogResponse> getProjectActivities(
            Long projectId) {

        User currentUser = getCurrentUser();

        Project project =
                getAccessibleProject(projectId, currentUser);

        return activityLogRepository
                .findByProjectOrderByCreatedAtDesc(project)
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    // Convert entity into response DTO
    private ActivityLogResponse convertToResponse(
            ActivityLog activityLog) {

        ActivityLogResponse response = new ActivityLogResponse();

        response.setId(activityLog.getId());
        response.setProjectId(activityLog.getProject().getId());
        response.setUserId(activityLog.getUser().getId());
        response.setUserName(activityLog.getUser().getName());
        response.setAction(activityLog.getAction());
        response.setDescription(activityLog.getDescription());
        response.setCreatedAt(activityLog.getCreatedAt());

        return response;
    }
}