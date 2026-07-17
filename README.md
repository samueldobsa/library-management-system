# Simple Library Management System

A small Spring Boot application for managing books and their physical copies through both a REST API and a server-rendered web interface. The project is intentionally kept compact: REST controllers expose DTOs, the MVC controller renders Thymeleaf views, services contain the shared business rules, Spring Data JPA handles persistence, and Flyway owns the PostgreSQL schema.

## Features

- CRUD operations for books
- Book details with physical copies
- Creating copies and changing their availability
- Pagination and allow-listed sorting for the book list
- ISBN-10 and ISBN-13 checksum validation and normalization
- Input validation and consistent JSON error responses
- PostgreSQL schema managed by Flyway
- Swagger UI and generated OpenAPI documentation
- Responsive server-rendered Thymeleaf frontend
- Unit tests for services and isolated MockMvc tests for REST and MVC controllers

## Technology stack

- Java 21
- Spring Boot 4.1
- Spring Web MVC
- Thymeleaf
- Spring Data JPA and Hibernate
- Bean Validation
- PostgreSQL 17
- Flyway
- Springdoc OpenAPI 3
- Maven Wrapper
- JUnit 5, Mockito, AssertJ, and MockMvc
- Docker Compose

## Prerequisites

- JDK 21 available as `java`
- Docker with Docker Compose support
- Git

No local Maven installation is needed because the Maven Wrapper is included.

## Run from a clean clone

```bash
git clone <repository-url>
cd library-management-system
docker compose up -d
./mvnw spring-boot:run
```

Docker Compose waits for PostgreSQL through its healthcheck. During application startup, Flyway creates the schema and Hibernate validates that the JPA entities match it.

The application is then available at:

- Web interface: `http://localhost:8080/books`
- API base URL: `http://localhost:8080/api/books`
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

## Tests and build

The unit and controller tests do not require Docker or a running database.

```bash
./mvnw test
./mvnw clean package
```

## Stop or reset PostgreSQL

Stop the containers while retaining the database volume:

```bash
docker compose down
```

Stop the containers and permanently delete the local database volume:

```bash
docker compose down -v
```

## Database configuration

The defaults are intended only for local development:

| Setting | Application environment variable | Default |
|---|---|---|
| JDBC URL | `DB_URL` | `jdbc:postgresql://localhost:5432/library` |
| User | `DB_USERNAME` | `library` |
| Password | `DB_PASSWORD` | `library` |
| Compose database name | `DB_NAME` | `library` |
| Published host port | `DB_PORT` | `5432` |

For example:

```bash
export DB_URL=jdbc:postgresql://localhost:55432/library
export DB_USERNAME=library
export DB_PASSWORD=local-secret
export DB_PORT=55432
docker compose up -d
./mvnw spring-boot:run
```

When overriding `DB_NAME` or `DB_PORT`, set `DB_URL` to the matching database name or port. Docker Compose automatically reads a local `.env` file; the application itself reads operating-system environment variables. Local `.env` files are ignored by Git.

## Web interface

The Thymeleaf frontend uses the same `BookService` and `BookCopyService` as the REST API. It does not make HTTP calls back to the application and does not duplicate business rules.

| Method | Path | Description |
|---|---|---|
| `GET` | `/books` | Paginated and sortable book catalogue |
| `GET` | `/books/new` | New book form |
| `POST` | `/books` | Create a book |
| `GET` | `/books/{id}` | Book detail and physical copies |
| `GET` | `/books/{id}/edit` | Edit book form |
| `POST` | `/books/{id}` | Save book changes |
| `POST` | `/books/{id}/delete` | Delete a book |
| `POST` | `/books/{id}/copies` | Add an available copy |
| `POST` | `/books/{bookId}/copies/{copyId}/availability` | Change copy availability |

Validation errors and duplicate title/ISBN conflicts are displayed directly in the form next to the relevant field. Successful form actions use redirects and a short confirmation message, preventing accidental duplicate form submissions on browser refresh.

## REST API

| Method | Path | Description | Success |
|---|---|---|---|
| `GET` | `/api/books` | Paginated list of books without copies | `200` |
| `POST` | `/api/books` | Create a book | `201` |
| `GET` | `/api/books/{id}` | Book detail including all copies | `200` |
| `PUT` | `/api/books/{id}` | Update only the supplied book fields | `200` |
| `DELETE` | `/api/books/{id}` | Delete a book and its copies | `204` |
| `GET` | `/api/books/{id}/copies` | List all copies of the book | `200` |
| `POST` | `/api/books/{id}/copies` | Add an available copy; no body is required | `201` |
| `PUT` | `/api/books/{id}/copies/{copyId}` | Update copy availability | `200` |

