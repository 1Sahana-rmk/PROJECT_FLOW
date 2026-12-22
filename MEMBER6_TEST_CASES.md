# Member 6 – Integration test cases
| # | Step | Expected | Result |
|---|------|----------|--------|
| 1 | Register | user created | Not run |
| 2 | Log in | token returned | Not run |
| 3 | Create project | creator is Owner | Not run |
| 4 | Add member | member listed | Not run |
| 5 | Create task | task listed | Not run |
| 6 | Assign 2 users | both saved | Not run |
| 7 | Set task Completed | status saved | Not run |
| 8 | Check progress | completed / total | Not run |
| 9 | Dashboard | counts match records | Not run |
| 10 | Activity log | actions recorded | Not run |
| 11 | Export | no passwords or tokens | Not run |
| 12 | Import export | new project, same tasks | Not run |
| 13 | Import the same file twice at the same time | two projects, names differ, no error | Not run |
| 14 | Import a file without schemaVersion | 400 | Not run |
| 15 | Import with 200 tasks x 50 unknown assignees | each e-mail looked up once (51 lookups) | Passed (logic test) |
| 16 | Database rejects a value that is not a name clash | 400, not retried | Passed (logic test) |
| 17 | Two imports of the same name at once | second one gets "(imported)", no error | Passed (simulated); real PostgreSQL: Not run |
| 18 | Statuses typed ACTIVE / IN_PROGRESS / completed | counted correctly on the dashboard | Passed (logic test) |
| 19 | Import file with a mistyped field | 201 with an "Unknown field ignored" warning | Passed (logic); HTTP: Not run |
| 20 | Import / export without login | 401 | Added to Member6ApiTest; Not run yet |

