# Task: booking statistics endpoint (`GET /api/stats`)

**Assignee:** Denys Rybka (71661)
**Repository:** <https://github.com/vistula-team-project-72354/Semester-Project-Booking-Service>
**Delivered as:** one pull request into `main`, reviewed by Kateryna.

## Why this task exists

The course requires evidence of collaborative work through commits and pull
requests. Right now every commit in the repository is Kateryna's. This endpoint
is a self-contained piece of the application that does not overlap with the
existing code, so both of us can work without conflicts — and it puts your pull
request in the history, which is what the grading looks for.

## What to build

A read-only endpoint that reports what the business actually wants to know:
how many requests came in, what happened to them, which services are popular,
and how much money the completed work brought in.

### Request

```
GET /api/stats
```

No parameters. No authentication (the rest of the API has none either — this is
deliberate and documented in the README).

### Response — `200 OK`

```json
{
  "totalBookings": 42,
  "byStatus": {
    "NEW": 7,
    "CONFIRMED": 12,
    "DECLINED": 5,
    "DONE": 18
  },
  "byService": [
    { "serviceId": 2, "serviceName": "Haircut",      "bookings": 15, "completed": 9 },
    { "serviceId": 3, "serviceName": "Colouring",    "bookings": 8,  "completed": 4 },
    { "serviceId": 1, "serviceName": "Consultation", "bookings": 3,  "completed": 1 }
  ],
  "completedRevenue": 2340.00
}
```

Rules the response must follow:

- **`byStatus` always contains all four keys**, including the ones with zero.
  A consumer must not have to guess whether a missing key means zero or means
  the server forgot. The four values come from the `BookingStatus` enum — build
  the map from `BookingStatus.values()`, do not hard-code the names.
- **`byService` is sorted by `bookings` descending, then by `serviceName`
  ascending.** Deterministic order, otherwise the test is flaky.
- **`byService` lists only services that have at least one booking.** An empty
  catalogue entry contributes nothing.
- **`completedRevenue`** is the sum of the service price over bookings with
  status `DONE`, with two decimal places (`BigDecimal`, not `double`).
- **An empty database returns `200`** with `totalBookings: 0`, four zeros in
  `byStatus`, an empty `byService` array and `completedRevenue: 0.00`. Never a
  404 and never an empty body.

## Where the code goes

Follow the layering that is already in the project (`api → service →
repository → domain`); controllers hold no logic.

| File | What it is |
| --- | --- |
| `api/StatsController.java` | `@RestController`, `@RequestMapping("/api/stats")`, one `@GetMapping`. Maps HTTP to the service and nothing else. |
| `api/dto/StatsResponse.java` | A `record`, with a nested `record ServiceStats(Long serviceId, String serviceName, long bookings, long completed)`. Same style as `BookingResponse`. |
| `service/BookingStatistics.java` | `@Service`. Calls the repository, assembles the response, fills in the missing zero statuses. |
| `repository/BookingRepository.java` | Add aggregate `@Query` methods here. Do not create a second repository for the same entity. |

### Aggregate in SQL, not in Java

Do **not** write `bookingRepository.findAll()` and then count with streams. Use
JPQL aggregation, the way `existsOverlapping` already does in that repository.
Two reasons: counting rows in the database is what the database is for, and
loading every booking into memory to count them is the first thing a reviewer
points at.

Something along these lines (names and projections are up to you):

```java
@Query("select b.status, count(b) from Booking b group by b.status")
List<Object[]> countByStatus();

@Query("""
        select b.serviceOffering.id, b.serviceOffering.name, count(b),
               sum(case when b.status = pl.vistula.booking.domain.BookingStatus.DONE then 1 else 0 end)
        from Booking b
        group by b.serviceOffering.id, b.serviceOffering.name
        """)
List<Object[]> countByService();
```

`Object[]` works but is ugly; a Spring Data **interface projection** or a
constructor expression (`select new pl.vistula...`) is cleaner. Your call —
just keep the aggregation in the query.

### One honest limitation to document

`completedRevenue` uses the service's **current** price, so editing a price
retroactively changes past revenue. The booking entity does not store the price
it was made at. That is acceptable for this project, but write it in a javadoc
comment on the method rather than leaving it for the reviewer to discover.

## Tests

At least two tests, in `src/test/java/pl/vistula/booking/api/StatsApiTest.java`,
in the same style as the existing API tests:

```java
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StatsApiTest {

    @Autowired
    private MockMvc mockMvc;
    ...
}
```

1. **Empty database** — `totalBookings` is 0, all four status keys are present
   and 0, `byService` is empty, `completedRevenue` is 0.
2. **With data** — then assert the totals, the per-service numbers, the
   ordering and the revenue.

Copy the fixture pattern from `BookingApiTest`: a `@BeforeEach` that calls
`deleteAll()` on both repositories and then saves the service offerings it
needs through `ServiceOfferingRepository`, because the catalogue is only
scenery. The behaviour you are actually testing goes through HTTP —
`POST /api/bookings` and `PUT /api/bookings/{id}/status` — so the statuses are
reached the same way a real client reaches them, not by writing them straight
into the table.

Note: `src/test/resources/application-test.properties` already switches to
in-memory H2 and turns demo data off, which is why `@ActiveProfiles("test")` is
required. Without it the test would run against the file database and see the
demo catalogue.

## Also update in the same pull request

- **README, endpoint table** — add the `GET /api/stats` row.
- **README, API examples** — one `curl` call with the real response. Copy it
  from the running application, do not write the JSON by hand.
- **README, contributions table** — replace the placeholder line about your
  part with what you actually built.
- **README, test table** — add the `StatsApiTest` row and correct the test
  count in the sentence above it.

## Definition of done

- [ ] Branch `feature/booking-stats` off current `main`. You do not have push
      access to this repository yet, so either ask Kateryna to add you as a
      collaborator, or fork it and open the pull request from your fork —
      both count as a pull request.
- [ ] `./mvnw clean test` is green — all existing tests still pass, nothing in
      the current code changed behaviour.
- [ ] Pull request opened into `main`, with Kateryna as reviewer.
- [ ] The pull request description says what the endpoint returns and what you
      decided about the price limitation.

## Getting the project running

```bash
git clone https://github.com/vistula-team-project-72354/Semester-Project-Booking-Service.git
cd Semester-Project-Booking-Service
./mvnw spring-boot:run
```

JDK 21 or newer; Maven is not needed, the wrapper is in the repository. The
application starts on <http://localhost:8080> with a demo catalogue already in
place. Two things that will cost you time if nobody tells you:

- The H2 file database is **locked by one process**. If a second instance fails
  with `Database may be already in use`, you still have the first one running.
- Static pages are served from the classpath, and Spring works out the welcome
  page **once at startup**. If you add a file under
  `src/main/resources/static`, restart the application.

Everything else is in the README.
