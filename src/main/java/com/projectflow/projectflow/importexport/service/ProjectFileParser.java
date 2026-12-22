package com.projectflow.projectflow.importexport.service;

import com.projectflow.projectflow.importexport.dto.ProjectFile;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;

/** Turns untrusted bytes into a validated ProjectFile. All problems are reported together. */
public class ProjectFileParser {
    private final ObjectMapper mapper = new ObjectMapper()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION);

    public record Parsed(ProjectFile file, List<String> warnings) {}

    private static final Set<String> TOP_FIELDS = Set.of("schemaVersion", "project", "members", "tasks");
    private static final Set<String> PROJECT_FIELDS = Set.of("name", "description", "deadline", "status");
    private static final Set<String> MEMBER_FIELDS = Set.of("email", "role");
    private static final Set<String> TASK_FIELDS = Set.of("name", "description", "priority", "status", "deadline", "assignees");
    private static final int MAX_WARNINGS = 20;

    public ProjectFile parse(byte[] content) { return parseWithWarnings(content).file(); }

    /** Same validation as parse(); in addition lists fields that are not part of the format (they are ignored). */
    public Parsed parseWithWarnings(byte[] content) {
        if (content == null || content.length == 0) throw new DataException(400, "The file is empty");
        if (content.length > Rules.MAX_FILE_BYTES) throw new DataException(413, "The file is larger than 2 MB");
        JsonNode root;
        try {
            root = mapper.readTree(content);
        } catch (IOException e) {
            throw new DataException(400, "The file is not valid JSON");
        }
        if (root == null || !root.isObject()) throw new DataException(400, "The file must contain a JSON object");

        List<String> errors = new ArrayList<>();
        JsonNode version = root.get("schemaVersion");
        if (version == null || version.isNull()) errors.add("schemaVersion is required (it must be 1)");
        else if (!(version.isInt() && version.intValue() == 1)) errors.add("schemaVersion must be 1");

        ProjectFile.Project project = null;
        JsonNode p = root.get("project");
        if (p == null || !p.isObject()) {
            errors.add("project is required");
        } else {
            project = new ProjectFile.Project(
                    required(p, "name", "project.name", errors),
                    text(p, "description", "project.description", Rules.MAX_DESCRIPTION, errors),
                    date(p, "project.deadline", errors),
                    choice(p, "status", "project.status", Rules.PROJECT_STATUSES, "Active", errors));
        }

        List<ProjectFile.Member> members = new ArrayList<>();
        int i = 0;
        for (JsonNode m : array(root, "members", Rules.MAX_MEMBERS, errors)) {
            String at = "members[" + i++ + "]";
            if (!m.isObject()) { errors.add(at + " must be an object"); continue; }
            members.add(new ProjectFile.Member(
                    required(m, "email", at + ".email", errors),
                    choice(m, "role", at + ".role", Rules.ROLES, "Member", errors)));
        }

        List<ProjectFile.Task> tasks = new ArrayList<>();
        i = 0;
        for (JsonNode t : array(root, "tasks", Rules.MAX_TASKS, errors)) {
            String at = "tasks[" + i++ + "]";
            if (!t.isObject()) { errors.add(at + " must be an object"); continue; }
            List<String> assignees = new ArrayList<>();
            for (JsonNode a : array(t, "assignees", Rules.MAX_MEMBERS, errors)) {
                if (a.isTextual() && !a.asText().isBlank()) assignees.add(a.asText().trim());
                else errors.add(at + ".assignees must contain only email strings");
            }
            tasks.add(new ProjectFile.Task(
                    required(t, "name", at + ".name", errors),
                    text(t, "description", at + ".description", Rules.MAX_DESCRIPTION, errors),
                    choice(t, "priority", at + ".priority", Rules.PRIORITIES, "Medium", errors),
                    choice(t, "status", at + ".status", Rules.TASK_STATUSES, "Pending", errors),
                    date(t, at + ".deadline", errors),
                    assignees));
        }

        if (!errors.isEmpty()) {
            String shown = String.join("; ", errors.subList(0, Math.min(10, errors.size())));
            if (errors.size() > 10) shown += "; and " + (errors.size() - 10) + " more";
            throw new DataException(400, "Import rejected: " + shown);
        }
        List<String> warnings = new ArrayList<>();
        unknownFields(root, TOP_FIELDS, "", warnings);
        unknownFields(root.get("project"), PROJECT_FIELDS, "project", warnings);
        int n = 0;
        for (JsonNode m : elements(root.get("members"))) unknownFields(m, MEMBER_FIELDS, "members[" + n++ + "]", warnings);
        n = 0;
        for (JsonNode t : elements(root.get("tasks"))) unknownFields(t, TASK_FIELDS, "tasks[" + n++ + "]", warnings);
        if (warnings.size() > MAX_WARNINGS) {
            int extra = warnings.size() - MAX_WARNINGS;
            warnings = new ArrayList<>(warnings.subList(0, MAX_WARNINGS));
            warnings.add("and " + extra + " more unknown fields");
        }
        return new Parsed(new ProjectFile(1, project, members, tasks), warnings);
    }

    private static Iterable<JsonNode> elements(JsonNode v) { return v != null && v.isArray() ? v : List.of(); }

    private static void unknownFields(JsonNode node, Set<String> known, String path, List<String> warnings) {
        if (node == null || !node.isObject()) return;
        node.fieldNames().forEachRemaining(field -> {
            if (known.contains(field)) return;
            String shown = field.length() > 40 ? field.substring(0, 40) + "..." : field;
            warnings.add("Unknown field ignored: " + (path.isEmpty() ? "" : path + ".") + shown);
        });
    }

    private static String text(JsonNode node, String field, String label, int max, List<String> errors) {
        JsonNode v = node.get(field);
        if (v == null || v.isNull()) return null;
        if (!v.isTextual()) { errors.add(label + " must be a string"); return null; }
        String s = v.asText().trim();
        if (s.length() > max) errors.add(label + " is longer than " + max + " characters");
        if (s.indexOf(0) >= 0) errors.add(label + " contains an invalid character");
        return s;
    }

    private static String required(JsonNode node, String field, String label, List<String> errors) {
        int before = errors.size();
        String s = text(node, field, label, Rules.MAX_NAME, errors);
        if ((s == null || s.isEmpty()) && errors.size() == before) errors.add(label + " is required");
        return s;
    }

    private static String choice(JsonNode node, String field, String label, List<String> allowed,
                                 String fallback, List<String> errors) {
        int before = errors.size();
        String s = text(node, field, label, Rules.MAX_NAME, errors);
        if (errors.size() > before) return fallback;
        if (s == null) return fallback;
        if (!allowed.contains(s)) errors.add(label + " must be one of " + allowed);
        return s;
    }

    private static String date(JsonNode node, String label, List<String> errors) {
        String s = text(node, "deadline", label, Rules.MAX_NAME, errors);
        if (s == null || s.isEmpty()) return null;
        try {
            LocalDate d = LocalDate.parse(s);
            if (d.getYear() < 1900 || d.getYear() > 2200) errors.add(label + " is out of range");
        } catch (DateTimeParseException e) {
            errors.add(label + " must be a date in YYYY-MM-DD format");
        }
        return s;
    }

    private static Iterable<JsonNode> array(JsonNode node, String field, int max, List<String> errors) {
        JsonNode v = node.get(field);
        if (v == null || v.isNull()) return List.of();
        if (!v.isArray()) { errors.add(field + " must be an array"); return List.of(); }
        if (v.size() > max) { errors.add(field + " has more than " + max + " items"); return List.of(); }
        return v;
    }
}
