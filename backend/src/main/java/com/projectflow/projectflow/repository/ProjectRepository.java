
package com.projectflow.projectflow.repository;

import com.projectflow.projectflow.entity.Project;
import com.projectflow.projectflow.entity.ProjectStatus;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    // Get all projects belonging to an owner
    List<Project> findAllByOwnerId(Long ownerId);

    // Get one project by ID and owner
    Optional<Project> findByIdAndOwnerId(Long id, Long ownerId);

    // Check duplicate project name for an owner
    boolean existsByNameAndOwnerId(String name, Long ownerId);

    // Search projects by name (case-insensitive)
    List<Project> findByOwnerIdAndNameContainingIgnoreCase(
            Long ownerId, String name);

    // Filter projects by status
    List<Project> findAllByOwnerIdAndStatus(
            Long ownerId, ProjectStatus status);
}
