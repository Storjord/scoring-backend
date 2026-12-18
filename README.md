# Scoring backend

Scores a club's indoor archery competition. Two phones per target record the same arrows independently, and the backend compares them. The rules are in [docs/qualification-round-spec.md](docs/qualification-round-spec.md), and the terms in [CONTEXT.md](CONTEXT.md).

## Getting started

You need JDK 21 and Docker. Gradle comes with the wrapper.

1. Start Docker. The tests start their own PostgreSQL with Testcontainers, and fail straight away if Docker isn't running.
2. Run the tests and static checks:

   ```sh
   ./gradlew check
   ```

3. To run the application:

   ```sh
   export ORGANIZER_USERNAME=organizer
   export ORGANIZER_PASSWORD=pick-anything-local
   ./gradlew :app:bootRun
   ```

   In PowerShell, set them with `$env:ORGANIZER_USERNAME = "organizer"` and `$env:ORGANIZER_PASSWORD = "pick-anything-local"`. They are the one account that can log in, kept in memory, not in the database; more accounts come in #27. Without them the app refuses to start. The app listens on `http://localhost:8080`. See [Using the API locally](#using-the-api-locally).

   It starts the local database from `compose.yaml` and connects to it. Stop the database with `docker compose down`. Until the first deployment the schema file is edited in place, so after pulling a schema change, wipe the local database with `docker compose down -v`. Anywhere else, set `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD`; without them the app refuses to start.

4. Before a pull request, run mutation testing. It needs every mutant killed:

   ```sh
   ./gradlew pitest
   ```

## Using the API locally

The pages are in the separate frontend repo, so locally you call the API with `curl`. Every call needs a login, except the login itself. The login lives in a session cookie, so `curl` keeps its cookies in a file, `jar`.

Every call except GET also needs a CSRF token. Every response sets it in the `XSRF-TOKEN` cookie, and you send it back in the `X-XSRF-TOKEN` header. Login replaces the token, so read it again after logging in. These commands are for bash, Git Bash on Windows included:

```sh
# Any call sets the token cookie, even the 401 before you log in
curl -s -o /dev/null -c jar -b jar http://localhost:8080/api/competitions/00000000-0000-0000-0000-000000000000
TOKEN=$(awk '$6=="XSRF-TOKEN"{print $7}' jar)

# Log in with ORGANIZER_USERNAME and ORGANIZER_PASSWORD: 204
curl -i -c jar -b jar -H "X-XSRF-TOKEN: $TOKEN" -H "Content-Type: application/json" \
  -d '{"username":"organizer","password":"pick-anything-local"}' \
  http://localhost:8080/api/login
TOKEN=$(awk '$6=="XSRF-TOKEN"{print $7}' jar)

# Create a competition: 201, with a Location header and the competition
curl -i -c jar -b jar -H "X-XSRF-TOKEN: $TOKEN" -H "Content-Type: application/json" \
  -d '{"name":"Vinterstevnet","date":"2027-01-16"}' \
  http://localhost:8080/api/competitions

# Read it back: GET needs only the cookies
curl -b jar http://localhost:8080/api/competitions/<id from Location>

# Log out: 204
curl -i -c jar -b jar -H "X-XSRF-TOKEN: $TOKEN" -X POST http://localhost:8080/api/logout
```

A missing or wrong token gives 403, and a missing or ended login gives 401. Sessions are kept in memory, so restarting the app logs you out. `bootRun` turns off the cookie's Secure flag, which only works over HTTPS. Anywhere else it stays on.

## Layout

- `rules/`: the scoring rules, plain Kotlin with no Spring, database or clock.
- `app/`: the Spring Boot application, grouped by feature. Flyway migrations are in `app/src/main/resources/db/migration/`.
- `docs/adr/`: the decisions behind the layout and the build.

`CLAUDE.md` describes how work is done in this repo, test first and one pull request at a time.
