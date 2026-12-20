package com.projectflow.projectflow;

import static org.junit.jupiter.api.Assertions.*;

import com.projectflow.projectflow.dashboard.service.DashboardService;
import com.projectflow.projectflow.importexport.service.*;
import com.projectflow.projectflow.importexport.service.ProjectDataGateway.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

/** Logic tests with an in-memory fake, so they need no database and no Spring. */
class Member6ServiceTest {
    static class Fake implements ProjectDataGateway {
        final Map<String, UserRow> users = new HashMap<>();
        final Map<Long, ProjectRow> projects = new LinkedHashMap<>();
        final List<TaskRow> tasks = new ArrayList<>();
        final List<MemberRow> members = new ArrayList<>();
        final Map<Long, List<String>> assigned = new HashMap<>();
        final List<ActivityRow> log = new ArrayList<>();
        long next = 100;
        boolean raceOnce;
        boolean alwaysConflict;
        boolean leakActivities;

        UserRow user(String email) {
            var u = new UserRow(next++, email, email.split("@")[0]);
            users.put(email, u);
            return u;
        }
        UserRow byId(Long id) { return users.values().stream().filter(u -> u.id().equals(id)).findFirst().orElseThrow(); }

        public Optional<UserRow> findUserByEmail(String e) { return Optional.ofNullable(users.get(e.toLowerCase())); }
        public Optional<ProjectRow> findProject(Long id) { return Optional.ofNullable(projects.get(id)); }
        public List<ProjectRow> projectsAccessibleTo(Long uid) {
            return projects.values().stream().filter(p -> p.ownerId().equals(uid)
                    || members.stream().anyMatch(m -> m.projectId().equals(p.id()) && m.user().id().equals(uid))).toList();
        }
        public List<TaskRow> tasksOf(Collection<Long> ids) { return tasks.stream().filter(t -> ids.contains(t.projectId())).toList(); }
        public List<MemberRow> membersOf(Collection<Long> ids) { return members.stream().filter(m -> ids.contains(m.projectId())).toList(); }
        public Map<Long, List<String>> assigneeEmails(Collection<Long> ids) { return assigned; }
        public List<ActivityRow> recentActivities(Collection<Long> ids, int limit) {
            return log.stream().filter(a -> leakActivities || ids.contains(a.projectId())).limit(limit).toList();
        }
        public boolean ownerHasProjectNamed(Long o, String n) {
            return projects.values().stream().anyMatch(p -> p.ownerId().equals(o) && p.name().equalsIgnoreCase(n));
        }
        public Long createProject(String n, String d, LocalDate dl, String s, Long o) {
            if (alwaysConflict) throw new DataIntegrityViolationException("duplicate project name");
            if (raceOnce) {   // another import wins the race with the same name, then ours is rejected by the database
                raceOnce = false;
                long rival = next++;
                projects.put(rival, new ProjectRow(rival, n, d, dl, s, o, LocalDateTime.now()));
                throw new DataIntegrityViolationException("duplicate project name");
            }
            long id = next++;
            projects.put(id, new ProjectRow(id, n, d, dl, s, o, LocalDateTime.now()));
            return id;
        }
        public Long createTask(Long p, String n, String d, String pr, String s, LocalDate dl, Long by) {
            long id = next++;
            tasks.add(new TaskRow(id, p, n, d, pr, s, dl));
            return id;
        }
        public void addMember(Long p, Long u, String role) { members.add(new MemberRow(p, byId(u), role)); }
        public void addAssignee(Long t, Long u) { assigned.computeIfAbsent(t, k -> new ArrayList<>()).add(byId(u).email()); }
        public void logActivity(Long u, Long p, String a, String d) {
            log.add(0, new ActivityRow(next++, p, byId(u).fullName(), a, d, LocalDateTime.now()));
        }
    }

    Fake data;
    ImportService importer;
    ExportService exporter;
    DashboardService dashboard;

