package com.projectflow.projectflow.controller;

import com.projectflow.projectflow.dto.TeamMemberResponse;
import com.projectflow.projectflow.service.TeamMemberService;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/members")
@CrossOrigin(origins = "*")
public class TeamMemberController {

    private final TeamMemberService teamMemberService;

    public TeamMemberController(TeamMemberService teamMemberService) {
        this.teamMemberService = teamMemberService;
    }

    // Get all members of a project
    @GetMapping
    public List<TeamMemberResponse> getProjectMembers(
            @PathVariable Long projectId) {

        return teamMemberService.getProjectMembers(projectId);
    }

    // Add a member to a project
    @PostMapping
    public TeamMemberResponse addMember(
            @PathVariable Long projectId,
            @RequestParam String email,
            @RequestParam String projectRole) {

        return teamMemberService.addMember(
                projectId, email, projectRole);
    }

    // Update team member role
    @PutMapping("/{memberId}")
    public TeamMemberResponse updateMemberRole(
            @PathVariable Long projectId,
            @PathVariable Long memberId,
            @RequestParam String newRole) {

        return teamMemberService.updateMemberRole(
                projectId, memberId, newRole);
    }

    // Remove team member
    @DeleteMapping("/{memberId}")
    public String removeMember(
            @PathVariable Long projectId,
            @PathVariable Long memberId) {

        teamMemberService.removeMember(projectId, memberId);

        return "Team member removed successfully";
    }
}