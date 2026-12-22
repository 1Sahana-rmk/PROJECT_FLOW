package com.projectflow.projectflow.repository;

import com.projectflow.projectflow.entity.Task;
import com.projectflow.projectflow.entity.TaskStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TaskRepository extends JpaRepository<Task, Long> {

    List<Task> findAllByProjectId(Long projectId);

    Optional<Task> findByIdAndProjectId(Long id, Long projectId);

    List<Task> findAllByAssignedToId(Long userId);

    long countByProjectId(Long projectId);

    List<Task> findAllByProjectIdAndStatus(
            Long projectId, TaskStatus status);
}