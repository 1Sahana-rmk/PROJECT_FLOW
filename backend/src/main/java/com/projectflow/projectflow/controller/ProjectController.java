
package com.projectflow.projectflow.controller;

import com.projectflow.projectflow.dto.ProjectRequest;
import com.projectflow.projectflow.dto.ProjectResponse;
import com.projectflow.projectflow.entity.ProjectStatus;
import com.projectflow.projectflow.service.ProjectService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService projectService;

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    // Create a new project
    @PostMapping
    public ResponseEntity<ProjectResponse> createProject(
            @Valid @RequestBody ProjectRequest request) {

        ProjectResponse response = projectService.createProject(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Get all projects belonging to the logged-in user
    @GetMapping
    public ResponseEntity<List<ProjectResponse>> getAllProjects() {

        List<ProjectResponse> projects = projectService.getAllProjects();

        return ResponseEntity.ok(projects);
    }

    // Search projects by name
    @GetMapping("/search")
    public ResponseEntity<List<ProjectResponse>> searchProjects(
            @RequestParam String keyword) {

        List<ProjectResponse> projects =
                projectService.searchProjects(keyword);

        return ResponseEntity.ok(projects);
    }

    // Filter projects by status
    @GetMapping("/filter")
    public ResponseEntity<List<ProjectResponse>> filterProjects(
            @RequestParam ProjectStatus status) {

        List<ProjectResponse> projects =
                projectService.filterProjectsByStatus(status);

        return ResponseEntity.ok(projects);
    }

    // Get a particular project by ID
    @GetMapping("/{id}")
    public ResponseEntity<ProjectResponse> getProjectById(
            @PathVariable Long id) {

        ProjectResponse response = projectService.getProjectById(id);

        return ResponseEntity.ok(response);
    }

    // Update an existing project
    @PutMapping("/{id}")
    public ResponseEntity<ProjectResponse> updateProject(
            @PathVariable Long id,
            @Valid @RequestBody ProjectRequest request) {

        ProjectResponse response =
                projectService.updateProject(id, request);

        return ResponseEntity.ok(response);
    }

    // Delete a project
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProject(
            @PathVariable Long id) {

        projectService.deleteProject(id);

        return ResponseEntity.noContent().build();
    }
}
