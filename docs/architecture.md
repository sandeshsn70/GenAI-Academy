# Architecture

```
Browser ── Amplify (static HTML/CSS/JS)            academy.example.com
   │  fetch + Bearer token                  
   ├──> Nginx ─> Spring Boot (modular monolith)    api.example.com
   │                 ├─> RDS PostgreSQL
   │                 └─> S3 (private bucket)
   ├──> sandboxed iframe ─> /content/{uuid}        content.example.com (same app, separate origin)
   └──> youtube-nocookie.com (loaded on click)

Later: Spring Boot ─> code execution service (separate host, no network, CPU/memory/time limits)
```

Publishing changes database rows and stored files only, so it never needs a redeploy.

## Modules (one Spring Boot application)
`content` courses, lessons, uploads · `quiz` question bank, quizzes, mock tests, attempts · `study` flashcards, levels ·
`progress` XP, streaks, achievements, account data · `challenge` coding challenges · `admin` analytics ·
`domain` scoring, spaced repetition, stars, output comparison and CSV parsing, with no framework dependency.

`content` uses Spring Data JPA. The other modules use Spring's `JdbcClient` with plain SQL, a deliberate departure from
the JPA-everywhere brief: their queries are aggregates, and plain SQL can be checked directly against the database.

## Rules the server enforces
- Scores, deadlines and correct answers stay on the server. Answers are returned after submission, or after a quiz answer is locked.
- A signed-in user's attempts are visible only to that user. A guest's attempt is protected by its random id.
- Each lesson, quiz, mock, challenge and level earns XP once.
- `VERIFIED_PYQ` and `CANDIDATE_REPORTED` questions need a source URL (database constraint).
- Submitted code is never run by the backend. It goes to the separate service in `code-execution/`.

Level locks are a learning path, not an access control: level content itself is public. Guests unlock levels with quizzes only.
Questions marked "practice" can be answered and revealed by anyone, so leave that off for questions used in mock tests
(the sample mock reuses practice questions).

## HTML isolation
1. `iframe sandbox="allow-scripts"` without `allow-same-origin`: the page has an opaque origin.
2. The response sends a CSP `sandbox` header too, so opening the URL directly is equally restricted.
3. `connect-src 'none'`: no fetch or WebSocket. `img-src https:` is allowed, so do not treat a visualizer as unable to send data out.
4. A separate content hostname in production.
5. Uploads are admin only; type, size and UTF-8 are checked; storage names are server-generated.

Consequences for your HTML files:
- `localStorage` and cookies throw inside the sandbox. Wrap them in `try/catch`.
- External scripts and styles load only from cdnjs, jsDelivr and Google Fonts. Extend the list in `PublicController`.

## Authorization
`/api/v1/admin/**` needs `ROLE_ADMIN`, enforced on the server. Production: Cognito access token, user in group `admin`.
Local development: HTTP Basic with a password from an environment variable.

## API
See [api.md](api.md).

## Database
Flyway migrations in `backend/src/main/resources/db/migration`: V1 content, V2 courses, V3 learning and accounts,
V4 levels and challenges, V5 sample content. Quizzes and mock tests share the `assessment*` tables, and there is no
roles table: roles come from the Cognito group. Never edit a migration after it has run; add a new one.
