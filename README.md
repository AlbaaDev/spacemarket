# SpaceMarket

SpaceMarket is a CRM project using **Angular 22**, **Java 25 Spring Boot 4.1**, and **PostgreSQL**.


## Prerequisites

- **Docker**, running. The backend's tests and demo mode start a throwaway PostgreSQL in it; nothing else to install for the database.
- **JDK 25** and **Node.js** 22.22.3+, 24.15+ or 26+ (required by Angular 22).

## Installation

1. Go to the root project folder (`SpaceMarket`).

2. To run both the backend and frontend ; 

    a. Open a terminal 
    
    b. Run this command: **node start.js**

    The backend starts against a fresh PostgreSQL filled with demo data (`back/src/main/resources/db/changelog/demo/demo-data.sql`). It is thrown away when you stop it. To run only the backend this way, launch `TestBackApplication` from your IDE or run `mvn spring-boot:test-run` in `back/`.

3. Login with ;

    email : test5@test.com 
    
    password : 12345678

![alt text](preview.png)

## Running against your own database

Without `TestBackApplication`, the backend uses the `dev` profile: a local PostgreSQL database named `spacemarket` (see `back/src/main/resources/application-dev.properties`). Its data is kept between runs, and the demo data is not loaded.

## Seeing errors while developing (Spotlight)

Run `npm run spotlight` in `front/`, then open http://localhost:8969. Errors from the backend (`dev` profile) and from the frontend (`npm start`) show up there. Everything stays on your machine: nothing is sent to Sentry's servers.

## Errors in production (Sentry)

Errors go to the `spacemarket-front` and `spacemarket-back` projects of the `aa-o3e` Sentry organization. The frontend reads its DSN from `front/src/environments/environment.prod.ts`; the backend reads the `SENTRY_DSN` environment variable of the Azure Web App and sends nothing without it. Cookies, IP addresses, request contents and console details are not sent.

## Tests

- Backend: `mvn test` in `back/` (needs Docker).
- Frontend: `npm test` in `front/` (needs Chrome, or `CHROME_BIN` pointing to another Chromium browser).
- End to end: `npm run e2e` in `front/` (needs Docker, and `npx playwright install chromium` once). Starts its own backend, frontend and database.
- Lint: `npm run lint` in `front/`.
