# CodeCraft

A zero-setup, browser-based Java tutoring and automated grading platform, built as Spring Boot microservices.
PUSL2109 Advanced Software Engineering group project.

**The problem.** In introductory programming modules many students have no working Java set-up on their own or the
lab's computers, classes are large, and feedback on code comes late or as a simple completion check. Beginners lose
motivation and lean on AI tools without learning the logic, and lecturers cannot see where the class struggles.

**Our solution.** Students read a lesson, write Java in the browser, run it, and submit it to be graded at once against
visible and hidden tests and code-structure rules. An AI tutor gives hints that never give the answer away. Students
follow their progress on their profile and on a leaderboard; tutors write lessons and see how the class is doing.

> **Status: under construction.** Each member builds one part, following their guide in [docs/guides](docs/guides)
> and the API contract in [docs/API.md](docs/API.md). How we work: [CONTRIBUTING.md](CONTRIBUTING.md) and
> [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md).

## Architecture

```mermaid
flowchart LR
    B[Browser, Postman, Swagger] --> G[API gateway :8080]
    G --> L[lesson-service :8081]
    G --> S[grading-service :8082]
    G --> I[ide-service :8083]
    G --> U[user-service :8084]
    G --> R[leaderboard-service :8085]
    G --> A[ai-tutor-service :8086]
    S -->|tests and rules| L
    S -->|compile and run| I
    U -->|progress| S
    R -->|students| U
    R -->|marks| S
    A -->|lesson| L
    A -->|grading result| S
    E[(Eureka :8761)]
```

Every service registers with the Eureka discovery server and finds the others by name. The gateway is the single
entry point: it routes `/api/...` to the services, logs every call with a request id, checks the login token, and
serves the web pages.

| Service | Port | What it does | Its own data |
|---|---|---|---|
| discovery-server | 8761 | Eureka: where every service runs | none |
| api-gateway | 8080 | Routing, request log, login check, web pages | none |
| lesson-service | 8081 | Lessons with theory, starter code, tests and rules: CRUD, search, filters | lessons |
| grading-service | 8082 | Grades a Submit with interchangeable grading strategies; history and class statistics | submissions |
| ide-service | 8083 | Compiles and runs Java safely, with time, output and memory limits | none, on purpose |
| user-service | 8084 | Student and tutor accounts, login tokens, profile statistics and skill levels | accounts |
| leaderboard-service | 8085 | Rankings with interchangeable ranking strategies, and saved snapshots | snapshots |
| ai-tutor-service | 8086 | Hints that never give the answer away, from an AI model or built-in rules | hint history |

## Team

| Member | Name | GitHub username | Builds |
|---|---|---|---|
| 1 | Thathsara Hettiarachchi | [ThathsaraHettiarachchi](https://github.com/ThathsaraHettiarachchi) | Eureka discovery server, API gateway, ide-service |
| 2 | Sasanka Kumara | [killersaxsa](https://github.com/killersaxsa) | lesson-service; lesson list and tutor pages; shared page helpers |
| 3 | Thulnith Jayawickrama | [Senhirutj](https://github.com/Senhirutj) | grading-service; lesson page |
| 4 | Maheshi Sanjeewani | [MaheshiSanjeewani](https://github.com/MaheshiSanjeewani) | user-service: sign-up, login and accounts; log in and sign up pages |
| 5 | Gimshan Nethsara Bandaranayake | [gima20061](https://github.com/gima20061) | leaderboard-service: standings and snapshots; snapshots page |
| 6 | Thanuja Atulugama | [atulugamaweditha11-dev](https://github.com/atulugamaweditha11-dev) | ai-tutor-service; hint card |
| 7 | WGC isidhara | [chamath04-cyber](https://github.com/chamath04-cyber) | leaderboard-service: ranking strategies; leaderboard page |
| 8 | Kawya Warshani |  | user-service: profile statistics; profile page; tutor's Students section |

Who owns which folder: [CONTRIBUTING.md](CONTRIBUTING.md#who-owns-what).

## How to run it

Member 1 completes this section with Release 1 (Wed 9 Dec). Until then, each service's own `README.md` explains how to
run it from IntelliJ.

## Releases

| Release | Date | What it adds |
|---|---|---|
| 1, Core MVP (`v1.0.0`) | Wed 9 Dec 2026 | Eureka, API gateway, lesson-service, grading-service, ide-service and the lesson pages |
| 2, Extended System (`v2.0.0`) | Sat 12 Dec 2026 | user-service, leaderboard-service, ai-tutor-service and their pages |

## Use of generative AI

This coursework allows AI tools in an assistive role only. We used an AI tool to explore the idea and plan the
project (A1, A2), to suggest the architecture, the split into services and the API contract in `docs/API.md` (A3), and
to suggest test cases (A9). The repository's setup files (the outline of this README, `CONTRIBUTING.md`,
`docs/API.md`, the CI workflow and the GitHub templates) were drafted with an AI tool and reviewed by the team. The
application code in this repository is written by the team members, as the commit history shows. Each member's use of AI is listed in the Generative AI Declaration appendix of our report.
