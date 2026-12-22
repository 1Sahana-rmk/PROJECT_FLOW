package com.projectflow.projectflow.service;

import com.projectflow.projectflow.dto.TeamMemberResponse;
import com.projectflow.projectflow.entity.TeamMember;
import com.projectflow.projectflow.entity.Project;
import com.projectflow.projectflow.entity.User;

import com.projectflow.projectflow.exception.ProjectAccessDeniedException;
import com.projectflow.projectflow.exception.ProjectNotFoundException;

import com.projectflow.projectflow.repository.TeamMemberRepository;
import com.projectflow.projectflow.repository.ProjectRepository;
import com.projectflow.projectflow.repository.UserRepository;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class TeamMemberService {

    private final TeamMemberRepository teamMemberRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final ActivityLogService activityLogService;

    public TeamMemberService(
            TeamMemberRepository teamMemberRepository,
            ProjectRepository projectRepository,
            UserRepository userRepository,
            ActivityLogService activityLogService) {

        this.teamMemberRepository = teamMemberRepository;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.activityLogService = activityLogService;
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

    // Check whether logged-in user owns the project
    private Project getOwnedProject(Long projectId, User currentUser) {

        return projectRepository
                .findByIdAndOwnerId(projectId, currentUser.getId())
                .orElseThrow(() ->
                        new ProjectAccessDeniedException(
                                "You are not authorized to manage this project"));
    }

    // Add team member
    @Transactional
    public TeamMemberResponse addMember(
            Long projectId, String email, String projectRole) {

        User currentUser = getCurrentUser();

        Project project = getOwnedProject(projectId, currentUser);

        User user = userRepository.findByEmail(email.trim())
                .orElseThrow(() ->
                        new IllegalArgumentException("User not found"));

        if (teamMemberRepository.existsByProjectIdAndUserId(
                projectId, user.getId())) {

            throw new IllegalArgumentException(
                    "User is already a team member");
        }

        TeamMember member = new TeamMember();

        member.setProject(project);
        member.setUser(user);
        member.setProjectRole(projectRole.trim());

        TeamMember savedMember = teamMemberRepository.save(member);

        // Record activity
        activityLogService.recordActivity(
                project,
                currentUser,
                "MEMBER_ADDED",
                currentUser.getName() + " added "
                        + user.getName() + " to the project"
        );

        return convertToResponse(savedMember);
    }

    // Get all team members of a project
    @Transactional(readOnly = true)
    public List<TeamMemberResponse> getProjectMembers(Long projectId) {

        User currentUser = getCurrentUser();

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
                    "You are not authorized to view this project team");
        }

        return teamMemberRepository.findAllByProjectId(projectId)
                .stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    // Update team member role
    @Transactional
    public TeamMemberResponse updateMemberRole(
            Long projectId, Long memberId, String newRole) {

        User currentUser = getCurrentUser();

        Project project = getOwnedProject(projectId, currentUser);

        if (newRole == null || newRole.isBlank()) {
            throw new IllegalArgumentException(
                    "Project role cannot be empty");
        }

        TeamMember member = teamMemberRepository
                .findByIdAndProjectId(memberId, projectId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Team member not found"));

        String oldRole = member.getProjectRole();

        member.setProjectRole(newRole.trim());

        // Record activity
        activityLogService.recordActivity(
                project,
                currentUser,
                "MEMBER_ROLE_UPDATED",
                currentUser.getName() + " changed "
                        + member.getUser().getName() + "'s role from "
                        + oldRole + " to " + newRole.trim()
        );

        return convertToResponse(member);
    }

    // Remove team member
    @Transactional
    public void removeMember(Long projectId, Long memberId) {

        User currentUser = getCurrentUser();

        Project project = getOwnedProject(projectId, currentUser);

        TeamMember member = teamMemberRepository
                .findByIdAndProjectId(memberId, projectId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Team member not found"));

        String memberName = member.getUser().getName();

        // Record activity before removing member
        activityLogService.recordActivity(
                project,
                currentUser,
                "MEMBER_REMOVED",
                currentUser.getName() + " removed "
                        + memberName + " from the project"
        );

        teamMemberRepository.delete(member);
    }

    // Convert TeamMember entity into response DTO
    private TeamMemberResponse convertToResponse(TeamMember member) {

        TeamMemberResponse response = new TeamMemberResponse();

        response.setId(member.getId());
        response.setUserId(member.getUser().getId());
        response.setName(member.getUser().getName());
        response.setEmail(member.getUser().getEmail());
        response.setProjectRole(member.getProjectRole());
        response.setJoinedAt(member.getJoinedAt());

        return response;
    }
}