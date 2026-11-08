# Host OOPay online: GitHub + Render Free + Supabase Free

Last checked: **4 November 2026**. These instructions match the files currently in this repository. Provider interfaces and free plans can change; the official documentation is linked beside the relevant instructions.

## 1. What you will use

Use this arrangement:

```text
Your computer --git push--> GitHub repository
                                |
                         Render builds Dockerfile
                                |
Visitors --HTTPS--> Render: Java 21 + Spring Boot + Thymeleaf
                                |
                         PostgreSQL over SSL
                                |
                         Supabase database
```

| Service | Its job | Plan to select |
| --- | --- | --- |
| GitHub | Store source code and deployment history | Free account; a private repository is fine |
| Render | Run the entire Java web application | Hobby workspace, **Free web service** |
| Supabase | Store users, wallets, transactions and other database records | Free organization/project |

### Why not Vercel?

Vercel does not provide an official Java runtime for running this application as a persistent Spring Boot server. This project needs a running JVM, server-rendered Thymeleaf pages, Spring Security sessions and scheduled Java tasks. Uploading its HTML/CSS or JAR to Vercel will not deploy the working application. Use Render's Docker runtime for this repository. You do not need a separate frontend deployment. See [Vercel runtimes](https://vercel.com/docs/functions/runtimes) and [Render Docker support for JVM applications](https://render.com/docs/docker).

### What “free” means here

This is a free **academic/demo** deployment, within each provider's allowances:

