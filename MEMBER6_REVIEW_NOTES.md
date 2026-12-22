# Member 6 – review follow-up

## Changes
| Review point | Change | Test |
|---|---|---|
| 1. Inconsistent team counts | Both numbers now count **people**. A person with several roles is counted once, under their highest role (Owner > Project Lead > Member > Viewer), so the role counts always add up to `totalMembers`. | `roleCountsAlwaysAddUpToTotalMembers` |
| 2. Possible NullPointerException on activities | Activities of projects the user cannot see are skipped. The database adapter also skips rows whose user no longer exists. | `activityOfAnUnknownProjectIsSkippedNotACrash` |
| 3. schemaVersion | Now required. Missing, wrong number or text gives 400. | `schemaVersionIsMandatory` |
| 4. Simultaneous imports | The name check alone cannot stop a race, so the database must reject duplicates (see below). On a conflict the import is rolled back and retried (up to 3 times), and the new attempt picks a free name. After 3 failures: clean 409. Code: `ImportService` (retry) + `ImportWorker` (one transaction). | `simultaneousImportWithSameNameIsRetriedNotLost`, `persistentConflictGivesClean409` |

## Needed from the Project owner (Member 3) – database rule
The unique rule must exist on the REAL projects table. Same owner, same name (any letter case) must be impossible:

    CREATE UNIQUE INDEX ux_projects_owner_lower_name ON projects (owner_id, lower(name));

(Adjust the table and column names to the real ones. If the team uses JPA only, a plain
`@UniqueConstraint({"owner_id","name"})` also works, but it is case-sensitive.)
Checked on PostgreSQL 16: with two simultaneous inserts of "Demo" and "DEMO" for the same owner,
the second was rejected with a duplicate key error; a different owner could reuse the name.

## What `JpaProjectDataGateway.java` assumes about the real classes (tick when checked)
- [ ] User: `getId`, `getEmail`, `getFullName`; repository `findByEmailIgnoreCase`
- [ ] Project: name, description, deadline (LocalDate), status (String), owner id, createdAt (LocalDateTime); repository `findByOwnerId`, `existsByOwnerIdAndNameIgnoreCase`
- [ ] Task: project id, name, description, priority, status, deadline, createdBy; `findByProjectIdIn`
- [ ] TaskAssignee: task id, user id; `findByTaskIdIn`
- [ ] TeamMember: user id, project id, role (String); `findByUserId`, `findByProjectIdIn`
- [ ] ActivityLog: user id, project id, action, description, createdAt; paged query, newest first
- [ ] Status/priority/role are stored with exactly these texts: Active/Completed; Pending/In Progress/Completed; Low/Medium/High; Owner/Project Lead/Member/Viewer. If they are enums, map them in the gateway only.
- [ ] The project creator gets a TeamMember "Owner" row when a project is created (the dashboard counts people from team rows).
- [ ] Ids are generated on insert (IDENTITY), so duplicate-name errors appear immediately.

## Status
- Run and passing: 13 logic tests (Java 17), unique index behaviour on PostgreSQL 16.
- Run on the author's PC before these fixes: the app started on H2 (Spring, JPA, security loaded). The 6 manual API checks: results to be confirmed by the author.
- NOT yet run: full Maven build (`mvn clean verify`) and the HTTP tests (`Member6ApiTest`), PostgreSQL through Spring/Hibernate, and the gateway against the other modules' real entities. The last two are only possible once those modules are in `develop`.
