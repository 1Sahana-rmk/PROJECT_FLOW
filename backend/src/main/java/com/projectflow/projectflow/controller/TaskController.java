package com.projectflow.projectflow.controller;

import com.projectflow.projectflow.dto.TaskRequest;
import com.projectflow.projectflow.dto.TaskResponse;
import com.projectflow.projectflow.service.TaskService;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/projects/{projectId}/tasks")
@CrossOrigin(origins = "*")
public class TaskController {

    private final TaskService taskService;

    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    // Create task
    @PostMapping
    public TaskResponse createTask(
            @PathVariable Long projectId,
            @RequestBody TaskRequest request) {

        return taskService.createTask(projectId, request);
    }

    // Get all tasks
    @GetMapping
    public List<TaskResponse> getProjectTasks(
            @PathVariable Long projectId) {

        return taskService.getProjectTasks(projectId);
    }

    // Get task by ID
    @GetMapping("/{taskId}")
    public TaskResponse getTask(
            @PathVariable Long projectId,
            @PathVariable Long taskId) {

        return taskService.getTask(projectId, taskId);
    }

    // Update task
    @PutMapping("/{taskId}")
    public TaskResponse updateTask(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @RequestBody TaskRequest request) {

        return taskService.updateTask(projectId, taskId, request);
    }

    // Update task status
    @PatchMapping("/{taskId}/status")
    public TaskResponse updateTaskStatus(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @RequestParam String status) {

        return taskService.updateTaskStatus(
                projectId, taskId, status);
    }

    // Assign task to user
    @PatchMapping("/{taskId}/assign/{userId}")
    public TaskResponse assignTask(
            @PathVariable Long projectId,
            @PathVariable Long taskId,
            @PathVariable Long userId) {

        return taskService.assignTask(
                projectId, taskId, userId);
    }

    // Delete task
    @DeleteMapping("/{taskId}")
    public String deleteTask(
            @PathVariable Long projectId,
            @PathVariable Long taskId) {

        taskService.deleteTask(projectId, taskId);

        return "Task deleted successfully";
    }
}