# Member 8 guide: Build the profile statistics, the Profile page and the tutor's Students section

| | |
|---|---|
| **Owner** | Member 8 (see the Team table in the README) |
| **Release** | 2 (Extended System). Member 4 creates the user-service project; you add the statistics to it. |
| **You build** | in `user-service/`: `ProfileStatsService`, `SkillLevel`, `ProfileStatsController`, a grading client and its configuration, the `ProfileStats` record and a `ServiceUnavailableException`; in `api-gateway/src/main/resources/static/`: `profile.html` and `js/tutor-students.js` |
| **Checkpoints** | Thu 3 Dec: set up done. Mon 7 Dec: PR 1 merged. Sat 12 Dec: PR 2 merged (Release 2). |

This guide has the detail of your part. GitHub tracks it as one issue with a sub-issue per pull request. The common
setup, the Git workflow, Postman and the AI rules are in [`docs/DEVELOPMENT.md`](../DEVELOPMENT.md). Your part must
follow the API contract exactly (paths, JSON field names, status codes), because other members build against it;
everything inside your part, its classes and how they work, is your own design. Where this guide repeats the
contract, [`docs/API.md`](../API.md) is the version that counts. Tasks marked **Extra** are optional: start them only
when your other pull requests are merged.

## 1. What you build

- **Profile statistics in user-service** (port 8084): a student's numbers (lessons tried and passed, attempts, scores),
  a skill level, and progress per topic. user-service owns the accounts, grading-service owns the marks: your part
  asks grading-service and combines the two. Students see their own statistics; tutors see any student's.
