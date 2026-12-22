package com.projectflow.projectflow.importexport.service;

import com.projectflow.projectflow.importexport.dto.ImportResult;
import com.projectflow.projectflow.importexport.dto.ProjectFile;
import com.projectflow.projectflow.importexport.service.ProjectDataGateway.UserRow;
import java.time.LocalDate;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ImportWorker {
    private final ProjectDataGateway data;
    private final ProjectFileParser parser = new ProjectFileParser();

    public ImportWorker(ProjectDataGateway data) { this.data = data; }

    /** One import = one transaction: all or nothing. Retried by ImportService when two imports collide. */
    @Transactional
    public ImportResult importOnce(String currentEmail, byte[] content) {
        // Every e-mail is looked up in the database at most once per import.
        Map<String, Optional<UserRow>> lookups = new HashMap<>();

        var me = data.findUserByEmail(currentEmail)
                .orElseThrow(() -> new DataException(401, "User not found"));
        lookups.put(key(me.email()), Optional.of(me));

        var parsed = parser.parseWithWarnings(content);
        ProjectFile file = parsed.file();
        List<String> warnings = new ArrayList<>(parsed.warnings());
        Set<String> unmatched = new LinkedHashSet<>();

        String name = freeName(me.id(), file.project().name());
        if (!name.equals(file.project().name()))
            warnings.add("You already own a project with this name, so it was imported as '" + name + "'");

        Long projectId;
        try {
            projectId = data.createProject(name, file.project().description(),
                    date(file.project().deadline()), file.project().status(), me.id());
        } catch (DataIntegrityViolationException e) {
            throw new ProjectInsertException(me.id(), name, e);
        }
        data.addMember(projectId, me.id(), "Owner");

        // email (lower case) -> user id, for everyone who belongs to the new project
        Map<String, Long> memberIds = new HashMap<>();
        memberIds.put(key(me.email()), me.id());
        Set<String> seen = new HashSet<>();
        int membersAdded = 0;
        for (var member : file.members()) {
            String email = key(member.email());
            if (email.equals(key(me.email()))) continue;
            if (!seen.add(email)) { warnings.add("Duplicate member ignored: " + email); continue; }
            var user = lookup(lookups, email);
            if (user.isEmpty()) { unmatched.add(email); continue; }
            String role = member.role();
            if (role.equals("Owner")) {
                role = "Member";
                warnings.add(email + " was listed as Owner and was added as Member");
            }
            data.addMember(projectId, user.get().id(), role);
            memberIds.put(email, user.get().id());
            membersAdded++;
        }

        int assignments = 0;
        for (var task : file.tasks()) {
            Long taskId = data.createTask(projectId, task.name(), task.description(), task.priority(),
                    task.status(), date(task.deadline()), me.id());
            Set<String> assigned = new HashSet<>();
            for (String raw : task.assignees()) {
                String email = key(raw);
                if (!assigned.add(email)) { warnings.add("Duplicate assignee ignored on '" + task.name() + "': " + email); continue; }
                Long userId = memberIds.get(email);
                if (userId == null) {
                    if (lookup(lookups, email).isEmpty()) unmatched.add(email);
                    else warnings.add(email + " is not a project member, so was not assigned to '" + task.name() + "'");
                    continue;
                }
                data.addAssignee(taskId, userId);
                assignments++;
            }
        }
        data.logActivity(me.id(), projectId, "PROJECT_IMPORTED", "Imported project '" + name + "' from JSON");
        return new ImportResult(projectId, name, file.tasks().size(), membersAdded, assignments,
                List.copyOf(unmatched), warnings);
    }

    private Optional<UserRow> lookup(Map<String, Optional<UserRow>> cache, String email) {
        return cache.computeIfAbsent(key(email), k -> data.findUserByEmail(k));
    }

    private String freeName(Long ownerId, String wanted) {
        String name = wanted;
        for (int n = 1; data.ownerHasProjectNamed(ownerId, name); n++) {
            String suffix = n == 1 ? " (imported)" : " (imported " + n + ")";
            name = wanted.substring(0, Math.min(wanted.length(), Rules.MAX_NAME - suffix.length())) + suffix;
        }
        return name;
    }

    private static String key(String email) { return email.trim().toLowerCase(Locale.ROOT); }

    private static LocalDate date(String s) { return s == null || s.isEmpty() ? null : LocalDate.parse(s); }
}
