# DevConnect — Spring Boot Lab 01

Group B. Based on [DevConnectGroupB](https://github.com/ayushsharmasst/DevConnectGroupB), retaining `com.devconnect.DevConnect`, the layered structure, and the Developer, Skill, Project and ProjectMember relationships.

## Setup

Install JDK 17 or later and set `JAVA_HOME` to the JDK directory. The Maven wrapper downloads Maven automatically.

```powershell
.\mvnw.cmd verify
.\mvnw.cmd spring-boot:run
```

On macOS/Linux, use `./mvnw` instead. The API runs at `http://localhost:8080`. `PORT` can override the port.

The default database is a persistent H2 file at `./data/devconnect`. JPA creates/updates its schema. Restarting the application retains records. Tests use separate temporary/in-memory databases. The local database files are ignored by Git.

To use PostgreSQL instead, create an empty database and a user with schema permissions, then set connection details in your shell before starting:

```powershell
$env:DB_URL='jdbc:postgresql://localhost:5432/devconnectB'
$env:DB_USERNAME='your_database_user'
$env:DB_PASSWORD=Read-Host 'Database password'
.\mvnw.cmd spring-boot:run
```

No database credentials need to be added to source files. With no overrides, the local H2 database uses username `sa` and an empty password.

## Endpoints

All module routes start with `/api/v1`.

| Method | Path | Behavior |
| --- | --- | --- |
| POST | `/developers` | Create developer, 201 |
| GET | `/developers` | List developers, 200 |
| GET | `/developers/{id}` | Retrieve developer, 200 |
| PUT | `/developers/{id}` | Replace editable fields, 200 |
| PATCH | `/developers/{id}` | Update supplied non-null fields, 200 |
| GET | `/developers/search?skill=Java` | Search developer skills, 200 |
| POST | `/projects` | Create project, 201 |
| GET | `/projects` | List projects, 200 |
| GET | `/projects/{id}` | Retrieve project, 200 |
| PUT | `/projects/{id}` | Replace editable fields, 200 |
| PATCH | `/projects/{id}` | Update supplied non-null fields, 200 |
| GET | `/projects/search?skill=Java` | Search owner/member skills, 200 |
| GET | `/projects/developer/{developerId}` | Projects owned by or joined by a developer, 200 |
| DELETE | `/projects/{id}` | Delete project and its membership rows, 204 |
| POST | `/skills` | Create a reusable skill, 201 |
| GET | `/skills` | List skills and their IDs, 200 |

`/health` and `/api/v1/status` remain available. Empty lists/searches return `200` with `[]`. Missing records and referenced IDs return `404`; malformed/missing required input returns `400`; applicable uniqueness conflicts return `409`. Searches match complete skill names case-insensitively and return each record once.

## DTO contracts

Developer POST and PUT share `CreateDeveloperRequestDTO` because their editable-field contracts are identical:

| Fields | Contract |
| --- | --- |
| `name`, `email`, `phoneNumber`, `bio` | Required nonblank strings |
| `city`, `gitHubUrl`, `linkedInUrl` | Optional strings |
| `yearsOfExperience` | Optional finite, nonnegative number |
| `skillIds` | Existing skill IDs; duplicates collapse to one relationship |

Email, phone number and nonempty profile URLs must be unique across developers. Email conflict checks ignore case. Responses contain these fields, `developerId`, `createdAt`, and `updatedAt`. Relationships appear as skill IDs, without nested entity graphs.

Project POST and PUT share `CreateProjectRequestDTO`:

| Fields | Contract |
| --- | --- |
| `title`, `description` | Required nonblank strings |
| `status` | Required: `OPEN`, `IN_PROGRESS`, `COMPLETED`, or `CANCELLED` |
| `ownerId` | Required existing developer ID |
| `members` | Optional list of `{ "developerId": 2, "memberRole": "CONTRIBUTOR" }` |

Member roles are `OWNER`, `ADMIN`, `MENTOR`, or `CONTRIBUTOR`. Every member must reference an existing developer, and a developer can appear only once per project's member list (`409` otherwise). Project titles are not unique in the Group B model. Responses contain `projectId`, title, description, status, ownerId, members, createdAt, and updatedAt. Member responses contain developerId, memberRole, and server-controlled joinedAt; they never embed developers or projects.

Skill requests contain required `name` and `category`; responses add `skillId`. Duplicate names return `409` case-insensitively. Create skills first, then use returned IDs in developer requests.

POST/PUT never accept generated IDs or timestamps as editable fields. PUT preserves the existing ID and creation timestamp, requires the mandatory fields, clears omitted optional scalar fields, and replaces omitted collections with empty lists. PATCH uses separate DTOs: omitted fields and explicit JSON `null` both leave values unchanged. A supplied collection replaces the collection; `[]` clears it. PATCH can clear optional profile URLs with `""`; use PUT to clear other nullable scalar fields. Existing project members retain joinedAt when their roles change.

## Verification

`mvnw verify` runs actual HTTP requests against a randomly assigned local port, exercising create/list/get/PUT/PATCH for both modules, matching and nonmatching skill searches, owned/member project lookup, duplicate conflicts, missing IDs, invalid requests, rollback after failed updates, bounded responses, and project deletion.

`PersistenceRestartTests` starts the application against a temporary H2 file, creates and patches records over HTTP, closes the entire application, starts it again, and checks records, timestamps, skills and memberships over HTTP.

See [API_CHECKLIST.md](API_CHECKLIST.md) for equivalent manual requests. All required lab operations are implemented. PostgreSQL connection support is included; automated verification uses H2.
