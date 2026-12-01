# Member 1 guide: Build the Eureka discovery server, the API gateway and the IDE execution service

| | |
|---|---|
| **Owner** | Member 1 (see the Team table in the README) |
| **Release** | 1 (Core MVP), plus the gateway's login check from Release 2. You are also the integration owner. |
| **You build** | `discovery-server/`, `api-gateway/` (its Java code and `application.yml`; the web pages in its `static/` folder belong to their owners), `ide-service/`, and later `docker-compose.yml`, the Dockerfiles and `.env.example` |
| **Checkpoints** | Thu 3 Dec: set up done. Mon 7 Dec: PR 1 merged. Wed 9 Dec: PR 2 merged (Release 1 complete). Sat 12 Dec: Extras, if you do them (Release 2). |

This guide has the detail of your part. GitHub tracks it as one issue with a sub-issue per pull request. The common
setup, the Git workflow, Postman and the AI rules are in [`docs/DEVELOPMENT.md`](../DEVELOPMENT.md). Your part must
follow the API contract exactly (paths, JSON field names, status codes), because other members build against it;
everything inside your part, its classes and how they work, is your own design. Where this guide repeats the
contract, [`docs/API.md`](../API.md) is the version that counts. Tasks marked **Extra** are optional: start them only
when your other pull requests are merged.

## 1. What you build

You build the backbone that every other part depends on:

- **Eureka discovery server** (port 8761): the phone book of the system. Every service registers itself under a name
  (`lesson-service`, `grading-service`, ...) and asks Eureka where the others run, so nobody hard-codes an address.
- **API gateway** (port 8080): the single entry point for the browser, Postman and Swagger. It routes `/api/...` to the
  right service through Eureka, gives every call a request id and logs it, checks the login token (JWT) before a
  request reaches a service, and serves the web pages.
- **IDE execution service** (port 8083, no database on purpose): compiles a student's Java program once and runs it
  with each input, safely, with a time limit, an output limit and a memory limit.
- **Integration**: you are the integration owner: you keep the CI check (`.github/workflows/ci.yml`) working, and
  if there is time (an Extra) you add a Docker Compose file that starts the whole team system with one command.

| Part | Port | Spring Initializr dependencies |
|---|---|---|
| `discovery-server` | 8761 | Eureka Server, Spring Boot Actuator |
| `api-gateway` | 8080 | Reactive Gateway, Eureka Discovery Client, Spring Boot Actuator (+ jjwt) |
| `ide-service` | 8083 | Spring Web, Validation, Spring Boot Actuator, Eureka Discovery Client (+ springdoc) |

## 2. Set up (by Thu 3 Dec)

