# Design

## Database

```mermaid
erDiagram
    users ||--o{ tasks : has
    users ||--o{ checkins : "one per day"
    users ||--o| settings : has
    tasks ||--o{ work : "hours per day"
    campuses ||--o{ settings : "is chosen in"
    campuses ||--o{ campus_weeks : "has averages"
    tasks {
        date due
        int hours
    }
    checkins {
        date day
        int stress "1 to 5"
        int energy "1 to 5"
        numeric sleep
        numeric study
        int breaks
        int due_soon "open hours of the next 7 days"
    }
    campus_weeks {
        date week
        int students "rounded down to tens"
        numeric averages "stress, energy, sleep, study"
    }
```

- `due_soon` is saved with the check-in. Later it could not be worked out, because tasks change.
- Check-ins are possible for today and yesterday only. Memory of older days is not reliable.
- Deleting a user deletes tasks, work, check-ins and settings (`ON DELETE CASCADE`).

## Planner

`Planner.java` has no database and no clock. It gets the tasks, the settings and the current time, so it is easy to test.

1. Work is split into blocks of one hour: 50 minutes of work and 10 of rest. After two blocks there are 30 more minutes of rest.
2. Tasks are taken in the order of their deadlines. Work ends the day before the deadline.
3. Each block goes to the day that would be least full, compared with the hours the student allows.

**Why no work is lost.** Step 3 does not simply take the first free day, which could be a risk. It is not: a task with a later deadline may use every day the earlier task may use, and more. So for later tasks, only the *number* of free hours matters, not which ones are taken. The test `neverLeavesOutWorkThatCouldFit` compares the planner with a formula for the smallest possible rest: for each deadline, all work due by then minus all hours until then.

**Lighter days.** If the last check-in shows high stress and low energy, today and tomorrow get a third less work. This only happens if everything still fits in time. More pressure later would not help.

## Alerts

`Signals.java` looks at the last 7 days and needs at least 4 check-ins.

| Alert | Rule |
|---|---|
| High stress on most days | Stress 4 or 5 on at least 4 days |
| Short nights | Less than 6.5 hours of sleep on average |
| Low energy | Average of 2.5 or less |
| Long study days with few breaks | On 3 or more days: at least 4 hours of study with less than one break for every 2 hours |
| More work than time | The planner cannot fit everything |

Two or more of the first four together give the message "Take care of yourself" and a link to people who can help. These are rules and not machine learning on purpose. There is no trustworthy data to train on, and a student must be able to see why an alert appears.

## API

| Request | Purpose |
|---|---|
| `POST /api/auth/register`, `/login`, `/demo`, `/logout`, `GET /api/auth/me` | Account |
| `GET`, `PUT /api/account/settings` | Study hours, campus, consent |
| `GET /api/account/export`, `POST /api/account/delete` | Take or delete all data |
| `GET`, `POST /api/tasks`, `PUT`, `DELETE /api/tasks/{id}` | Tasks |
| `POST`, `DELETE /api/tasks/{id}/hours` | One hour done today, or take it back |
| `GET /api/plan` | Study plan for 14 days |
| `GET /api/checkins`, `PUT /api/checkins/{day}` | Check-ins of the last 90 days, save one |
| `GET /api/signals`, `GET /api/insights` | Alerts, results of the ML service |
| `GET /api/campus` | Weekly averages |

Swagger lists all of it at `/api/docs`. Errors look like `{"detail": "Choose your stress level."}`.

## Security

- Passwords are stored as BCrypt hashes. Five wrong logins lock the email for a few minutes.
- The session cookie cannot be read by scripts, and changing requests need a CSRF token.
- Every query for tasks and check-ins includes the user. Other people's data looks like it does not exist.
- All SQL uses parameters. The ML service and the database have no public port.
- Demo accounts are limited to 5 in 5 minutes for each address and 200 in total. They are deleted after a day.
