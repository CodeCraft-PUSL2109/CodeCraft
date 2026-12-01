# Member 4 guide: Build the user-service: sign-up, login and account management

| | |
|---|---|
| **Owner** | Member 4 (see the Team table in the README) |
| **Release** | 2 (Extended System). You create the user-service project; Member 8 adds the statistics part to it. |
| **You build** | `user-service/` (all of it except Member 8's statistics classes, see section 8); in `api-gateway/src/main/resources/static/`: `login.html`, `register.html`, `css/auth.css` |
| **Checkpoints** | Thu 3 Dec: first small PR merged. Mon 7 Dec: PR 1 merged (Release 1 needs your login for Submit). Sat 12 Dec: PR 2 merged (Release 2). |

This guide has the detail of your part. GitHub tracks it as one issue with a sub-issue per pull request. The common
setup, the Git workflow, Postman and the AI rules are in [`docs/DEVELOPMENT.md`](../DEVELOPMENT.md). Your part must
follow the API contract exactly (paths, JSON field names, status codes), because other members build against it;
everything inside your part, its classes and how they work, is your own design. Where this guide repeats the
contract, [`docs/API.md`](../API.md) is the version that counts. Tasks marked **Extra** are optional: start them only
when your other pull requests are merged.

## 1. What you build

- **user-service** (port 8084, its own database `user_db`): the user accounts. Students and tutors sign up (tutors
  need the tutor code), log in with a username or email, and get a **login token** (a JWT) that the gateway checks on
  every later request. Logged-in users see and change their profile and password. Tutors list and search accounts,
  filter them by role, and remove student accounts. leaderboard-service gets the list of students from you.
- **Two pages**: `login.html` and `register.html` (with `css/auth.css`).

The brief says that login and basic authentication **on their own** are not a major feature. Your part goes further:
two kinds of users through inheritance, secure password storage, signed tokens checked by another service, account
management with search and filters for tutors, and a lockout against password guessing (5.2).

## 2. Set up (by Thu 3 Dec)

- [ ] Do the common setup in [`docs/DEVELOPMENT.md`](../DEVELOPMENT.md) section 1.
- [ ] Create `user-service` with Spring Initializr. Open this link, check the settings, and press **GENERATE**:
  https://start.spring.io/#!type=maven-project&language=java&platformVersion=4.1.3&packaging=jar&jvmVersion=21&groupId=com.codecraft&artifactId=user-service&name=user-service&description=CodeCraft%20user%20service&packageName=com.codecraft.user&dependencies=web,data-jpa,h2,validation,actuator,cloud-eureka

  | Setting | Value |
  |---|---|
  | Project, Language | Maven, Java |
  | Spring Boot | 4.1.3 (if it is not in the list any more, the newest 4.1.x) |
  | Group, Artifact, Name | `com.codecraft`, `user-service`, `user-service` |
  | Package name | `com.codecraft.user` |
  | Packaging, Java | Jar, 21 |
  | Dependencies | Spring Web, Spring Data JPA, H2 Database, Validation, Spring Boot Actuator, Eureka Discovery Client |

  Unzip it into `C:\projects\codecraft\` so that you get `C:\projects\codecraft\user-service\pom.xml`. You may
  delete `HELP.md`. Rename `src/main/resources/application.properties` to `application.yml` (this guide uses YAML).
- [ ] Add Swagger UI to the `<dependencies>` of `user-service/pom.xml`:

  ```xml
  <dependency>
      <groupId>org.springdoc</groupId>
      <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
      <version>3.1.1</version>
  </dependency>
  ```

- [ ] Add BCrypt (only the password part of Spring Security, version managed by Spring Boot) and jjwt for the
  login tokens:

  ```xml
  <dependency>
      <groupId>org.springframework.security</groupId>
      <artifactId>spring-security-crypto</artifactId>
  </dependency>
  <dependency>
      <groupId>io.jsonwebtoken</groupId>
      <artifactId>jjwt-api</artifactId>
      <version>0.13.0</version>
  </dependency>
  <dependency>
      <groupId>io.jsonwebtoken</groupId>
      <artifactId>jjwt-impl</artifactId>
      <version>0.13.0</version>
      <scope>runtime</scope>
  </dependency>
  <dependency>
      <groupId>io.jsonwebtoken</groupId>
      <artifactId>jjwt-gson</artifactId>
      <version>0.13.0</version>
      <scope>runtime</scope>
  </dependency>
  ```
- [ ] Open the folder `C:\projects\codecraft` in IntelliJ (**File > Open**, choose the folder). Right-click
  `user-service/pom.xml` and choose **Add as Maven Project**. Then run the `...Application` class with the green arrow next to
  `main`: it should start (it may warn that Eureka is not reachable until a discovery server runs).
- [ ] **Merge this first, small pull request by Thu 3 Dec**: the generated project, `application.yml` (section 4) and
  the application class, starting and registering with Eureka. Member 8 cannot start before it is in `main`, so ask
  them to review it, and tell them when it is merged.
- [ ] Make your branch, commit, push and open a **draft** pull request (`docs/DEVELOPMENT.md` section 3), so that
  the team can follow your progress. Push to it on every day you work.

**Your service's Swagger UI:** http://localhost:8084/swagger-ui.html

**What yours works with:** Member 1's gateway, which checks your tokens with the same development secret. Until it is merged, check a token by pasting it into https://jwt.io (development tokens only) and test the other endpoints on your own port with X-User headers. The daily setup is in `docs/DEVELOPMENT.md` section 2.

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

### 3.2 What you build: user-service (`docs/API.md` section 8)

The last two rows are Member 8's.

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

### 3.3 Login tokens, which you create (`docs/API.md` section 3)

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

### 3.4 What you call

Nothing. leaderboard-service (Members 5 and 7) calls your `/internal/users/students`; the gateway checks your tokens;
every page reads the login that your pages store (section 11 of `docs/API.md`: key `codecraft.auth`).

## 4. How to build it

Settings: `server.port` 8084; `spring.application.name` `user-service`; the Eureka block; an H2 file database
`jdbc:h2:file:./data/user_db`; `ddl-auto` `update`; `open-in-view` `false`; actuator `health`; and your own group:
`auth.jwt-secret: ${JWT_SECRET:codecraft-local-development-secret-change-me}`, `auth.token-hours: ${TOKEN_HOURS:12}`,
`auth.tutor-code: ${TUTOR_KEY:tutor123}`, read with a `@ConfigurationProperties` record.

| Layer | Suggested classes | Job |
|---|---|---|
| controller | `AuthController` (`/auth`), `UserController` (`/users`, your endpoints), `InternalUserController` | HTTP only |
| service | `UserService` | sign-up, login, profile, password, list, delete |
| security | `PasswordHasher` (BCrypt), `TokenService` (jjwt), a class that reads the X-User headers | |
| repository | `UserRepository extends JpaRepository<User, Long>` | find by username, by email, students |
| model | `BaseEntity`; `User` (abstract) with `Student` (studentNumber) and `Tutor` (department); enum `Role` | inheritance |
| dto, exception | the records of the contract; `ApiException` and subclasses (`BadRequest`, `Unauthorized`, `Forbidden`, `NotFound`, `Conflict`), `@RestControllerAdvice` | |

- **Inheritance in the database:** `@Inheritance(strategy = InheritanceType.SINGLE_TABLE)` with a discriminator column
  `role`; `Student` and `Tutor` are `@Entity` subclasses. Look it up in the Jakarta Persistence or Baeldung guides.
- **Passwords:** `BCryptPasswordEncoder` from `spring-security-crypto` (no full Spring Security needed). Store only
  the hash; never return it.
- **Tokens:** sign with jjwt and `Jwts.SIG.HS256`, with the claims of section 3.3. Read the jjwt README
  (https://github.com/jwtk/jjwt). Refuse to start when the secret is shorter than 32 characters.
- **Safe login:** the same 401 message for an unknown user and a wrong password; check a dummy hash for an unknown
  user too, so the answer takes as long either way. Compare the tutor code with `MessageDigest.isEqual`.
- **For Member 8:** keep `UserRepository`, `User`, the exception classes and the X-User header class in `main` early
  (PR 1). Member 8 uses them and adds their own classes next to yours; they do not change your files.

## 5. Your tasks

### 5.1 PR 1: accounts, login and tokens (by Mon 7 Dec)

- [ ] `POST /auth/register`, `POST /auth/login`, `GET /users/me`, `PUT /users/me`, `PUT /users/me/password` and
  `GET /internal/users/students`, with validation and the error JSON. Swagger summaries.
- [ ] Check with Member 1's gateway as soon as it is merged: log in through `http://localhost:8080/api/auth/login`, then
  `GET http://localhost:8080/api/users/me` with the token works.
- [ ] Unit tests (JUnit 5, Mockito for the repository):
  - sign-up saves the username and email in lower case and stores a hash, not the password;
  - a taken username and a taken email each give 409; a wrong tutor code gives 403;
  - login works with the username and with the email; a wrong password and an unknown user give the same 401
    message;
  - a token from `TokenService` has the right claims, is signed with HS256, and expires after `token-hours`;
  - changing the password needs the right current password; changing your email to another account's gives 409.
- [ ] Postman collection, requests 1 to 13 (below).

### 5.2 PR 2: tutors, the pages and the lockout (by Sat 12 Dec)

- [ ] `GET /users` with `role` and `q`, `GET /users/{id}`, `DELETE /users/{id}`, and their tests (a tutor cannot
  delete a tutor or themselves). Postman requests 14 to 17.
- [ ] `login.html` (username or email and password; after login go back to `next` if it is one of our pages, otherwise
  to the home page) and `register.html` (student or tutor; the tutor code field only for tutors; student number or
  department), both showing the field errors next to the fields. Use `common.js` (Member 2) and store the login with
  `setAuth`.
- [ ] **Login lockout** (business logic beyond basic authentication): after 5 failed logins for the same username or
  email within 15 minutes, further logins for it answer **429 Too Many Requests** with the usual error JSON and the
  message `Too many failed logins. Try again in 15 minutes.` for 15 minutes, even with the right password. A
  successful login resets the count. Count unknown usernames too (so the answer does not show which users exist).
  Settings `auth.max-failed-logins` (5) and `auth.lockout-minutes` (15). Inject a `java.time.Clock`, so your tests
  can move time forward instead of waiting. Add 429 to `docs/API.md` section 8 in the same pull request.
- [ ] Show a "Show password" button on both pages (it switches the field between `password` and `text`, and has
  `aria-pressed`).
- [ ] `user-service/README.md` with a section for your part and an empty "Profile statistics" section for Member 8:
  what it does, how to run it, the endpoints, the data (the single-table inheritance), the design (a class diagram),
  how the token works, the settings, the tests, and known limitations.

### 5.3 Your Postman collection

Collection **CodeCraft - Users and login**, exported to `user-service/postman/users-and-login.postman_collection.json`. How to build it: `docs/DEVELOPMENT.md` section 4.

A student registration body: `{"username": "m4s{{$timestamp}}", "displayName": "Postman Student", "email":
"m4s{{$timestamp}}@example.com", "password": "password123", "role": "STUDENT"}`. A tutor also needs
`"tutorCode": "tutor123"`. Login: `{"login": "<username or email>", "password": "..."}`.

| # | Request (all `{{baseUrl}}/...`) | Who and body | Check |
|---|---|---|---|
| 1 | `POST auth/register` | a new student | 201, `token` exists, `user.role` `STUDENT`; save the token, `user.id` and the username |
| 2 | `POST auth/register` | the same username again | 409 |
| 3 | `POST auth/register` | a new username with the same email | 409 |
| 4 | `POST auth/register` | `{"username": "x", "displayName": "", "email": "bad", "password": "1", "role": "STUDENT"}` | 400, `fieldErrors` has `username`, `displayName`, `email` and `password` |
| 5 | `POST auth/register` | a tutor with `"tutorCode": "wrong"` | 403 |
| 6 | `POST auth/register` | a tutor with `"tutorCode": "tutor123"` | 201, `user.role` `TUTOR`; save the token and id |
| 7 | `POST auth/login` | the username in capitals, then the email | 200 both times |
| 8 | `POST auth/login` | a wrong password, then an unknown username | 401 both times, with exactly the same `message` |
| 9 | `GET users/me` | the student, then no token | 200 without any password field; then 401 |
| 10 | `PUT users/me` | a new `displayName` (send `email` too) | 200, the new name |
| 11 | `PUT users/me` | the tutor's email, then `"email": "bad"` | 409, then 400 |
| 12 | `PUT users/me/password` | `{"currentPassword": "wrong", "newPassword": "password456"}`, then the right current password | 400, then 204 |
| 13 | `POST auth/login` | the old password, then the new one | 401, then 200 |
| 14 | `GET users?role=STUDENT&q=m4s` | the student, then the tutor | 403, then 200, every item a `STUDENT` |
| 15 | `GET users/<student id>` | the student | 200 without `email` |
| 16 | `DELETE users/<student id>` | the student, then the tutor | 403, then 204 |
| 17 | `DELETE users/<tutor id>` | the tutor (their own account) | 400 |

Add the lockout to the collection in PR 2: five wrong logins for a new user (401 each), then the right password gives
429.

## 6. How to hand in your work

You make **three pull requests**: a small one with the project by Thu 3 Dec (section 2), PR 1 with accounts, login and tokens (5.1), and PR 2 with the tutor endpoints, the pages and the lockout (5.2). Each pull request has its own sub-issue on GitHub; write `Closes #<sub-issue>` in it. Name your
branches `member-4/<topic>`, for example `member-4/user-service-start`, and commit in small steps (for example
`git add user-service` and `git commit -m "Add sign-up with BCrypt password hashing"`). The full steps are in `docs/DEVELOPMENT.md` section 3.

## 7. Rules

The AI and repository rules are in `docs/DEVELOPMENT.md` section 5. In short: AI tools may help you plan, research,
review and think of tests, but never write, complete or fix your code; you change only the files you own; and the
contract in `docs/API.md` changes only by agreement, in the same pull request as the code.

## 8. Who you work with

- **Member 8** builds the profile statistics inside your user-service: `ProfileStatsService`, `SkillLevel`,
  `ProfileStatsController`, a grading client and the `ProfileStats` record, in files of their own. They use your
  `UserRepository`, `User`, exception classes and X-User header class. Review their pull requests, and do not change
  their files.
- **Member 1**'s gateway checks your tokens: the format in section 3.3 must not change.
- **Members 5 and 7**' leaderboard calls your `/internal/users/students`.
- **Member 2**'s `common.js` reads the login that your pages store; every page owner depends on the `codecraft.auth`
  value having `token`, `expiresAt` and `user`.

## 9. Done when

- [ ] All your pull requests are merged, and **Build and test** is green on `main`.
- [ ] Your Postman collection passes twice in a row against the **team's** system (everything from `main`, started
  through the gateway).
- [ ] Logging in through the team's gateway gives a token that works on every service.
- [ ] `login.html` and `register.html` work with the team's system.
- [ ] `user-service/README.md` is written (your sections).
- [ ] Swagger UI shows each of your endpoints with a one-line summary (not for Eureka and the gateway).
- [ ] You can explain every line you wrote.

## 10. If you are stuck

See `docs/DEVELOPMENT.md` section 6.
