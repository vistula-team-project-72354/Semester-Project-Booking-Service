# Booking Service

Appointment booking for a small salon-style business: a client picks a service
and a free time, staff confirm or decline the request, and the server makes sure
two bookings can never hold the same slot.

Semester Project for **Team Project – IT**, Vistula University.

| | |
| --- | --- |
| Repository | <https://github.com/vistula-team-project-72354/Semester-Project-Booking-Service> |
| Students | Kateryna Kalyna (ID 72354), Denys Rybka (ID 71661) |
| Stack | Java 21, Spring Boot 4.2.0, Spring Data JPA, H2 / PostgreSQL |
| Demonstration | reproducible local run, one command — see [Deployment](#deployment) |

## What it does

A visitor opens the booking page and goes through three steps:

1. picks a service and a day;
2. picks a start time from the slots that are **actually free** on that day —
   the list is computed by the server from the service duration, the opening
   hours and the bookings that already exist;
3. leaves a name and a phone number and sends the request.

The request is stored as `NEW`. Staff open the management page and move it
through the workflow: confirm it, decline it, or mark a confirmed booking as
done. A declined booking releases its slot, so the time becomes bookable again.

This is not a set of CRUD forms over a table: the interesting part is that the
server owns the rules. The client never sends an end time, never sends a status,
and never decides whether a slot is free.

## Screenshots

**Booking page.** The 09:00–09:45 slots are missing because a 45-minute haircut
is already booked at 09:00; the first free start is 09:45.

![Booking page](docs/screenshots/booking-form.jpg)

**Management page.** One card per booking, with only the transitions the server
allows for that status.

![Management page](docs/screenshots/admin-bookings.jpg)

**Mobile.** The layout is mobile-first; the slot grid reflows to three columns.

![Booking page on a phone](docs/screenshots/booking-form-mobile.jpg)

## Architecture

```
pl.vistula.booking
├── api            REST controllers, request/response DTOs, error handling
│   ├── dto        records that define the JSON contract
│   └── error      ApiError shape + @RestControllerAdvice
├── config         booking properties, Clock bean, demo data
├── domain         JPA entities and the status rules
├── repository     Spring Data repositories
└── service        use cases: catalog, bookings, availability
```

Four layers, one direction of dependencies: `api → service → repository →
domain`. Controllers hold no business rules; they map HTTP to a use case and
back.

### Data model

**`service_offerings`** — what can be booked: `name`, `durationMinutes`,
`price`, `active`, `createdAt`.

**`bookings`** — a request for one service at one time: `serviceOffering`
(many-to-one), `customerName`, `customerPhone`, `customerEmail`, `startsAt`,
`endsAt`, `status`, `note`, `createdAt`, `updatedAt`.

`endsAt` is stored rather than derived on read: if the service duration is
edited later, bookings that already exist must keep the time they were made for.

### Rules the server enforces

- **No overlap.** Two bookings for the same service may not overlap. Intervals
  are half-open, so a booking that ends at 10:00 and one that starts at 10:00 do
  not collide. Checked in SQL (`BookingRepository.existsOverlapping`) rather
  than in Java, so a concurrent request cannot slip past a stale read.
- **Opening hours.** A booking must start no earlier than `opens-at` and *end*
  no later than `closes-at` — enforced on write, not only when listing free
  slots.
- **Status workflow.** `NEW → CONFIRMED | DECLINED`, `CONFIRMED → DONE |
  DECLINED`; `DONE` and `DECLINED` are final. The table lives in
  `BookingStatus.canTransitionTo`, so the API, the service layer and the UI all
  read the same source.
- **Which statuses hold a slot.** `NEW` and `CONFIRMED` occupy their time;
  `DECLINED` and `DONE` do not. That is one method, `occupiesSlot()`, used both
  by the overlap query and by the availability calculator.
- **A service with bookings cannot be deleted** — the request is refused with
  409 instead of cascading.

### Front end

Plain HTML, CSS and JavaScript in `src/main/resources/static`, served by the
same Spring Boot application. No framework and no build step: the project
produces a single artifact.

- `index.html` + `js/booking.js` — the public three-step form.
- `admin.html` + `js/admin.js` — the staff screen.
- `js/api.js` — a thin `fetch` wrapper that turns any non-2xx response into an
  `ApiError` carrying the server's field problems.
- `js/ui.js` — shared DOM helpers.

The form is marked `novalidate` on purpose: the server validates every field,
and its 400 response is printed under the matching input. Two validators would
mean two different sets of messages.

The management page is **unauthenticated on purpose**, and says so on screen:
the write endpoints stay open so the API can be reviewed without credentials.
A real deployment would put authentication in front of it.

## Running it

Requirements: **JDK 21 or newer**. Maven is not needed — the repository ships
the Maven Wrapper.

```bash
git clone https://github.com/vistula-team-project-72354/Semester-Project-Booking-Service.git
cd Semester-Project-Booking-Service
./mvnw spring-boot:run
```

On Windows use `mvnw.cmd spring-boot:run`.

Then open:

| URL | What it is |
| --- | --- |
| <http://localhost:8080/> | booking page |
| <http://localhost:8080/admin.html> | management page |
| <http://localhost:8080/api/info> | application identity |
| <http://localhost:8080/h2-console> | database browser (JDBC URL `jdbc:h2:file:./data/bookings`, user `sa`, no password) |

On first start the catalog is seeded with six demo services (five active, one
archived) so the pages are not empty. Seeding happens **only when the table is
empty**, so it never overwrites real data.

Run the tests with:

```bash
./mvnw clean test
```

### Storage

The default is **H2 in file mode** (`./data/bookings.mv.db`), so data survives a
restart — the project requires persistent storage, which in-memory H2 would not
provide. The `data/` directory is git-ignored.

Note that H2 file mode locks the file: only one instance of the application can
run at a time against the same database.

The PostgreSQL driver is on the classpath, so no rebuild is needed to switch.
Point the application at another database with environment variables:

| Variable | Default |
| --- | --- |
| `DATABASE_URL` | `jdbc:h2:file:./data/bookings` |
| `DATABASE_USER` | `sa` |
| `DATABASE_PASSWORD` | *(empty)* |

### Configuration

| Property | Default | Meaning |
| --- | --- | --- |
| `app.booking.opens-at` | `09:00` | first time a booking may start |
| `app.booking.closes-at` | `18:00` | time by which a booking must end |
| `app.booking.slot-step-minutes` | `15` | granularity of the offered start times |
| `app.booking.seed-demo-data` | `true` | insert the demo catalog into an empty database |

Opening hours and the slot step are configuration, not constants in the code, so
the schedule can change without a recompile.

## REST API

All endpoints are under `/api`, all bodies are JSON.

| Method | Path | Purpose |
| --- | --- | --- |
| `GET` | `/api/info` | application and team identity |
| `GET` | `/api/stats` | booking totals by status and service, plus completed revenue |
| `GET` | `/api/services?active=true` | list services, optionally only active ones |
| `GET` | `/api/services/{id}` | one service |
| `POST` | `/api/services` | create a service |
| `PUT` | `/api/services/{id}` | replace a service |
| `DELETE` | `/api/services/{id}` | delete a service (409 if it has bookings) |
| `GET` | `/api/services/{id}/availability?date=2026-12-09` | free start times for that day |
| `GET` | `/api/bookings?status=NEW&serviceId=2` | list bookings, both filters optional |
| `GET` | `/api/bookings/{id}` | one booking |
| `POST` | `/api/bookings` | create a booking request |
| `PUT` | `/api/bookings/{id}/status` | move a booking through the workflow |
| `DELETE` | `/api/bookings/{id}` | delete a booking |

Status codes in use: `200`, `201` with a `Location` header, `204`, `400` with a
per-field breakdown, `404`, `405`, `409`.

Errors raised by the application — `400`, `404`, `409` — come back in the
`ApiError` shape shown below. `405`, and `404` for a path no controller maps,
are produced by Spring *before* a controller is chosen, so the
`@RestControllerAdvice` (scoped to `pl.vistula.booking.api`) never sees them and
they carry Spring's own shorter body.

### Examples

**Booking statistics**

```bash
curl http://localhost:8080/api/stats
```

Captured after completing one booking in the demo catalogue.

```json
{
  "totalBookings": 1,
  "byStatus": {
    "NEW": 0,
    "CONFIRMED": 0,
    "DECLINED": 0,
    "DONE": 1
  },
  "byService": [
    { "serviceId": 1, "serviceName": "Consultation", "bookings": 1, "completed": 1 }
  ],
  "completedRevenue": 40.00
}
```

`byStatus` always carries all four statuses, so a caller never has to tell
"none" apart from "not reported". `byService` lists only services that have at
least one booking, ordered by booking count descending.

Completed revenue uses the current price of each service. Price edits also affect
reported revenue for past bookings.

**Free times for a service on a given day**

```bash
curl "http://localhost:8080/api/services/2/availability?date=2026-12-09"
```

```json
{
  "serviceId": 2,
  "serviceName": "Haircut",
  "date": "2026-12-09",
  "durationMinutes": 45,
  "slotStepMinutes": 15,
  "opensAt": "09:00:00",
  "closesAt": "18:00:00",
  "freeSlots": ["09:45:00", "10:00:00", "10:15:00"]
}
```

**Create a booking**

```bash
curl -X POST http://localhost:8080/api/bookings \
  -H "Content-Type: application/json" \
  -d '{
        "serviceId": 2,
        "customerName": "Anna Nowak",
        "customerPhone": "+48 601 234 567",
        "customerEmail": "anna@example.com",
        "startsAt": "2026-12-09T09:00:00",
        "note": "First visit"
      }'
```

`201 Created`, `Location: http://localhost:8080/api/bookings/1`:

```json
{
  "id": 1,
  "service": { "id": 2, "name": "Haircut", "durationMinutes": 45 },
  "customerName": "Anna Nowak",
  "customerPhone": "+48 601 234 567",
  "customerEmail": "anna@example.com",
  "startsAt": "2026-12-09T09:00:00",
  "endsAt": "2026-12-09T09:45:00",
  "status": "NEW",
  "note": "First visit",
  "createdAt": "2026-12-08T13:26:52.390248900Z",
  "updatedAt": "2026-12-08T13:26:52.390248900Z"
}
```

The request carries no `endsAt` and no `status`: the end is derived from the
service duration and a new booking is always `NEW`. Accepting either from the
client would let a caller book a 15-minute slot for a two-hour service, or
create an already-confirmed booking.

**Confirm it**

```bash
curl -X PUT http://localhost:8080/api/bookings/1/status \
  -H "Content-Type: application/json" \
  -d '{"status": "CONFIRMED"}'
```

**Booking a taken slot** — `409 Conflict`:

```json
{
  "timestamp": "2026-12-08T13:26:44.638761400Z",
  "status": 409,
  "error": "Conflict",
  "message": "Service 2 is already booked between 2026-12-09T09:00 and 2026-12-09T09:45",
  "path": "/api/bookings",
  "fields": null
}
```

**Invalid input** — `400 Bad Request`, one entry per field:

```json
{
  "timestamp": "2026-12-08T13:26:44.751846100Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Request body failed validation",
  "path": "/api/bookings",
  "fields": [
    { "field": "customerName", "message": "Enter a name." },
    { "field": "customerPhone", "message": "Use 7-40 characters: digits, spaces, (), - and an optional leading +." }
  ]
}
```

The message does not repeat the field name — `field` already carries it, which
lets the booking page print the message directly under the matching input.

## Tests

38 tests, run with `./mvnw clean test`. They go through the real HTTP layer with
`MockMvc` against an in-memory database, so the JSON contract and the status
codes are covered, not only the service classes.

| Test class | Covers |
| --- | --- |
| `InfoControllerTest` | identity endpoint |
| `ServiceApiTest` | service CRUD, validation, delete refused while bookings exist |
| `BookingApiTest` | booking CRUD, overlap, opening hours, the whole status workflow, filters |
| `StatsApiTest` | empty statistics, status counts, per-service ordering and completed revenue |
| `AvailabilityApiTest` | free-slot calculation, with a fixed `Clock` so "today" is deterministic |
| `StaticContentTest` | the welcome page forward and the static assets |

`Clock` is injected as a bean rather than called as `LocalDate.now()`, which is
what makes the availability tests reproducible.

## Team and contributions

| | |
| --- | --- |
| **Kateryna Kalyna** (72354) | Domain model and status workflow, repositories, service layer, availability calculation, the whole REST API and error handling, both web pages, the test suite, this README. |
| **Denys Rybka** (71661) | Implemented `GET /api/stats`, JPQL aggregation for booking counts and completed revenue, and two API integration tests. |

Collaboration is visible in the repository history: work lands through pull
requests rather than direct pushes to `main`.

- [PR #1 — services and bookings CRUD, status workflow, availability](https://github.com/vistula-team-project-72354/Semester-Project-Booking-Service/pull/1)

## Deployment

The application is delivered as a **reproducible local run** rather than a
hosted instance. On any machine with JDK 21 or newer, `./mvnw spring-boot:run`
brings up the whole thing on <http://localhost:8080> — both pages, the REST API and a
seeded catalogue. There is no Maven to install, no database to provision, no
credentials to obtain and nothing in the repository to edit first; the
[Running it](#running-it) section is the complete procedure.

It is built to be hosted, though, and nothing about that would be a code
change:

- the build produces a single self-contained jar — `./mvnw clean package`, then
  `java -jar target/booking-service-0.0.1-SNAPSHOT.jar`;
- the database is chosen by environment variables, not by editing a file (see
  [Storage](#storage));
- the PostgreSQL driver is already on the classpath, so switching from the
  local H2 file to a managed Postgres instance is three variables and a
  restart.
