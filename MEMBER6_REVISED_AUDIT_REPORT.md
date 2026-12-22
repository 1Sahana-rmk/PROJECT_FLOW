# ProjectFlow – Member 6 revised audit report (after corrections)

Branch: `feature/dashboard-import-export`
Status key: **CONFIRMED FIXED** = code inspected and the relevant test executed. **PENDING** = needs a decision or file from someone else. **BLOCKED** = cannot start until another module exists.

## Test results (actual)
| Suite | Where run | Result |
|---|---|---|
| Logic tests before changes (baseline) | Java 17 + JUnit 5, sandbox | 13 passed, 0 failed |
| Logic tests after changes | Java 17 + JUnit 5, sandbox | **22 passed, 0 failed** (13 existing, 1 rewritten, 9 new) |
| All main code type-checked against stand-in Spring classes | sandbox | compiles |
| `mvn clean verify` (earlier version) | author's PC, H2 | BUILD SUCCESS, 15 tests |
| `mvn clean verify` (this version, 22 logic + 4 HTTP = 26 expected) | **not run yet – author to run** | – |
| PostgreSQL through Spring/Hibernate, JWT login, real entities | – | **not run (modules unavailable)** |

No Mockito is used: the tests use a hand-written in-memory fake, so there is no lenient stubbing. No test was disabled.

## Findings
| ID | Original defect | Correction | Files modified | Test added | Result | Remaining dependency | Status |
|---|---|---|---|---|---|---|---|
| C1 | One user lookup per unknown assignee (10,001 lookups for a 150 KB file) | Lookups cached per import | `ImportWorker.java` | `eachEmailIsLookedUpOnlyOncePerImport` | 51 lookups for the same file; passed | none | **CONFIRMED FIXED** |
| C2 | Any integrity error retried 3x and reported as a name clash | Retry only if the project insert failed **and** the owner now has a project with that name; other errors → 400, no retry | `ImportService.java`, `ImportWorker.java`, new `ProjectInsertException.java` | `unrelatedDatabaseRejectionIsNotRetried`, `databaseRejectionOnATaskIsNotRetried`, `persistentGenuineNameClashGivesClean409`, race test now checks 2 attempts | all passed (1 attempt for unrelated errors, 3 for a persistent real clash) | Works when ids are created at insert (identity). Member 3 must confirm; with sequences the clash would show at commit and give the 400 message instead of a retry. Real PostgreSQL run still needed. | **CONFIRMED FIXED** (logic); real DB **PENDING** |
| C4 | Dashboard compared statuses case-sensitively; wrong values silently counted as 0 | Compare ignoring case, spaces, `_` and `-`; roles likewise; unrecognised values are logged as a warning and counted in totals only | `DashboardService.java` | `statusesAreComparedIgnoringCaseAndSeparators`, `unknownStatusIsCountedInTotalsOnly`, `roleNamesAreMatchedIgnoringCase` | passed | The agreed status and role values are not confirmed (see decisions). Mappings were **not** changed. | **CONFIRMED FIXED** (tolerance); values **PENDING** |
| C5 | Unknown JSON fields ignored silently | Reported as warnings (path + name, max 20, long names shortened); import still succeeds | `ProjectFileParser.java`, `ImportWorker.java` | `unknownFieldsAreReportedNotSilentlyIgnored`, `manyUnknownFieldsAreCapped`, `exportedFileReimportsWithoutAnyWarning` (+ HTTP `importWarnsAboutUnknownFields`) | logic passed; HTTP test not run yet | none | **CONFIRMED FIXED** (logic) |
| F4 | 2 MB upload limit only in the test app | Already in `src/main/resources/application.properties` of the test app, not in test config. The real team file does not exist yet. | none | – | – | Lead must add `spring.servlet.multipart.max-file-size=2MB` and `max-request-size=3MB` to the real `application.properties` | **PENDING** |
| F6 | Handler could be overridden by another catch-all | `Member6ExceptionHandler` now has highest precedence; it matches only `DataException` and only the Member 6 controllers | `Member6ExceptionHandler.java` | none possible without Member 2's handler | – | Needs Member 2's `GlobalExceptionHandler` and an integration test (401/403/404 of other modules must keep their codes) | **PENDING** |
| D3 | `principal.getName()` assumed to be the e-mail | not changed | – | – | – | Needs Member 2's JWT filter and a real login | **BLOCKED** |
| F1 | Gateway written against stand-in entities | not changed (no duplicate entities created) | – | – | – | Needs real Project/Task/User/Team/Activity classes in `develop` | **BLOCKED** |
| F3 | Validation limits vs real column lengths | not changed | – | – | – | Needs real column definitions (name 150, description 2000 assumed) | **BLOCKED** |
| – | Integration tests on PostgreSQL (JWT, ownership, concurrent import, unauthorised access) | HTTP tests for unauthorised import/export added: `importAndExportNeedLogin` | `Member6ApiTest.java` | `importAndExportNeedLogin` | not run yet | Real modules + PostgreSQL | **BLOCKED** |

## Decisions that need the team (recommendations, nothing decided by Member 6)
| # | Question | Recommendation |
|---|---|---|
| 1 | May Viewers export (the file contains member e-mails)? | Allow only Owner and Project Lead, or remove the e-mails from Viewer exports. Safer for privacy; confirm with the Lead. |
| 2 | Export: raw JSON or the common `{success, message, data}`? | The spec asks for the common structure. Either wrap it and let import accept the wrapped file, or get the Lead's written approval for the raw file. |
| 3 | Agreed project and task status values | Confirm `Active`/`Completed` and `Pending`/`In Progress`/`Completed` (Members 3 and 4); update `Rules.java` only. |
| 4 | Role names and membership constraints | Confirm `Owner`/`Project Lead`/`Member`/`Viewer` and a unique `(user_id, project_id)` (Member 5). |

## Git safety
Work stays on `feature/dashboard-import-export`. Commit only the Member 6 files. Nothing is merged into `develop` or `main` without approval.
