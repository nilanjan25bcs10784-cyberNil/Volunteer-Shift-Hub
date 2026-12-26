# Volunteer Shift Hub

Spring Boot Labs 02 and 03. A REST API for a directory of volunteer organizers and the shifts they list.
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
| GET | `/api/profiles?page=0&size=10` | 200 | List profiles |
| GET | `/api/profiles/{id}` | 200 | Get one profile |
| PUT | `/api/profiles/{id}` | 200 | Replace a profile |
| PATCH | `/api/profiles/{id}` | 200 | Update some profile fields |
| GET | `/api/profiles/search?tag=environment&page=0&size=10` | 200 | Find profiles by tag |
| POST | `/api/listings` | 201 | Create a shift |
| GET | `/api/listings?page=0&size=10` | 200 | List shifts |
| GET | `/api/listings/{id}` | 200 | Get one shift |
| PUT | `/api/listings/{id}` | 200 | Replace a shift |
| PATCH | `/api/listings/{id}` | 200 | Update some shift fields |
| GET | `/api/listings/search?tag=cleanup&page=0&size=10` | 200 | Find shifts by tag |
| GET | `/api/listings/by-owner/{ownerId}?page=0&size=10` | 200 | List one organizer's shifts |

## Paging

The five collection routes (both lists, both searches, and shifts by owner) accept `page` (default 0, minimum 0)
and `size` (default 10, from 1 to 100). Results are sorted by ID ascending, and the database does the paging.

```json
{
  "content": [],
  "page": 0,
  "size": 10,
  "totalElements": 0,
  "totalPages": 0,
  "first": true,
  "last": true
}
```

A page past the end returns `200` with empty `content` and the correct totals. An unknown owner is a `404`.

## Validation

| Data | Rule |
| --- | --- |
| Profile `name`, shift `title` | Required, 2 to 100 characters after trimming |
| `email` | Required, valid format, at most 254 characters, unique in any case |
| `description` | Required, 5 to 1000 characters after trimming |
| `tags` | Required array of 0 to 10 tags, each 1 to 40 characters after trimming |
| `ownerId` | Required, positive integer, and the profile must exist |
| `id` and `ownerId` in the path | Positive integer |
| Search `tag` | Required, 1 to 40 characters after trimming |

## Errors

`GlobalExceptionHandler` returns every error in one format. `errors` maps field or parameter names to messages,
and is `{}` when the problem is not about one field.

```json
{
  "status": 400,
  "message": "Validation failed",
  "path": "/api/profiles",
  "errors": { "email": "must be a well-formed email address" }
}
```

| Status | When |
| --- | --- |
| 400 | Invalid field, ID, tag, page or size; malformed JSON; wrong type; missing parameter |
| 404 | The profile, shift, owner or route does not exist |
| 405, 406, 415 | Unsupported method, response type or content type |
| 409 | Another profile already uses the contact email |
| 500 | Unexpected error. The cause is logged on the server and not shown to the client |

## Examples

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
- **PATCH** changes only the supplied fields, and `{}` changes nothing. **An explicit `null` returns 400**, which
  replaces the Lab 02 rule of ignoring it. `"tags": []` clears the tags. The patch DTOs are classes and not
  records because Jackson calls a setter only for fields that were sent, which separates omitted from null.
- **Tags** are trimmed, stored in lower case, and de-duplicated. Search matches the
  complete tag in any case, so `EnViRonment` finds `environment` but `environ` does not.
- **Emails** are stored in lower case and are unique in any case. The service checks first, and the database
  constraint covers two requests arriving at the same moment.
- **Trimming** happens when a request DTO is built, so the length rules apply to the trimmed text.
- **Page DTOs** are built from Spring's `Page` inside the service. With no matches, `first` and `last` are both
  true on any page.

## Verification results

Checked on 27 December 2026 with JDK 25 on Windows 11.

| Check | Result |
| --- | --- |
| Automated tests (`mvnw test`) | 80 run, 0 failures |
| Postman collection against the running app | 53 requests, 121 assertions, 0 failures |

| Requirement | Covered by |
| --- | --- |
| Lab 02 requests still work | `VolunteerShiftHubApiTests`, Postman folders 1 and 2 |
| Records survive a restart | `RestartPersistenceTests` |
| Invalid POST, PUT and PATCH leave data unchanged | `Lab03ApiTests`, Postman folder 4 |
| Invalid IDs, tags and paging | `Lab03ApiTests`, Postman folders 3 and 4 |
| All five paged routes, empty and out-of-range pages | `Lab03ApiTests`, Postman folder 3 |
| Missing records, duplicate email, malformed requests | `Lab03ApiTests`, Postman folder 4 |
| Simultaneous duplicate emails create one profile | `simultaneousDuplicateEmailsCreateOneProfile` |
| Unexpected exception returns a safe 500 | `UnexpectedErrorTests` |

### Postman

Import `postman/volunteer-shift-hub.postman_collection.json` and run the whole collection in order. Start with an
empty database, because creating the sample profile twice correctly returns 409.
