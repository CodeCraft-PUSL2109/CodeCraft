# Member 3 guide: Build the grading-service and the lesson page

| | |
|---|---|
| **Owner** | Member 3 (see the Team table in the README) |
| **Release** | 1 (Core MVP) |
| **You build** | `grading-service/`; in `api-gateway/src/main/resources/static/`: `lesson.html` and its script (for example `js/lesson.js`) |
| **Checkpoints** | Thu 3 Dec: set up done. Mon 7 Dec: PR 1 merged. Wed 9 Dec: PR 2 merged (Release 1 complete). Sat 12 Dec: PR 3 merged (Release 2). |

This guide has the detail of your part. GitHub tracks it as one issue with a sub-issue per pull request. The common
setup, the Git workflow, Postman and the AI rules are in [`docs/DEVELOPMENT.md`](../DEVELOPMENT.md). Your part must
follow the API contract exactly (paths, JSON field names, status codes), because other members build against it;
everything inside your part, its classes and how they work, is your own design. Where this guide repeats the
contract, [`docs/API.md`](../API.md) is the version that counts. Tasks marked **Extra** are optional: start them only
when your other pull requests are merged.

## 1. What you build

- **grading-service** (port 8082, its own database `grading_db`): the heart of CodeCraft. When a student presses
  **Submit**, it gets the lesson's tests and rules from lesson-service, sends the code to ide-service to compile it
  once and run every test, checks every output and every structure rule, saves the submission with a verdict and a
  score, and answers with every check. It also gives each student their history, tutors the class statistics, and
  three other services the marks they need (internal endpoints).
