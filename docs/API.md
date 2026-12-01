# CodeCraft API contract

Every service must answer exactly as written here (paths, JSON fields, status codes), so the parts fit together.
How you build it inside is up to you. To change something, agree with the members who use it first.

## 1. Services, ports and names
| Service | Port | `spring.application.name` | Its own data | Built by |
|---|---|---|---|---|
| Eureka discovery server | 8761 | `discovery-server` | none | Member 1 |
| api-gateway (and the web pages) | 8080 | `api-gateway` | none | Member 1 (pages: section 11) |
| lesson-service | 8081 | `lesson-service` | lessons with their test cases and rules | Member 2 |
| grading-service | 8082 | `grading-service` | submissions with their checks | Member 3 |
| ide-service | 8083 | `ide-service` | none, on purpose: it runs untrusted code | Member 1 |
| user-service | 8084 | `user-service` | user accounts | Members 4 and 8 |
| leaderboard-service | 8085 | `leaderboard-service` | leaderboard snapshots | Members 5 and 7 |
| ai-tutor-service | 8086 | `ai-tutor-service` | hint history | Member 6 |

Every service: Java 21, Spring Boot 4.1.x, group `com.codecraft`, package `com.codecraft.<short name>` (for example
`com.codecraft.lesson`), its own folder in the repository root with its own `pom.xml`.

## 2. Rules for every service

### Paths

A service's paths start with its own word: `/lessons`, `/submissions`, `/ide`, `/auth` and `/users`, `/leaderboard`,
`/hints`. The gateway adds `/api` in front: the browser calls `/api/lessons/3`, the gateway sends `/lessons/3` to
lesson-service. Paths that start with `/internal/` are only for other services: the gateway has no route for them.

### Eureka settings

Every service registers with Eureka under the name in the table above and finds the others by that name, never by a
fixed address. Every service's `application.yml` has this block, exactly, so that every service
finds every other:

```yaml
eureka:
  client:
    service-url:
      defaultZone: ${EUREKA_URL:http://localhost:8761/eureka/}
  instance:
    hostname: ${EUREKA_INSTANCE_HOSTNAME:localhost}
```

(On your PC the defaults are used. The variables are there so the addresses can be changed without code changes.)

### JSON

Field names exactly as shown (camelCase). Times are `Instant` values, which Spring writes like
`"2026-12-03T10:15:30Z"`. Enum values are upper-case strings such as `"BEGINNER"`. A field that has no value is
`null`, not missing.

### Who is calling: the X-User headers

The gateway checks the login token and passes the user on in three headers:

| Header | Example | Meaning |
|---|---|---|
| `X-User-Id` | `7` | the user's id (digits only) |
| `X-User-Name` | `alice` | the username |
| `X-User-Role` | `STUDENT` | `STUDENT` or `TUTOR` |

No `X-User-Id` header means "not logged in". Services trust these headers and never read the token (the gateway
removes any X-User header that a browser sends). To test a service on its own port in Postman or Swagger, type the
headers yourself.

### Errors

Every error answer has this body. `fieldErrors` lists each invalid field (field name: problem) for validation errors;
otherwise it is `null`. `message` is a sentence that a web page can show as it is.

```json
{
  "timestamp": "2026-12-03T10:15:30Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Some fields are not valid.",
  "path": "/lessons",
  "fieldErrors": { "title": "Title is required" }
}
```

| Status | When |
|---|---|
| 400 Bad Request | invalid input: a validation annotation failed, the JSON cannot be read, a parameter has the wrong type, or a business rule says no |
| 401 Unauthorized | the endpoint needs a login and there is no `X-User-Id` |
| 403 Forbidden | logged in, but not allowed (for example a student calls a tutor endpoint) |
| 404 Not Found | nothing with that id exists |
| 409 Conflict | it already exists (user-service: username or email taken) |
| 503 Service Unavailable | another service that this one needs did not answer in time; nothing was saved |

A service never answers 500 with a stack trace: unexpected errors are caught by its `@RestControllerAdvice`.

### Calling another service

Use the other service's name, for example `http://lesson-service/internal/lessons/3/grading`, with a `@LoadBalanced`
`RestClient.Builder`, or an OpenFeign client `@FeignClient(name = "lesson-service")`. Both ask Eureka where the service
runs. Set a timeout. When the other service is down, too slow or answers 5xx, answer 503 with a clear message.

### Swagger

