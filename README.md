# Hearthlight

Disaster and donation coordination system. Spring Boot 3, Java 17+, Spring Data JPA, H2 (default) or PostgreSQL.
Includes a web page with a Leaflet map, a matching engine, a request status state machine,
and an append-only hash-chained ledger.

## Run it (5 steps)
1. Install JDK 17 or newer (check with `java -version`) and Apache Maven (check with `mvn -v`).
2. Unzip the project and open a terminal inside the `relief-platform` folder (the one containing `pom.xml`).
3. Run the tests (optional): `mvn test`
4. Start the app: `mvn spring-boot:run`
5. Open http://localhost:8080 in your browser (home page), then sign in.

The default database is H2 in memory: nothing to install, data resets on restart, and a small demo disaster is loaded automatically.

## Use PostgreSQL (data survives restarts, can be shared online)
Set these in PowerShell first (keep them in a private Notepad file, never in the project or on GitHub):

    $env:DB_URL="jdbc:postgresql://YOUR-HOST/neondb?sslmode=require"
    $env:DB_USER="YOUR-USER"
    $env:DB_PASSWORD="YOUR-PASSWORD"
    $env:JWT_SECRET="a-long-random-text-of-at-least-32-characters"
    $env:ADMIN_EMAIL="you@example.com"
    $env:ADMIN_PASSWORD="a-strong-password-8-or-more-characters"
    mvn spring-boot:run "-Dspring-boot.run.profiles=postgres"

To make a JWT_SECRET:

    $b = New-Object byte[] 48; [System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b)

Keep the same JWT_SECRET each time. If it changes, everyone is simply signed out.
The coordinator account is created from ADMIN_EMAIL / ADMIN_PASSWORD the first time the app starts (an existing account is never changed).
Local PostgreSQL with Docker also works: `docker compose up -d`, then the same last line.

## Pages
Each role has its own page, and signing in sends you to the right one. A page that is not yours sends you back to yours.
- `index.html`: public home page
- `login.html`: sign in or create an account
- `admin.html`: coordinator dashboard (verify requests, match and assign donations, deliveries, donations list, ledger). The map can be hidden to use the full width. **Details** on any request or donation opens a panel with the person's name, phone and email, the address, warning signs and contact checks. Every value there has a Copy button, plus **Copy all details**, so you can carry on outside the website.
- `request.html`: for people who need help (their own requests, and a form to ask for help)
- `donate.html`: for donors (their own donations, and a form to offer something)
- `shared.js`, `detail.js` (admin only), `app.css`, `auth.js`: code and styles used by the pages above

The pages only hide what a role cannot use. The real rules are enforced by the server (see `SecurityConfig`).

## Phone numbers and contact checks
- Donors and requesters can give a phone number when they sign up. Only coordinators can see it (it is never in the normal lists, and people never see each other's numbers).
- It is **not required and not checked** while you build and test. At the end of the project, set `app.require-phone=true` (or the environment variable `APP_REQUIRE_PHONE=true`) to make it required. Format checks and SMS verification are not built yet.
- In the details panel a coordinator records the result of calling someone (confirmed, no answer, looks suspicious, or a note). Pressing **Verify** on a request with no confirmed check, or with a "suspicious" check as the newest one, asks for confirmation first. It is a warning, not a block.
- "Worth knowing" shows plain facts: account age, how many requests the person made and how they ended, and whether another account uses the same phone number.
- Donations now remember when they were offered and the quantity offered. Assignments are recorded, so a donation shows which requests it went to (assignments made before this update are only in the ledger).

## Accounts and roles
Open http://localhost:8080 for the home page. Sign in or create an account at /login.html.
- Requester ("I need help"): adds requests, sees and can cancel only their own.
- Donor ("I want to give"): adds donations, sees only their own.
- Coordinator: sees everything, verifies/rejects requests, assigns donations, updates delivery status. Created only through ADMIN_EMAIL / ADMIN_PASSWORD, never through sign-up.
Local H2 demo (no setup): coordinator@relief.local / Coordinator123!  (demo only: these defaults are disabled in the postgres profile)

## Demo flow
1. Click a faded red request in "Other requests" and press **Verify**.
2. Click that request in the priority queue: the best donations appear with distance and score.
3. Press **Assign**: stock is reserved, status becomes MATCHED, a ledger entry is written.
4. Press **Start delivery**, then **Mark delivered**.
5. Press **Verify ledger integrity**.

## API
    GET  /api/requests                       POST /api/requests
    POST /api/requests/{id}/status?to=VERIFIED
    GET  /api/requests/queue                 GET  /api/requests/{id}/matches
    POST /api/requests/{id}/assign?donationId=1
    GET  /api/donations                      POST /api/donations
    GET  /api/ledger                         GET  /api/ledger/verify
    GET  /api/admin/requests/{id}            GET  /api/admin/donations/{id}      (coordinator only: contact details)
    POST /api/admin/requests/{id}/notes      POST /api/admin/donations/{id}/notes
    POST /api/auth/register                  POST /api/auth/login
    All other /api calls need the login token (Authorization: Bearer ...)

## Packages
- request  : AidRequest entity, status state machine, REST controller
- donation : Donation entity (optimistic locking with @Version), service, controller
- matching : priority (which request first), score (which donation fits), allocation (reserve + ledger)
- ledger   : append-only, hash-chained audit log + verify
- admin    : coordinator-only details (contact info, warning signs) and contact notes
- config   : demo data seeder
- common   : Haversine distance

## Not built yet (your next steps)
login rate limiting, approximate locations for public views, volunteer module, DTOs instead of exposing entities,
WebSocket (STOMP) live updates, partial fulfilment across several donations, simulator for evaluation.

## Put it online (Render + Neon)
1. Put this project on GitHub (private repository). Do not upload env.txt, target/ or any file with passwords.
2. On render.com: New > Web Service > connect the repository. Render finds the Dockerfile.
3. Instance type: Free. Add these Environment Variables:
   SPRING_PROFILES_ACTIVE=postgres, DB_URL, DB_USER, DB_PASSWORD, JWT_SECRET, ADMIN_EMAIL, ADMIN_PASSWORD
4. Deploy. The first build takes several minutes. Open the onrender.com address Render gives you.
Free services sleep after 15 minutes without visitors and take about a minute to wake up.
