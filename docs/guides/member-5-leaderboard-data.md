# Member 5 guide: Build the leaderboard-service data side: combining students and marks, and snapshots

| | |
|---|---|
| **Owner** | Member 5 (see the Team table in the README) |
| **Release** | 2 (Extended System). You create the leaderboard-service project; Member 7 adds the rankings to it. |
| **You build** | `leaderboard-service/` (the project, the clients, the standings and the snapshots; Member 7's classes are listed in section 8); `api-gateway/src/main/resources/static/snapshots.html` |
| **Checkpoints** | Thu 3 Dec: set up done. Mon 7 Dec: PR 1 merged. Sat 12 Dec: PR 2 merged (Release 2). |

This guide has the detail of your part. GitHub tracks it as one issue with a sub-issue per pull request. The common
setup, the Git workflow, Postman and the AI rules are in [`docs/DEVELOPMENT.md`](../DEVELOPMENT.md). Your part must
follow the API contract exactly (paths, JSON field names, status codes), because other members build against it;
everything inside your part, its classes and how they work, is your own design. Where this guide repeats the
contract, [`docs/API.md`](../API.md) is the version that counts. Tasks marked **Extra** are optional: start them only
when your other pull requests are merged.

## 1. What you build

- **The data side of leaderboard-service** (port 8085): it asks user-service for every student and grading-service for
  everyone's marks, and joins them into one **standing** per student. If user-service is down, the board still works
  with numbers instead of names; if grading-service is down, it answers 503. Member 7 ranks your standings and
  writes the leaderboard endpoints.
- **Snapshots, new in our version:** the proposal calls the leaderboard "stateless", but the brief asks every
  microservice to manage its own data. With snapshots, a tutor saves the current ranking (for example every Friday),
  and everyone can look back at past weeks. The service stores them in its own database (`leaderboard_db`), with a
  controller, a service and a repository: full create, read and delete.
- **The page** `snapshots.html`: the list of saved leaderboards, one snapshot's table, and for tutors **Save
  snapshot** and **Delete**.

## 2. Set up (by Thu 3 Dec)

- [ ] Do the common setup in [`docs/DEVELOPMENT.md`](../DEVELOPMENT.md) section 1.
- [ ] Create `leaderboard-service` with Spring Initializr. Open this link, check the settings, and press **GENERATE**:
  https://start.spring.io/#!type=maven-project&language=java&platformVersion=4.1.3&packaging=jar&jvmVersion=21&groupId=com.codecraft&artifactId=leaderboard-service&name=leaderboard-service&description=CodeCraft%20leaderboard%20service&packageName=com.codecraft.leaderboard&dependencies=web,data-jpa,h2,validation,actuator,cloud-eureka

  | Setting | Value |
  |---|---|
  | Project, Language | Maven, Java |
  | Spring Boot | 4.1.3 (if it is not in the list any more, the newest 4.1.x) |
  | Group, Artifact, Name | `com.codecraft`, `leaderboard-service`, `leaderboard-service` |
  | Package name | `com.codecraft.leaderboard` |
  | Packaging, Java | Jar, 21 |
  | Dependencies | Spring Web, Spring Data JPA, H2 Database, Validation, Spring Boot Actuator, Eureka Discovery Client |

  Unzip it into `C:\projects\codecraft\` so that you get `C:\projects\codecraft\leaderboard-service\pom.xml`. You may
  delete `HELP.md`. Rename `src/main/resources/application.properties` to `application.yml` (this guide uses YAML).
- [ ] Add Swagger UI to the `<dependencies>` of `leaderboard-service/pom.xml`:

  ```xml
  <dependency>
      <groupId>org.springdoc</groupId>
      <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
      <version>3.1.1</version>
  </dependency>
  ```

- [ ] Open the folder `C:\projects\codecraft` in IntelliJ (**File > Open**, choose the folder). Right-click
  `leaderboard-service/pom.xml` and choose **Add as Maven Project**. Then run the `...Application` class with the green arrow next to
  `main`: it should start (it may warn that Eureka is not reachable until a discovery server runs).
- [ ] **Merge this first, small pull request by Thu 3 Dec**, so that Member 7 can start: the generated project,
  `application.yml` (section 4), the exception classes with the `@RestControllerAdvice`, the `Standing` record, and
  `StandingsService` with its `current()` method returning an empty list for now (section 4). Ask Member 7 to review
  it, and tell them when it is merged.
- [ ] Make your branch, commit, push and open a **draft** pull request (`docs/DEVELOPMENT.md` section 3), so that
  the team can follow your progress. Push to it on every day you work.

**Your service's Swagger UI:** http://localhost:8085/swagger-ui.html

**What yours works with:** Member 4's user-service (the students) and Member 3's grading-service (their marks); for real data, also lesson-service and ide-service so that you can make submissions. Until Member 7's rankings are merged, test your data through your unit tests and Swagger. The daily setup is in `docs/DEVELOPMENT.md` section 2.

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

The first three rows are Member 7's; the snapshot rows and the paragraph "Where the numbers come from" are yours.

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

### 3.3 What you call

| Service (owner) | Endpoint | What you need from the answer |
|---|---|---|
| user-service (Member 4) | `GET /internal/users/students` | a list of `{ "id": 7, "username": "alice", "displayName": "Alice Perera", "role": "STUDENT", "joinedAt": "..." }` |
| grading-service (Member 3) | `GET /internal/submissions/scores` | a list of `{ "studentId": "7", "lessonsAttempted", "lessonsPassed", "attempts", "passedAttempts", "totalBestScore", "lastSubmissionAt" }` |

`studentId` is the user's id **as text**. The full answers are in `docs/API.md` sections 7 and 8.

## 4. How to build it

Settings: `server.port` 8085; `spring.application.name` `leaderboard-service`; the Eureka block; an H2 file database
`jdbc:h2:file:./data/leaderboard_db`; `ddl-auto` `update`; `open-in-view` `false`; actuator `health`.

**What you share with Member 7** (put it in your first small pull request, so that they can code against it):

- `Standing`, a record with `Long userId, String username, String displayName, int lessonsPassed,
  int lessonsAttempted, int totalScore, int attempts, int passedAttempts, Instant lastActiveAt` and a method
  `int accuracy()` (round(100 x passedAttempts / attempts), 0 without attempts);
- `StandingsService`, a Spring `@Service` with `Standings current()`, where `Standings` is a record of
  `List<Standing> standings` and `String notice`. It throws your `ServiceUnavailableException` (503) when
  grading-service is down;
- the exception classes and the `@RestControllerAdvice`.

| Layer | Suggested classes | Job |
|---|---|---|
| client | `UserClient`, `GradingClient` (interfaces) with REST implementations; a config class with the `@LoadBalanced` `RestClient.Builder` (or OpenFeign clients) | calling the two services, with timeouts; failures become `ServiceUnavailableException` |
| service | `StandingsService` | fetch, join, and the fallback without names |
| snapshots | `Snapshot` and `SnapshotEntry` entities (one-to-many), `SnapshotRepository`, `SnapshotService`, `SnapshotController` (`/leaderboard/snapshots`) | the snapshots |
| dto | `Standing`, `Standings`, the remote records (only the fields you need, with `@JsonIgnoreProperties(ignoreUnknown = true)`), the snapshot records | |

- Write the join as a method without Spring and without the network (lists in, list out), so it is easy to test.
- `SnapshotService` gets the ranking from Member 7's `LeaderboardService` (`leaderboard(sort, 100)`) and saves it.
  Until that is merged, write and test everything else with a mock of it.
- Tutor endpoints read the X-User headers: 401 without a login, 403 for a student.
- `snapshots.html`: use `common.js` (Member 2). Everyone sees the list and can open a snapshot; tutors see a small form
  (label and sort) to save one, and a Delete button with a confirmation.

## 5. Your tasks

### 5.1 PR 1: the standings (by Mon 7 Dec)

- [ ] The two clients, `StandingsService` with the join and the fallback without names.
- [ ] Unit tests (JUnit 5, Mockito):
  - the join: a student without marks gets zeros; marks whose student has no account are left out; `accuracy`
    rounding;
  - `StandingsService`: user-service down gives standings named `Student <id>` and the notice; grading-service down
    gives `ServiceUnavailableException`;
  - `RestGradingClient`: a normal answer is read correctly, and a 500 answer or a refused connection becomes
    `ServiceUnavailableException`. Use `MockRestServiceServer.bindTo(builder)` from `spring-test` with a plain
    `RestClient.Builder` (look up "MockRestServiceServer RestClient").
- [ ] Check the standings in your tests and in the log; the endpoints that show them are Member 7's.

### 5.2 PR 2: snapshots and the page (by Sat 12 Dec)

- [ ] The four snapshot endpoints of section 3.2, with validation (label at most 60 characters, a known sort), the
  error JSON and Swagger summaries.
- [ ] Unit tests: saving a snapshot stores the first 100 places and the creator; a student cannot save or delete
  (403); an unknown id gives 404; the default label.
- [ ] `snapshots.html` as in section 4. Ask Member 7 to link it from the leaderboard page.
- [ ] Postman collection (below).
- [ ] `leaderboard-service/README.md` with a section for your part and an empty "Rankings" section for Member 7: what
  it does, how to run it, the endpoints, how it talks to user-service and grading-service (a sequence diagram), why
  standings are computed live but snapshots are stored, the data, the tests, and known limitations.

### 5.3 Your Postman collection

Collection **CodeCraft - Leaderboard data and snapshots**, exported to `leaderboard-service/postman/leaderboard-data.postman_collection.json`. How to build it: `docs/DEVELOPMENT.md` section 4.

Your collection is one end-to-end story across four services. Registration bodies look like
`{"username": "m5a{{$timestamp}}", "displayName": "Student A", "email": "m5a{{$timestamp}}@example.com",
"password": "password123", "role": "STUDENT"}`.

**A lesson for your tests.** Your collection makes its own lesson, so it does not depend on demo data. Register a
tutor (`"role": "TUTOR", "tutorCode": "tutor123"`), then send `POST {{baseUrl}}/lessons` with the tutor's token and
this body, and save the answer's `id` as `addLessonId`:

```json
{
  "title": "Postman add {{$timestamp}}",
  "topic": "Input and output",
  "difficulty": "BEGINNER",
  "theory": "Read two whole numbers and print their sum.",
  "starterCode": "public class Main { public static void main(String[] args) { } }",
  "outputMatch": "EXACT",
  "testCases": [
    { "input": "2 3", "expectedOutput": "5", "hidden": false },
    { "input": "-4 10", "expectedOutput": "6", "hidden": true }
  ],
  "structureRules": [
    { "kind": "REQUIRED", "pattern": "Scanner", "message": "Read the input with a Scanner" }
  ]
}
```

A correct solution, as one line for JSON (send it as `{"lessonId": {{addLessonId}}, "sourceCode": "<the code>"}`):

`import java.util.Scanner; public class Main { public static void main(String[] args) { Scanner in = new Scanner(System.in); int a = in.nextInt(); int b = in.nextInt(); System.out.println(a + b); } }`

A wrong one: the same with `a * b` (verdict `FAILED`, score 33). A broken one: the same without the `;` after the
first `in.nextInt()` (verdict `COMPILE_ERROR`).

| # | Request (all `{{baseUrl}}/...`) | Who and body | Check |
|---|---|---|---|
| 1 | `POST auth/register` x 3 | student A, student B, a tutor | 201; save the tokens and A's and B's `user.id` |
| 2 | `GET leaderboard/me` | A | `entry.totalScore` 0, `entry.lessonsPassed` 0, `entry.lastActiveAt` null |
| 3 | `POST lessons` | the tutor, the lesson above | 201; save `addLessonId` |
| 4 | `POST submissions` | A, the correct solution | 201, `PASSED` |
| 5 | `POST submissions` | B, the wrong solution | 201, `FAILED` |
| 6 | `GET leaderboard/me`, as A and then as B | A, B | A: `totalScore` 100, `lessonsPassed` 1, `attempts` 1, `accuracy` 100; B: `totalScore` 33, `lessonsPassed` 0; A's `rank` is lower (better) than B's |
| 7 | `PUT users/me` | A, `{"displayName": "Student A renamed", "email": "<A's email>"}` | 200 |
| 8 | `GET leaderboard/me` | A | `entry.displayName` is the new name (names come live from user-service) |
| 9 | `POST leaderboard/snapshots` | A, then the tutor, `{"label": "Postman {{$timestamp}}"}` | 403; then 201, save `id` as `snapshotId` and `totalStudents`; `entries` has at most 100 items |
| 10 | `GET leaderboard/snapshots` | anyone | the newest item is `snapshotId` |
| 11 | `DELETE users/<B's id>` | the tutor | 204 |
| 12 | `GET leaderboard/me` with B's old token, then `GET leaderboard/snapshots/{{snapshotId}}` | B, anyone | B's `entry` is null (a deleted student leaves the live board); the snapshot still has the `totalStudents` you saved |
| 13 | `POST leaderboard/snapshots` | the tutor, `{"sort": "height"}`, then a 61-character label | 400 both times |
| 14 | `DELETE leaderboard/snapshots/{{snapshotId}}`, then `GET` it | the tutor | 204, then 404 |

Requests 2, 6, 8 and 12 use Member 7's `GET /leaderboard/me` (run their branch while it is not merged). Checking
your own student with `/me` keeps the tests right however many students the database already has.

**By hand, as a note in the collection's description:** stop user-service: `GET leaderboard` is 200 with a `notice`
and "Student <id>" names. Stop grading-service: 503 with a clear message. Start both again.

## 6. How to hand in your work

You make **three pull requests**: a small one with the project and the shared classes by Thu 3 Dec (section 2), PR 1 with the standings (5.1), and PR 2 with the snapshots and their page (5.2). Each pull request has its own sub-issue on GitHub; write `Closes #<sub-issue>` in it. Name your
branches `member-5/<topic>`, for example `member-5/leaderboard-start`, and commit in small steps (for example
`git add leaderboard-service` and `git commit -m "Add the join of students and their marks"`). The full steps are in `docs/DEVELOPMENT.md` section 3.

## 7. Rules

The AI and repository rules are in `docs/DEVELOPMENT.md` section 5. In short: AI tools may help you plan, research,
review and think of tests, but never write, complete or fix your code; you change only the files you own; and the
contract in `docs/API.md` changes only by agreement, in the same pull request as the code.

## 8. Who you work with

- **Member 7** builds the rankings inside your leaderboard-service: the `ranking` package, `LeaderboardService`,
  `LeaderboardController` and the answer records `Leaderboard`, `LeaderboardEntry`, `MyRanking` and `SortOption`, in
  files of their own. They use your `Standing`, `StandingsService` and exceptions. Keep those stable, review their
  pull requests, and do not change their files.
- **Member 4**'s `/internal/users/students` and **Member 3**'s `/internal/submissions/scores` are your inputs.
- **Member 2**'s `common.js` and `style.css` for your page; **Member 7** links to it from `leaderboard.html`.

## 9. Done when

- [ ] All your pull requests are merged, and **Build and test** is green on `main`.
- [ ] Your Postman collection passes twice in a row against the **team's** system (everything from `main`, started
  through the gateway).
- [ ] The leaderboard shows the team's students with the team's marks, and the fallback without names works.
- [ ] Snapshots can be saved, listed, opened and deleted, from Postman and from `snapshots.html`.
- [ ] `leaderboard-service/README.md` is written (your sections).
- [ ] Swagger UI shows each of your endpoints with a one-line summary (not for Eureka and the gateway).
- [ ] You can explain every line you wrote.

## 10. If you are stuck

See `docs/DEVELOPMENT.md` section 6.