- [ ] Do the common setup in [`docs/DEVELOPMENT.md`](../DEVELOPMENT.md) section 1.
- [ ] Only if you do the Docker Extra (section 5.2): install **Docker Desktop**, https://www.docker.com/products/docker-desktop/.
- [ ] Create `discovery-server` with Spring Initializr. Open this link, check the settings, and press **GENERATE**:
  https://start.spring.io/#!type=maven-project&language=java&platformVersion=4.1.3&packaging=jar&jvmVersion=21&groupId=com.codecraft&artifactId=discovery-server&name=discovery-server&description=CodeCraft%20Eureka%20discovery%20server&packageName=com.codecraft.discovery&dependencies=cloud-eureka-server,actuator

  | Setting | Value |
  |---|---|
  | Project, Language | Maven, Java |
  | Spring Boot | 4.1.3 (if it is not in the list any more, the newest 4.1.x) |
  | Group, Artifact, Name | `com.codecraft`, `discovery-server`, `discovery-server` |
  | Package name | `com.codecraft.discovery` |
  | Packaging, Java | Jar, 21 |
  | Dependencies | Eureka Server, Spring Boot Actuator |

  Unzip it into `C:\projects\codecraft\` so that you get `C:\projects\codecraft\discovery-server\pom.xml`. You may
  delete `HELP.md`. Rename `src/main/resources/application.properties` to `application.yml` (this guide uses YAML).
- [ ] Create `api-gateway` with Spring Initializr. Open this link, check the settings, and press **GENERATE**:
  https://start.spring.io/#!type=maven-project&language=java&platformVersion=4.1.3&packaging=jar&jvmVersion=21&groupId=com.codecraft&artifactId=api-gateway&name=api-gateway&description=CodeCraft%20API%20gateway&packageName=com.codecraft.gateway&dependencies=cloud-gateway-reactive,cloud-eureka,actuator

  | Setting | Value |
  |---|---|
  | Project, Language | Maven, Java |
  | Spring Boot | 4.1.3 (if it is not in the list any more, the newest 4.1.x) |
  | Group, Artifact, Name | `com.codecraft`, `api-gateway`, `api-gateway` |
  | Package name | `com.codecraft.gateway` |
  | Packaging, Java | Jar, 21 |
  | Dependencies | Reactive Gateway, Eureka Discovery Client, Spring Boot Actuator |

  Unzip it into `C:\projects\codecraft\` so that you get `C:\projects\codecraft\api-gateway\pom.xml`. You may
  delete `HELP.md`. Rename `src/main/resources/application.properties` to `application.yml` (this guide uses YAML).
- [ ] Add the jjwt library (it checks the login tokens) to the `<dependencies>` of `api-gateway/pom.xml`:

  ```xml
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
- [ ] Create `ide-service` with Spring Initializr. Open this link, check the settings, and press **GENERATE**:
  https://start.spring.io/#!type=maven-project&language=java&platformVersion=4.1.3&packaging=jar&jvmVersion=21&groupId=com.codecraft&artifactId=ide-service&name=ide-service&description=CodeCraft%20IDE%20execution%20service&packageName=com.codecraft.ide&dependencies=web,validation,actuator,cloud-eureka

  | Setting | Value |
  |---|---|
  | Project, Language | Maven, Java |
  | Spring Boot | 4.1.3 (if it is not in the list any more, the newest 4.1.x) |
  | Group, Artifact, Name | `com.codecraft`, `ide-service`, `ide-service` |
  | Package name | `com.codecraft.ide` |
  | Packaging, Java | Jar, 21 |
  | Dependencies | Spring Web, Validation, Spring Boot Actuator, Eureka Discovery Client |

  Unzip it into `C:\projects\codecraft\` so that you get `C:\projects\codecraft\ide-service\pom.xml`. You may
  delete `HELP.md`. Rename `src/main/resources/application.properties` to `application.yml` (this guide uses YAML).
- [ ] Add Swagger UI to the `<dependencies>` of `ide-service/pom.xml`:

  ```xml
  <dependency>
      <groupId>org.springdoc</groupId>
      <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
      <version>3.1.1</version>
  </dependency>
  ```

- [ ] Open the folder `C:\projects\codecraft` in IntelliJ (**File > Open**, choose the folder). Right-click
  each of the three `pom.xml` files and choose **Add as Maven Project**. Then run the `...Application` class with the green arrow next to
  `main`: it should start (it may warn that Eureka is not reachable until a discovery server runs).
- [ ] Make your branch, commit, push and open a **draft** pull request (`docs/DEVELOPMENT.md` section 3), so that
  the team can follow your progress. Push to it on every day you work.

**Your service's Swagger UI:** http://localhost:8083/swagger-ui.html (ide-service)

**What yours works with:** every service sits behind your gateway. Test the gateway with whichever teammates' services are merged; a route to a service that is not running answers 503, which is correct. For the login check, your unit tests make their own tokens with jjwt and the development secret. The daily setup is in `docs/DEVELOPMENT.md` section 2.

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

### 3.2 What you build: api-gateway (`docs/API.md` section 4)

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

### 3.3 Login tokens, which your gateway checks (`docs/API.md` section 3)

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

### 3.4 What you build: ide-service (`docs/API.md` section 5)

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

### 3.5 What you call

Nothing: other services call you. Your gateway sends requests to every service through Eureka.

## 4. How to build it

**discovery-server**

- [ ] `@EnableEurekaServer` on the application class. Settings: `server.port` 8761, `spring.application.name`
  `discovery-server`, and the server must not register with itself or fetch the registry
  (`eureka.client.register-with-eureka` and `eureka.client.fetch-registry` both `false`).
- [ ] Optional, for development: turn self-preservation off and evict stopped services after a few seconds, so a
  stopped service disappears from the dashboard quickly (look up `eureka.server.enable-self-preservation` and
  `eureka.server.eviction-interval-timer-in-ms`).

**api-gateway**

- [ ] The routes go in `application.yml`, under `spring.cloud.gateway.server.webflux.routes` (the property names changed
  in recent Spring Cloud versions: check the Spring Cloud Gateway reference for "Server WebFlux"). Each route has an
  `id`, a `uri` (`lb://lesson-service`), a `Path` predicate and the `StripPrefix=1` filter.
- [ ] Timeouts under `spring.cloud.gateway.server.webflux.httpclient`: `connect-timeout` 3000 (milliseconds) and
  `response-timeout` 90s.
