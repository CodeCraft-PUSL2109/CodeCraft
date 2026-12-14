# CodeCraft – Leaderboard Snapshots

## Overview
The Leaderboard Snapshots module allows tutors to create and manage saved copies of leaderboard rankings.

## Features
- Create leaderboard snapshots.
- View all saved snapshots.
- View snapshot details by ID.
- Delete existing snapshots.
- Store snapshot information in an H2 database.
- Display snapshots through a web-based interface.

## Technology Stack
- Java 21
- Spring Boot
- Spring Data JPA
- Hibernate
- H2 Database
- HTML, CSS and JavaScript
- Maven
- Postman

## API Endpoints

Base URL: `http://localhost:8085`

| Method | Endpoint | Description |
|---|---|---|
| POST | `/leaderboard/snapshots` | Create a snapshot |
| GET | `/leaderboard/snapshots` | Get all snapshots |
| GET | `/leaderboard/snapshots/{id}` | Get snapshot details |
| DELETE | `/leaderboard/snapshots/{id}` | Delete a snapshot |

## Request Headers

Snapshot creation and deletion require:

```http
X-User-Id: 1
X-User-Role: TUTOR
```

## Create Snapshot Request

```json
{
  "label": "December Snapshot",
  "sort": "score"
}
```

Supported sorting options:
- score
- solved
- accuracy

## Frontend

Open the following URL after starting the API gateway and leaderboard service:

`http://localhost:8080/snapshots.html`

The frontend provides:
- Snapshot creation form
- Saved snapshots table
- View snapshot details
- Delete snapshot option

## Running the Service

Run the following command from the leaderboard-service directory:

```bash
./mvnw spring-boot:run
```

On Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

## Running Tests

```powershell
.\mvnw.cmd test
```

## Postman Collection

The Postman collection is available at:

`postman/leaderboard-snapshots.postman_collection.json`

Import this JSON file into Postman to test the snapshot API endpoints.

## Integration Note

Snapshot creation depends on the main leaderboard ranking endpoint:

`GET /leaderboard?sort=score&limit=100`

This endpoint is provided by the main leaderboard functionality. Full integration testing requires that endpoint to be available.