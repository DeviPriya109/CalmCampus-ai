# Deployment

The project has been run with Docker Compose. It has not been deployed to a public server yet. These are the steps for one Linux server with at least 2 CPU cores and 4 GB of memory.

1. Install Docker and clone the repository.
2. Create the settings:

   ```bash
   cp .env.example .env
   ```

   Set a long random `POSTGRES_PASSWORD`, and set `COOKIE_SECURE=true`.
3. Start it:

   ```bash
   docker compose up --build --detach
   ```

4. Put a reverse proxy with HTTPS, such as Caddy, in front of port 8087, and close that port in the firewall. Login does not work over plain HTTP when `COOKIE_SECURE` is true.

   ```
   calm.example.com {
       reverse_proxy localhost:8087
   }
   ```

5. Check it:

   ```bash
   curl https://calm.example.com/api/health
   ```

## Settings

| Variable | Meaning |
|---|---|
| `POSTGRES_PASSWORD` | Password of the database, required |
| `COOKIE_SECURE` | `true` behind HTTPS, `false` only for `http://localhost` |
| `WEB_PORT` | Port of the website, 8087 if not set |
| `APP_ZONE` | Time zone that decides when a new day starts, `Asia/Kolkata` if not set |

## Backup and update

```bash
docker compose exec db pg_dump -U calmcampus calmcampus > backup.sql
```

```bash
git pull && docker compose up --build --detach
```

Flyway updates the database when the backend starts. Run only one backend: failed logins and sessions are kept in its memory.


Read [PRIVACY.md](PRIVACY.md) before inviting real students, above all "What is not solved".