- **The Profile page** `profile.html`: the student's statistics and skill progress, their recent submissions, and
  forms to change their details and password (Member 4's endpoints).
- **The Students section of the tutor page** (`js/tutor-students.js`): tutors search and filter the students, open a
  student's statistics, and remove an account.

## 2. Set up (by Thu 3 Dec)

- [ ] Do the common setup in [`docs/DEVELOPMENT.md`](../DEVELOPMENT.md) section 1.
- [ ] You do not create a project: **Member 4 creates `user-service`** and merges a first version by Thu 3 Dec. Until
  then: write your Postman requests from the contract (task 5.1), and sketch your classes on paper. When it
  is merged:

  ```
  cd C:\projects\codecraft
  git switch main
  git pull
  ```

  Then open the folder `C:\projects\codecraft` in IntelliJ, right-click `user-service/pom.xml` and choose **Add as
  Maven Project**.
- [ ] Make your branch, commit, push and open a **draft** pull request (`docs/DEVELOPMENT.md` section 3), so that
  the team can follow your progress. Push to it on every day you work.

**Your service's Swagger UI:** http://localhost:8084/swagger-ui.html

**What yours works with:** Member 3's grading-service (the progress numbers), inside Member 4's user-service; in your unit tests, mock the grading client. For real data, also lesson-service and ide-service. The daily setup is in `docs/DEVELOPMENT.md` section 2.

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

### 3.2 What you build: user-service, statistics (`docs/API.md` section 8)

Your endpoints are the last two rows (`/users/me/stats` and `/users/{id}/stats`) and the part "Profile statistics".
The rest is Member 4's; your pages call it.

| Method and path | Who may call it | Built by | Answers |
|---|---|---|---|
| `POST /auth/register` | everyone | Member 4 | 201 `AuthResponse`; 400; 403 wrong tutor code; 409 username or email taken |
| `POST /auth/login` | everyone | Member 4 | 200 `AuthResponse`; 400; 401 wrong username or password |
| `GET /users/me` | logged in | Member 4 | 200 `UserProfile`; 401 |
| `PUT /users/me` | logged in | Member 4 | 200 `UserProfile`; 400; 401; 409 email used by another account |
| `PUT /users/me/password` | logged in | Member 4 | 204; 400 current password wrong, or new = current; 401 |
| `GET /users?role=&q=` | tutors | Member 4 | 200 list of `UserSummary`; 401; 403 |
| `GET /users/{id}` | logged in | Member 4 | 200 `UserSummary`; 401; 404 |
| `DELETE /users/{id}` | tutors | Member 4 | 204; 400 your own account; 403 a tutor account; 404 |
| `GET /internal/users/students` | leaderboard-service | Member 4 | 200 list of `UserSummary` (every student) |
| `GET /users/me/stats` | logged in | Member 8 | 200 `ProfileStats`; 401; 503 grading-service down |
| `GET /users/{id}/stats` | tutors | Member 8 | 200 `ProfileStats`; 401; 403; 404; 503 |

Body of `POST /auth/register` (`RegisterRequest`):

```json
{
  "username": "alice",
  "displayName": "Alice Perera",
  "email": "alice@example.com",
  "password": "password123",
  "role": "STUDENT",
  "studentNumber": "10898765",
  "department": null,
  "tutorCode": null
}
```

| Field | Rule (400 with `fieldErrors` when broken) |
|---|---|
| `username` | required, 3 to 30 letters, digits, `.`, `_` or `-`; saved in lower case; unique (409) |
| `displayName` | required, at most 60 characters |
| `email` | required, a valid email, at most 120 characters; saved in lower case; unique (409) |
| `password` | required, 8 to 72 characters; only a BCrypt hash of it is saved |
| `role` | required: `STUDENT` or `TUTOR` |
| `studentNumber` | optional (students): up to 20 letters, digits or `-` |
| `department` | optional (tutors): at most 80 characters |
| `tutorCode` | needed for `TUTOR`: must equal the setting `TUTOR_KEY` (default `tutor123`); wrong or missing: 403 |

Sign-up also logs the new user in. Body of `POST /auth/login`: `{ "login": "alice", "password": "password123" }`.
`login` is the username or, when it contains `@`, the email (capitals do not matter). An unknown user and a wrong
password get exactly the same 401 message, so nobody can find out which usernames exist. Sign-up and log in both
set `lastLoginAt`.

`AuthResponse`: `{ "token": "<the JWT>", "expiresAt": "2026-12-03T22:15:30Z", "user": <UserProfile> }`

`UserProfile` (never contains the password or its hash):

```json
{
  "id": 7, "username": "alice", "displayName": "Alice Perera", "email": "alice@example.com", "role": "STUDENT",
  "studentNumber": "10898765", "department": null,
  "joinedAt": "2026-12-01T09:00:00Z", "lastLoginAt": "2026-12-03T10:15:30Z"
}
```

`UserSummary` (no email): `{ "id": 7, "username": "alice", "displayName": "Alice Perera", "role": "STUDENT",
"joinedAt": "2026-12-01T09:00:00Z" }`

- `PUT /users/me` body: the fields `displayName`, `email`, `studentNumber` and `department`, with the same rules as
  sign-up. `studentNumber` is only kept for students, `department` only for tutors.
- `PUT /users/me/password` body: `{ "currentPassword": "...", "newPassword": "..." }` (new one: 8 to 72 characters).
- `GET /users`: `role` (`STUDENT` or `TUTOR`) and `q` (text in the username or display name, ignoring capitals) are
  optional; sorted by id.
- `DELETE /users/{id}`: a tutor removes a student account. The student's old submissions stay in grading-service.

**Profile statistics (Member 8).** `ProfileStats` combines the account with grading-service's
`GET /internal/submissions/progress/{id}`:

```json
{
  "userId": 7,
  "displayName": "Alice Perera",
  "lessonsAttempted": 3,
  "lessonsPassed": 2,
  "attempts": 5,
  "totalBestScore": 267,
  "averageBestScore": 89,
  "skillLevel": "Beginner",
  "lastSubmissionAt": "2026-12-03T10:15:30Z",
  "topics": [ { "topic": "Input and output", "lessonsAttempted": 2, "lessonsPassed": 2, "averageBestScore": 100 } ]
}
```

- `averageBestScore` = round(totalBestScore / lessonsAttempted), and 0 when no lesson was attempted.
- `skillLevel` comes from `lessonsPassed`: 0 `Newcomer`, 1 to 2 `Beginner`, 3 to 5 `Developing`, 6 to 9 `Confident`,
  10 or more `Advanced`.
- `topics` is copied from grading-service. An unknown user id gives 404; grading-service down gives 503.

### 3.3 What you call

| Service (owner) | Endpoint | What you need from the answer |
|---|---|---|
| grading-service (Member 3) | `GET /internal/submissions/progress/{studentId}` | `lessonsAttempted`, `lessonsPassed`, `attempts`, `totalBestScore`, `lastSubmissionAt`, `topics` (`topic`, `lessonsAttempted`, `lessonsPassed`, `averageBestScore`) |

`studentId` is the user's id as text. Your pages also call `GET /api/submissions` (the student's recent submissions),
`PUT /api/users/me`, `PUT /api/users/me/password`, `GET /api/users?role=STUDENT&q=`, `GET /api/users/{id}/stats` and
`DELETE /api/users/{id}`.