Every service except Eureka and the gateway shows its endpoints in Swagger UI at
`http://localhost:<port>/swagger-ui.html` (springdoc), with a one-line summary per endpoint.

## 3. Login tokens

- user-service creates the tokens (sign-up and log in); api-gateway checks them. No other service touches them.
- Format: a JSON Web Token (JWT) signed with **HS256** (HMAC-SHA256) and the shared secret `JWT_SECRET`, which must be
  at least 32 characters. Default for running on your own PC, in both services:
  `codecraft-local-development-secret-change-me`. To use your own, set the `JWT_SECRET` environment variable in both.
- The token's payload:

  ```json
  { "sub": "7", "name": "alice", "role": "STUDENT", "iat": 1796088440, "exp": 1796131640 }
  ```

  `sub` is the user's id as text, `name` the username (lower case), `role` is `STUDENT` or `TUTOR`, and `iat` and
  `exp` are seconds since 1 January 1970. A token is valid for 12 hours (setting `TOKEN_HOURS`).
- With the jjwt library, always sign with `Jwts.SIG.HS256` explicitly. Without it, jjwt picks HS384 or HS512 for a
  long secret, and the gateway refuses the token.
- The browser sends it in the header `Authorization: Bearer <token>`.

## 4. api-gateway (Member 1)

| Browser path | Goes to | Path at the service |
|---|---|---|
| `/api/lessons` and everything under it | `lb://lesson-service` | `/lessons...` |
| `/api/submissions` and everything under it | `lb://grading-service` | `/submissions...` |
| `/api/ide` and everything under it | `lb://ide-service` | `/ide...` |
| `/api/auth...` and `/api/users...` | `lb://user-service` | `/auth...` and `/users...` |
| `/api/leaderboard` and everything under it | `lb://leaderboard-service` | `/leaderboard...` |
| `/api/hints` and everything under it | `lb://ai-tutor-service` | `/hints...` |
| anything else | the web pages in `src/main/resources/static/` | |