`POST` endpoints return a `Location` response header. Missing resources return `404`, invalid requests return `400`, and duplicate titles or ISBNs return `409`.

### Create a book

```bash
curl -i -X POST http://localhost:8080/api/books \
  -H 'Content-Type: application/json' \
  -d '{
    "title": "Clean Code",
    "author": "Robert C. Martin",
    "isbn": "978-0132350884",
    "publishedYear": 2008
  }'
```

ISBN is returned in normalized form (`9780132350884`).

### List books with pagination and sorting

```bash
curl 'http://localhost:8080/api/books?page=0&size=10&sortBy=title&sortDirection=asc'
```

Defaults are `page=0`, `size=20`, `sortBy=title`, and `sortDirection=asc`. Maximum page size is 100. Allowed sort fields are `id`, `title`, `author`, `isbn`, and `publishedYear`; allowed directions are `asc` and `desc`.

The list response contains `content`, `page`, `size`, `totalElements`, `totalPages`, `first`, and `last`.

### Get book detail

```bash
curl http://localhost:8080/api/books/1
```

### Partially update a book using PUT

```bash
curl -X PUT http://localhost:8080/api/books/1 \
  -H 'Content-Type: application/json' \
  -d '{"title":"Clean Code, Second Edition"}'
```

Omitted fields remain unchanged. A field explicitly sent as `null` is invalid.

### Add and update a copy

```bash
curl -i -X POST http://localhost:8080/api/books/1/copies

curl -X PUT http://localhost:8080/api/books/1/copies/1 \
  -H 'Content-Type: application/json' \
  -d '{"available":false}'
```

## Validation rules

- `title` and `author` are required, trimmed, non-blank, and limited to 200 characters.
- `title` is unique.
- `isbn` is required, unique, limited to 32 input characters, and must be a valid ISBN-10 or ISBN-13 including its checksum.
- Spaces and hyphens are removed from ISBN values before comparison and storage; `x` is uppercased for ISBN-10.
- `publishedYear` is required, positive, and cannot be later than the current year.
- `available` is required when updating a copy.
- A copy can be updated only below the book to which it belongs.

Validation failures use one response shape. Field-specific failures are included in `fieldErrors`; stack traces, SQL, and internal exception details are never returned.

```json
{
  "timestamp": "2026-07-17T12:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Request validation failed",
  "path": "/api/books",
  "fieldErrors": {
    "isbn": "must be a valid ISBN-10 or ISBN-13"
  }
}
```

## Database migrations

Flyway migration `V1__create_library_schema.sql` creates `books` and `book_copies`, named unique constraints for title and ISBN, required columns, an ISBN format check, a positive-year check, the foreign key, its index, and the default availability value.

The foreign key uses `ON DELETE CASCADE`; the JPA relationship also uses cascading and orphan removal. Hibernate runs with `ddl-auto=validate`, so it never creates or modifies the schema. Open Session in View is disabled.

The current-year rule and ISBN checksum are enforced in application validation. Dynamic current dates and checksum algorithms are deliberately not embedded in a database check constraint; the database still protects required values, normalized ISBN shape, uniqueness, positive years, ownership, and defaults.

## Implementation decisions and assignment clarifications

- The assignment calls the book update endpoint `PUT` but shows a partial request. Therefore `PUT /api/books/{id}` deliberately performs a partial update.
- The heading in the assignment mentions “available copies”, while its example contains both available and unavailable copies. Therefore `GET /api/books/{id}/copies` returns all copies.
- Every new copy is available by default in both Java and PostgreSQL.
- Deleting a book deletes all of its copies.
- ISBN is normalized before uniqueness checks and storage, so formatted and unformatted variants are the same ISBN.
- The pagination bonus is implemented directly on `GET /api/books`, so that endpoint returns a page object rather than a bare JSON array.
- The detail repository query fetches copies with an entity graph, avoiding lazy-loading/N+1 issues after Open Session in View is disabled.
- Entities are never returned by controllers, preventing persistence details and cyclic relationships from leaking into JSON.
- No security was added because authentication and authorization are outside the assignment scope.
- The optional frontend is implemented with server-rendered Thymeleaf and plain responsive CSS; it has no JavaScript framework or frontend build system.

## Project structure

```text
src/main/java/.../
├── config          OpenAPI configuration
├── controller      REST endpoints and a separate MVC view controller
├── dto             Request and response contracts
├── entity          JPA entities
├── exception       API exceptions and global error handling
├── mapper          Small manual entity-to-DTO mapper
├── repository      Spring Data repositories
├── service         Business logic and transactions
└── validation      ISBN, year, and partial-update validation

src/main/resources/
├── templates       Thymeleaf book list, detail, form, and error views
└── static/css      Responsive frontend styles
```
