# Member 7 guide: Build the leaderboard rankings and the Leaderboard page

| | |
|---|---|
| **Owner** | Member 7 (see the Team table in the README) |
| **Release** | 2 (Extended System). Member 5 creates the leaderboard-service project; you add the rankings to it. |
| **You build** | in `leaderboard-service/`: the `ranking` package, `LeaderboardService`, `LeaderboardController` and the answer records `Leaderboard`, `LeaderboardEntry`, `MyRanking`, `SortOption`; `api-gateway/src/main/resources/static/leaderboard.html` |
| **Checkpoints** | Thu 3 Dec: set up done. Mon 7 Dec: PR 1 merged. Sat 12 Dec: PR 2 merged (Release 2). |

This guide has the detail of your part. GitHub tracks it as one issue with a sub-issue per pull request. The common
setup, the Git workflow, Postman and the AI rules are in [`docs/DEVELOPMENT.md`](../DEVELOPMENT.md). Your part must
follow the API contract exactly (paths, JSON field names, status codes), because other members build against it;
everything inside your part, its classes and how they work, is your own design. Where this guide repeats the
contract, [`docs/API.md`](../API.md) is the version that counts. Tasks marked **Extra** are optional: start them only
when your other pull requests are merged.

## 1. What you build

- **The rankings of leaderboard-service** (port 8085): Member 5 gives you one standing per student; you rank them.
  There are three ways to rank (total score, lessons solved, accuracy), each its own class behind one interface, chosen
  by the `sort` parameter at run time: the proposal's "ranking interface to support flexible sorting criteria". You
  also write the endpoints `GET /leaderboard`, `GET /leaderboard/sorts` and `GET /leaderboard/me`.
- **The page** `leaderboard.html`: the ranking table with a sort drop-down, the logged-in student's own row
  highlighted, and a link to Member 5's saved snapshots.

## 2. Set up (by Thu 3 Dec)

- [ ] Do the common setup in [`docs/DEVELOPMENT.md`](../DEVELOPMENT.md) section 1.
- [ ] You do not create a project: **Member 5 creates `leaderboard-service`** and merges a first version by Thu 3 Dec,
  with the `Standing` record and `StandingsService` that you build on. Until then: write your Postman requests
  from the contract (task 5.1), and sketch your classes on paper. When it is merged:

  ```
  cd C:\projects\codecraft
  git switch main
  git pull
  ```

  Then open the folder `C:\projects\codecraft` in IntelliJ, right-click `leaderboard-service/pom.xml` and choose
  **Add as Maven Project**.
- [ ] Make your branch, commit, push and open a **draft** pull request (`docs/DEVELOPMENT.md` section 3), so that
  the team can follow your progress. Push to it on every day you work.

**Your service's Swagger UI:** http://localhost:8085/swagger-ui.html

**What yours works with:** Member 5's standings inside the same leaderboard-service; in your unit tests, mock `StandingsService` with a fixed list of standings. For real data, also user-service, grading-service, lesson-service and ide-service. The daily setup is in `docs/DEVELOPMENT.md` section 2.

## 3. The API contract

This section is the part of `docs/API.md` (in the team repository) that concerns you. Other members build their code
against it, so your part must answer **exactly** like this. To change anything, follow the rule in section 7.

### 3.1 Rules for every service

- **Paths:** your service's paths start with its own word; the gateway adds `/api` in front (`/api/lessons/3` reaches
  lesson-service as `/lessons/3`). `/internal/...` paths are only for other services: the gateway never routes them.
- **Eureka:** register under your service's name, and find other services by name. Copy the Eureka block from
  `docs/API.md` section 2 into your `application.yml` exactly.
- **JSON:** field names exactly as shown; times like `"2026-12-03T10:15:30Z"`; enums in capitals; empty values are
  `null`.
- **Who is calling:** the gateway turns the login token into the headers `X-User-Id` (digits), `X-User-Name` and
  `X-User-Role` (`STUDENT` or `TUTOR`). No `X-User-Id` = not logged in. To test your service on its own port, type
  these headers in Postman yourself.