- [ ] Two custom filters, each a class that implements `GlobalFilter` and `Ordered` (look up "Spring Cloud Gateway
  global filters"). The request id filter has the lowest order number, so it runs first and even refused requests are
  logged. Keep the logic that does not need Spring (picking a request id, checking a token) in small plain classes
  that are easy to unit-test.
- [ ] The login check reads the secret from `auth.jwt-secret: ${JWT_SECRET:codecraft-local-development-secret-change-me}`
  with a `@ConfigurationProperties` record or `@Value`, refuses to start when it is shorter than 32 characters, and
  verifies tokens with jjwt (`Keys.hmacShaKeyFor(...)`, `Jwts.parser().verifyWith(...)`). Read the jjwt README on
  GitHub (https://github.com/jwtk/jjwt) for how to parse a signed token.
- [ ] The 401 answer from the gateway uses the same JSON as the services' errors (contract section 2).
- [ ] The web pages: Spring serves every file in `api-gateway/src/main/resources/static/` (for example `index.html` at
  http://localhost:8080/). The page owners add their files there; you do not write the pages.

**ide-service**, in layers:

| Layer | Suggested classes | Job |
|---|---|---|
| controller | `ExecutionController` | `POST /ide/execute`, `GET /ide/info`; `@Valid` on the request |
| service | `ExecutionService` | checks the inputs, lets at most 2 programs run at once (a `Semaphore`; wait at most 20 seconds, then 503) |
| runner | `CodeRunner` (interface), `LocalJavaRunner` | compiles and runs; the interface lets a second runner be added without changing the service |
| dto | `ExecutionRequest`, `ExecutionResponse`, `RunResult` (records), `RunStatus` (enum) | the JSON of the contract |
| exception | `ApiException` and subclasses, a `@RestControllerAdvice` | the error JSON |

How `LocalJavaRunner` works (write it yourself with `ProcessBuilder`; the Java documentation of `ProcessBuilder` and
`Process` has everything):

1. Make a new temporary folder (`Files.createTempDirectory`) and write the code to `Main.java` in it.
2. Compile once with the JDK that runs the service: `javac` is in `Path.of(System.getProperty("java.home"), "bin")`.
   Stop it after 30 seconds. If it fails: `compiled` false, the compiler's output in `compileOutput`, every run
   `NOT_RUN`.
3. For each input, run `java -Xmx128m -cp <folder> Main`. Write the input to a file and connect it with
   `redirectInput`, and send stdout and stderr to files with `redirectOutput` and `redirectError` (a program that
   prints a lot can then never block). Wait at most 5 seconds (`waitFor(5, TimeUnit.SECONDS)`), then
   `destroyForcibly()`. Check the output files' size for the 64000-character limit.
4. Clear the program's environment (`processBuilder.environment().clear()`), so a student's program cannot read the
   service's settings or secrets.
5. Delete the folder at the end, also after an error (`finally`).

Without Docker there is **no sandbox**: on your PC, only run code that you trust. In Docker the container is the
sandbox (the Docker Extra).

**OOP to show:** `CodeRunner` (abstraction) with `LocalJavaRunner` (and later `Judge0Runner`) behind it (polymorphism);
private fields with validation in the constructors of your records (encapsulation); `ApiException` with subclasses
(inheritance); the two gateway filters behind `GlobalFilter` (polymorphism).

## 5. Your tasks

### 5.1 PR 1: discovery-server and api-gateway (by Mon 7 Dec, earlier is better)

Everyone tests through your gateway as soon as it is merged, so try to merge PR 1 before Mon 7 Dec.

- [ ] discovery-server runs; http://localhost:8761 shows the services that register.
- [ ] api-gateway runs with all six routes. Check each route whose service is already merged (`GET /api/lessons`,
  and so on); the others answer 503 until their owner merges.
- [ ] Filter 1 (request id and log) and filter 2 (login check), as in section 3.2.
- [ ] Unit tests (JUnit 5):
  - request id: a good incoming id is kept; a bad one (too short, or with spaces or `<`) is replaced; a missing one
    gets a new 8-character id;
  - token check: a genuine token gives the three X-User headers; a token with a changed payload, a token signed with
    another secret, an expired token, a token with role `ADMIN` and plain garbage are all refused;
  - the filter: a request without a token but with an `X-User-Id` header reaches the next filter **without** that
    header. Build requests with `MockServerHttpRequest` and `MockServerWebExchange` (they come with
    `spring-boot-starter-test`) and a small `GatewayFilterChain` of your own that remembers the exchange it got.
- [ ] Postman collection part A, gateway (requests 9 to 14 below), against **your** gateway.
- [ ] `discovery-server/README.md` and `api-gateway/README.md`: what it does, how to run it, the routes, the two
  filters in the order they run, the settings (`JWT_SECRET`), and the tests.

### 5.2 PR 2: ide-service (by Wed 9 Dec: this completes Release 1)

Member 3's Submit needs your ide-service: until it is merged they test with a mock, so merge it as early as you can.
You can start ide-service before PR 1 is merged: work on it on its own branch.

- [ ] ide-service with both endpoints, validation and the error JSON; Swagger summaries.
- [ ] Unit tests: Hello World gives `OK` with its output; two inputs give two runs in order; a missing `;` gives
  `compiled` false and `NOT_RUN`; `int zero = 0; System.out.println(1 / zero);` gives `RUNTIME_ERROR` with
  `ArithmeticException` in `stderr`; `while (true) { }` gives `TIME_LIMIT_EXCEEDED`; an endless `println` gives
  `OUTPUT_LIMIT_EXCEEDED`; the validation rules (language, blank code, 21 inputs). Use the `@TempDir` and timeouts of
  JUnit 5. (Tests that start `javac` work in GitHub Actions too, because the CI has a JDK.)
- [ ] Postman collection part B, ide-service (requests 1 to 8 and 15 below).
- [ ] `ide-service/README.md`, including **why ide-service has no database** (it runs untrusted code, so it keeps no
  data that a student's program could read or change).
- [ ] The "How to run it" section of the main `README.md`: start discovery-server, then each service from IntelliJ
  (the order does not matter), then open http://localhost:8080. List the settings (`JWT_SECRET`, `TUTOR_KEY`,
  `ANTHROPIC_API_KEY`) and where each is set.
- [ ] With Members 2 and 3, try Release 1 in the browser with only the team's services (lesson list, Run, Submit).
  When it works, tell the team: the repository owner creates the release `v1.0.0`.

**Extra (after Wed 9 Dec, by Sat 12 Dec), only when PR 2 is merged: Docker** for the whole team system. The brief does
not ask for Docker, so do this only if you have time. In a PR 3:

- [ ] Docker:
  - a Dockerfile that builds a service from its folder with Maven (a build stage `FROM maven:3.9-eclipse-temurin-21`
    running `mvn -B -DskipTests package`) and runs the jar in a small `eclipse-temurin:21-jre` image. ide-service
    needs a JDK image (`eclipse-temurin:21-jdk`), because it runs `javac`;
  - `docker-compose.yml` with every service, the environment variables from the contract (`EUREKA_URL`,
    `EUREKA_INSTANCE_HOSTNAME`, `JWT_SECRET`, `TUTOR_KEY`, `ANTHROPIC_API_KEY`), a volume for each database folder,
    health checks on `/actuator/health`, and the ports published on `127.0.0.1` only (Swagger UI then works on your
    PC, but nobody else on the network can reach the services);
  - `.env.example` with every setting (no real keys), and `.env` is already in `.gitignore`;
  - for ide-service: run as a non-root user and limit its memory and CPU, so a student's program cannot harm the
    machine;
  - the "How to run" section of the main `README.md`: `Copy-Item .env.example .env`, then
    `docker compose up --build -d --wait`.
- [ ] Merge as soon as it works, and ask every member to try `docker compose up` on their PC.

**Extra, proposal match:** the proposal says that code runs in an external sandboxed compiler API
(Judge0). Add a second `CodeRunner`, `Judge0Runner`, that sends the code to Judge0 CE (https://judge0.com, free plan
on RapidAPI) and is chosen with the setting `RUNNER_MODE=judge0` (local stays the default). The rest of the service
does not change: that is polymorphism in action. The key goes in `.env`, never in a file in Git.

### 5.3 Your Postman collection

Collection **CodeCraft - Gateway and IDE**, exported to `api-gateway/postman/gateway-and-ide.postman_collection.json`. How to build it: `docs/DEVELOPMENT.md` section 4.

**Requests in your collection** (none needs a login):

| # | Request | Body or headers | Check |
|---|---|---|---|
| 1 | `POST {{baseUrl}}/ide/execute` | `{"sourceCode": "public class Main { public static void main(String[] a) { System.out.println(\"Hello\"); } }"}` | 200, `compiled` true, `runs[0].status` `OK`, `runs[0].stdout` contains `Hello` |
| 2 | same | a program that reads a number and prints it doubled, with `"inputs": ["3", "10"]` | two runs, printing `6` and `20` |
| 3 | same | a program with a missing `;` | 200, `compiled` false, `compileOutput` contains `Main.java`, `runs[0].status` `NOT_RUN` |
| 4 | same | `int zero = 0; System.out.println(1 / zero);` inside `main` | `RUNTIME_ERROR`, `stderr` contains `ArithmeticException` |
| 5 | same | `while (true) { }` inside `main` | `TIME_LIMIT_EXCEEDED` (takes about 5 seconds) |
| 6 | same | `while (true) { System.out.println("spam"); }` inside `main` | `OUTPUT_LIMIT_EXCEEDED` |
| 7 | same | `{"sourceCode": ""}` | 400, `fieldErrors.sourceCode` exists |
| 8 | same | `{"language": "python", "sourceCode": "print(1)"}`, then a valid program with 21 inputs | 400 both times |
| 9 | `GET {{baseUrl}}/lessons` | | 200, and the answer has an `X-Request-Id` header |
| 10 | `GET {{baseUrl}}/lessons` | header `X-Request-Id: postman-check-1` | the answer's `X-Request-Id` is `postman-check-1` |
| 11 | `GET {{baseUrl}}/lessons` | header `Authorization: Bearer not.a.token` | 401 with the error JSON |
| 12 | `POST {{baseUrl}}/submissions` | headers `X-User-Id: 1` and `X-User-Role: TUTOR`, no token, body `{"lessonId": 1, "sourceCode": "x"}` | 401: your gateway removed the forged headers |
| 13 | `GET {{baseUrl}}/internal/submissions/scores` and `GET http://localhost:8080/internal/submissions/scores` | | 404 both times: internal endpoints are not reachable from outside |
| 14 | `GET http://localhost:8761/eureka/apps` | header `Accept: application/json` | 200; `applications.application` lists every running service |
| 15 | `GET {{baseUrl}}/ide/info` | | 200, `runner` `local`, `maxInputs` 20 |

Program texts go into JSON as one line; write `\"` for a `"` inside the Java code, as in request 1.

## 6. How to hand in your work

You make **two pull requests**: PR 1 with discovery-server and api-gateway (5.1, by Mon 7 Dec), and PR 2 with ide-service (5.2, by Wed 9 Dec). Docker, if you have time, is a third one. Each pull request has its own sub-issue on GitHub; write `Closes #<sub-issue>` in it. Name your
branches `member-1/<topic>`, for example `member-1/gateway`, and commit in small steps (for example
`git add discovery-server api-gateway` and `git commit -m "Add routes for the six services to the gateway"`). The full steps are in `docs/DEVELOPMENT.md` section 3.

## 7. Rules

The AI and repository rules are in `docs/DEVELOPMENT.md` section 5. In short: AI tools may help you plan, research,
review and think of tests, but never write, complete or fix your code; you change only the files you own; and the
contract in `docs/API.md` changes only by agreement, in the same pull request as the code.

## 8. Who you work with

- **Member 4** creates the login tokens in user-service; your gateway checks them. Agree on nothing new: the format is
  fixed in section 3.3. Test your gateway with tokens that your unit tests make first, then with Member 4's.
- **Member 3**'s grading-service calls your `POST /ide/execute` for every Submit. Keep its JSON exactly as in the
  contract.
- **Page owners** (Members 2, 3, 4, 5, 6, 7 and 8) put their files in `api-gateway/src/main/resources/static/`. Those
  files are theirs; the rest of `api-gateway/` is yours.
- **Everyone**: when someone needs a new route, a setting or a Docker change, they open an issue for you. You review
  pull requests that touch `docker-compose.yml`, the Dockerfiles or `.github/`.

## 9. Done when

- [ ] All your pull requests are merged, and **Build and test** is green on `main`.
- [ ] Your Postman collection passes twice in a row against the **team's** system (everything from `main`, started
  through the gateway).
- [ ] Every service registers in your Eureka, and every route works through your gateway.
- [ ] Release 1 works in the browser with only the team's services, and `v1.0.0` is created.
- [ ] The main `README.md` says how to run the system: from IntelliJ, or with Docker if you did the Extra.
- [ ] `discovery-server/README.md`, `api-gateway/README.md` and `ide-service/README.md` are written.
- [ ] Swagger UI shows each of your endpoints with a one-line summary (not for Eureka and the gateway).
- [ ] You can explain every line you wrote.

## 10. If you are stuck

See `docs/DEVELOPMENT.md` section 6.
