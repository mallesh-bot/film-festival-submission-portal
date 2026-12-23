# Film Festival Submission Portal

Spring Boot Lab 02. This is a REST API for filmmakers and the draft film entries they manage. One filmmaker can have many film entries, and every entry must belong to a filmmaker that exists.

**Tech used:** Java 21, Spring Boot 4.2.1, Spring Data JPA, H2 database, Maven

## How to run

You need JDK 21 or above. Maven is not needed because the wrapper is in the repo.

```bash
git clone https://github.com/mallesh-bot/film-festival-submission-portal.git
cd film-festival-submission-portal
./mvnw spring-boot:run
```

On Windows use `.\mvnw.cmd spring-boot:run`.

The app starts on http://localhost:8080

To run the tests: `./mvnw test`

## Database

I used H2 in file mode, so there is nothing to install. The data is saved in `data/filmfestival.mv.db` inside the project folder, and it stays there after a restart. The tables are created automatically on the first run.

To start with an empty database, stop the app and delete the `data` folder.

The connection can be changed with the environment variables `DB_URL`, `DB_USERNAME` and `DB_PASSWORD`. For another database like MySQL, its driver also has to be added in `pom.xml`.

Tables:

- `filmmaker_profile`: id, name, email (unique), bio
- `film_entry`: id, title, synopsis, owner_id (foreign key to `filmmaker_profile`)
- `filmmaker_profile_tags` and `film_entry_tags`: the tags of each record

## Endpoints

| Method | Path | What it does |
|---|---|---|
| POST | `/api/profiles` | create a profile |
| GET | `/api/profiles` | list all profiles |
| GET | `/api/profiles/{id}` | get one profile |
| PUT | `/api/profiles/{id}` | replace a profile |
| PATCH | `/api/profiles/{id}` | change only the given fields |
| GET | `/api/profiles/search?tag=documentary` | find profiles by tag |
| POST | `/api/listings` | create a film entry |
| GET | `/api/listings` | list all film entries |
| GET | `/api/listings/{id}` | get one film entry |
| PUT | `/api/listings/{id}` | replace a film entry |
| PATCH | `/api/listings/{id}` | change only the given fields |
| GET | `/api/listings/search?tag=short-film` | find film entries by tag |
| GET | `/api/listings/by-owner/{ownerId}` | film entries of one filmmaker |

Status codes: 201 for create, 200 for reads and updates, 400 for invalid input, 404 for a missing record or owner, 409 if the email is already used.

## Examples

Create a profile, `POST /api/profiles`

```json
{
  "name": "Mira Sen",
  "email": "mira@example.test",
  "bio": "Independent documentary filmmaker",
  "tags": ["documentary"]
}
```

Response (201)

```json
{
  "id": 1,
  "name": "Mira Sen",
  "email": "mira@example.test",
  "bio": "Independent documentary filmmaker",
  "tags": ["documentary"]
}
```

Create a film entry for Mira, `POST /api/listings`

```json
{
  "title": "Night Market",
  "synopsis": "Short documentary about an evening market",
  "tags": ["short-film"],
  "ownerId": 1
}
```

Change only the title, `PATCH /api/listings/1`

```json
{ "title": "Night Market (final cut)" }
```

The synopsis, tags and owner stay the same.

## DTO decisions

- Each resource has its own CreateRequest, ReplaceRequest, PatchRequest and Response. Entities never leave the service layer.
- **Create:** `name` and `email` are required for a profile, `title` and `ownerId` for a film entry. If the bio, synopsis or tags are missing they are saved as empty.
- **Replace (PUT):** all fields are required because it replaces the full record. An empty bio or an empty tag list is fine, but leaving the field out gives 400.
- **Patch:** every field is optional.
- **Explicit null in PATCH:** null is treated the same as not sending the field, so the old value stays. To clear a bio or synopsis send `""`, and to clear tags send `[]`. Name, email and title cannot be blank.
- The ID is not in any request DTO. If someone sends an `id` in the body it is ignored and the generated one stays.
- The film entry response has only `ownerId`, not the full profile.
- Tags are trimmed and saved in lowercase, so `Drama` and `drama` count as one tag. Search ignores case but needs the full tag, so `docu` does not match `documentary`.
- Emails are also saved in lowercase, so `MIRA@example.test` and `mira@example.test` count as the same email.

## Verification results

There are 9 tests which call the API on an in-memory database, and all 9 pass. I also ran the Postman collection on the running app: 24 requests, 41 checks, 0 failed.

| Check | Result |
|---|---|
| Create, list, get, replace, patch and search for both modules | works, 201 / 200 |
| GET responses have only DTO fields | yes |
| Records after restarting the app | same as before the restart |
| Patch one field | the other fields did not change |
| Patch with `"name": null` | name did not change |
| Search `DocuMentary` and `SHORT-Film` | found the records |
| Search a tag nobody has | 200 with `[]` |
| Invalid email, missing fields, broken JSON, blank tag | 400 |
| Missing profile or listing | 404 |
| Same email again in different case | 409 |
| Listings of an existing owner | 200 with the listings |
| Listings of an unknown owner | 404 |

## Postman collection

Import `postman_collection.json` in Postman and run the full collection from top to bottom. The IDs are saved automatically. Run it on an empty database, because Mira's email can be created only once.