### 3.4 The Students section's contract (`docs/API.md` section 11)

`tutor.html` (Member 2) contains an empty `<section id="students"></section>` and loads `js/tutor-students.js` (yours).
Use the `common.js` functions (Member 2).

## 4. How to build it

| Part | Suggested classes | Job |
|---|---|---|
| client | `GradingClient` (interface), `RestGradingClient`, a config class with the `@LoadBalanced` `RestClient.Builder` (or an OpenFeign client) | `GET /internal/submissions/progress/{id}`, with a timeout; failures become `ServiceUnavailableException` (503) |
| service | `ProfileStatsService`, `SkillLevel` (enum) | combine the account and the progress |
| controller | `ProfileStatsController` (`@RequestMapping("/users")`) | `GET /users/me/stats` and `GET /users/{id}/stats` |
| dto | `ProfileStats` (record, with a nested `TopicProgress` record), a record for grading's answer with `@JsonIgnoreProperties(ignoreUnknown = true)` | |

- Your controller is a separate class from Member 4's `UserController`, so you never edit the same file. Spring allows
  two controllers under `/users` as long as their paths differ; `/users/me/stats` wins over `/users/{id}/stats`
  because a fixed path part beats a variable.
- Use Member 4's `UserRepository` (or a read method of `UserService`) to find the user, their exceptions for 401, 403
  and 404, and their X-User header class. Add your own `ServiceUnavailableException` as a new subclass of their
  `ApiException`: their exception handler then handles it without a change.
- `SkillLevel` keeps its own minimum number of lessons for each level, and finds the level for a number of passed
  lessons (encapsulation: the rule lives in one place).
- `profile.html`: needs a login (go to `login.html?next=profile.html` otherwise). Cards with the numbers and the skill
  level; a progress bar per topic; the last 10 submissions with verdict, score and a link to the lesson; a form for
  the details (`PUT /api/users/me`) and one for the password, each showing the field errors.
- `js/tutor-students.js`: fills `#students` with a search box and the student list (`GET /api/users?role=STUDENT&q=`);
  each row has **Statistics** (shows that student's numbers and topics) and **Remove** (asks for confirmation, then
  `DELETE /api/users/{id}`).

## 5. Your tasks

### 5.1 PR 1: the statistics endpoints (by Mon 7 Dec)

- [ ] Postman collection (below), written from the contract while you wait for Member 4's first pull request.
- [ ] The grading client, `SkillLevel`, `ProfileStatsService` and `ProfileStatsController`, with the error JSON and
  Swagger summaries.
- [ ] Unit tests (JUnit 5, Mockito for the client and the user lookup):
  - `SkillLevel` at the boundaries: 0, 1, 2, 3, 5, 6, 9, 10 and 25 lessons passed;
  - a student with no submissions gets zeros, `Newcomer` and no topics;
  - `averageBestScore` = total / lessons attempted, rounded (for example 267 / 3 = 89);
  - grading-service down gives `ServiceUnavailableException`; an unknown user gives 404;
  - `RestGradingClient` with `MockRestServiceServer`: a normal answer is read, a 500 becomes 503.

### 5.2 PR 2: the pages (by Sat 12 Dec)

- [ ] `profile.html` and `js/tutor-students.js` as in section 4, working with the team's system.
- [ ] The "Profile statistics" section of `user-service/README.md`: what it shows, where each number comes from, the
  skill levels, how it talks to grading-service (a sequence diagram), the design, and your tests.

