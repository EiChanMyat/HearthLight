# Hearthlight

Disaster and donation coordination system. Spring Boot 3, Java 17+, Spring Data JPA, H2 (default) or PostgreSQL.
Includes a web page with a Leaflet map, a shared stock (inventory), a priority queue for requests, a request status state machine,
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
- `index.html`: public home page. It has a photo slideshow (`img/story-*.webp`, with a Pause button; it starts paused for people who prefer reduced motion), the four "How it works" steps, a "Where your donation goes" section in English and Burmese, live numbers from the open record, and a photo-credits note in the footer.
- `login.html`: sign in or create an account
- `admin.html`: coordinator dashboard (verify requests, send aid from stock, confirm donations arrived, deliveries, inventory, ledger). The map can be hidden to use the full width. **Details** on any request or donation opens a panel with the person's name, phone and email, the address, warning signs and contact checks. Every value there has a Copy button, plus **Copy all details**, so you can carry on outside the website.
- `request.html`: for people who need help (their own requests, and a form to ask for help)
- `donate.html`: for donors (their own donations, and a form to offer something)
- `shared.js`, `detail.js` (admin only), `app.css`, `auth.js`: code and styles used by the pages above

The pages only hide what a role cannot use. The real rules are enforced by the server (see `SecurityConfig`).

## Phone numbers and contact checks
- Donors and requesters can give a phone number when they sign up. Only coordinators can see it (it is never in the normal lists, and people never see each other's numbers).
- It is **not required and not checked** while you build and test. At the end of the project, set `app.require-phone=true` (or the environment variable `APP_REQUIRE_PHONE=true`) to make it required. Format checks and SMS verification are not built yet.
- In the details panel a coordinator records the result of calling someone (confirmed, no answer, looks suspicious, or a note). Pressing **Verify** on a request with no confirmed check, or with a "suspicious" check as the newest one, asks for confirmation first. It is a warning, not a block.
- "Worth knowing" shows plain facts: account age, how many requests the person made and how they ended, and whether another account uses the same phone number.
- Each request now has a **situation** (flood, earthquake, fire, storm, ongoing hardship, other) and **people affected**. More people raises a request's priority a little (log scale, capped).
- Donations are a promise until a coordinator presses **Confirm arrival** (and can correct the number that really arrived). Only then does the donation count as stock.
- After a donor submits a donation they see a thank-you message with confetti.

## Accounts and roles
Open http://localhost:8080 for the home page. Sign in or create an account at /login.html.
- Requester ("I need help"): adds requests, sees and can cancel only their own.
- Donor ("I want to give"): adds donations, sees only their own.
- Coordinator: sees everything, verifies/rejects requests, confirms donations arrived, sends aid from stock, updates delivery status. Created only through ADMIN_EMAIL / ADMIN_PASSWORD, never through sign-up.
Local H2 demo (no setup): coordinator@relief.local / Coordinator123!  (demo only: these defaults are disabled in the postgres profile)

## Demo flow
1. Open the **Donations** tab. The last donation is still "Offered". Press **Confirm arrival**, change the number if you like, and press **Add to stock**.
2. Open the **Inventory** tab: stock per category, a check that stock agrees with the ledger, and the latest movements.
3. On the **Requests** tab, click a faded red request in "Other requests" and press **Verify**.
4. In "Waiting for aid" press **Send aid**. The number starts at what was requested. Change it if they asked for more than they need. Stock goes down and a ledger entry is written. Tick "Nothing more is needed" to finish the request (it becomes **Aid sent**), or leave it unticked to send the rest later.
5. Press **Start delivery**, then **Mark delivered**.
6. Cancelling a request that already had aid sent puts the items back in stock (ledger entry STOCK_RETURNED).
7. Press **Verify ledger integrity**.

## API
    GET  /api/requests                       POST /api/requests
    POST /api/requests/{id}/status?to=VERIFIED
    GET  /api/requests/queue
    GET  /api/donations                      POST /api/donations
    GET  /api/ledger                         GET  /api/ledger/verify
    GET  /api/public/stats                   (open to everyone: item and request totals only, used by the home page)
    GET  /api/admin/requests/{id}            GET  /api/admin/donations/{id}      (coordinator only: contact details)
    POST /api/admin/requests/{id}/notes      POST /api/admin/donations/{id}/notes
    GET  /api/admin/inventory                POST /api/admin/donations/{id}/receive   {"quantity":90}
    POST /api/admin/donations/{id}/not-received
    POST /api/admin/requests/{id}/send       {"quantity":50,"complete":true}
    POST /api/auth/register                  POST /api/auth/login
    All other /api calls need the login token (Authorization: Bearer ...)

## Packages
- request  : AidRequest entity, status state machine, REST controller
- donation : Donation entity (offered / received / not received), service, controller
- inventory: shared stock by category (received donations minus shipments), Shipment, send aid, return stock, coordinator endpoints
- matching : priority only (which verified request first: urgency, waiting time, people affected)
- ledger   : append-only, hash-chained audit log + verify
- admin    : coordinator-only details (contact info, warning signs) and contact notes
- config   : demo data seeder
- common   : Haversine distance (not used at the moment, kept for pickup routing later)

## Photos on the home page
The five slideshow photos were found online and are used only for illustration in this student project. Each slide is labelled "Illustrative photo", and the footer lists what is known about each source. Before the site is shown publicly, replace them with photos you took, photos you have permission to use, or openly licensed ones (for example Wikimedia Commons), and fix the credits. Photos are resized to about 1200 px wide and kept under about 150 KB so the page loads on slow mobile data. To change a slide, replace the file in `static/img/` and edit its caption in `index.html`.

## Not built yet (your next steps)
a full Burmese language switch (only the new home-page sections are bilingual so far), login rate limiting, approximate locations for public views, volunteer module, DTOs instead of exposing entities,
WebSocket (STOMP) live updates, pickup from donors, tracking which donor's items went to which request, simulator for evaluation.

## Put it online (Render + Neon)
1. Put this project on GitHub (private repository). Do not upload env.txt, target/ or any file with passwords.
2. On render.com: New > Web Service > connect the repository. Render finds the Dockerfile.
3. Instance type: Free. Add these Environment Variables:
   SPRING_PROFILES_ACTIVE=postgres, DB_URL, DB_USER, DB_PASSWORD, JWT_SECRET, ADMIN_EMAIL, ADMIN_PASSWORD
4. Deploy. The first build takes several minutes. Open the onrender.com address Render gives you.
Free services sleep after 15 minutes without visitors and take about a minute to wake up.