- Render Free currently provides 512 MB RAM and 0.1 CPU. Java startup and PDF generation can be slow. Memory settings below are a starting point, not a guarantee under load. [Render compute plans](https://render.com/docs/compute-plans)
- Render sleeps after 15 idle minutes; waking can take about a minute. Its workspace gets 750 free instance hours per month. Local files disappear on restarts/redeploys; bandwidth/build allowances also apply. Avoid paid upgrades and monitor usage. [Render Free limits](https://render.com/docs/free)
- Supabase Free currently includes a 500 MB database, 5 GB egress and up to two active projects. Low-activity projects may pause after a week. [Supabase pricing](https://supabase.com/pricing), [project pausing](https://supabase.com/docs/guides/platform/free-project-pausing)

Use the included `onrender.com` address to keep the domain free. Buying a custom domain is optional. This setup does not promise continuous availability or real financial-service operation.

## 2. Understand the existing application before deploying

The necessary deployment files already exist:

| File | Purpose |
| --- | --- |
| `Dockerfile` | Builds with Maven and Java 21, then runs the executable JAR as an unprivileged user |
| `pom.xml` | Defines the Java 21 Spring Boot application and dependencies |
| `src/main/resources/application-supabase.properties` | Reads database environment variables and enables secure cookies/proxy handling |
| `src/main/resources/application.properties` | Reads `PORT`, sets the connection pool to five, and reads `APP_BASE_URL` |
| `src/main/resources/db/migration/` | Flyway schema and sample-data migrations |
| `src/main/resources/db/postgresql/` | PostgreSQL row-level-security migration |

Important facts about this particular app:

1. It is an academic wallet with simulated funds. Its default users, password, PIN and registration OTP are public classroom fixtures, including an admin account. Customers/merchants use the five-digit PIN; the admin uses a password. The login page displays demo credentials. Treat the hosted site as a shared demo and use fictional information.
2. **Selecting `supabase` does not disable sample data.** Flyway still runs `V2__demo_seed.sql`. There is no existing environment variable that removes the public users or turns this into a production financial service.
3. Supabase supplies PostgreSQL only. Spring Security handles app login; Supabase Auth, SMTP, SMS, Storage, Edge Functions and a browser-side Supabase SDK are unnecessary. Optional Google login uses Google OAuth, described below.
4. The database owner's credentials stay on Render. Visitors communicate with Spring, never directly with PostgreSQL.
5. Your local `.data/oopay` H2 database is not uploaded or converted. A fresh Supabase project starts with its own sample records.
6. Sessions live in server memory. A deploy/restart can sign everyone out. Unsubmitted forms/payment reviews can also be lost; completed database transactions remain stored.
7. The loan overdue job is scheduled for **00:05 Asia/Dhaka**. It cannot execute while Render is asleep, and the present app has no startup catch-up mechanism. Do not rely on exact daily processing on a sleeping free host.

For a private-use version, credential rotation, removal of the credential display/demo autofill and replacement of the demo OTP need deliberate application changes before sharing it as a restricted service. The admin can change its own password at Profile & security. Hosting configuration alone does not make those changes.

## 3. Prepare accounts and local tools

Create/sign in to:

1. [GitHub](https://github.com/).
2. [Supabase Dashboard](https://supabase.com/dashboard).
3. [Render Dashboard](https://dashboard.render.com/).

Use unique account passwords and enable account two-factor authentication where available. Keep the Supabase database password in a password manager.

On Windows you need Git to upload code. Java 21 and Maven are needed to test locally; the Render build uses the versions inside the Dockerfile. Docker Desktop is **optional** for the local Docker check later.

Open PowerShell:

```powershell
Set-Location -LiteralPath 'C:\Users\Arghya Deb Sikder\Documents\Project\OOPay\OOPay'
git --version
.\run.ps1 -Check
.\run.ps1 -Test
```

`-Check` should report Java 21 or newer. The launcher automatically handles your installed Java 21 even when Windows `JAVA_HOME` points to Java 17. If Maven is absent, run `./scripts/bootstrap.ps1`, then retry. Finish tests successfully before uploading a release; the Dockerfile skips tests during packaging.

## 4. Put the source code on GitHub

### 4.1 Check the existing repository

This working copy already has Git configured. At the time of writing:

- Branch: `main`.
- Remote: `https://github.com/arghyadebsikder/OOPay.git`.
- Application files still need to be committed/pushed if you have not done so since this guide was written.

Check the actual current state:

```powershell
git status --short
git remote -v
git branch --show-current
```

Open [your OOPay repository](https://github.com/arghyadebsikder/OOPay) while signed in. If it already exists and belongs to you, use it. Do not create a second repository unnecessarily.

If you want a different repository, create an empty one through GitHub's **New repository** screen. Choose private if preferred. For an existing local project, leave GitHub's initial README, license and `.gitignore` options unchecked. Then change the existing remote, replacing the example:

```powershell
git remote set-url origin https://github.com/YOUR_USERNAME/YOUR_REPOSITORY.git
```

Only for a different folder that has no Git repository, initialize with `git init -b main`; only if there is no `origin`, use `git remote add origin URL`. Those initialization commands are unnecessary for this working copy.

### 4.2 Review what will be uploaded

The existing `.gitignore` excludes `target/`, `.tools/`, `.data/`, `logs/`, `.env` and several editor/generated folders. That prevents uploading build output, the local wallet database and logs. It does **not** ignore every possible secret filename, such as `.env.local`; do not create or stage additional credential files.

Do not place real Supabase passwords, connection strings with passwords, API keys, database dumps or Render deploy-hook URLs in source files or this guide. A private GitHub repository also should not contain those secrets. [GitHub's import and secret-handling guidance](https://docs.github.com/en/migrations/importing-source-code/using-the-command-line-to-import-source-code/adding-locally-hosted-code-to-github)

Stage the deployment/application files explicitly:

```powershell
git add .gitignore Dockerfile compose.yaml pom.xml README.md host.md run.ps1 scripts src
git diff --cached --stat
git diff --cached
```

The original implementation-plan Word document is optional; the app does not need it to run. Review it before uploading if you want to keep it in the repository.

Confirm staged files contain no private credentials, then:

```powershell
git commit -m "Prepare OOPay for deployment"
git push -u origin main
```

Git may open a browser for GitHub authentication. If it requests a Git author name/email, configure those with your own values and retry the commit. If push is rejected because the remote has newer commits, fetch and review them before integrating; avoid force-pushing over remote work.

### 4.3 Confirm the upload

Refresh the GitHub repository. Its root should contain `pom.xml`, `Dockerfile`, `src/` and `host.md`. These files must not be hidden inside an extra nested folder unless you intentionally configure that folder as Render's root directory.

GitHub stores the code. Enabling GitHub Pages will not execute this Java application.

## 5. Create the Supabase database

### 5.1 Create a dedicated free project

1. In Supabase, create an organization on the **Free** plan if needed.
2. Select **New project** and that organization.
3. Name it something recognizable, for example `oopay-demo`.
4. Generate a strong **database password** and save it privately. This is different from your Supabase account password and OOPay login password.
5. Choose a region close to the Render region you intend to use. For Bangladesh, Singapore is a reasonable choice if offered by both providers.
6. Create the project and wait until the database is ready.

Use a fresh project for OOPay rather than mixing another app's tables and migrations into the same `public` schema. Do not manually create OOPay tables or paste the seed SQL into SQL Editor; Flyway will do that.

### 5.2 Copy the session-pooler details

In the project, click **Connect**, then select **Session pooler**. Copy the displayed host, database, port and username exactly. Shared session pooling supports IPv4; direct connections on Free generally require IPv6. Session mode is appropriate for this persistent JDBC backend. See [Supabase database connections](https://supabase.com/docs/guides/database/connecting-to-postgres).

The values normally have this structure:

```text
Host:       COPY_THE_SESSION_POOLER_HOST_FROM_CONNECT
Port:       5432
Database:   postgres
Username:   postgres.YOUR_PROJECT_REFERENCE
Password:   the database password you saved
```

Do not guess the host from the region. Do not select transaction mode on port `6543` for these instructions; the application and its migrations are being configured for session mode.

### 5.3 Convert those details into the application's variables

Use three separate values:

```text
DB_URL=jdbc:postgresql://YOUR_SESSION_POOLER_HOST:5432/postgres?sslmode=require
DB_USER=postgres.YOUR_PROJECT_REFERENCE
DB_PASSWORD=YOUR_DATABASE_PASSWORD
```

For Render's variable editor, paste only the value into the Value box: no `DB_URL=` prefix, no quotes, and no placeholder brackets.

`DB_URL` must begin with `jdbc:postgresql://`. Do not paste a raw `postgresql://username:password@host/...` URI. Keep the password in `DB_PASSWORD`, where it can contain special characters without URL encoding. The URL above requests encrypted database transport; `sslmode=require` does not provide the stricter hostname verification of `verify-full`.

The `https://PROJECT.supabase.co` project API address, publishable/anon key and service-role key are **not** substitutes for these database values. This app does not require those API keys.

### 5.4 Authentication and row-level security

No Supabase Auth users or redirect URLs are required. On first successful startup, the app's Flyway migrations create its tables, sample records, migration-history table and RLS settings.

The current PostgreSQL migration enables RLS on application tables with no public-access policies. Keep it that way: Spring uses the owner connection and authorizes requests itself. Do not disable RLS or add broad `anon`/`authenticated` access policies to make the frontend work. [Supabase RLS documentation](https://supabase.com/docs/guides/database/postgres/row-level-security)

## 6. Create the free Render web service

### 6.1 Connect GitHub

1. Sign in to Render and select a **Hobby** workspace.
2. Choose **New → Web Service**.
3. Choose **Git Provider**, connect GitHub and authorize access to your OOPay repository. You may restrict the integration to that repository.
4. Select `arghyadebsikder/OOPay`, or your replacement repository.

If a private repository is absent, update the Render GitHub integration's repository permissions. Use the Git-provider integration so pushes can trigger deployments. See [Render web services](https://render.com/docs/web-services).

### 6.2 Fill in the service settings

| Setting | Value |
| --- | --- |
| Name | A unique name, e.g. `oopay-demo-yourname` |
| Region | Prefer the same/nearby region as Supabase |
| Branch | `main` |
| Language/runtime | **Docker** |
| Root directory | Leave empty when `Dockerfile` is at the repository root |
| Dockerfile path | `./Dockerfile` |
| Docker build context, if shown | `.` |
| Instance/compute plan | **Free** |
| Docker command | Leave empty; use the Dockerfile's entrypoint |
| Auto-deploy | **On Commit**, if you want updates after pushes |

Do not choose **Static Site**. Do not configure `npm install`, `npm run build` or `run.ps1` as cloud build/start commands. Render builds the Dockerfile, whose runtime starts `java -jar app.jar`. Docker Desktop does not need to be running on your computer for this cloud build. [Render Docker deployment settings](https://render.com/docs/docker)

### 6.3 Add environment variables before deployment

Add these in the service creation form's Environment section, or in the service's **Environment** screen:

| Key | Value | Purpose |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | `supabase` | Selects the hosted PostgreSQL configuration |
| `DB_URL` | `jdbc:postgresql://YOUR_SESSION_POOLER_HOST:5432/postgres?sslmode=require` | Session-pooler JDBC URL |
| `DB_USER` | `postgres.YOUR_PROJECT_REFERENCE` | Username copied from Supabase Connect |
| `DB_PASSWORD` | Your actual database password | Database authentication; secret |
| `APP_BASE_URL` | `https://YOUR_ACTUAL_SERVICE.onrender.com` | Public origin used in receipt verification QR codes |
| `JAVA_TOOL_OPTIONS` | `-Xms64m -Xmx256m -XX:+UseSerialGC -XX:ActiveProcessorCount=1 -Xss512k` | Conservative initial JVM settings for a small instance |
| `SERVER_ADDRESS` | `0.0.0.0` | Listen on the container's network interfaces |

These JVM flags bound heap usage; they do not cap all process memory. The JVM also needs native memory, thread stacks, class metadata and buffers. Test your expected usage and inspect Render's memory metrics.

Render supplies `PORT`; the app already reads it through `server.port=${PORT:8080}`. Leave that provider variable alone. `EXPOSE 8080` in the Dockerfile is informational and does not force the server to ignore Render's port.

Use the actual URL Render assigns. If it is not visible until service creation, use a temporary plausible HTTPS value for `APP_BASE_URL`, then correct it to the displayed service URL and redeploy **before testing receipts**. Do not assume your requested name exactly matches the final hostname. Include `https://` and omit a trailing slash.

Keep credentials as Render variables, not Dockerfile `ENV` lines, build arguments or committed property files. Save changes with **Save and deploy** when editing a running service; “Save only” takes effect on a later deploy. [Render environment-variable instructions](https://render.com/docs/configure-environment-variables)

### 6.4 Health check

Set the HTTP health-check path to:

```text
/login
```

This public route exists in this app. `/actuator/health` does not: Actuator is not installed. `/login` checks that the web app can serve a page; it is not a deep database/ledger health check. Startup itself requires successful database initialization. See [Render health checks](https://render.com/docs/health-checks).

### 6.5 Deploy and inspect the logs

Select **Create Web Service/Deploy**, then inspect build and runtime logs:

1. Maven downloads dependencies and builds the JAR.
2. Render starts the Java 21 container.
3. Spring activates the `supabase` profile and connects to PostgreSQL.
4. Flyway applies `V1__schema.sql`, `V2__demo_seed.sql` and `V3__row_level_security.sql`, followed by `V4__wallet_experience.sql`, on a fresh database.
5. Hibernate validates the schema, Tomcat starts, and the service becomes live.

The first build/start can take several minutes. Watch progress instead of repeatedly creating new services. A build success alone does not prove that runtime database configuration is correct. Look for a successful application-started message and a passing health check.

If logs mention the default `demo` profile or `jdbc:h2:`, stop and correct `SPRING_PROFILES_ACTIVE=supabase`: hosted demo-profile data would be stored on the temporary local filesystem.

## 7. Verify the deployed application

Open the assigned **HTTPS** URL. Your laptop and its PowerShell terminal can now be off; Render is running the app.

### 7.1 Confirm database initialization

In Supabase, open Table Editor or SQL Editor. Tables should exist in `public`. These read-only checks are useful:

```sql
select installed_rank, version, description, success
from public.flyway_schema_history
order by installed_rank;

select count(*) as user_count from public.users;
select count(*) as transaction_count from public.transactions;
```

Do not manually insert schema-history rows or rerun migration SQL. Flyway records successful versions and does not reseed them on every restart. The supplied sample-data migration also contains historical transactions; a nonzero transaction count immediately after deployment is expected.

### 7.2 Run a short demo

For the unchanged classroom version:

| Role | Mobile | Password | Payment PIN |
| --- | --- | --- | --- |
| Customer | `01700000001` | PIN only | `12345` |
| Second customer | `01700000002` | PIN only | `12345` |
| Admin | `01700000005` | `DemoPass123!` | Not used for sign-in |
| Fifth customer | `01700000006` | PIN only | `12345` |
| Merchant | `01700000007` | PIN only | `12345` |

1. Sign in as customer 1 and check the dashboard.
2. Send a small simulated amount to customer 2 and confirm with the PIN.
3. Download the receipt PDF and open it using your full account number as the password. Scan/open its verification QR and confirm the destination uses your Render hostname rather than `localhost`.
4. Try transaction filtering and a statement download.
5. In a separate browser profile/incognito window, sign in as admin and run the ledger check at `/admin/ledger-check`.
6. Test the merchant wallet; verify it cannot open admin pages.
7. On a phone, open the HTTPS site, allow camera access, and test QR scanning.
8. If testing registration, use fictional details. The initial demo OTP is `123456`, unless changed in admin settings; there is no real SMS delivery.

### 7.3 Confirm persistence

Record a transaction ID, restart the service through Render, sign in again and find the same transaction. The database records should remain; the old login session need not. Recheck this after a later deployment too.

This guide was checked against repository configuration and provider documentation. Creating a live Supabase project and validating the complete cloud deployment still require your accounts and credentials.

## 8. Publish updates safely

Make and test changes locally, review the diff, then commit the intended files and push:

```powershell
.\run.ps1 -Test
git status --short
git diff
# Stage only the files you intend to release, then:
git commit -m "Describe your update"
git push origin main
```

With **On Commit** enabled, Render builds and deploys that branch. Otherwise use **Manual Deploy → Deploy latest commit**. This repository does not currently include a GitHub Actions workflow; do not choose “After CI Checks Pass” expecting tests that have not been configured. [Render deploy behavior](https://render.com/docs/deploys)

For database changes, add a new numbered Flyway migration. Do not edit already-applied migration files: their checksums are stored in the database. Back up before schema changes. Rolling back an application image does not automatically undo database migrations, so keep migrations compatible with the previous release where possible.

## 9. Backups and ongoing maintenance

GitHub contains application code, **not** the live wallet database. Supabase recommends off-site exports for Free projects rather than relying on paid-plan managed daily backups. [Supabase backups](https://supabase.com/docs/guides/platform/backups)

For a small demo, export before important changes and after important demonstrations. One option is PostgreSQL's `pg_dump` utility, installed separately from Java/Maven. Use a client version at least as new as the server's major version. See [official pg_dump documentation](https://www.postgresql.org/docs/current/app-pgdump.html).

Example in PowerShell, after making `pg_dump` available on PATH:

```powershell
# Keep backups OUTSIDE the Git repository.
$backupDirectory = Join-Path $env:USERPROFILE 'Documents\OOPayBackups'
New-Item -ItemType Directory -Path $backupDirectory -Force | Out-Null
$backupFile = Join-Path $backupDirectory ("oopay-" + (Get-Date -Format 'yyyyMMdd-HHmmss') + '.dump')
$env:PGSSLMODE = 'require'

# Replace host and project reference; --password prompts without placing the password here.
pg_dump --host YOUR_SESSION_POOLER_HOST --port 5432 --username postgres.YOUR_PROJECT_REFERENCE --dbname postgres --schema public --format custom --no-owner --no-acl --file "$backupFile" --password

# Check the exit code immediately; zero indicates success.
$LASTEXITCODE
Remove-Item Env:PGSSLMODE
```

This exports this app's `public` schema, including Flyway history; it is not a full export of Supabase-managed Auth/Storage schemas. Keep dump files private because they contain user and transaction data. Inspect an archive with `pg_restore --list PATH_TO_DUMP`; also test an actual restore into a separate disposable database before relying on the backup. Do not restore over the live database as an experiment.

During normal use:

- Check Render and Supabase usage dashboards before sharing with a larger audience.
- Resume a paused Supabase project before a presentation, then restart/redeploy Render if its database connections failed.
- Open the app ahead of a presentation to allow its normal cold start.
- Keep the existing connection pool small; a redeploy may briefly overlap old/new instances and their connections.
- Local `logs/` files on Render are temporary. The app sends general/error logs to console, but its separate transaction logger writes to a local file only. Use database transaction/audit records for durable application history; export needed logs before they disappear.
- If a secret is exposed, rotate it in Supabase and update Render's `DB_PASSWORD`, then deploy. Removing a committed secret from the latest file alone does not remove it from Git history.

## 10. Common problems and exact checks

| Symptom | What to check |
| --- | --- |
| Vercel build fails / asks for a framework | Use the Render Docker web-service instructions; this repository needs a JVM server. |
| `UnsupportedClassVersionError`, versions 65/61 | Java 21 code was started with Java 17. Locally use the fixed `run.ps1`; remotely use the included Java 21 Dockerfile. |
| GitHub repository missing in Render | Grant the Render GitHub integration access to the correct repository/account. |
| `Dockerfile` or `pom.xml` not found | Check GitHub root, Render root directory and Dockerfile path; confirm the files were committed. |
| Cannot pull a base image / dependency download fails | Read the registry/network error; retry a transient failure. A repeated missing-tag error requires checking the image tag, not changing DB credentials. |
| `No open ports detected` | Check runtime logs for the earlier startup failure, use `SERVER_ADDRESS=0.0.0.0`, and let the app read Render's `PORT`. |
| `JDBC URL must start with jdbc:` | Convert the connection URI to `jdbc:postgresql://HOST:5432/postgres?sslmode=require`. |
| `UnknownHostException` / network unreachable | Copy the **session** pooler host exactly; do not use a guessed host or an IPv6-only direct endpoint. |
| Password authentication failed / tenant or user not found | Verify the database password and the session-pooler username `postgres.PROJECT_REFERENCE`. Account passwords and API keys are unrelated. |
| Connection timeout / database unavailable | Confirm Supabase is running, region/host/port are correct, and any configured network restrictions allow the service's documented outbound addresses. |
| Prepared-statement or migration-lock problems | Confirm session mode on `5432`; transaction pooling has different session/statement behavior. |
| Flyway checksum mismatch | An applied migration changed. Restore its original contents and create a new migration for the new change. Do not erase history to bypass the error. |
| Flyway fails on SQL / schema validation fails | Read the first database error, confirm a dedicated fresh database and correct profile, and resolve that migration before retrying. Do not disable Flyway or validation as a workaround. |
| Login loops / session immediately lost | Use HTTPS, check the `supabase` profile/proxy settings, clear old site cookies, and retry after deployment finishes. A restart invalidates in-memory sessions. |
| Receipt QR points to localhost | Correct `APP_BASE_URL` to the actual HTTPS origin and redeploy; regenerate/download a new receipt PDF. |
| Render health check returns 404/403 | Set `/login`; the project has no Actuator health route. |
| Data disappears | Check for accidental `demo`/H2 use. `supabase` with valid DB variables is required for persistence. |
| Page wakes slowly | Expected after free-service idle shutdown; allow startup time. |
| Exit 137 / out-of-memory / container killed | Inspect RAM metrics and logs; confirm the suggested JVM settings, reduce concurrent PDF/report requests and load. Free RAM may be insufficient for your workload. |
| Loan overdue fees did not update overnight | The daily Java job cannot run while the service sleeps. This is a known limitation of the free sleeping deployment. |
| Camera will not open | Use HTTPS on the phone, allow browser camera permissions, or use the existing QR upload/text fallback. |
| Wrong demo password or too many attempts | Confirm the credentials were not changed; lockouts can require waiting or an admin unlock. Hosted and local databases are separate. |

Never share logs containing private connection credentials when asking for help; redact those values first.

## 11. Optional: test the container locally

If Docker Desktop is installed and running, you can test the existing Dockerfile without Supabase credentials:

```powershell
docker build -t oopay:local .
docker run --rm --name oopay-local -p 8081:8080 -e SPRING_PROFILES_ACTIVE=demo -e "JAVA_TOOL_OPTIONS=-Xms64m -Xmx256m -XX:+UseSerialGC" oopay:local
```

Open `http://localhost:8081`. This deliberately uses a temporary local demo database in the container. It checks image startup, not Supabase connectivity or Render capacity. Stop with Ctrl+C, or run `docker stop oopay-local` in another terminal. `--rm` removes the container after it exits.

Do not browse `http://localhost` using the `supabase` profile and expect normal login: that profile requires secure HTTPS cookies.

## 12. Optional: use your own domain

The included Render subdomain is enough for a completely free deployment. If you already own a domain:

1. Add it under the Render service's **Settings → Custom Domains**.
2. Add the exact DNS records Render supplies at your DNS provider.
3. Verify the domain and wait for HTTPS provisioning.
4. Change `APP_BASE_URL` to the canonical HTTPS domain and redeploy.
5. Recheck login and receipt verification QR codes.

Domain registration can cost money and is not part of the free setup. Check current included-domain allowances before adding domains. [Render custom domains](https://render.com/docs/custom-domains)

## 13. Completion checklist

- [ ] Local tests pass.
- [ ] Source is pushed to the intended GitHub repository.
- [ ] No private credentials, database files or dumps are committed.
- [ ] A dedicated Supabase Free project is running.
- [ ] Session-pooler host/user/port were copied from Connect.
- [ ] Render uses a Docker **web service** on the **Free** compute plan.
- [ ] `SPRING_PROFILES_ACTIVE=supabase` and all database variables are set.
- [ ] `APP_BASE_URL` matches the final HTTPS hostname.
- [ ] Health check `/login` passes and startup logs show PostgreSQL/Flyway success.
- [ ] Login, a simulated payment, PDF download, QR verification and ledger check work.
- [ ] A completed transaction survives a service restart.
- [ ] A private database backup exists and its restore procedure has been tested separately.
- [ ] You understand the shared demo credentials, sleeping service, paused-project and scheduled-job limitations.

Once these checks pass, share the Render HTTPS address for the classroom demo. GitHub remains the source repository; Supabase remains the persistent database.


## 14. Optional Google sign-in setup

Google sign-in needs a Google OAuth client belonging to you; there are no bundled credentials. Until configured, the Google button explains that it is unavailable. This app requests only identity scopes (`openid`, `profile`, `email`), not Gmail or other Google data.

1. Open [Google Cloud Console](https://console.cloud.google.com/) and create/select a project.
2. Open **Google Auth Platform** (or APIs & Services → OAuth consent screen). Configure the application name, support email and developer contact. Choose the audience that fits your account; for a classroom app with outside accounts, this is generally External.
3. While the app is in Testing, add the Google accounts you will test with as test users. Follow Google's displayed publishing/verification requirements before broader sharing.
4. Under **Clients/Credentials**, create an OAuth client of type **Web application**.
5. Add the exact authorized redirect URI `https://YOUR_ACTUAL_SERVICE.onrender.com/login/oauth2/code/google`. For local testing, also add `http://localhost:8080/login/oauth2/code/google`. The scheme, hostname, port and path must match the running deployment.
6. Copy the client ID and client secret into Render's Environment screen. Add `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET` and `OOPAY_GOOGLE_ENABLED=true`, then save and deploy. Do not commit the secret to GitHub. Keep the supabase profile and existing database variables as before.
7. Sign into OOPay with a customer's or merchant's PIN. Open **Profile & settings → Google sign-in**, confirm the current PIN and select **Link Google account**. Complete Google's consent/sign-in flow for the account you want to link.
8. Log out, then select **Continue with Google** on the sign-in screen. The linked Google identity now opens that wallet. Money transfers still require the wallet PIN. Unknown Google accounts are asked to sign in with their PIN and link first; editing an email address does not link an account.
9. Test on the actual HTTPS hostname. `redirect_uri_mismatch` usually means step 5 does not exactly match the request. A testing-audience error usually requires adding that Google account as a test user. Admin Google sign-in is intentionally unavailable because admins use passwords.
10. To disable Google sign-in, set `OOPAY_GOOGLE_ENABLED=false` and redeploy. PIN sign-in continues to work.

Sources: [Google OpenID Connect setup](https://developers.google.com/identity/openid-connect/openid-connect), [Spring Security Google client configuration](https://docs.spring.io/spring-security/reference/servlet/oauth2/login/core.html).

The server validates the Google ID token through Spring Security. The verified subject is stored in `users.google_subject`; Google identity tokens are not used as application usernames or stored in the user's editable email field. A link starts only after PIN verification and expires after five minutes. A provider identity cannot be linked to two wallets.
