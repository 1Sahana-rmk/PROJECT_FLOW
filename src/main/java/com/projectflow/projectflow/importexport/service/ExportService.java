package com.projectflow.projectflow.importexport.service;

import com.projectflow.projectflow.importexport.dto.ProjectFile;
import java.time.LocalDate;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ExportService {
    private final ProjectDataGateway data;

    public ExportService(ProjectDataGateway data) { this.data = data; }

    @Transactional(readOnly = true)
    public ProjectFile export(String currentEmail, Long projectId) {
        var me = data.findUserByEmail(currentEmail)
                .orElseThrow(() -> new DataException(401, "User not found"));
        // Same 404 for "missing" and "not yours", so outsiders cannot discover project ids.
        var project = data.projectsAccessibleTo(me.id()).stream()
                .filter(p -> p.id().equals(projectId)).findFirst()
                .orElseThrow(() -> new DataException(404, "Project not found"));

        var tasks = data.tasksOf(List.of(projectId));
        var assignees = data.assigneeEmails(tasks.stream().map(ProjectDataGateway.TaskRow::id).toList());
        var members = data.membersOf(List.of(projectId)).stream()
                .map(m -> new ProjectFile.Member(m.user().email(), m.role())).toList();

        return new ProjectFile(1,
                new ProjectFile.Project(project.name(), project.description(), text(project.deadline()), project.status()),
                members,
                tasks.stream().map(t -> new ProjectFile.Task(t.name(), t.description(), t.priority(), t.status(),
                        text(t.deadline()), assignees.getOrDefault(t.id(), List.of()))).toList());
    }

    private static String text(LocalDate d) { return d == null ? null : d.toString(); }
}
