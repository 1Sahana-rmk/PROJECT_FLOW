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