- Each route removes the first path part (`StripPrefix=1`). `lb://name` means "ask Eureka where `name` runs".
- Nothing is routed to `/internal/...`: from outside, those paths give 404.
- Timeouts: 3 seconds to connect, 90 seconds for the answer (grading runs every test).
- **Filter 1, request id and log (runs first).** If the request has an `X-Request-Id` header of 8 to 64 letters,
  digits or `-`, keep it; otherwise make a new id (for example the first 8 characters of a random UUID). Send it on to
  the service and back to the browser in `X-Request-Id`. When the answer is complete, write one log line with the id,
  method, path, status and milliseconds, for example `[a1b2c3d4] POST /api/submissions -> 201 (1830 ms)`. Never log
  request bodies (they contain students' code) or tokens.
- **Filter 2, login check (runs second).** Remove any `X-User-Id`, `X-User-Name` and `X-User-Role` header that came
  from outside. If there is an `Authorization` header: it must be `Bearer <token>` and the token must be valid
  (signature, not expired, `sub` digits only, `name` 3 to 30 of `a-z 0-9 . _ -`, `role` `STUDENT` or `TUTOR`).
  Valid: add the three X-User headers and remove `Authorization`. Not valid: answer 401 at once, with the usual error
  JSON and the message `Your login has expired. Please log in again.` No `Authorization` header: pass the request on
  without X-User headers (each service decides what it allows without a login).

## 5. ide-service (Member 1)

| Method and path | Who may call it | Answers |
|---|---|---|
| `POST /ide/execute` | everyone (the editor's **Run** button) and grading-service | 200 `ExecutionResponse`; 400 invalid request; 503 runner busy |
| `GET /ide/info` | everyone | 200 `RunnerInfo` |

Request body of `POST /ide/execute`:

```json
{ "language": "java", "sourceCode": "public class Main { ... }", "inputs": ["2 3", ""] }
```

- `language`: optional. Only `java` (any capitals) is allowed; anything else gives 400.
- `sourceCode`: required, at most 50000 characters. The class with `main` must be called `Main`.
- `inputs`: optional, at most 20, each at most 10000 characters. Each one is what the program reads from `System.in`
  in one run. Missing or empty means one run without input.

Answer, `ExecutionResponse`:

```json
{
  "language": "java",
  "runner": "local",
  "compiled": true,
  "compileOutput": null,
  "runs": [
    { "index": 0, "status": "OK", "stdout": "5\n", "stderr": "", "exitCode": 0, "timeMs": 118, "message": null },
    { "index": 1, "status": "RUNTIME_ERROR", "stdout": "", "stderr": "Exception in thread \"main\" java.util.NoSuchElementException\n\tat ...", "exitCode": 1, "timeMs": 95, "message": "Your program stopped with an error (exit code 1). See stderr." }
  ]
}
```

- The code is compiled **once**, then run once per input, in order (`index` 0, 1, 2, ...).
- If it does not compile: `compiled` is `false`, `compileOutput` has the compiler's messages (for example
  `Main.java:3: error: ';' expected`), and every run has `status` `NOT_RUN`.
- `status` is `OK` (finished with exit code 0), `RUNTIME_ERROR` (an exception or another exit code; `stderr` has the
  details), `TIME_LIMIT_EXCEEDED` (stopped after 5 seconds), `OUTPUT_LIMIT_EXCEEDED` (stopped after printing 64000
  characters) or `NOT_RUN`. `exitCode` is `null` when the program was stopped.
- `message` is a short sentence for people, `null` for `OK`.
- `runner` names the runner that ran it: `local` or `judge0`.
- At most 2 programs run at the same time. A request that waited 20 seconds for its turn gets 503 with the message
  `The code runner is busy. Please try again in a moment.`

`GET /ide/info` answers `{ "runner": "local", "language": "java", "javaVersion": "21.0.9", "timeLimitSeconds": 5,
"maxInputs": 20 }`.

## 6. lesson-service (Member 2)

| Method and path | Who may call it | Answers |
|---|---|---|
| `GET /lessons?topic=&difficulty=&q=` | everyone | 200 list of `LessonSummary`; 400 for an unknown difficulty |
| `GET /lessons/topics` | everyone | 200 list of topic names |
| `GET /lessons/tutor-check` | tutors | 204; 401 not logged in; 403 a student |
| `GET /lessons/{id}` | everyone | 200 `LessonView`; 404 |
| `GET /lessons/{id}/full` | tutors | 200 `LessonDetail`; 401; 403; 404 |
| `POST /lessons` | tutors | 201 `LessonDetail`; 400; 401; 403 |
| `PUT /lessons/{id}` | tutors | 200 `LessonDetail`; 400; 401; 403; 404 |
| `DELETE /lessons/{id}` | tutors | 204; 401; 403; 404 |
| `GET /internal/lessons/{id}/grading` | grading-service | 200 `GradingSpec`; 404 |

**Search.** All three parameters are optional and are combined: `topic` equal to the lesson's topic (ignoring
capitals), `difficulty` one of `BEGINNER`, `INTERMEDIATE`, `ADVANCED`, and `q` a text found in the title, topic or
theory (ignoring capitals). The list is sorted by id. `GET /lessons/topics` lists every topic once, sorted A to Z
(ignoring capitals).

**Tutor endpoints.** 401 when `X-User-Id` or `X-User-Role` is missing, 403 when the role is not `TUTOR`.

`LessonSummary`:

```json
{ "id": 2, "title": "Add two numbers", "topic": "Input and output", "difficulty": "BEGINNER" }
```

`LessonView` is what a student may see. `examples` are the visible test cases; hidden test cases are only counted;
`requirements` are the messages of the structure rules (never their patterns):

```json
{
  "id": 2,
  "title": "Add two numbers",
  "topic": "Input and output",
  "difficulty": "BEGINNER",
  "theory": "Read two whole numbers and print their sum.",
  "starterCode": "import java.util.Scanner;\n\npublic class Main {\n    public static void main(String[] args) {\n    }\n}",
  "outputMatch": "EXACT",
  "examples": [ { "input": "2 3", "expectedOutput": "5" } ],
  "hiddenTestCount": 1,
  "requirements": [ "Read the input with a Scanner" ]
}
```

Body of `POST` and `PUT` (`LessonRequest`). `PUT` replaces everything, including all test cases and rules:

```json
{
  "title": "Add two numbers",
  "topic": "Input and output",
  "difficulty": "BEGINNER",
  "theory": "Read two whole numbers and print their sum.",
  "starterCode": "import java.util.Scanner;\n\npublic class Main {\n    public static void main(String[] args) {\n    }\n}",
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

| Field | Rule (400 with `fieldErrors` when broken) |
|---|---|
| `title` | required, at most 120 characters |
| `topic` | required, at most 40 characters |
| `difficulty` | required: `BEGINNER`, `INTERMEDIATE` or `ADVANCED` |
| `theory` | required, at most 20000 characters |
| `starterCode` | required, at most 20000 characters |
| `outputMatch` | required: `EXACT`, `IGNORE_CASE` or `IGNORE_WHITESPACE` (grading-service explains them) |
| `testCases` | 1 to 20; each `expectedOutput` required (at most 10000 characters), `input` at most 10000 (may be empty), `hidden` true or false |
| `structureRules` | optional, at most 10; each `kind` `REQUIRED` or `FORBIDDEN`, `pattern` (a Java regular expression) and `message`, 1 to 200 characters each |

Business rules (400 with a `message`): at least one test case must be visible (students see it as an example); the
starter code must contain `class Main`; every `pattern` must be a valid regular expression.

`LessonDetail` (answer of `POST`, `PUT` and `GET /lessons/{id}/full`) has every field of the request, with all test
cases and rules, plus `id`, `createdAt` and `updatedAt`.

`GradingSpec` (`GET /internal/lessons/{id}/grading`) has everything grading-service needs, hidden tests included:

```json
{
  "lessonId": 2,
  "title": "Add two numbers",
  "topic": "Input and output",
  "outputMatch": "EXACT",
  "testCases": [
    { "input": "2 3", "expectedOutput": "5", "hidden": false },
    { "input": "-4 10", "expectedOutput": "6", "hidden": true }
  ],
  "structureRules": [ { "kind": "REQUIRED", "pattern": "Scanner", "message": "Read the input with a Scanner" } ]
}
```

## 7. grading-service (Member 3)

| Method and path | Who may call it | Answers |
|---|---|---|
| `POST /submissions` | logged in | 201 `SubmissionResult`; 400; 401; 404 lesson not found; 503 lesson-service or ide-service down (nothing is saved) |
| `GET /submissions?lessonId=&studentId=` | logged in | 200 list of `SubmissionSummary`, newest first |
| `GET /submissions/stats` | tutors | 200 list of `LessonStat`; 401; 403 |
| `GET /submissions/{id}` | the student who sent it, or a tutor | 200 `SubmissionResult`; 401; 403 another student's; 404 |
| `GET /internal/submissions/scores` | leaderboard-service | 200 list of `StudentScore` |
| `GET /internal/submissions/progress/{studentId}` | user-service | 200 `StudentProgress` |
| `GET /internal/submissions/{id}/feedback?studentId=` | ai-tutor-service | 200 `SubmissionResult`; 404 when it does not exist or is another student's |

The student is always the caller: `studentId` is the `X-User-Id` as text (for example `"7"`), never a field of the
request body. In `GET /submissions` a student always gets their own list (a `studentId` parameter is ignored); a
tutor may pass `studentId` to see a student's list. `lessonId` limits the list to one lesson.

Body of `POST /submissions`: `{ "lessonId": 2, "sourceCode": "..." }`. `lessonId` is required and at least 1;
`sourceCode` is required, at most 50000 characters.

**How a Submit is graded**

1. Get the lesson's `GradingSpec` from lesson-service. Lesson not found: 404 `Lesson 2 was not found.` lesson-service
   down: 503.
2. Send the code and **every** test's input to ide-service in **one** `POST /ide/execute` (wait at most 75 seconds).
   ide-service down or too slow: 503.
3. One check per test case, in order. Labels: `Test 1`, `Test 2`, ... for visible tests and `Hidden test 1`, ... for
   hidden ones. A test passes when its run is `OK` and the output matches the expected output, using the lesson's
   `outputMatch`:
   - `EXACT`: equal after turning `\r\n` into `\n`, removing spaces at the end of each line and removing empty lines
     at the end;
   - `IGNORE_CASE`: like `EXACT`, but capitals do not matter;
   - `IGNORE_WHITESPACE`: the same words in the same order; spaces and line breaks do not matter.
4. One check per structure rule; its label is the rule's message. First remove comments and the text inside string
   and char literals from the code. `REQUIRED` passes when the pattern is found, `FORBIDDEN` when it is not found. A
   rule whose pattern is broken (or runs too long) passes, with a message saying it was skipped.
5. `verdict` is `COMPILE_ERROR` when the code did not compile, `PASSED` when every check passed, otherwise `FAILED`.
   `score` = round(100 x passed checks / all checks), and 0 for `COMPILE_ERROR`.
6. Save the submission and answer 201. If step 1 or 2 failed, nothing is saved.

A failed check's `message` says why. ai-tutor-service reads it, so keep these words in it: `Time limit` for a
time-out, `Runtime error:` followed by the exception (for example
`Runtime error: java.lang.ArithmeticException: / by zero`) for a visible test that crashed, `Wrong output.`, and
`Not run: your code did not compile.` A passed check's `message` is `null`.

`SubmissionResult`. Tests come first, then rules. A hidden test never shows its input, expected or actual output:

```json
{
  "id": 15,
  "studentId": "7",
  "lessonId": 2,
  "lessonTitle": "Add two numbers",
  "verdict": "FAILED",
  "score": 67,
  "passedChecks": 2,
  "totalChecks": 3,
  "compileOutput": null,
  "runner": "local",
  "checks": [
    { "kind": "TEST", "label": "Test 1", "passed": true, "hidden": false, "input": "2 3", "expected": "5", "actual": "5\n", "message": null },
    { "kind": "TEST", "label": "Hidden test 1", "passed": false, "hidden": true, "input": null, "expected": null, "actual": null, "message": "Wrong output." },
    { "kind": "STRUCTURE", "label": "Read the input with a Scanner", "passed": true, "hidden": false, "input": null, "expected": null, "actual": null, "message": null }
  ],
  "sourceCode": "import java.util.Scanner; ...",
  "submittedAt": "2026-12-03T10:15:30Z"
}
```

`SubmissionSummary`: `{ "id": 15, "lessonId": 2, "lessonTitle": "Add two numbers", "verdict": "FAILED", "score": 67,
"submittedAt": "2026-12-03T10:15:30Z" }`

`LessonStat`, one per lesson that has at least one submission, sorted by `lessonId`:
`{ "lessonId": 2, "lessonTitle": "Add two numbers", "attempts": 31, "students": 12, "studentsPassed": 9,
"passRate": 75 }`. `students` counts different students, `studentsPassed` those with at least one `PASSED`, and
`passRate` = round(100 x studentsPassed / students).

`StudentScore`, one per student who submitted anything:

```json
{ "studentId": "7", "lessonsAttempted": 3, "lessonsPassed": 2, "attempts": 5, "passedAttempts": 2, "totalBestScore": 267, "lastSubmissionAt": "2026-12-03T10:15:30Z" }
```

`lessonsAttempted` = different lessons submitted; `lessonsPassed` = different lessons with at least one `PASSED`;
`attempts` = all submissions; `passedAttempts` = submissions that `PASSED`; `totalBestScore` = the best score of each
lesson, added up; `lastSubmissionAt` = the newest submission.

`StudentProgress` has the same numbers for one student (without `passedAttempts`) plus one entry per topic, sorted
A to Z. A student with no submissions gets zeros, `lastSubmissionAt` `null` and an empty `topics` list:

```json
{
  "studentId": "7", "lessonsAttempted": 3, "lessonsPassed": 2, "attempts": 5, "totalBestScore": 267,
  "lastSubmissionAt": "2026-12-03T10:15:30Z",
  "topics": [ { "topic": "Input and output", "lessonsAttempted": 2, "lessonsPassed": 2, "averageBestScore": 100 } ]
}
```

A topic's `averageBestScore` = round(average of the best scores of its lessons). The topic is the one saved with the
submission; lessons without a topic count as `Other`.

## 8. user-service (Members 4 and 8)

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

## 9. leaderboard-service (Members 5 and 7)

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

## 10. ai-tutor-service (Member 6)

| Method and path | Who may call it | Answers |
|---|---|---|
| `POST /hints` | logged in | 200 `HintResponse`; 400; 401; 404 lesson or submission not found; 503 lesson-service (or grading-service, when `submissionId` is given) down |
| `GET /hints/history?lessonId=` | logged in | 200 list of `HintRecord`: the caller's own hints for that lesson, newest first, at most 20; 400 without `lessonId`; 401 |

Body of `POST /hints` (`HintRequest`):

```json
{ "lessonId": 2, "sourceCode": "...", "submissionId": 15, "question": "Why does my loop never stop?" }
```

`lessonId` required, at least 1; `sourceCode` required, at most 50000 characters; `submissionId` optional (the
student's latest Submit, so the hint can use its result), at least 1; `question` optional, at most 300 characters.

Answer, `HintResponse`:

```json
{
  "hint": "Look at line 5: ...",
  "source": "rules",
  "model": null,
  "aiHintsLeft": 0,
  "notice": "AI hints are switched off (no API key), so this hint comes from CodeCraft's built-in checks.",
  "createdAt": "2026-12-03T10:15:30Z"
}
```

- `source` is `claude` for an AI hint (then `model` is the AI model's name) or `rules` for a built-in hint (`model`
  `null`). `notice` says why a built-in hint was given instead of an AI one, otherwise `null`. `aiHintsLeft` = AI
  hints the student has left this hour (0 when AI is switched off).
- The lesson comes from lesson-service's public `GET /lessons/{id}` (`LessonView`), so hidden tests never reach the AI.
- With `submissionId`: the result comes from grading-service's
  `GET /internal/submissions/{id}/feedback?studentId=<X-User-Id>` (404 when it is not the caller's). A submission of
  another lesson gives 400. If the code was changed since that Submit, the result is ignored.
- AI hints only when an API key is set (`ANTHROPIC_API_KEY`), and at most `AI_HINTS_PER_HOUR` (default 20) per student
  per hour. Otherwise, or when the AI fails or its answer gives the solution away, the hint comes from the built-in
  rules. A hint never contains a whole program or a code block longer than 3 lines.
- Every hint given is saved in the service's own database (new in our version). `HintRecord`:
  `{ "id": 41, "lessonId": 2, "hint": "...", "source": "rules", "createdAt": "2026-12-03T10:15:30Z" }`

## 11. Web pages

| File in `api-gateway/src/main/resources/static/` | What it is | Built by |
|---|---|---|
| `index.html` | Home page: the lesson list with search and filters | Member 2 |
| `lesson.html?id=2` | One lesson: theory, examples, code editor, Run, Submit, results, own submissions | Member 3 |
| `js/hints.js`, `css/hints.css` | The hint card on `lesson.html` | Member 6 |
| `login.html`, `register.html`, `css/auth.css` | Log in and sign up | Member 4 |
| `profile.html` | Own statistics, skill progress, account details and password | Member 8 |
| `leaderboard.html` | The rankings | Member 7 |
| `snapshots.html` | Saved leaderboards | Member 5 |
| `tutor.html` | Tutors: lesson editor and class progress | Member 2 |
| `js/tutor-students.js` | Tutors: the Students section of `tutor.html` | Member 8 |
| `js/common.js`, `css/style.css` | Shared by every page | Member 2 |

1. Pages call the API with paths that start with `/api/`. The pages and the API come from the same server (the
   gateway), so no CORS settings are needed.
2. After log in or sign-up the page stores the whole answer (`{ token, expiresAt, user }`) in `localStorage` under the
   key `codecraft.auth`. While logged in, every API call sends `Authorization: Bearer <token>`. When an API call
   answers 401, the page sends the user to `login.html?next=<the current page>`.
3. Every page loads `<script src="js/common.js"></script>` before its own script and links `css/style.css`.
   `js/common.js` (Member 2, first version merged by Mon 7 Dec) gives every page these functions:

| Function | What it does |
|---|---|
| `api(path, options)` | `fetch` with the token added. Sends `options.body` as JSON and returns the answer's JSON (`null` for 204). For an error answer it throws an `Error` whose `message` is the server's `message`, with `status` and `fieldErrors` added. |
| `getAuth()`, `setAuth(auth)` | Read or store the `codecraft.auth` value; `setAuth(null)` removes it |
| `getUser()` | The logged-in user (`auth.user`), or `null` |
| `isTutor()` | `true` when the logged-in user is a tutor |
| `logout()` | Forget the login and go to the home page |
| `esc(text)` | Escape text for HTML. Use it for everything that came from the API or from a user. |
| `formatTime(iso)` | Show a time such as `2026-12-03T10:15:30Z` as local date and time |
| `showError(element, error)` | Show an error's message, and its field errors, in an element |
| `renderNav(active)` | Draw the top menu: Lessons, Leaderboard, Profile (when logged in), Tutor (tutors only), and Log in / Sign up or Log out. `active` is the current item, for example `'lessons'`. |

4. `lesson.html` (Member 3) contains an empty `<div id="hint-card"></div>`, loads `css/hints.css` and, after its own
   script, `js/hints.js`. Its script sets `window.lessonPage = { lessonId, getCode, lastSubmissionId }`: the lesson's
   id, a function that returns the code in the editor, and the id of the latest Submit on the page (or `null`).
   `js/hints.js` (Member 6) uses them.
5. `tutor.html` (Member 2) contains an empty `<section id="students"></section>` and loads `js/tutor-students.js`
   (Member 8).
6. `leaderboard.html` (Member 7) links to `snapshots.html` (Member 5).