- **Errors:** every error is `{timestamp, status, error, message, path, fieldErrors}`. 400 invalid input, 401 not
  logged in, 403 not allowed, 404 not found, 409 already exists, 503 a service you need is down. Never a 500 with a
  stack trace.

Read sections 1 to 3 of `docs/API.md` in the team repository once: they explain these rules with examples.

### 3.2 What you build: leaderboard-service (`docs/API.md` section 9)

The first three rows and the paragraph "Rankings" are yours; the snapshots are Member 5's.

| Method and path | Who may call it | Built by | Answers |
|---|---|---|---|
| `GET /leaderboard?sort=score&limit=50` | everyone | Member 7 | 200 `Leaderboard`; 400 unknown sort or limit not 1 to 100; 503 grading-service down |
| `GET /leaderboard/sorts` | everyone | Member 7 | 200 list of `SortOption` |
| `GET /leaderboard/me?sort=score` | logged in | Member 7 | 200 `MyRanking`; 400; 401 |
| `POST /leaderboard/snapshots` | tutors | Member 5 | 201 `Snapshot`; 400; 401; 403; 503 |
| `GET /leaderboard/snapshots` | everyone | Member 5 | 200 list of `SnapshotSummary`, newest first |
| `GET /leaderboard/snapshots/{id}` | everyone | Member 5 | 200 `Snapshot`; 404 |
| `DELETE /leaderboard/snapshots/{id}` | tutors | Member 5 | 204; 401; 403; 404 |

**Where the numbers come from (Member 5).** Every student account from user-service's
`GET /internal/users/students` gets one standing. Its numbers come from grading-service's
`GET /internal/submissions/scores`, matched where `studentId` equals the user's id as text. A student without
submissions has zeros (and `lastActiveAt` `null`). Marks of an id that has no account (for example a deleted
student) are left out. `accuracy` = round(100 x passedAttempts / attempts), and 0 without attempts. If user-service is
down, the board still works without names: each student is shown as `Student 7` (`username` `null`) and `notice`
says `Names are not available right now, so students are shown by number.` If grading-service is down: 503.

**Rankings (Member 7).** `sort` ignores capitals; empty or missing means `score`; an unknown key gives 400 with a
message that lists the valid keys.

| Key | Label | Order |
|---|---|---|
| `score` | Total score | `totalScore` high to low, then `lessonsPassed` high to low |
| `solved` | Lessons solved | `lessonsPassed` high to low, then `attempts` low to high, then `totalScore` high to low |
| `accuracy` | Accuracy | students with at least 3 attempts first, then `accuracy` high to low, then `lessonsPassed` high to low |

Students that are equal for the chosen order share a rank, and the next rank skips ("competition ranking": 1, 2, 2,
4). Within a tie they are listed by display name A to Z (ignoring capitals), then by user id. `limit` (default 50) must
be 1 to 100; `totalStudents` counts every ranked student, also those cut off by `limit`. `GET /leaderboard/me` gives
the caller's own entry, or `entry` `null` for a tutor.

`Leaderboard`:

```json
{
  "sort": "score",
  "sortLabel": "Total score",
  "generatedAt": "2026-12-03T10:15:30Z",
  "totalStudents": 25,
  "entries": [
    { "rank": 1, "userId": 7, "username": "alice", "displayName": "Alice Perera", "lessonsPassed": 2,
      "lessonsAttempted": 3, "totalScore": 267, "attempts": 5, "accuracy": 40, "lastActiveAt": "2026-12-03T10:15:30Z" }
  ],
  "notice": null
}
```

`SortOption`: `{ "key": "score", "label": "Total score", "description": "A sentence that explains the order." }`,
listed in the order of the table above. `MyRanking`: `{ "sort": "score", "totalStudents": 25, "entry": <one
LeaderboardEntry or null> }`

**Snapshots (Member 5, new in our version).** A tutor saves the current ranking, for example at the end of each
week, so everyone can look back at it later. The service keeps them in its own database.

