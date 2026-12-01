# Member 2 guide: Build the lesson-service, the shared page helpers and the lesson list and tutor pages

| | |
|---|---|
| **Owner** | Member 2 (see the Team table in the README) |
| **Release** | 1 (Core MVP). You are also the frontend lead: every page uses your `common.js` and `style.css`. |
| **You build** | `lesson-service/`; in `api-gateway/src/main/resources/static/`: `index.html`, `tutor.html`, `js/common.js`, `css/style.css` (and any `js/` or `css/` file you add for these pages) |
| **Checkpoints** | Thu 3 Dec: set up done. Mon 7 Dec: PR 1 merged. Wed 9 Dec: PR 2 merged (Release 1 complete). Sat 12 Dec: PR 3 merged (Release 2). |

This guide has the detail of your part. GitHub tracks it as one issue with a sub-issue per pull request. The common
setup, the Git workflow, Postman and the AI rules are in [`docs/DEVELOPMENT.md`](../DEVELOPMENT.md). Your part must
follow the API contract exactly (paths, JSON field names, status codes), because other members build against it;
everything inside your part, its classes and how they work, is your own design. Where this guide repeats the
contract, [`docs/API.md`](../API.md) is the version that counts. Tasks marked **Extra** are optional: start them only
when your other pull requests are merged.

## 1. What you build

- **lesson-service** (port 8081, its own database `lesson_db`): the coding lessons. Each lesson has a title, a topic, a
  difficulty, the theory text, starter code, test cases (visible ones are shown to students as examples, hidden ones
  are only used for grading) and structure rules (for example "use a loop" or "do not use `reverse()`"). Everyone can
  list, search and filter lessons; tutors create, edit and delete them. grading-service gets a lesson's tests and rules
  from you through an internal endpoint.
- **The shared page helpers**: `js/common.js` (calling the API with the login token, the top menu, showing errors) and
  `css/style.css` (the look of every page). Other members build their pages on top of them, so they come first.
- **Two pages**: `index.html`, the home page with the lesson list, search box and filters; and `tutor.html`, where
  tutors create and edit lessons and see the class progress.

## 2. Set up (by Thu 3 Dec)

