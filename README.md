# OmniScrape

OmniScrape is a modular web data extraction workspace built with **Java 21, Spring Boot, React, Vite and PostgreSQL**.

The repository is being built as a modular monolith with four planned extraction areas:

1. **Website crawler** — bounded extraction of page titles, descriptions, headings, links and text from permitted public websites.
2. **Business research** — connectors for approved business directories and user-provided sources.
3. **E-commerce extraction** — source-specific product/catalog adapters for sites where automated access is permitted.
4. **AI-assisted structuring** — optional conversion of extracted page content into validated structured data through a configured AI provider.

## Current implementation

The initial foundation includes a React dashboard, a Spring Boot API, persistent scrape jobs, PostgreSQL migrations, bounded website crawling, Docker Compose and CI. Business and e-commerce connectors and AI-provider execution are planned extension points; they are not represented as finished integrations until implemented and tested.

## Architecture

```text
React + Vite
    | REST/JSON
Spring Boot API
    |-- job lifecycle
    |-- URL safety and extraction
    |-- website crawl module
    |-- business connector boundary
    |-- e-commerce adapter boundary
    |-- optional AI provider boundary
PostgreSQL + Flyway
```

The first release uses a modular monolith and a bounded in-process worker pool. Redis, distributed queues, browser automation, authentication, tenant management and cloud deployment hardening are planned follow-ups.

## Requirements

- Java 21
- Maven 3.9+
- Node.js 20+
- Docker Desktop with Docker Compose

## Run the full stack with Docker

1. Copy `.env.example` to `.env` and change the database password if the environment is shared.
2. Start all services: `docker compose up --build`
3. Open http://localhost:5173

The API is available at http://localhost:8080 and its health endpoint at http://localhost:8080/api/health. OpenAPI UI: http://localhost:8080/swagger-ui/index.html. Stop with `docker compose down`; preserve the database volume unless you intentionally want to delete local data.

## Run locally without containerizing the app

1. Start PostgreSQL: `docker compose up -d postgres`
2. Start the backend: `cd backend && mvn spring-boot:run`
3. Start the frontend in another terminal: `cd frontend && npm install && npm run dev`
4. Open http://localhost:5173

The Vite development server proxies API requests to http://localhost:8080.

Local database defaults are documented in `.env.example` and are for local development only. Replace them before shared or hosted deployment.

## API

- `GET /api/health`
- `GET /api/v1/modules`
- `POST /api/v1/jobs/website` — JSON body: `{"url":"https://example.com","maxPages":3}`
- `GET /api/v1/jobs/{id}`
- `GET /api/v1/jobs/{id}/results`

## Responsible-use and security notes

Use this software only for sources you are authorized to access. Review the target site's terms, published crawl guidance, rate limits, and applicable privacy/data-protection requirements. OmniScrape does not attempt to bypass authentication, CAPTCHAs, paywalls or bot protections.

The backend validates HTTP/HTTPS URLs, blocks local/private/reserved network destinations, re-validates redirects, limits crawl depth/page count, applies timeouts and restricts response size. Production deployments should additionally enforce network egress controls, TLS, authentication, API rate limits, audit logging and secrets management. URL/DNS checks are defense in depth, not a guarantee against every infrastructure-specific SSRF or DNS-rebinding scenario.

## License

MIT — see [LICENSE](LICENSE).