- `POST /leaderboard/snapshots` body (optional): `{ "label": "Week 1", "sort": "score" }`. `label` is optional, at
  most 60 characters, default `Snapshot <today's date>`; `sort` as above, default `score`. The snapshot stores the
  first 100 places of that ranking at that moment.
- `Snapshot`:

  ```json
  {
    "id": 3, "label": "Week 1", "sort": "score", "createdAt": "2026-12-07T16:00:00Z", "createdBy": 12,
    "totalStudents": 25,
    "entries": [ { "rank": 1, "userId": 7, "displayName": "Alice Perera", "totalScore": 267, "lessonsPassed": 2 } ]
  }
  ```

- `SnapshotSummary`: `{ "id": 3, "label": "Week 1", "sort": "score", "createdAt": "2026-12-07T16:00:00Z",
  "totalStudents": 25 }`

### 3.3 What you use

From **Member 5**, inside the same service: the record `Standing` (`userId`, `username`, `displayName`,
`lessonsPassed`, `lessonsAttempted`, `totalScore`, `attempts`, `passedAttempts`, `lastActiveAt`, and `accuracy()`) and
`StandingsService.current()`, which returns `Standings(List<Standing> standings, String notice)` or throws the 503
exception. Your page calls your own endpoints and `GET /api/leaderboard/me` with the login.

## 4. How to build it

| Part | Suggested classes | Job |
|---|---|---|
| ranking | `RankingStrategy` (interface: `key()`, `label()`, `description()`, `order()` returning a `Comparator<Standing>`); `TotalScoreRanking`, `LessonsSolvedRanking`, `AccuracyRanking`; `RankingStrategies` | the three orders, and finding one by key |
| service | `LeaderboardService` | gets the standings, sorts them, gives the ranks, applies `limit` |
| controller | `LeaderboardController` (`/leaderboard`) | the three endpoints; 401 for `/me` without a login |
| dto | `Leaderboard`, `LeaderboardEntry`, `MyRanking`, `SortOption` (records) | the JSON of the contract |

- Each strategy is a Spring `@Component` with an `@Order(1)`, `@Order(2)`, `@Order(3)`. Spring gives `RankingStrategies`
  a `List<RankingStrategy>` in that order; the first one is the default. Adding a fourth ranking is then **one new
  class**, with no change anywhere else (the open/closed principle).
- Ranks: sort with the strategy's comparator, then by display name (ignoring capitals) and user id; walk through the
  list and give the same rank to neighbours that the strategy's comparator calls equal (`compare(...) == 0`), with the
  next rank skipping.
- Use Member 5's exception classes for 400 and 401 (`BadRequestException`, and an unauthorized one).
- `leaderboard.html` (use `common.js` from Member 2): the drop-down is filled from `GET /api/leaderboard/sorts` and
  shows each option's description; the table shows rank, name, score, lessons solved, attempts and accuracy; when
  logged in, the student's row is highlighted with a "You" badge (from `GET /api/leaderboard/me`); the first three
  places get a medal; show the `notice` when there is one, a friendly message when the board is empty, and a link to
  `snapshots.html`.

## 5. Your tasks

### 5.1 PR 1: rankings and endpoints (by Mon 7 Dec)

- [ ] Postman collection (below), written from the contract while you wait for Member 5's first pull request.
- [ ] The three strategies, `RankingStrategies`, `LeaderboardService` and the three endpoints, with the error JSON
  and Swagger summaries.
- [ ] Unit tests (JUnit 5, Mockito for `StandingsService`):
  - each strategy's order, including its tie-breakers;
  - ties share a rank: scores 300, 200, 200, 100 give ranks 1, 2, 2, 4;
  - `RankingStrategies`: the keys come in `@Order` order; a key with capitals or spaces around it is found; an empty
    key gives the first strategy; an unknown key gives 400;
  - `limit` 0 and 101 give 400; `totalStudents` counts everyone, also beyond the limit;
  - `/me`: a student gets their entry, a tutor gets `entry` null.

