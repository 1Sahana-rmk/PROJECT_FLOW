
package com.projectflow.projectflow.controller;

import com.projectflow.projectflow.dto.TaskRequest;
import com.projectflow.projectflow.dto.TaskResponse;
import com.projectflow.projectflow.entity.TaskStatus;
import com.projectflow.projectflow.service.TaskService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    // Create a task
    @PostMapping("/projects/{projectId}/tasks")
    public ResponseEntity<TaskResponse> createTask(
            @PathVariable Long projectId,
            @Valid @RequestBody TaskRequest request) {

        TaskResponse response =
                taskService.createTask(projectId, request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(response);
    }

    // Get all tasks with optional search and status filtering
    @GetMapping("/projects/{projectId}/tasks")
    public ResponseEntity<List<TaskResponse>> getTasksByProject(
            @PathVariable Long projectId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) TaskStatus status) {

        List<TaskResponse> tasks =
                taskService.searchAndFilterTasks(
                        projectId, search, status);

        return ResponseEntity.ok(tasks);
    }

    // Get task by ID
    @GetMapping("/tasks/{taskId}")
    public ResponseEntity<TaskResponse> getTaskById(
            @PathVariable Long taskId) {

        return ResponseEntity.ok(
                taskService.getTaskById(taskId));
    }

    // Update task
    @PutMapping("/tasks/{taskId}")
    public ResponseEntity<TaskResponse> updateTask(
            @PathVariable Long taskId,
            @Valid @RequestBody TaskRequest request) {

        return ResponseEntity.ok(
                taskService.updateTask(taskId, request));
    }

    // Delete task
    @DeleteMapping("/tasks/{taskId}")
    public ResponseEntity<Void> deleteTask(
            @PathVariable Long taskId) {

        taskService.deleteTask(taskId);

        return ResponseEntity.noContent().build();
    }

    // Assign user to task
    @PostMapping("/tasks/{taskId}/assignees/{userId}")
    public ResponseEntity<TaskResponse> assignUserToTask(
            @PathVariable Long taskId,
            @PathVariable Long userId) {

        return ResponseEntity.ok(
                taskService.assignUserToTask(taskId, userId));
    }

    // Remove assigned user from task
    @DeleteMapping("/tasks/{taskId}/assignees/{userId}")
    public ResponseEntity<TaskResponse> removeUserFromTask(
            @PathVariable Long taskId,
            @PathVariable Long userId) {

        return ResponseEntity.ok(
                taskService.removeUserFromTask(taskId, userId));
    }
}
