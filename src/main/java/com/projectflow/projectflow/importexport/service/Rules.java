package com.projectflow.projectflow.importexport.service;

import java.util.List;

/** Allowed values. Confirm with Members 3, 4 and 5 and change only here. */
public final class Rules {
    private Rules() {}
    public static final List<String> PROJECT_STATUSES = List.of("Active", "Completed");
    public static final List<String> TASK_STATUSES = List.of("Pending", "In Progress", "Completed");
    public static final List<String> PRIORITIES = List.of("Low", "Medium", "High");
    public static final List<String> ROLES = List.of("Owner", "Project Lead", "Member", "Viewer");
    public static final int MAX_NAME = 150;
    public static final int MAX_DESCRIPTION = 2000;
    public static final int MAX_TASKS = 1000;
    public static final int MAX_MEMBERS = 200;
    public static final int MAX_FILE_BYTES = 2 * 1024 * 1024;
}