    static final String FILE = """
        {"schemaVersion":1,"project":{"name":"Demo","deadline":"2027-01-01"},
         "members":[{"email":"RAVI@test.com","role":"Owner"},{"email":"ghost@test.com"},{"email":"ravi@test.com"}],
         "tasks":[{"name":"A","status":"Completed","assignees":["ravi@test.com","ravi@test.com","meena@test.com"]},
                  {"name":"B","assignees":["ghost@test.com","asha@test.com"]},
                  {"name":"C","status":"In Progress"}]}""";

    @BeforeEach
    void setUp() {
        data = new Fake();
        data.user("asha@test.com");
        data.user("ravi@test.com");
        data.user("meena@test.com");
        importer = new ImportService(new ImportWorker(data));
        exporter = new ExportService(data);
        dashboard = new DashboardService(data);
    }

    static byte[] bytes(String s) { return s.getBytes(StandardCharsets.UTF_8); }

    DataException rejected(String json) {
        return assertThrows(DataException.class, () -> importer.importProject("asha@test.com", bytes(json)));
    }

    @Test
    void emptyDashboardIsAllZero() {
        var d = dashboard.dashboardFor("asha@test.com");
        assertEquals(0, d.projects().total());
        assertEquals(0, d.tasks().total());
        assertEquals(0, d.team().totalMembers());
        assertTrue(d.recentProjects().isEmpty());
    }

    @Test
    void dashboardCountsRealRecordsAndProgress() {
        importer.importProject("asha@test.com", bytes(FILE));
        var d = dashboard.dashboardFor("asha@test.com");
        assertEquals(1, d.projects().total());
        assertEquals(1, d.projects().active());
        assertEquals(3, d.tasks().total());
        assertEquals(1, d.tasks().pending());
        assertEquals(1, d.tasks().inProgress());
        assertEquals(1, d.tasks().completed());
        assertEquals(2, d.team().totalMembers());
        assertEquals(1, d.team().byRole().get("Owner"));
        assertEquals(1, d.team().byRole().get("Member"));
        assertEquals(33, d.recentProjects().get(0).progress());
        assertEquals("PROJECT_IMPORTED", d.recentActivities().get(0).action());
    }

    @Test
    void dashboardHidesOtherUsersProjects() {
        importer.importProject("asha@test.com", bytes(FILE));
        var d = dashboard.dashboardFor("meena@test.com");
        assertEquals(0, d.projects().total());
        assertEquals(0, d.tasks().total());
        assertTrue(d.recentActivities().isEmpty());
    }

    @Test
    void importEnforcesMembershipAndOwnerRules() {
        var r = importer.importProject("asha@test.com", bytes(FILE));
        assertEquals(1, r.membersAdded());
        assertEquals(2, r.assignmentsRestored());
        assertEquals(List.of("ghost@test.com"), r.unmatchedEmails());
        assertEquals("Member", data.members.get(1).role());
        assertEquals(3, data.users.size());
    }

    @Test
    void reimportNeverOverwrites() {
        var first = importer.importProject("asha@test.com", bytes(FILE));
        var second = importer.importProject("asha@test.com", bytes(FILE));
        var third = importer.importProject("asha@test.com", bytes(FILE));
        assertNotEquals(first.projectId(), second.projectId());
        assertEquals("Demo (imported)", second.projectName());
        assertEquals("Demo (imported 2)", third.projectName());
    }

    @Test
    void exportThenImportKeepsRelationshipsAndLeaksNothing() throws Exception {
        var first = importer.importProject("asha@test.com", bytes(FILE));
        byte[] json = new ObjectMapper().writeValueAsBytes(exporter.export("asha@test.com", first.projectId()));
        String text = new String(json, StandardCharsets.UTF_8);
        assertFalse(text.contains("password"));
        assertFalse(text.contains("\"id\""));
        var again = importer.importProject("asha@test.com", json);
        assertEquals(3, again.tasksImported());
        assertEquals(first.assignmentsRestored(), again.assignmentsRestored());
        assertEquals(1, again.membersAdded());
    }

    @Test
    void outsiderCannotExport() {
        var r = importer.importProject("asha@test.com", bytes(FILE));
        var e = assertThrows(DataException.class, () -> exporter.export("meena@test.com", r.projectId()));
        assertEquals(404, e.status());
    }

