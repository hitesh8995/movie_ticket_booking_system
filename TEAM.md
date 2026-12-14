# Framehouse | Full-stack quick start

Download framehouse-fullstack.zip into Downloads. If the earlier backend has already been extracted, compare changes first or use a fresh folder. Extract once from the host. Keep your original .git folder and README. Do not commit target or node_modules.

## Host — Hitesh

Use JDK 21 and Maven 3.9. The built React app is included, so the Java process serves both halves on the same port.

```powershell
Set-Location 'C:\Users\Hitesh\Documents\Projects\movie_ticket_booking_system'
Expand-Archive "$HOME\Downloads\framehouse-fullstack.zip" -DestinationPath .
mvn clean verify
if ($LASTEXITCODE -eq 0) { java -jar target/movie-booking-1.0.0.jar }
```

Open http://localhost:8080. Choose Lunar Drift, select a show and two seats, then enter a demo name. Open My tickets and cancel. Reopen the same show to check the seats are free. Use Manage to add a new movie, theatre and future IST show. New movies use a fallback poster. The sample catalog uses H2 and runs on the default profile only. PostgreSQL starts empty on a fresh database.

## Guest — Guda Ajay

Share ports 8080 and 5173 in Live Share. In a second shared PowerShell terminal on the host, use Node 22.19 or later and run the following while Spring Boot is running.

```powershell
Set-Location 'C:\Users\Hitesh\Documents\Projects\movie_ticket_booking_system\frontend'
npm.cmd ci
npm.cmd run dev
```

Use http://localhost:5173 while editing React. Vite proxies /api to Spring Boot. Edit frontend/src and frontend/public. The static folder is regenerated on each build. Its contents should only be generated assets.

## Suggested split

| Owner | UI | Server | First acceptance check |
|---|---|---|---|
| Hitesh | main.tsx, Manage.tsx, catalog styles | CatalogController, Movie, Theatre, Screening, DemoCatalog | Filter theatres by city. Existing unfiltered requests still work. |
| Ajay | Tickets.tsx, seat and receipt styles | BookingController, BookingService, Booking | Add an active-only toggle. Cancelled tickets remain visible in full history. |
| Together | api.ts, style.css, index.html | Repositories, error format and integration tests | Book the same seat from two browsers. One request should return 409. |

Agree on API fields before editing shared types. To avoid CSS conflicts, add catalog.css and tickets.css in the respective modules. Use the separate commit examples below only after implementing their changes. Include your own React files in the same commit when appropriate. Assign one member to build and commit the generated static folder after integration.

## Rebuild for submission

Stop the Java server before replacing the JAR on Windows. Run these from the project root after installing frontend dependencies. Check that the remote and branch are the hackathon submission targets.

```powershell
Set-Location 'C:\Users\Hitesh\Documents\Projects\movie_ticket_booking_system'
npm.cmd --prefix frontend run build
if ($LASTEXITCODE -ne 0) { throw 'React build failed' }
mvn clean verify
if ($LASTEXITCODE -ne 0) { throw 'Maven verification failed' }
git status
git shortlog -sne HEAD
java -jar target/movie-booking-1.0.0.jar
```

The current application is for local demonstration. The management page and ticket lookup are open. Add authentication, authorization and booking ownership checks before public use. Seat selection does not create a hold. The booking transaction checks availability again. No payment gateway is connected.

# Movie ticket booking | Team guide

Framehouse uses React 19, TypeScript, HTML, CSS and Java 21 Spring Boot. Confirm endpoint names, response JSON, database, port and submission branch against your judging brief before extending it. Follow the event rules on generated code and attribution.

## Run from Windows PowerShell

Use JDK 21 and Maven 3.9. Extract the ZIP into the existing project root once. It preserves the existing root Git metadata and README. Keep target/ out of Git.

```powershell
Set-Location 'C:\Users\Hitesh\Documents\Projects\movie_ticket_booking_system'
java -version
mvn -version
mvn clean verify
# Start only after BUILD SUCCESS
java -jar target/movie-booking-1.0.0.jar
```

One person runs the server. Open http://localhost:8080/swagger-ui/index.html on the host or share port 8080 with Ajay through Live Share. The OpenAPI contract is at /v3/api-docs. In a second terminal at the project root run .\Demo.ps1 or paste its contents into PowerShell. Each run creates new records, books seats 1 and 2 for ₹300, cancels and checks that all six seats are free. Default H2 data disappears on shutdown.

### PostgreSQL option

Create an empty database named movies owned by your development user. Stop the H2 app with Ctrl+C. In the host terminal, run the following. The password is passed to the Java process through the current environment.

```powershell
Set-Location 'C:\Users\Hitesh\Documents\Projects\movie_ticket_booking_system'
$env:DB_URL = 'jdbc:postgresql://localhost:5432/movies'
$env:DB_USER = Read-Host 'Database user'
$env:DB_PASSWORD = (Get-Credential -UserName $env:DB_USER -Message 'Local database').GetNetworkCredential().Password
try { java -jar target/movie-booking-1.0.0.jar --spring.profiles.active=postgres } finally { Remove-Item Env:DB_PASSWORD }
```

