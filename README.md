# CalmCampus AI

**A study planner that also looks after the student.** You enter your deadlines and check in once a day. CalmCampus AI plans your study hours, shows how workload, sleep and stress move together, and tells you early when it becomes too much.

![Trends of a demo student](docs/screenshots/trends.jpg)

> CalmCampus AI is a student project for planning and self-reflection. It is **not a medical tool** and cannot tell whether someone has a burnout. The data in all pictures is invented.

## Features

- **Daily check-in** in under a minute: stress, energy, sleep, study hours and breaks
- **Deadlines and workload:** tasks with hours, progress and the open work of the next 7 days
- **Study and rest plan** for 14 days, with breaks, a free day, and lighter days after a bad one
- **Trends:** workload, stress, sleep and energy on the same days
- **Machine learning on your own days:** clear trends, links between habits and stress, and a forecast for the next day
- **Wellness alerts** with the reason next to each one, and phone numbers for help on every page
- **Campus averages** that need consent and at least 10 students
- **Your data is yours:** download it or delete it at any time
- **Demo account** with invented data, one click from the start page

| Today | Plan |
|---|---|
| ![Check-in, study plan and alerts](docs/screenshots/today.jpg) | ![Tasks and the next 14 days](docs/screenshots/plan.jpg) |

## Three ideas behind it

1. **No false certainty.** The forecast is tested on the student's own past days. If it is not better than a simple guess, the app says so and shows no forecast.
2. **Reasons, not labels.** Alerts come from simple rules, such as "You rated your stress 4 or 5 on 5 of 7 days". No model decides that someone has a problem.
3. **Privacy by design.** The analysis service never learns whose days it sees. Campus numbers cannot be traced to one person easily, and there is no free text that could give someone away.

## Architecture

```mermaid
flowchart TD
    B["React<br/>check-in, plan, trends"] -->|"/api"| N["nginx<br/>serves the pages"]
    N --> J["Java Spring Boot<br/>accounts, tasks, planner,<br/>alerts, campus averages"]
    J <--> D[("PostgreSQL")]
    J -->|"days without a name"| P["Python ML service<br/>keeps no data"]
    P --> K["scikit-learn and SciPy<br/>trends, links, forecast"]
```

- **React** shows the pages. It holds no data after signing out.
- **Spring Boot** knows the users, checks who owns what, makes the study plan and finds the alerts.
- **The ML service** gets a list of days and returns patterns. It is separate because scikit-learn is a Python library. It cannot be reached from outside. If it fails, everything except the insights still works.

### From check-in to insight

```mermaid
sequenceDiagram
    participant B as Browser
    participant J as Spring Boot
    participant D as PostgreSQL
    participant P as ML service
    B->>J: Check-in for today
    J->>D: Save it with the open work of today
    B->>J: Plan, alerts, insights
    J->>D: Tasks, settings, last 90 days
    J->>J: Plan the hours, check the alert rules
    J->>P: Only the days
    P-->>J: Trends, links, forecast
    J-->>B: Plan, alerts, insights
```

Nothing here is stored except what the student entered. Plans and insights are worked out again each time, so they can never be out of date.

### How the planner works

```mermaid
flowchart TD
    A["Open tasks,<br/>earliest deadline first"] --> B["Take the next hour of work"]
    B --> C{"A free hour before<br/>the deadline?"}
    C -->|"yes"| D["Put it on the day<br/>with the lightest load"]
    C -->|"no"| E["Report it:<br/>does not fit"]
    D --> B
    E --> F["Next task"]
    F --> B
```

Choosing the lightest day spreads the work. Still, the planner never leaves out work that could fit. [docs/DESIGN.md](docs/DESIGN.md) explains why, and a test checks it with 500 random sets of tasks.

### When is a forecast shown?

```mermaid
flowchart TD
    A["All pairs of a day<br/>and the day after"] --> B{"At least 28 pairs?"}
    B -->|"no"| W["Say how many are missing"]
    B -->|"yes"| C["For each past day: train only<br/>on the days before it, then predict it"]
    C --> D["Compare the average error<br/>with two simple guesses"]
    D --> E{"At least<br/>5% better?"}
    E -->|"yes"| F["Show the forecast<br/>with its usual error"]
    E -->|"no"| G["Say that the model<br/>does not help"]
```

## How well does it work?

There is no data from real students, so no claim about them. `study.py` tests the analysis on 200 invented students for each row, where the truth is known:

| After 60 days of check-ins | Result |
|---|---:|
| Finds the link between workload and stress, when there is one on the same day | 84% |
| Claims a link with breaks, when there is none | 4–6% |
| Shows a forecast, when stress follows the day before | 85% |
| Shows a forecast, when there is nothing to learn | 4% |
| Notices a strong rise in stress | 51% |

It would rather miss something than raise a false alarm. All numbers and their limits are in [docs/ANALYSIS.md](docs/ANALYSIS.md).

## Run it

You need Docker.

```bash
cp .env.example .env
```

Set `POSTGRES_PASSWORD` in `.env`, then:

```bash
docker compose up --build
```

Open http://localhost:8087 and choose **Look around with demo data**.

<details>
<summary>Run the parts without Docker</summary>

You need Python 3.13, Java 21, Maven, Node 22 and PostgreSQL. Create an empty database called `calmcampus`. Use one terminal for each part.

```bash
cd ml-service && python -m venv .venv && . .venv/bin/activate && pip install -r requirements-dev.txt && uvicorn app.main:app --port 8001
```

```bash
cd backend && DATABASE_URL=jdbc:postgresql://localhost:5432/calmcampus DATABASE_USER=postgres DATABASE_PASSWORD=... COOKIE_SECURE=false mvn spring-boot:run
```

```bash
cd frontend && npm install && npm run dev
```
</details>

## Tests

| Part | Command | What it covers |
|---|---|---|
| ML service | `python -m pytest` | 15 tests: trends, links, no use of later days, forecasts held back |
| Backend | `mvn test` | 21 tests: planner, alert rules, and the API with a real PostgreSQL, including privacy and access rights |
| Frontend | `npm test` | 6 tests of dates, gaps in charts and wording |
| Whole system | `BASE_URL=http://localhost:8087 npm run e2e` | 4 journeys in a real browser |

The backend tests delete all users, so give them their own database. GitHub Actions runs everything on each push.

## Project structure

```
ml-service/  Python: analysis.py (trends, links, forecast), simulate.py (invented students), study.py
backend/     Java: account, tasks (planner), checkin, wellbeing (alerts), campus and demo packages
frontend/    React: pages, components, and lib for logic without a user interface
docs/        design, analysis, privacy, deployment, screenshots
```

## Limits

- Tested with invented students only. The limits of the alerts are our own choice, not a medical test.
- Answers from 1 to 5 are personal. They can be compared with the same person's other days, not with other people.
- Links show what happens together, not what causes what.
- Anyone can type any campus name. A real campus would need verified student emails. See [docs/PRIVACY.md](docs/PRIVACY.md).
- The help page lists numbers for India.

## More

[Design](docs/DESIGN.md) · [Analysis](docs/ANALYSIS.md) · [Privacy](docs/PRIVACY.md) · [Deployment](docs/DEPLOYMENT.md)