    @Test
    void badFilesAreRejectedAndNothingIsSaved() {
        assertEquals(400, rejected("not json").status());
        assertEquals(400, rejected("").status());
        assertEquals(400, rejected("[]").status());
        assertEquals(400, rejected("{}").status());
        assertEquals(400, rejected("{\"project\":{\"name\":\"X\"}} extra").status());
        assertTrue(rejected("{\"project\":{}}").getMessage().contains("project.name is required"));
        assertTrue(rejected("{\"project\":{\"name\":5}}").getMessage().contains("must be a string"));
        var e = rejected("{\"project\":{\"name\":\"X\",\"deadline\":\"31-12-2027\"},"
                + "\"tasks\":[{\"name\":\"t\",\"priority\":\"Urgent\",\"status\":\"Done\"}]}");
        assertTrue(e.getMessage().contains("deadline"));
        assertTrue(e.getMessage().contains("priority"));
        assertTrue(e.getMessage().contains("status"));
        assertEquals(413, assertThrows(DataException.class,
                () -> importer.importProject("asha@test.com", new byte[Rules.MAX_FILE_BYTES + 1])).status());
        assertTrue(data.projects.isEmpty());
        assertTrue(data.tasks.isEmpty());
    }

    @Test
    void roleCountsAlwaysAddUpToTotalMembers() {
        var asha = data.findUserByEmail("asha@test.com").get();
        var ravi = data.findUserByEmail("ravi@test.com").get();
        Long p1 = data.createProject("One", null, null, "Active", asha.id());
        Long p2 = data.createProject("Two", null, null, "Active", asha.id());
        data.addMember(p1, asha.id(), "Owner");
        data.addMember(p2, asha.id(), "Member");          // same person, two projects, two roles
        data.addMember(p1, ravi.id(), "Member");
        data.addMember(p2, ravi.id(), "Project Lead");    // ravi: Member here, Project Lead there
        var team = dashboard.dashboardFor("asha@test.com").team();
        assertEquals(2, team.totalMembers());
        assertEquals(team.totalMembers(), team.byRole().values().stream().mapToLong(Long::longValue).sum());
        assertEquals(1, team.byRole().get("Owner"));
        assertEquals(1, team.byRole().get("Project Lead"));
        assertNull(team.byRole().get("Member"));
    }

    @Test
    void activityOfAnUnknownProjectIsSkippedNotACrash() {
        importer.importProject("asha@test.com", bytes(FILE));
        data.logActivity(data.findUserByEmail("ravi@test.com").get().id(), 999999L, "X", "project asha cannot see");
        data.leakActivities = true;
        var d = dashboard.dashboardFor("asha@test.com");
        assertEquals(1, d.recentActivities().size());
        assertEquals("PROJECT_IMPORTED", d.recentActivities().get(0).action());
    }

    @Test
    void schemaVersionIsMandatory() {
        String body = "{\"project\":{\"name\":\"X\"}}";
        assertTrue(rejected(body).getMessage().contains("schemaVersion is required"));
        assertTrue(rejected("{\"schemaVersion\":2,\"project\":{\"name\":\"X\"}}").getMessage().contains("schemaVersion must be 1"));
        assertTrue(rejected("{\"schemaVersion\":\"1\",\"project\":{\"name\":\"X\"}}").getMessage().contains("schemaVersion must be 1"));
        assertTrue(data.projects.isEmpty());
    }

    @Test
    void simultaneousImportWithSameNameIsRetriedNotLost() {
        data.raceOnce = true;
        var r = importer.importProject("asha@test.com", bytes(FILE));
        assertEquals("Demo (imported)", r.projectName());
        assertEquals(2, data.projects.size());           // the rival's project and ours, no duplicates
        assertEquals(3, data.tasks.size());              // tasks were created once, by the successful attempt
    }

    @Test
    void persistentConflictGivesClean409() {
        data.alwaysConflict = true;
        var e = assertThrows(DataException.class, () -> importer.importProject("asha@test.com", bytes(FILE)));
        assertEquals(409, e.status());
        assertTrue(data.tasks.isEmpty());
    }
}