- **The lesson page** `lesson.html`: the theory, the examples, a code editor, a **Run** button (tries the code with the
  examples' inputs through ide-service) and a **Submit** button (grading), the results, and the student's own
  submissions for the lesson.

The proposal's main OOP idea lives here: an abstract grading interface with several grading strategies, chosen at run
time from each lesson's rules.

## 2. Set up (by Thu 3 Dec)

- [ ] Do the common setup in [`docs/DEVELOPMENT.md`](../DEVELOPMENT.md) section 1.
- [ ] Create `grading-service` with Spring Initializr. Open this link, check the settings, and press **GENERATE**:
  https://start.spring.io/#!type=maven-project&language=java&platformVersion=4.1.3&packaging=jar&jvmVersion=21&groupId=com.codecraft&artifactId=grading-service&name=grading-service&description=CodeCraft%20submission%20and%20grading%20service&packageName=com.codecraft.grading&dependencies=web,data-jpa,h2,validation,actuator,cloud-eureka

  | Setting | Value |
  |---|---|
  | Project, Language | Maven, Java |
  | Spring Boot | 4.1.3 (if it is not in the list any more, the newest 4.1.x) |
  | Group, Artifact, Name | `com.codecraft`, `grading-service`, `grading-service` |
  | Package name | `com.codecraft.grading` |
  | Packaging, Java | Jar, 21 |
  | Dependencies | Spring Web, Spring Data JPA, H2 Database, Validation, Spring Boot Actuator, Eureka Discovery Client |

  Unzip it into `C:\projects\codecraft\` so that you get `C:\projects\codecraft\grading-service\pom.xml`. You may
  delete `HELP.md`. Rename `src/main/resources/application.properties` to `application.yml` (this guide uses YAML).
- [ ] Add Swagger UI to the `<dependencies>` of `grading-service/pom.xml`:

  ```xml
  <dependency>
      <groupId>org.springdoc</groupId>
      <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
      <version>3.1.1</version>
  </dependency>
  ```

- [ ] Open the folder `C:\projects\codecraft` in IntelliJ (**File > Open**, choose the folder). Right-click
  `grading-service/pom.xml` and choose **Add as Maven Project**. Then run the `...Application` class with the green arrow next to
  `main`: it should start (it may warn that Eureka is not reachable until a discovery server runs).
- [ ] Make your branch, commit, push and open a **draft** pull request (`docs/DEVELOPMENT.md` section 3), so that
  the team can follow your progress. Push to it on every day you work.

**Your service's Swagger UI:** http://localhost:8082/swagger-ui.html

**What yours works with:** Member 2's lesson-service (the tests and rules of a lesson) and Member 1's ide-service (compiling and running), both due in the first week. The daily setup is in `docs/DEVELOPMENT.md` section 2.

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

### 3.2 What you build: grading-service (`docs/API.md` section 7)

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

### 3.3 What you call

| Service (owner) | Endpoint | What you need from the answer |
|---|---|---|
| lesson-service (Member 2) | `GET /internal/lessons/{id}/grading` | `GradingSpec`: `lessonId`, `title`, `topic`, `outputMatch`, `testCases` (`input`, `expectedOutput`, `hidden`), `structureRules` (`kind`, `pattern`, `message`). 404 when the lesson does not exist. |
| ide-service (Member 1) | `POST /ide/execute` with `{"language": "java", "sourceCode": ..., "inputs": [every test's input]}` | `compiled`, `compileOutput`, `runner`, and per run `index`, `status`, `stdout`, `stderr`, `message` |

The full answers are in `docs/API.md` sections 5 and 6. Your page also calls `GET /api/lessons/{id}` (the
`LessonView`) and `POST /api/ide/execute` for **Run**.

### 3.4 The lesson page's contract (`docs/API.md` section 11)

`lesson.html` contains an empty `<div id="hint-card"></div>`, loads `css/hints.css`, and after its own script loads
`js/hints.js` (Member 6). Your script sets `window.lessonPage = { lessonId, getCode, lastSubmissionId }` and updates
`lastSubmissionId` after every Submit. Use the `common.js` functions (Member 2) for API calls and the menu.

## 4. How to build it

Settings: `server.port` 8082; `spring.application.name` `grading-service`; the Eureka block; an H2 file database
`jdbc:h2:file:./data/grading_db`; `ddl-auto` `update`; `open-in-view` `false`; actuator `health`.

| Layer | Suggested classes | Job |
|---|---|---|
| controller | `SubmissionController`, `InternalSubmissionController` | HTTP only; reads the X-User headers |
| service | `SubmissionService`, `ProgressCalculator` | the Submit workflow, history, statistics, scores and progress |
| grading | `GradingStrategy` (interface), `OutputMatchStrategy`, `CodeStructureStrategy`, `Grader`; `OutputComparator` (interface) with `ExactComparator`, `IgnoreCaseComparator`, `IgnoreWhitespaceComparator` | grading, with the Strategy pattern |
| client | `LessonClient`, `IdeClient` (interfaces) with REST implementations | calling the other two services; 503 when they fail |
| repository | `SubmissionRepository extends JpaRepository<Submission, Long>` | the database |
| model | `BaseEntity`, `Submission`, its checks (an `@ElementCollection` of an `@Embeddable`, or an entity: your choice), enums `Verdict`, `CheckKind` | the data |
| dto, exception | the records of the contract; `ApiException` and subclasses, `@RestControllerAdvice` | |

- **The Strategy pattern.** `GradingStrategy` has methods such as `appliesTo(spec)`, `needsExecution()` and
  `evaluate(context)`. Spring gives `Grader` a `List<GradingStrategy>` of every implementation; `Grader` uses the
  ones that apply, calls ide-service once if any of them needs the program's output, and adds up the checks. A new
  kind of check is a new class; `Grader` never changes. In the same way the lesson's `outputMatch` chooses an
  `OutputComparator`.
- **No transaction while waiting for another service.** `submit` calls two services, which can take seconds; only
  the final `save` touches the database.
- **Timeouts.** lesson-service: a few seconds. ide-service: 75 seconds (grading runs every test; the gateway waits 90).
  Configure them on your `RestClient` request factory or your Feign client.
- **Structure rules.** Remove comments (`//` and `/* */`) and the text inside string and char literals before
  matching, so `// for` in a comment is not a loop. A badly written regular expression could run for ever on some
  code: limit how long a rule may run (one way is to wrap the text in a `CharSequence` that throws when a deadline has
  passed), and let a broken rule pass with a message.

## 5. Your tasks

### 5.1 PR 1: Submit, history and the internal endpoints (by Mon 7 Dec)

Three members (5, 6 and 8) need your internal endpoints, so they are in PR 1.

- [ ] `POST /submissions`, `GET /submissions`, `GET /submissions/{id}` and the three `/internal/submissions/...`
  endpoints, with validation and the error JSON. Swagger summaries.
- [ ] Unit tests (JUnit 5, Mockito for the clients and the repository):
  - each comparator: `5\r\n` equals `5`; trailing spaces and blank lines at the end do not matter for `EXACT`;
    capitals only for `IGNORE_CASE`; `1 2` equals `1\n2` for `IGNORE_WHITESPACE`;
  - the structure strategy: a `for` inside a comment or a string does not count; `REQUIRED` and `FORBIDDEN`; a broken
    pattern passes with a message;
  - `Grader`: all checks pass gives `PASSED` and 100; 2 of 3 gives `FAILED` and 67; not compiled gives
    `COMPILE_ERROR` and 0; hidden tests have no input, expected or actual output;
  - `SubmissionService`: lesson-service down and ide-service down each give 503 and save nothing; a student cannot
    open another student's submission (403);
  - `ProgressCalculator`: best scores per lesson, lessons passed, topics, and a student with no submissions.
- [ ] Postman collection (below), written from the contract, passing against your service.

### 5.2 PR 2: the lesson page (by Wed 9 Dec: this completes Release 1)

- [ ] `lesson.html`: the lesson (theory, examples, requirements, how many hidden tests), a code editor (a `<textarea>`
  is enough; keep the student's draft in `localStorage` per lesson), **Run** (`POST /api/ide/execute` with the
  examples' inputs; show each output next to the expected one), **Submit** (needs a login; show the verdict, the score
  and every check, with hidden tests marked as hidden), and "Your submissions" for this lesson. Show errors in the
  page. Set `window.lessonPage` and keep the hint card placeholder for Member 6.
- [ ] `grading-service/README.md`: what it does, how to run it on its own, the endpoints, how it talks to
  lesson-service and ide-service (a sequence diagram of a Submit), the data, the design (a class diagram of the
  strategies and which OOP principle each class shows), the tests, and known limitations.

### 5.3 PR 3: class statistics (by Sat 12 Dec: Release 2)

- [ ] `GET /submissions/stats` (tutors) and its tests. Tell Member 2 when it is merged: their tutor page shows it.
- [ ] Postman request 12 (below), and the statistics in your README.

**Extra: a better editor.** **Ctrl+Enter** runs, **Ctrl+Shift+Enter** submits, the **Tab** key inserts four spaces in
the editor instead of leaving it, and in a compile error each `Main.java:<line>` is a button that puts the cursor on
that line.

### 5.4 Your Postman collection

Collection **CodeCraft - Grading**, exported to `grading-service/postman/grading-service.postman_collection.json`. How to build it: `docs/DEVELOPMENT.md` section 4.

**Setup requests:** register student A, student B and a tutor, and save their tokens and A's `user.id`. Then create
the test lessons.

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

Make a second lesson, `reverseLessonId`, with one visible test (input `abc`, expected output `cba`) and two rules:
`{"kind": "REQUIRED", "pattern": "for|while", "message": "Use a loop"}` and
`{"kind": "FORBIDDEN", "pattern": "reverse\\s*\\(", "message": "Do not use reverse()"}` (in JSON every `\` is
written `\\`).

| # | Request (all `{{baseUrl}}/submissions...`) | Who and body | Check |
|---|---|---|---|
| 1 | `POST` | A, the correct solution | 201, `verdict` `PASSED`, `score` 100, `studentId` is A's id; save `id` as `passedId` |
| 2 | `POST` | A, the wrong solution | 201, `FAILED`, `score` 33; the hidden test's `input` is null |
| 3 | `POST` | A, the broken solution | 201, `COMPILE_ERROR`, `score` 0, `compileOutput` contains `Main.java` |
| 4 | `POST` | A, `public class Main { public static void main(String[] args) { while (true) { } } }` | 201, `FAILED`, a check's `message` contains `Time limit` |
| 5 | `POST` | no token | 401 |
| 6 | `POST` | A, `"sourceCode": ""` | 400, `fieldErrors.sourceCode` exists |
| 7 | `POST` | A, `"lessonId": 999999` | 404 |
| 8 | `POST` | A, `reverseLessonId` with `import java.util.Scanner; public class Main { public static void main(String[] args) { String text = new Scanner(System.in).nextLine(); System.out.println(new StringBuilder(text).reverse()); } }` | the test passes, both rule checks fail |
| 9 | `GET ?lessonId={{addLessonId}}` | A | only A's submissions, newest first |
| 10 | `GET ?studentId=<B's id>` | A | still only A's (a student always gets their own) |
| 11 | `GET /{{passedId}}` | B, then the tutor | 403, then 200 with `sourceCode` |
| 12 | `GET /stats` | A, then the tutor | 403, then 200 with an entry for `addLessonId` |

**By hand, as a note in the collection's description:** stop ide-service, send request 1 (503 with a clear message,
and request 9 shows no new submission), then start it again.

## 6. How to hand in your work

You make **three pull requests**: PR 1 with Submit, history and the internal endpoints (5.1, by Mon 7 Dec), PR 2 with the lesson page and the documentation (5.2, by Wed 9 Dec), and PR 3 with the class statistics (5.3, by Sat 12 Dec). Each pull request has its own sub-issue on GitHub; write `Closes #<sub-issue>` in it. Name your
branches `member-3/<topic>`, for example `member-3/grading-service`, and commit in small steps (for example
`git add grading-service` and `git commit -m "Add the output match grading strategy"`). The full steps are in `docs/DEVELOPMENT.md` section 3.

## 7. Rules

The AI and repository rules are in `docs/DEVELOPMENT.md` section 5. In short: AI tools may help you plan, research,
review and think of tests, but never write, complete or fix your code; you change only the files you own; and the
contract in `docs/API.md` changes only by agreement, in the same pull request as the code.

## 8. Who you work with

- **Member 2**: you read their `GradingSpec` and `LessonView`, and your page uses their `common.js` and `style.css`.
- **Member 1**: you call their `POST /ide/execute` for every Submit.
- **Members 5 and 7** (leaderboard) use your `/internal/submissions/scores`, **Member 8** (profile) your
  `/internal/submissions/progress/{studentId}`, and **Member 6** (AI tutor) your
  `/internal/submissions/{id}/feedback` and your check messages. Change none of them without asking.
- **Member 6** adds the hint card to your `lesson.html` through `js/hints.js` and `window.lessonPage`.

## 9. Done when

- [ ] All your pull requests are merged, and **Build and test** is green on `main`.
- [ ] Your Postman collection passes twice in a row against the **team's** system (everything from `main`, started
  through the gateway).
- [ ] A Submit works end to end with the team's lesson-service and ide-service.
- [ ] `lesson.html` runs, submits and shows results with the team's system.
- [ ] `grading-service/README.md` is written.
- [ ] Swagger UI shows each of your endpoints with a one-line summary (not for Eureka and the gateway).
- [ ] You can explain every line you wrote.

## 10. If you are stuck

See `docs/DEVELOPMENT.md` section 6.
