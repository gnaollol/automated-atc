# automated-atc
* A fictional automated air traffic controller for Sacramento International Airport (SMF).

## About
* The program lands incoming aircraft, assigns them gates, guides them along taxiways and sends departures out while ensuring collisions are avoided.
* There are some modes in the browser.
* **Auto:** The program makes every decision
* **Manual:** The user makes every decision
* **Hybrid** The user takes over the chosen flights, and the program handles the rest!

## Development
**Backend**: Java, Spring Boot (Web MVC, WebSocket with STOMP, Data JPA, Actuator), Hibernate, Flyway, PostgreSQL or H2, Maven.
**Frontend**: TypeScript, React, Canvas 2D, Vite.
* The program moves in small, fixed steps, and each step is a tenth of a second of simulated time.
* A controller suggests what to do next, allowing aircraft to land or take off.
* Safety checks are in place to accept or refuse these actions.
* The browser then shows the result, updated ten times per second.

## Purpose
After completing my Data Structures course, I wanted to use what I learned (plus more) in a project I thought would be fun and interesting.
Choosing which algorithms to use for the order of aircraft, the routes they would take, and the safety that was carefully thought of
was a great challenge and I learned a lot from it. 

## Run it
You will need Java 21, Maven & Node 24 

``cd backend && mvn spring-boot:run``

``cd frontend && npm install && npm run dev``

Afterwards, open http://localhost:5173.

## Credits
Airport layout based on data © [OpenStreetMap contributors](https://www.openstreetmap.org/copyright).
