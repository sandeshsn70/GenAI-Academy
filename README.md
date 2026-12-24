# GenAI Academy

A lightweight learning site: theory, YouTube lessons and interactive HTML visualizers, published from an admin page.

Courses, quizzes, mock tests, flashcards, a level map, coding challenges, student accounts and an admin area.

**Status: all planned features are written; the Java backend has not been built or run.** See "What has been checked".

## What has been checked
| Part | Checked how | Not checked |
|---|---|---|
| Java backend | Type-checked against stand-in library classes; plain-Java logic tests pass | Real Maven build, Spring startup, integration tests |
| SQL | Migrations run, and every query is prepared, on PostgreSQL 16 | Behaviour through the Java driver |
| Website | Walked through in Chromium against a stand-in API | Against the real backend; Cognito sign-in |
| Code runner | Time, memory, output, network and file limits, with a local test image | The official Docker images; Windows |
| AWS files | Nothing | Everything |

**First step:** run `mvn verify` (see [testing](docs/testing.md)) or push to GitHub and read the `build` workflow.

## Run locally (Windows PowerShell)
Needs JDK 21, Maven, Docker Desktop and Python.

```powershell
# terminal 1: database and API
docker compose up -d db
$env:DB_PASSWORD = "genai_local_pw"
$env:ADMIN_PASSWORD = "choose-a-long-password"
$env:STUDENT_PASSWORD = "another-long-password"   # optional test student, user name: student
cd backend
mvn spring-boot:run
```
```powershell
# terminal 2: website, from the project folder
python -m http.server 5500 --bind 127.0.0.1 -d frontend
```
Open **http://localhost:5500** (use `localhost`, not `127.0.0.1`). Admin user name: `admin`.

## Running code locally (optional)
With Docker Desktop, in another terminal:
```powershell
docker pull python:3.12-alpine; docker pull eclipse-temurin:21-jdk
$env:EXEC_TOKEN = "any-long-random-string-here"; python code-execution/runner.py
```
Before starting the backend, set `$env:EXEC_URL = "http://127.0.0.1:9000"` and the same `$env:EXEC_TOKEN`.
Use this only for your own testing; in production it runs on a separate host.

## Daily publishing
1. Upload the video to YouTube.
2. Admin > course > module > **Add lesson**. Paste the URL, choose the HTML file, write the theory, **Save**.
3. Under **Quiz questions and flashcards**, paste CSV (examples in `sample-content/`).
4. **Save and preview**, then **Publish**.

To add a coding challenge to a level: Admin > Challenges > New, enter the level's id, add test cases, publish.
To replace the sample Day 01 visualizer: edit that lesson, choose your `day01.html`, Save.

## Sample content
Migration `V5` adds original practice questions, flashcards, Levels 0 to 3, five challenges, a mock test and two Java lessons.
Delete or edit any of it from the admin pages. None of it is a previous-year or official question.

## Layout
`backend/` API · `frontend/` website · `code-execution/` sandbox runner · `sample-content/` · `aws/` · `docs/`

Documents: [architecture](docs/architecture.md), [API](docs/api.md), [deployment](docs/deployment.md), [testing](docs/testing.md).
