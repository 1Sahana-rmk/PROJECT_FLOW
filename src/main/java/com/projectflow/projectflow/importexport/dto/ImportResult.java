package com.projectflow.projectflow.importexport.dto;

import java.util.List;

public record ImportResult(Long projectId, String projectName, int tasksImported, int membersAdded,
                           int assignmentsRestored, List<String> unmatchedEmails, List<String> warnings) {}
