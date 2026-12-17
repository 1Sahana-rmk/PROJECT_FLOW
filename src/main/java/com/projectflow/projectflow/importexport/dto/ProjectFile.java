package com.projectflow.projectflow.importexport.dto;

import java.util.List;

/** The JSON file format used by both export and import. */
public record ProjectFile(int schemaVersion, Project project, List<Member> members, List<Task> tasks) {
    public record Project(String name, String description, String deadline, String status) {}
    public record Member(String email, String role) {}
    public record Task(String name, String description, String priority, String status, String deadline,
                       List<String> assignees) {}
}
