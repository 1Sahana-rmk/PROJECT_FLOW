package com.projectflow.projectflow.importexport.service;

/**
 * Thrown by ImportWorker when the database refused to insert the new project row.
 * ImportService then checks whether the cause is a genuine duplicate name (retry) or something else (no retry).
 */
public class ProjectInsertException extends RuntimeException {
    private final Long ownerId;
    private final String projectName;

    public ProjectInsertException(Long ownerId, String projectName, Throwable cause) {
        super("Could not insert project '" + projectName + "'", cause);
        this.ownerId = ownerId;
        this.projectName = projectName;
    }

    public Long ownerId() { return ownerId; }
    public String projectName() { return projectName; }
}