Use a dedicated demo database. Hibernate updates the schema on startup. For production use migrations, authentication and customer ownership checks. Anyone who can access this demo API can read or cancel bookings. Use fictitious names.

## API walkthrough

All paths below follow /api. POST uses application/json and returns 201 with the saved record. GET and PATCH return 200. Substitute IDs from earlier responses. Use a future UTC time for the show.

| Method | Path | Input or result |
|---|---|---|
| POST | /movies | {"title":"Orbit","language":"Telugu","durationMinutes":120} |
| GET | /movies?title=orb | Case-insensitive substring search. Omit title to list all. |
| GET | /movies/{id} | Movie details |
| POST | /theatres | {"name":"Screen 1","city":"Hyderabad","capacity":6} |
| GET | /theatres | All screens. Each theatre represents one screen. |
| POST | /shows | {"movieId":1,"theatreId":1,"startsAt":"2030-10-01T12:30:00Z","price":150} |
| GET | /shows?movieId=1 | Showtimes for this movie. Omit movieId to list all. |
| GET | /shows/{id}/seats | Available numbers from 1 through capacity. Empty after start. |
| POST | /bookings | {"showId":1,"customer":"demo","seats":[1,2]} |
| GET | /bookings/{id} | Ticket with seats, total and cancellation flag |
| GET | /bookings?customer=demo | Exact customer name, most recent first, including cancelled tickets |
| PATCH | /bookings/{id}/cancel | No body. Releases seats and retains booking history. |

Validation errors return 400. Missing referenced records return 404. Scheduling conflicts, occupied seats and changes after show start return 409. One request accepts 1–20 distinct seats. No temporary holds. The server computes the total. BookingService locks the screening row inside a transaction before checking occupied seats. All seat writes should use this service.

## Live Share workflow

Both terminals share one checkout and index. Use separate PowerShell sessions with your own author and committer variables. Reapply these when reopening a terminal. Check git var GIT_AUTHOR_IDENT and git var GIT_COMMITTER_IDENT before every commit. Only one person stages and commits at a time. Save changes before testing. Keep the generated baseline together in a clearly labeled commit. Each member then commits their own implementation and tests. Confirm origin and main before pushing.

### Hitesh | Catalog and scheduling

Start with CatalogController, Movie, Theatre and Screening. Add a city filter for GET /api/theatres?city=Hyderabad. Preserve the unfiltered endpoint. Test case-insensitive results and a missing city in CatalogFilterTest.java. Add a test proving adjacent shows are allowed when the first movie ends. Next, extract scheduling into a service if time permits.

```powershell
Set-Location 'C:\Users\Hitesh\Documents\Projects\movie_ticket_booking_system'
git var GIT_AUTHOR_IDENT
git var GIT_COMMITTER_IDENT
mvn test
# After tests pass and your files exist
$files = @('src/main/java/com/example/moviebooking/CatalogController.java','src/test/java/com/example/moviebooking/CatalogFilterTest.java')
git add -- $files
git diff --cached -- $files
git commit -m "feat: filter theatres by city and test schedule boundaries" -- $files
git push origin main
```

### Guda Ajay | Booking and cancellation

Start with BookingController, BookingService and Booking. Add GET /api/bookings?customer=demo&activeOnly=true to omit cancelled tickets. Keep default history unchanged. In BookingHistoryTest.java test customer separation, repeated cancellation and history with and without the filter. Confirm a failed multi-seat request leaves all previously free seats available.

```powershell
Set-Location 'C:\Users\Hitesh\Documents\Projects\movie_ticket_booking_system'
git var GIT_AUTHOR_IDENT
git var GIT_COMMITTER_IDENT
mvn test
# After tests pass and your files exist
$files = @('src/main/java/com/example/moviebooking/BookingController.java','src/main/java/com/example/moviebooking/BookingService.java','src/test/java/com/example/moviebooking/BookingHistoryTest.java')
git add -- $files
git diff --cached -- $files
git commit -m "feat: filter active bookings and test ticket history" -- $files
git push origin main
```

Coordinate edits to Repositories.java, pom.xml and application properties. Run one Maven build at a time. Before judging, run mvn clean verify, restart the packaged app, run the demo, and inspect git status and git shortlog -sne HEAD. Verify the pushed branch on GitHub. Commit counts alone do not establish the hackathon score.

## Browser acceptance checklist

1. On a fresh H2 start, open Movies and choose Lunar Drift. Pick a future show, select seats 1 and 2 and check that the total equals twice the ticket price.
2. Enter a test name, confirm, open My tickets and cancel. Check that the cancelled record remains and its seats are available again.
3. In Manage, add Demo Movie, Screen Z with capacity 24 in Hyderabad and a future show at ₹250. Search for Demo Movie and confirm that the show has 24 seat buttons.
4. At a narrow viewport, confirm that Movies, My tickets and Manage remain accessible. See preview/ for the desktop and mobile examples.
