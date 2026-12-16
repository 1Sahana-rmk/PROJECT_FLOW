package com.projectflow.projectflow.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class AdminController {

    @GetMapping("/api/admin/access")
    public Map<String, String> checkAdminAccess() {

        return Map.of(
                "message", "Admin access granted",
                "role", "ADMIN",
                "status", "Authorized"
        );
    }
}