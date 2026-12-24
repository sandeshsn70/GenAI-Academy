# REST API

All paths are served by the backend. Errors use `application/problem+json`. Public reads show published content only.

| Method | Path | Access |
|---|---|---|
| GET | `/api/v1/admin/analytics` | admin |
| GET | `/api/v1/admin/assessments` | admin |
| POST | `/api/v1/admin/assessments` | admin |
| DELETE | `/api/v1/admin/assessments/{id}` | admin |
| GET | `/api/v1/admin/assessments/{id}` | admin |
| PUT | `/api/v1/admin/assessments/{id}` | admin |
| GET | `/api/v1/admin/challenges` | admin |
| POST | `/api/v1/admin/challenges` | admin |
| DELETE | `/api/v1/admin/challenges/{id}` | admin |
| GET | `/api/v1/admin/challenges/{id}` | admin |
| PUT | `/api/v1/admin/challenges/{id}` | admin |
| GET | `/api/v1/admin/courses` | admin |
| POST | `/api/v1/admin/courses` | admin |
| DELETE | `/api/v1/admin/courses/{id}` | admin |
| GET | `/api/v1/admin/courses/{id}` | admin |
| PUT | `/api/v1/admin/courses/{id}` | admin |
| POST | `/api/v1/admin/courses/{id}/modules` | admin |
| GET | `/api/v1/admin/decks` | admin |
| POST | `/api/v1/admin/decks` | admin |
| DELETE | `/api/v1/admin/decks/{id}` | admin |
| PUT | `/api/v1/admin/decks/{id}` | admin |
| POST | `/api/v1/admin/decks/{id}/import` | admin |
| DELETE | `/api/v1/admin/lessons/{id}` | admin |
| GET | `/api/v1/admin/lessons/{id}` | admin |
| PUT | `/api/v1/admin/lessons/{id}` | admin |
| POST | `/api/v1/admin/lessons/{id}/publish` | admin |
| POST | `/api/v1/admin/lessons/{id}/unpublish` | admin |
| DELETE | `/api/v1/admin/lessons/{id}/visualizer` | admin |
| POST | `/api/v1/admin/lessons/{id}/visualizer` | admin |
| POST | `/api/v1/admin/lessons/{lessonId}/flashcards` | admin |
| POST | `/api/v1/admin/lessons/{lessonId}/quiz` | admin |
| GET | `/api/v1/admin/levels` | admin |
| POST | `/api/v1/admin/levels` | admin |
| DELETE | `/api/v1/admin/levels/{id}` | admin |
| GET | `/api/v1/admin/levels/{id}` | admin |
| PUT | `/api/v1/admin/levels/{id}` | admin |
| DELETE | `/api/v1/admin/modules/{id}` | admin |
| PUT | `/api/v1/admin/modules/{id}` | admin |
| POST | `/api/v1/admin/modules/{id}/lessons` | admin |
| GET | `/api/v1/admin/questions` | admin |
| POST | `/api/v1/admin/questions` | admin |
| POST | `/api/v1/admin/questions/import` | admin |
| DELETE | `/api/v1/admin/questions/{id}` | admin |
| GET | `/api/v1/admin/questions/{id}` | admin |
| PUT | `/api/v1/admin/questions/{id}` | admin |
| GET | `/api/v1/admin/students` | admin |
| GET | `/api/v1/assessments` | public |
| POST | `/api/v1/assessments/{id}/attempts` | public |
| GET | `/api/v1/attempts/{id}` | public |
| PUT | `/api/v1/attempts/{id}/answers/{questionId}` | public |
| POST | `/api/v1/attempts/{id}/answers/{questionId}/check` | public |
| POST | `/api/v1/attempts/{id}/submit` | public |
| GET | `/api/v1/challenges` | public |
| GET | `/api/v1/challenges/daily` | public |
| GET | `/api/v1/challenges/{id}` | public |
| POST | `/api/v1/challenges/{id}/submissions` | signed in |
| GET | `/api/v1/courses` | public |
| GET | `/api/v1/courses/{slug}` | public |
| GET | `/api/v1/decks` | public |
| GET | `/api/v1/decks/{id}` | public |
| GET | `/api/v1/lessons/latest` | public |
| GET | `/api/v1/lessons/{id}` | public |
| GET | `/api/v1/lessons/{id}/resources` | public |
| GET | `/api/v1/levels` | public |
| GET | `/api/v1/levels/{id}` | public |
| GET | `/api/v1/me` | signed in |
| DELETE | `/api/v1/me/bookmarks/{lessonId}` | signed in |
| PUT | `/api/v1/me/bookmarks/{lessonId}` | signed in |
| GET | `/api/v1/me/dashboard` | signed in |
| PUT | `/api/v1/me/enrollments/{courseId}` | signed in |
| POST | `/api/v1/me/guest-progress` | signed in |
| GET | `/api/v1/me/lessons/{id}` | signed in |
| DELETE | `/api/v1/me/lessons/{id}/complete` | signed in |
| PUT | `/api/v1/me/lessons/{id}/complete` | signed in |
| GET | `/api/v1/me/levels` | signed in |
| POST | `/api/v1/me/levels/{id}/complete` | signed in |
| GET | `/api/v1/me/mistakes` | signed in |
| PUT | `/api/v1/me/profile` | signed in |
| GET | `/api/v1/me/reviews` | signed in |
| POST | `/api/v1/me/reviews` | signed in |
| GET | `/api/v1/questions` | public |
| GET | `/api/v1/questions/{id}` | public |
| POST | `/api/v1/questions/{id}/check` | public |
| GET | `/content/{assetId}` | public |