**Extra: badges.** A `Badge` interface (`key()`, `name()`, `description()`, `isEarnedBy(ProfileStats)`) with at least
six small classes, for example First steps (1 attempt), First pass (1 lesson passed), High five (5 lessons passed),
Explorer (3 topics tried), Persistent (20 attempts) and Perfectionist (an average best score of 100 over at least 3
lessons). Add a `badges` list (`key`, `name`, `description`, `earned`) to `ProfileStats` and show them on the profile.
Adding a field is a contract change: add it to `docs/API.md` section 8 in the same pull request.

### 5.3 Your Postman collection

Collection **CodeCraft - Profile statistics**, exported to `user-service/postman/profile-statistics.postman_collection.json`. How to build it: `docs/DEVELOPMENT.md` section 4.

**Setup:** register a student and a tutor, and save their tokens and the student's `user.id`. The tutor creates the
test lesson below (`addLessonId`) and a second lesson with another topic (`otherLessonId`, topic `Conditions`, any
valid lesson that prints `even` for the input `4`).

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
| 1 | `GET users/me/stats` | the new student | 200: `lessonsPassed` 0, `attempts` 0, `skillLevel` `Newcomer`, `topics` empty |
| 2 | `POST submissions` | the student, the correct solution for `addLessonId` | 201, `PASSED` |
| 3 | `GET users/me/stats` | the student | `lessonsPassed` 1, `attempts` 1, `skillLevel` `Beginner`, a topic `Input and output` with `lessonsPassed` 1 |
| 4 | `POST submissions` | the student, `otherLessonId` with `public class Main { public static void main(String[] args) { System.out.println("odd"); } }` | 201, `FAILED` |
| 5 | `GET users/me/stats` | the student | `lessonsAttempted` 2, `lessonsPassed` 1, two topics, `averageBestScore` below 100 |
| 6 | `GET users/<student id>/stats` | the student, then the tutor | 403, then 200 with the same numbers |
| 7 | `GET users/999999/stats` | the tutor | 404 |
| 8 | `GET users/me/stats` | no token | 401 |

**By hand, as a note in the collection's description:** stop grading-service: request 1 gives 503 with a clear message,
and the Profile page shows it. Then start it again.

## 6. How to hand in your work

You make **two pull requests**: PR 1 with the statistics endpoints (5.1), and PR 2 with the pages (5.2). Each pull request has its own sub-issue on GitHub; write `Closes #<sub-issue>` in it. Name your
branches `member-8/<topic>`, for example `member-8/profile-stats`, and commit in small steps (for example
`git add user-service` and `git commit -m "Add the skill level for lessons passed"`). The full steps are in `docs/DEVELOPMENT.md` section 3.

## 7. Rules

The AI and repository rules are in `docs/DEVELOPMENT.md` section 5. In short: AI tools may help you plan, research,
review and think of tests, but never write, complete or fix your code; you change only the files you own; and the
contract in `docs/API.md` changes only by agreement, in the same pull request as the code.

## 8. Who you work with

- **Member 4** owns the user-service project. You use their `UserRepository`, `User`, exceptions and X-User header
  class, and add your own files next to them. Review their pull requests and ask before you need a change in their
  files; they review yours.
- **Member 3**'s `/internal/submissions/progress/{studentId}` gives you the numbers, and `GET /api/submissions` the
  recent submissions on the profile.
- **Member 2**'s `tutor.html` hosts your Students section; their `common.js` and `style.css` serve your pages.

## 9. Done when

- [ ] All your pull requests are merged, and **Build and test** is green on `main`.
- [ ] Your Postman collection passes twice in a row against the **team's** system (everything from `main`, started
  through the gateway).
- [ ] `profile.html` and the Students section work with the team's system.
- [ ] The "Profile statistics" section of `user-service/README.md` is written.
- [ ] Swagger UI shows each of your endpoints with a one-line summary (not for Eureka and the gateway).
- [ ] You can explain every line you wrote.

## 10. If you are stuck

See `docs/DEVELOPMENT.md` section 6.
