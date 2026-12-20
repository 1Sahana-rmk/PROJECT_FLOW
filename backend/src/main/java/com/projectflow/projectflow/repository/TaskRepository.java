package com.projectflow.projectflow.repository;

import com.projectflow.projectflow.entity.Task;
import com.projectflow.projectflow.entity.TaskStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {

    List<Task> findByProjectId(Long projectId);

    List<Task> findByProjectIdAndStatus(
            Long projectId, TaskStatus status);

    List<Task> findByProjectIdAndNameContainingIgnoreCase(
            Long projectId, String name);
}