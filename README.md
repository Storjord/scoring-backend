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
   ./gradlew :app:bootRun
   ```

   Login goes to a mock Google that `bootRun` starts from `compose.yaml`: its form takes any email, and the allowlist decides. `bootRun` sets invented settings, and an environment variable of the same name wins over each: `ORGANIZER_EMAILS` (`arrangor@skive.example,ny@skive.example`), `GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_SECRET` (`local`). Anywhere else, set all three, the real Google ones, or the app refuses to start; it also refuses any login server but Google's unless the `mock-login` profile is on, as only `bootRun` does. The app listens on `http://localhost:8080`. See [Using the API locally](#using-the-api-locally).

   It starts the local database and the mock Google from `compose.yaml`, and connects to them. Stop them with `docker compose down`. Until the first deployment the schema file is edited in place, so after pulling a schema change, wipe the local database with `docker compose down -v`. Anywhere else, set `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD`; without them the app refuses to start.

4. Before a pull request, run mutation testing. It needs every mutant killed:

   ```sh
   ./gradlew pitest
   ```

## Using the API locally

The pages are in the separate frontend repo, so locally you call the API with `curl`. Every call needs a login. The login lives in a session cookie, so `curl` keeps its cookies in a file, `jar`.

In a browser, open `http://localhost:8080/oauth2/authorization/google`. On the mock's form, type anything as the user name, and as the claims `{"email": "arrangor@skive.example", "email_verified": true, "name": "Ada Arrangør"}`. You land on the frontend at `http://localhost:5173`; with an email not on the allowlist, such as `fremmed@skive.example`, at `http://localhost:5173/?login=refused`. With `curl` the same steps are:

```sh
# Start the login: the app keeps it in the session and redirects to the mock
MOCK=$(curl -s -o /dev/null -c jar -b jar -w '%{redirect_url}' http://localhost:8080/oauth2/authorization/google)
# Sign in on the mock's form; it redirects back to the app
BACK=$(curl -s -o /dev/null -w '%{redirect_url}' --data-urlencode username=arrangor \
  --data-urlencode 'claims={"email":"arrangor@skive.example","email_verified":true,"name":"Ada Arrangør"}' "$MOCK")
# The app logs you in and redirects to the frontend
curl -s -o /dev/null -c jar -b jar -w '%{redirect_url}\n' "$BACK"

# Who am I: 200 with the name and email, or 401
curl -b jar http://localhost:8080/api/me
```

Every call except GET also needs a CSRF token. Every response sets it in the `XSRF-TOKEN` cookie, and you send it back in the `X-XSRF-TOKEN` header. Login clears the token, so read it again after a GET. These commands are for bash, Git Bash on Windows included:

```sh
curl -s -o /dev/null -c jar -b jar http://localhost:8080/api/me
TOKEN=$(awk '$6=="XSRF-TOKEN"{print $7}' jar)

# Create a competition: 201, with a Location header and the competition
curl -i -c jar -b jar -H "X-XSRF-TOKEN: $TOKEN" -H "Content-Type: application/json" \
  -d '{"name":"Vinterstevnet","date":"2027-01-16"}' \
  http://localhost:8080/api/competitions

# Read it back: GET needs only the cookies
curl -b jar http://localhost:8080/api/competitions/<id from Location>

# Log out of the app, not of Google: 204
curl -i -c jar -b jar -H "X-XSRF-TOKEN: $TOKEN" -X POST http://localhost:8080/api/logout
```

A missing or wrong token gives 403, and a missing or ended login gives 401. Sessions are kept in memory, so restarting the app logs you out. `bootRun` turns off the cookie's Secure flag, which only works over HTTPS. Anywhere else it stays on.

## Layout

- `rules/`: the scoring rules, plain Kotlin with no Spring, database or clock.
- `app/`: the Spring Boot application, grouped by feature. Flyway migrations are in `app/src/main/resources/db/migration/`.
- `docs/adr/`: the decisions behind the layout and the build.

`CLAUDE.md` describes how work is done in this repo, test first and one pull request at a time.