### 5.2 PR 2: the page (by Sat 12 Dec)

- [ ] `leaderboard.html` as in section 4, working with the team's system.
- [ ] The "Rankings" section of `leaderboard-service/README.md`: the orders, how ties are ranked, a class diagram of
  the strategies, and your tests.

**Extra: a fourth ranking, "Fewest tries"** (key `efficiency`, `@Order(4)`): students who passed more lessons first,
then fewer attempts per passed lesson. It proves the open/closed principle: the pull request adds the new class and its
test, and changes **no** other Java file. It appears in the drop-down by itself. Add it to `docs/API.md` section 9 in
the same pull request. Good material for the presentation.

### 5.3 Your Postman collection

Collection **CodeCraft - Leaderboard rankings**, exported to `leaderboard-service/postman/leaderboard-rankings.postman_collection.json`. How to build it: `docs/DEVELOPMENT.md` section 4.

**Setup:** register a student and a tutor and save their tokens. The tutor creates a lesson and the student submits
the correct solution, so the board has data (the lesson and the solution are in Member 3's guide, section 5, or use
any lesson you create).

| # | Request (all `{{baseUrl}}/leaderboard...`) | Who | Check |
|---|---|---|---|
| 1 | `GET /sorts` | anyone | 200; the keys are `score`, `solved`, `accuracy`, in this order |
| 2 | `GET` | anyone | 200, `sort` `score`; in a test script go through `entries` and check that each `totalScore` is not higher than the one before, each `rank` is not lower, and equal scores have equal ranks |
| 3 | `GET ?sort=solved` | anyone | the same checks with `lessonsPassed` |
| 4 | `GET ?sort=ACCURACY` | anyone | 200 (keys ignore capitals) |
| 5 | `GET ?sort=height` | anyone | 400, the message lists the valid keys |
| 6 | `GET ?limit=1` | anyone | exactly 1 entry; `totalStudents` is the same as in request 2 |
| 7 | `GET ?limit=0`, then `?limit=101` | anyone | 400 both times |
| 8 | `GET /me` | no token | 401 |
| 9 | `GET /me` | the student | 200, `entry.userId` is the student's id |
| 10 | `GET /me` | the tutor | 200, `entry` is null |

## 6. How to hand in your work

You make **two pull requests**: PR 1 with the rankings and endpoints (5.1), and PR 2 with the page and its documentation (5.2). The fourth ranking, if you do the Extra, can be a third one. Each pull request has its own sub-issue on GitHub; write `Closes #<sub-issue>` in it. Name your
branches `member-7/<topic>`, for example `member-7/rankings`, and commit in small steps (for example
`git add leaderboard-service` and `git commit -m "Add the total score ranking strategy"`). The full steps are in `docs/DEVELOPMENT.md` section 3.

## 7. Rules

The AI and repository rules are in `docs/DEVELOPMENT.md` section 5. In short: AI tools may help you plan, research,
review and think of tests, but never write, complete or fix your code; you change only the files you own; and the
contract in `docs/API.md` changes only by agreement, in the same pull request as the code.

## 8. Who you work with

- **Member 5** owns the leaderboard-service project and gives you `Standing` and `StandingsService`. Review their pull
  requests and ask before you need a change in their files; they review yours.
- **Member 5**'s snapshots call your `LeaderboardService.leaderboard(sort, 100)`: keep that method.
- **Member 2**'s `common.js` and `style.css` for your page.

## 9. Done when

- [ ] All your pull requests are merged, and **Build and test** is green on `main`.
- [ ] Your Postman collection passes twice in a row against the **team's** system (everything from `main`, started
  through the gateway).
- [ ] `leaderboard.html` works with the team's system, and links to `snapshots.html`.
- [ ] The "Rankings" section of `leaderboard-service/README.md` is written.
- [ ] Swagger UI shows each of your endpoints with a one-line summary (not for Eureka and the gateway).
- [ ] You can explain every line you wrote.

## 10. If you are stuck

See `docs/DEVELOPMENT.md` section 6.
