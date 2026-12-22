package com.projectflow.projectflow.controller;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {

    @GetMapping("/api/health")
    public Map<String, String> checkHealth() {

        return Map.of(
            "application", "ProjectFlow",
            "status", "Running",
            "message", "ProjectFlow backend is operational"
        );
    }
}