# Testing

```powershell
docker compose up -d db
docker compose exec db createdb -U genai genai_academy_test
cd backend
mvn verify
```
The tests cover admin protection, draft visibility, signed preview links, publishing, cascade delete,
upload validation, YouTube URL parsing, scoring, spaced repetition, stars, streaks, CSV parsing, hidden answers,
attempt ownership and source rules. Use a fresh test database after changing migrations.

Code runner (Docker and both images required):
```powershell
cd code-execution
python -m unittest -v test_runner
```

Manual check after starting the app:
1. Admin > Generative AI > Add lesson: title, YouTube URL, HTML file, **Publish**.
2. Refresh Home: the lesson appears under Latest lessons.
3. Open it: video plays on click; visualizer reload and full screen work.
4. Unpublish it and confirm it disappears from the public pages.
5. As a guest, take a quiz, study a deck and pass Level 0; then sign in and check the history moved to the account.
6. Start the mock test, leave it past the time limit and confirm it is graded.
7. With the runner on, submit a correct and a wrong solution.
