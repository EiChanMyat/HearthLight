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
    POST /api/auth/register                  POST /api/auth/login
    All other /api calls need the login token (Authorization: Bearer ...)

## Packages
- request  : AidRequest entity, status state machine, REST controller
- donation : Donation entity (optimistic locking with @Version), service, controller
- matching : priority (which request first), score (which donation fits), allocation (reserve + ledger)
- ledger   : append-only, hash-chained audit log + verify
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
