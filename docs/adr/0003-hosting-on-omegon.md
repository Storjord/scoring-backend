# 3. A proof of concept on Omegon cloud, with the frontend on the same origin

Date: 2026-12-23. Status: accepted. Issue: #23.

## Context

The backend needs a host before anyone outside this machine can use it. The club pays nothing for it, and archer names and membership numbers are personal data that must stay in the EU/EEA. It must be reliable from setup until the rankings are final, and may be down between competitions. For now it is a proof of concept: invented archers only, and the paper scorecards are the record. The club has no domain.

## Decision

**Omegon cloud**, a free container host in early access that keeps apps and data in Sweden. The backend runs as a service from the root `Dockerfile`, with PostgreSQL 18 set up by Omegon and requiring a password (ADR 0002). Secrets are set on the service in the Omegon console, never in plain variables, which everyone in the space can see.

**The frontend is a second service in the same space, on the same origin.** An nginx container serves its files and forwards `/api`, `/oauth2` and `/login/oauth2` to the backend over the space's private network (#45). The browser sees one origin, so the backend has no CORS, and the cookies need no `Domain`. The Google redirect URI is on the frontend's origin. A frontend on another site, such as `*.vercel.app`, would break login: the `SameSite=Lax` session cookie isn't sent on its calls, and it can't read the `XSRF-TOKEN` cookie.

**The session cookie is `__Host-SESSION`.** `omegon.cloud` is not on the Public Suffix List, so every other customer's app on it is the same site as ours, and `SameSite=Lax` doesn't keep them out. Without the prefix, one could plant its own logged-in session cookie on our domain and log a user into the attacker's account. A browser takes a `__Host-` cookie only from our own host. **The CSRF token counts only in the `X-XSRF-TOKEN` header (#47).** A sibling app can still plant an `XSRF-TOKEN` cookie whose value it knows. Spring's SPA mode would then accept a plain HTML form carrying that value in a `_csrf` field, and the browser sends our session cookie with it, since the sites are the same. Taking the token only from the header closes that: a sibling site can't set a header on a call to another origin without CORS. A planted token can then at worst break calls until the cookie is reset. The cookie keeps its name, so the acceptance tests stay as they are. A `__Host-XSRF-TOKEN` would also stop the planting.

**`/actuator/health` is public and shows only the status.** Omegon sends traffic to a new version only once its health check passes. It includes the database, so a version that can't reach PostgreSQL gets no traffic. No other Actuator endpoint is exposed.

**Every push to `main` deploys, once `check` passes, in the same workflow run.** The `deploy` job in `check.yml` builds the image, pushes it to GHCR as a public package tagged with the commit SHA, and sends the tag to Omegon's deploy API. A separate workflow triggered by `workflow_run` would build whatever is newest on `main`, which may not be the commit that passed. The deploy key is a secret of the `production` environment, which only `main` can use. Pull requests build the image without pushing it.

**Migrations are only added from the first deploy on.** `V1__schema.sql` is frozen. The old version keeps serving while the new one starts, so each migration must also work with the code before it: add a column in one release, and drop the old one in a later release. The database can't be reached from outside the space, so it can't be reset by hand.

## Consequences

- There is no backup. Omegon doesn't guarantee one, and for a proof of concept the paper scorecards are enough.
- Omegon may close accounts with 14 days' notice, and has no uptime guarantee. The deploy is a plain Dockerfile plus environment variables, so moving to another host is mostly configuration.
- Look at hosting again before any of these: real archer names go in (confirm first that Omegon's terms, limited to business and professional use, cover a club), a competition counts without paper scorecards (then results need a backup), or Omegon leaves early access or publishes a price.