- [ ] Do the common setup in [`docs/DEVELOPMENT.md`](../DEVELOPMENT.md) section 1.
- [ ] Create `lesson-service` with Spring Initializr. Open this link, check the settings, and press **GENERATE**:
  https://start.spring.io/#!type=maven-project&language=java&platformVersion=4.1.3&packaging=jar&jvmVersion=21&groupId=com.codecraft&artifactId=lesson-service&name=lesson-service&description=CodeCraft%20lesson%20service&packageName=com.codecraft.lesson&dependencies=web,data-jpa,h2,validation,actuator,cloud-eureka

  | Setting | Value |
  |---|---|
  | Project, Language | Maven, Java |
  | Spring Boot | 4.1.3 (if it is not in the list any more, the newest 4.1.x) |
  | Group, Artifact, Name | `com.codecraft`, `lesson-service`, `lesson-service` |
  | Package name | `com.codecraft.lesson` |
  | Packaging, Java | Jar, 21 |
  | Dependencies | Spring Web, Spring Data JPA, H2 Database, Validation, Spring Boot Actuator, Eureka Discovery Client |

  Unzip it into `C:\projects\codecraft\` so that you get `C:\projects\codecraft\lesson-service\pom.xml`. You may
  delete `HELP.md`. Rename `src/main/resources/application.properties` to `application.yml` (this guide uses YAML).
- [ ] Add Swagger UI to the `<dependencies>` of `lesson-service/pom.xml`:

  ```xml
  <dependency>
      <groupId>org.springdoc</groupId>
      <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
      <version>3.1.1</version>
  </dependency>
  ```

- [ ] Open the folder `C:\projects\codecraft` in IntelliJ (**File > Open**, choose the folder). Right-click
  `lesson-service/pom.xml` and choose **Add as Maven Project**. Then run the `...Application` class with the green arrow next to
  `main`: it should start (it may warn that Eureka is not reachable until a discovery server runs).
- [ ] Make your branch, commit, push and open a **draft** pull request (`docs/DEVELOPMENT.md` section 3), so that
  the team can follow your progress. Push to it on every day you work.

**Your service's Swagger UI:** http://localhost:8081/swagger-ui.html

**What yours works with:** Member 3's grading-service, for the tutor page's class progress, and Member 4's user-service, for tutor logins through the gateway. Nothing calls them from lesson-service itself. The daily setup is in `docs/DEVELOPMENT.md` section 2.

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

### 3.2 What you build: lesson-service (`docs/API.md` section 6)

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

### 3.3 What you build: the shared page rules (`docs/API.md` section 11)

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

### 3.4 What you call

| Who | Endpoint | Used for |
|---|---|---|
| grading-service (Member 3) | `GET /api/submissions/stats` (tutors) | the Class progress table on `tutor.html`: `lessonId`, `lessonTitle`, `attempts`, `students`, `studentsPassed`, `passRate` |
| user-service (Member 4) | `POST /api/auth/login` | only through the login page; your pages read the stored login with `getAuth()` |

## 4. How to build it

Settings (`application.yml`): `server.port` 8081; `spring.application.name` `lesson-service`; the Eureka block from
section 3.1; an H2 file database: `spring.datasource.url` `jdbc:h2:file:./data/lesson_db` (user `sa`, empty password);
`spring.jpa.hibernate.ddl-auto` `update` (tables are made from your entities); `spring.jpa.open-in-view` `false`;
`management.endpoints.web.exposure.include` `health`.

| Layer | Suggested classes | Job |
|---|---|---|
| controller | `LessonController`, `InternalLessonController` | HTTP in and out only; `@Valid`; reads the X-User headers |
| service | `LessonService` | search, create, update, delete, the business rules, mapping entities to answer records |
| repository | `LessonRepository extends JpaRepository<Lesson, Long>` | the database |
| model | `BaseEntity` (`@MappedSuperclass`: id, createdAt, updatedAt), `Lesson`, `TestCase`, `StructureRule`, enums `Difficulty`, `OutputMatchMode`, `RuleKind` | the data |
| dto | `LessonRequest`, `LessonSummary`, `LessonView`, `LessonDetail`, `GradingSpec` (records) | the JSON of the contract; entities never leave the service |
| exception | `ApiException` (abstract, has an `HttpStatus`) and subclasses, a `@RestControllerAdvice` | the error JSON |
| security | a small class that checks the X-User headers for tutor endpoints | 401 or 403 |

- `Lesson` has a `@OneToMany(cascade = ALL, orphanRemoval = true)` list of `TestCase` and of `StructureRule`, so
  replacing a lesson's tests on `PUT` deletes the old ones.
- `BaseEntity` sets `createdAt` and `updatedAt` itself (`@PrePersist`, `@PreUpdate`): inheritance and encapsulation.
- Validation annotations go on the request record (`@NotBlank`, `@Size`, `@NotNull`, `@Valid` on the list items); the
  three business rules (a visible test, `class Main`, valid patterns: try `Pattern.compile`) go in the service.
- **Demo data**: when the lesson table is empty at start-up (a `CommandLineRunner`), add at least **6 lessons that you
  write yourself**: different topics, all three difficulties, all three output-match modes, each with at least one
  hidden test, and at least two with structure rules. Write your own lesson texts and tests, and solve each one yourself in the editor to prove that it works.

**Pages.** Plain HTML, CSS and JavaScript (no framework needed). Section 3 says what each page must show and which
requests it sends; the design is yours.

- `common.js`: the functions in section 3.3, with those exact names. Every other page owner calls them.
- `style.css`: a simple, consistent look (colours, buttons, cards, tables, forms, error messages) that works on a
  phone and a laptop.
- `index.html`: the lesson list (title, topic, difficulty) with a search box, a topic filter (from `/api/lessons/topics`)
  and a difficulty filter; a click opens `lesson.html?id=<id>`.
- `tutor.html`: only for tutors (check with `GET /api/lessons/tutor-check`; otherwise say "Tutors only"). A lesson list
  with Edit and Delete, a form to create or edit a lesson with its test cases and rules (add and remove rows), the
  Class progress table, and an empty `<section id="students"></section>` plus
  `<script src="js/tutor-students.js"></script>` for Member 8.

## 5. Your tasks

### 5.1 PR 1: lesson-service, `common.js` and `style.css` (by Mon 7 Dec)

- [ ] Every endpoint of section 3.2, with validation, the business rules and the error JSON.
- [ ] The demo lessons.
- [ ] Swagger: a one-line `@Operation(summary = ...)` on each endpoint.
- [ ] Unit tests (JUnit 5, Mockito for the repository):
  - validation of `LessonRequest` with a `Validator`: a good request has no problems; a blank title, an unknown
    difficulty, no test cases and 21 test cases are each reported;
  - the service's business rules: no visible test, no `class Main` and a broken pattern each give 400;
  - updating or deleting a lesson that does not exist gives 404; updating replaces the test cases;
  - search: topic, difficulty and text filters, alone and together;
  - the tutor check: no login gives 401, a student gives 403, a tutor passes.
- [ ] Postman collection (below), written from the contract, passing against your service.
- [ ] `js/common.js` and `css/style.css`, with a short comment above each function. Tell the team in the group chat
  when they are merged: everyone's pages need them.

### 5.2 PR 2: the pages (by Wed 9 Dec: this completes Release 1)

- [ ] `index.html` and `tutor.html` as in section 4, using `common.js`. Until Member 3's statistics are merged (PR 3),
  the Class progress table shows "Class progress comes in Release 2". Check them with the team's gateway from
  `main`: after you change a page, press **Ctrl+F9** (Build Project) in IntelliJ and reload the browser.
- [ ] Errors are shown in the page (for example the `fieldErrors` of a lesson that does not validate), never only in
  the browser console.
- [ ] `lesson-service/README.md`: what it does, how to run it on its own, the endpoints (a table), how grading-service
  uses it, the data (a diagram of the three tables), the design (a class diagram and which OOP principle each class
  shows), the tests, and known limitations.
- [ ] `docs/FRONTEND.md`: how the pages are organised and how to use `common.js` (other page owners read it).

### 5.3 PR 3: class progress (by Sat 12 Dec: Release 2)

- [ ] The Class progress table on `tutor.html`, filled from `GET /api/submissions/stats` (Member 3's PR 3), with a
  message when it cannot be loaded.
- [ ] Help Members 4 to 8 fit their pages in: they use your `common.js` and `style.css`. Review their pull requests.

**Extra: accessibility (the module's first learning outcome is about HCI).** Run Lighthouse (Chrome DevTools >
Lighthouse > Accessibility) on `index.html` and `tutor.html` and reach at least 90 on both. Every form field has a
`<label>`, buttons have clear names, colours have enough contrast, and both pages work with the keyboard only (Tab,
Enter, Esc). Put the before and after scores in the pull request.

### 5.4 Your Postman collection

Collection **CodeCraft - Lessons**, exported to `lesson-service/postman/lesson-service.postman_collection.json`. How to build it: `docs/DEVELOPMENT.md` section 4.

**Setup requests** (at the start of the collection): register a tutor (`"role": "TUTOR", "tutorCode": "tutor123"`)
and a student, and save both tokens. A registration body looks like this:
`{"username": "m2t{{$timestamp}}", "displayName": "Postman Tutor", "email": "m2t{{$timestamp}}@example.com",
"password": "password123", "role": "TUTOR", "tutorCode": "tutor123"}`. Then create the test lesson (request 1) and
use it for the searches, so the collection never depends on demo data.

| # | Request | Who | Check |
|---|---|---|---|
| 1 | `POST {{baseUrl}}/lessons` (body below) | tutor | 201; save `id` as `lessonId` and the topic as `topic` |
| 2 | `GET {{baseUrl}}/lessons` | anyone | 200, the list contains `lessonId` |
| 3 | `GET {{baseUrl}}/lessons?topic={{topic}}` | anyone | exactly one lesson, `lessonId` |
| 4 | `GET {{baseUrl}}/lessons?q=pm{{runId}}` | anyone | contains `lessonId` (search in the theory) |
| 5 | `GET {{baseUrl}}/lessons?difficulty=BEGINNER`, then `difficulty=EXPERT` | anyone | every item is `BEGINNER`; then 400 |
| 6 | `GET {{baseUrl}}/lessons/topics` | anyone | 200, contains `{{topic}}` |
| 7 | `GET {{baseUrl}}/lessons/{{lessonId}}` | anyone | 200, `examples` has 1 item, `hiddenTestCount` 1, `requirements` has the rule's message, and no `testCases` field |
| 8 | `GET {{baseUrl}}/lessons/999999` | anyone | 404 |
| 9 | `GET {{baseUrl}}/lessons/tutor-check` | no login, then student, then tutor | 401, 403, 204 |
| 10 | `GET {{baseUrl}}/lessons/{{lessonId}}/full` | student, then tutor | 403; then 200 with both test cases |
| 11 | `POST {{baseUrl}}/lessons` (body below) | student | 403 |
| 12 | `POST {{baseUrl}}/lessons` with a blank `title` and `"testCases": []` | tutor | 400, `fieldErrors` names both fields |
| 13 | `POST {{baseUrl}}/lessons` where every test has `"hidden": true` | tutor | 400 (a lesson needs a visible test) |
| 14 | `POST {{baseUrl}}/lessons` with starter code without `class Main` | tutor | 400 |
| 15 | `POST {{baseUrl}}/lessons` with a rule `"pattern": "(["` | tutor | 400 (not a regular expression) |
| 16 | `PUT {{baseUrl}}/lessons/{{lessonId}}` with a new title and only the visible test case | tutor | 200, the new title, one test case |
| 17 | `DELETE {{baseUrl}}/lessons/{{lessonId}}`, then `GET` it | tutor | 204, then 404 |

In request 1's **Scripts > Pre-request** tab set two collection variables, `runId` to `Date.now()` and `topic` to
`"T" + runId` (only in request 1, so they stay the same for the rest of the run). Every run then has its own topic and
search word. The lesson body:

```json
{
  "title": "Postman lesson {{runId}}",
  "topic": "{{topic}}",
  "difficulty": "BEGINNER",
  "outputMatch": "EXACT",
  "theory": "Print the number 1. Search word: pm{{runId}}",
  "starterCode": "public class Main { public static void main(String[] args) { } }",
  "testCases": [
    { "input": "", "expectedOutput": "1", "hidden": false },
    { "input": "", "expectedOutput": "1", "hidden": true }
  ],
  "structureRules": [
    { "kind": "REQUIRED", "pattern": "System\\.out\\.print", "message": "Print with System.out.println" }
  ]
}
```

(In JSON a `\` is written `\\`, so the regular expression `System\.out\.print` becomes `System\\.out\\.print`.)

## 6. How to hand in your work

You make **three pull requests**: PR 1 with lesson-service, `common.js` and `style.css` (5.1, by Mon 7 Dec), PR 2 with the pages and documentation (5.2, by Wed 9 Dec), and PR 3 with the class progress table (5.3, by Sat 12 Dec). Each pull request has its own sub-issue on GitHub; write `Closes #<sub-issue>` in it. Name your
branches `member-2/<topic>`, for example `member-2/lesson-service`, and commit in small steps (for example
`git add lesson-service` and `git commit -m "Add lesson search by topic, difficulty and text"`). The full steps are in `docs/DEVELOPMENT.md` section 3.

