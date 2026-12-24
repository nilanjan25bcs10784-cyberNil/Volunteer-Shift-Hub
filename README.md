# Volunteer Shift Hub

Spring Boot Lab 02. A REST API for a directory of volunteer organizers and the shifts they list.
Each shift belongs to one organizer, and an organizer can own many shifts.

Built with Java 21+, Spring Boot 4.1.2, Spring Data JPA, Bean Validation, and H2.

## Setup

You need JDK 21 or newer. Maven is not required, because the project includes the Maven wrapper.

| Task | Windows (PowerShell) | macOS / Linux |
| --- | --- | --- |
| Start the app | `.\mvnw.cmd spring-boot:run` | `sh mvnw spring-boot:run` |
| Run the tests | `.\mvnw.cmd test` | `sh mvnw test` |

The API runs at `http://localhost:8080`.

## Database

The app uses H2, a relational database that runs inside the application, so there is nothing to install.

- Data is stored in `data/volunteershifthub.mv.db`, inside the folder you start the app from.
- Hibernate creates the tables on first start, and records are kept between restarts.
- To start again with an empty database, stop the app and delete the `data` folder.
- The username is `sa` with no password. The settings are in `src/main/resources/application.properties`.

| Table | Contents |
| --- | --- |
| `organizer_profiles` | Profiles, with a unique constraint on `email` |
| `organizer_profile_tags` | Causes for each profile |
| `volunteer_shifts` | Shifts, with a required foreign key `owner_id` to `organizer_profiles` |
| `volunteer_shift_tags` | Cause tags for each shift |

## Endpoints

| Method | Path | Success | Purpose |
| --- | --- | --- | --- |
| POST | `/api/profiles` | 201 | Create a profile |
| GET | `/api/profiles` | 200 | List profiles |
| GET | `/api/profiles/{id}` | 200 | Get one profile |
| PUT | `/api/profiles/{id}` | 200 | Replace a profile |
| PATCH | `/api/profiles/{id}` | 200 | Update some profile fields |
| GET | `/api/profiles/search?tag=environment` | 200 | Find profiles by tag |
| POST | `/api/listings` | 201 | Create a shift |
| GET | `/api/listings` | 200 | List shifts |
| GET | `/api/listings/{id}` | 200 | Get one shift |
| PUT | `/api/listings/{id}` | 200 | Replace a shift |
| PATCH | `/api/listings/{id}` | 200 | Update some shift fields |
| GET | `/api/listings/search?tag=cleanup` | 200 | Find shifts by tag |
| GET | `/api/listings/by-owner/{ownerId}` | 200 | List one organizer's shifts |

| Error | When |
| --- | --- |
| 400 | Invalid or missing field, malformed JSON, non-numeric ID, missing or blank search tag |
| 404 | The record or the owner does not exist |
| 409 | Another profile already uses the contact email |

A list or search with no matches returns `200` with `[]`.

### Examples

Create a profile with `POST /api/profiles`:

```json
{
  "name": "River Cleanup Collective",
  "email": "river-team@example.test",
  "description": "Organizes riverside cleanups",
  "tags": ["environment"]
}
```

The response is `201`:

```json
{
  "id": 1,
  "name": "River Cleanup Collective",
  "email": "river-team@example.test",
  "description": "Organizes riverside cleanups",
  "tags": ["environment"]
}
```

Create a shift for that profile with `POST /api/listings`:

```json
{
  "title": "Riverside sorting shift",
  "description": "Saturday 09:00 at the east entrance",
  "tags": ["cleanup"],
  "ownerId": 1
}
```

Change only the description with `PATCH /api/listings/1`. The other fields stay the same:

```json
{ "description": "Sunday 10:00 at the west entrance" }
```

## DTO decisions

- **Field names.** A profile's `description` holds the organization's mission and its `tags` hold the causes.
  A shift's `description` holds the assignment and meeting details.
- **Separate DTOs.** Each resource has its own create, replace, patch, and response record. Controllers never
  receive or return entities.
- **IDs.** Request DTOs have no `id` field. The database generates the ID, and updates never change it.
- **Owner.** Shifts use `ownerId` instead of a nested profile. The service checks that the owner exists.
  PUT and PATCH can move a shift to another existing owner.
- **PUT** needs every editable field. A missing field returns 400.
- **PATCH** changes only the supplied fields. **An explicit `null` is treated the same as a missing field, so the
  current value is kept.** Every field is required on the record, so there is no reason to clear one. A blank
  string or an empty tag list returns 400.
- **Tags** are trimmed, stored in lower case, and de-duplicated. At least one is required. Search matches the
  complete tag in any case, so `EnViRonment` finds `environment` but `environ` does not.
- **Emails** are stored in lower case and are unique in any case. The service checks first, and the database
  constraint covers two requests arriving at the same moment.
- **Errors** use `ResponseStatusException` and Spring Boot's default error body, because a global error handler
  is outside this lab.

## Verification results

Checked on 25 December 2026 with JDK 25 on Windows 11.

| Check | Result |
| --- | --- |
| Automated tests (`mvnw test`) | 17 run, 0 failures |
| Postman collection against the running app | 26 requests, 40 assertions, 0 failures |
| Stop and restart the app, then compare the profile and shift lists | Identical |

| Lab requirement | Covered by |
| --- | --- |
| Create, list, retrieve, replace, patch, search | Tests and Postman folders 1 and 2 |
| GET returns only DTO fields | `readsReturnExactlyTheDtoFields` |
| Records survive a restart | `RestartPersistenceTests` and the manual restart |
| PATCH keeps other fields, null is ignored | `patchChangesOnlySuppliedFieldsAndIgnoresNull` |
| Mixed-case search, each record once | `tagSearchIgnoresCaseMatchesWholeTagsAndReturnsEachRecordOnce` |
| No results | `emptyResultsAreEmptyArrays` |
| Invalid input | `invalidProfilesAreRejected`, `otherInvalidInputIsRejected`, `replaceNeedsEveryField` |
| Missing record, unknown owner | `missingRecordsAndOwnersAreNotFound` |
| Duplicate email | `duplicateEmailIsAConflictInAnyCase` |

### Postman

Import `postman/volunteer-shift-hub.postman_collection.json` and run the whole collection in order. Start with an
empty database, because creating the sample profile twice correctly returns 409.
