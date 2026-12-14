# Framehouse | Verified customer accounts and cinema administration

## Install on Windows

The host starts one copy. Stop the previous Java process on port 8080. For a fresh project, extract the whole ZIP into a new folder. For the previous Framehouse Git baseline, use the included framehouse-auth.patch from the extracted folder. Back up local edits first. Run git apply --check before applying. If it reports conflicts, compare the affected files with the full source in this ZIP. Keep your root README, .gitignore and Git history. The patch targets the original full-stack release.

## Docker Desktop

In PowerShell at the project root, run the launcher in its own process. The script prompts for an admin email, an admin password and a database password. Use two different passwords with at least 12 characters. Keep the same database password when restarting. The admin account is configured at startup and never self-registers. Choose an email separate from all customers.

```powershell
Set-Location 'C:\Users\Hitesh\Documents\Projects\movie_ticket_booking_system'
powershell.exe -NoProfile -File .\Start-Framehouse.ps1
```

If script execution is disabled, open Start-Framehouse.ps1 in VS Code and inspect it before using your approved local script policy. The equivalent command is docker compose up --build with ADMIN_EMAIL, ADMIN_PASSWORD and DB_PASSWORD supplied through the process environment. No passwords belong in Git.

Open http://localhost:8080. Mailpit catches test messages at http://localhost:8025. It does not deliver mail to external inboxes. Keep Mailpit private. Anyone with access to the inbox can see all verification codes. Stop the foreground stack using Ctrl+C. PostgreSQL persists in a named volume. Rebuild after changes. Demo movies are added when the movie catalog is empty.

## Local Java alternative

With JDK 21 and Maven 3.9 installed, run the same launcher with -Local. This uses the bundled React build, an in-memory H2 database, and a verification code printed in the host terminal. Accounts and bookings reset on shutdown. Never use console mode for public deployment.

```powershell
Set-Location 'C:\Users\Hitesh\Documents\Projects\movie_ticket_booking_system'
powershell.exe -NoProfile -File .\Start-Framehouse.ps1 -Local
```

For frontend development with Node 22, use a second terminal in frontend and run npm.cmd ci then npm.cmd run dev. Vite proxies /api to port 8080. For a local release run npm.cmd run build in frontend before mvn clean verify in the root. The Dockerfile builds both from source.

## Test the roles

1. Guest ─ Open Movies and select a show. The app requests sign-in before booking.
2. Customer ─ Choose Create customer account. Enter an email and a password of 10 characters or more, up to 72 UTF-8 bytes. Submit the six-digit code in the same browser within ten minutes. Five attempts are allowed per code. To resend, choose Request another code and submit registration again after 30 seconds.
3. Sign in with the verified account. Select a film, time and seats. Confirm the total, book and reopen My tickets. Cancel the booking and check seat availability.
4. Log out. Sign in using the admin email and password from startup. Manage lets you add a film, register a theatre and schedule shows in IST. Admins use a separate customer account for personal bookings.
5. Log out again. Check that the management tab disappears and that refreshing returns to the guest view.

## HTTP API

GET /api/auth/session returns email, role, csrf and delivery. Guests receive a CSRF token too. Keep the session cookie. Include X-CSRF-TOKEN on every modifying request. Fetch the session again after login or logout. The React client does this automatically. Swagger lists controller endpoints. Spring Security handles the login and logout routes directly.

| Method and path | Purpose | Who |
|---|---|---|
| POST /api/auth/register | JSON email and password. Sends a code. Returns 202 | Guest |
| POST /api/auth/verify | JSON code as a six-digit string. Creates a customer. Returns 201 | Guest |
| POST /api/auth/login | Form-encoded email and password. Returns 204 | Both roles |
| GET /api/auth/session | Current identity and CSRF token | Everyone |
| POST /api/auth/logout | Invalidate the session. Returns 204 | Signed in |
| GET /api/movies, /api/movies/{id} | List, search with ?title= or inspect | Everyone |
| GET /api/theatres, /api/shows | Screens and showtimes. Shows accept ?movieId= | Everyone |
| GET /api/shows/{id}/seats | Available seat numbers | Everyone |
| POST /api/movies, /api/theatres, /api/shows | Add a movie, screen or show | Admin |
| POST /api/bookings | JSON showId and seats. Account comes from the session | Customer |
| GET /api/bookings, /api/bookings/{id} | Own history or individual ticket | Customer |
| PATCH /api/bookings/{id}/cancel | Cancel an owned ticket | Customer |

Pre-upgrade bookings have no verified owner and stay unassigned. A matching name alone does not establish ownership. Sign-in uses server-side sessions with a 30-minute idle timeout. User passwords are hashed with BCrypt. Verification is for new customers. Admin access uses startup credentials. There is no recurring login OTP or password reset.

## Team ownership

Hitesh can own SecurityConfig, Account, AuthController, Compose and SMTP configuration. Ajay can own Auth.tsx, main.tsx, api.ts, Tickets.tsx and booking ownership tests. Record the generated upgrade as one baseline. Then each member implements and commits their own changes from separate Live Share terminals. Suggested next tasks are automated verification expiry tests for Hitesh and a resend countdown with accessible status feedback for Ajay.

## Before external deployment

Use a private SMTP provider, HTTPS, secure cookies, managed secrets, rate limits and database migrations. The provided Compose stack is a local development environment. To deliver actual messages configure APP_MAIL_MODE=smtp, SMTP_HOST, SMTP_PORT, SMTP_AUTH=true, SMTP_TLS=true, SMTP_USER, SMTP_PASSWORD and MAIL_FROM for a STARTTLS relay. Compose requires these settings in the app environment instead of the demo Mailpit settings. Do not share the mail inbox or admin terminal with untrusted viewers.