## 7. Rules

The AI and repository rules are in `docs/DEVELOPMENT.md` section 5. In short: AI tools may help you plan, research,
review and think of tests, but never write, complete or fix your code; you change only the files you own; and the
contract in `docs/API.md` changes only by agreement, in the same pull request as the code.

## 8. Who you work with

- **Member 3**'s grading-service calls your `GET /internal/lessons/{id}/grading` for every Submit, and Member 3 shows
  your `LessonView` on `lesson.html`. Never change those two answers without them.
- **Member 6**'s ai-tutor-service reads your `GET /lessons/{id}` to know the task. Hidden tests must never appear in it.
- **Every page owner** (Members 3, 4, 5, 6, 7 and 8) uses your `common.js` and `style.css`. Merge them early, keep the
  function names of section 3.3, and tell the team when something changes.
- **Member 8** fills the Students section of your `tutor.html` with `js/tutor-students.js`.
- **Member 1** owns the gateway that serves your pages.

## 9. Done when

- [ ] All your pull requests are merged, and **Build and test** is green on `main`.
- [ ] Your Postman collection passes twice in a row against the **team's** system (everything from `main`, started
  through the gateway).
- [ ] At least 6 demo lessons that you wrote, each solved once in the editor.
- [ ] `common.js` and `style.css` are used by every page, `index.html` and `tutor.html` work with the team's system,
  and both reach 90 in Lighthouse Accessibility.
- [ ] `lesson-service/README.md` and `docs/FRONTEND.md` are written.
- [ ] Swagger UI shows each of your endpoints with a one-line summary (not for Eureka and the gateway).
- [ ] You can explain every line you wrote.

## 10. If you are stuck

See `docs/DEVELOPMENT.md` section 6.
