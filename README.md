# OmniScrape

OmniScrape is a modular web data extraction workspace built with **Java 21, Spring Boot, React, Vite and PostgreSQL**.

The repository is being built as a modular monolith with five extraction areas:

1. **Website crawler** — bounded extraction of page titles, descriptions, headings, links and readable text from permitted public websites.
2. **Business lead extraction** — reads Schema.org Organization/LocalBusiness JSON-LD and public `mailto:` / `tel:` links from crawled pages.
3. **E-commerce extraction** — reads Schema.org Product, Offer and AggregateRating JSON-LD from crawled product pages.
4. **Business discovery** — provider-based business search, initially through Google Places API (New), using a category and location query.
5. **AI-assisted structuring** — optional provider boundary; no AI API is enabled or called until a provider is configured.

## Current implementation

The initial foundation includes a React dashboard, a Spring Boot API, persistent scrape jobs, PostgreSQL migrations, bounded website crawling, Schema.org business/product extraction, Docker Compose and CI. Business and product extraction depend on the source page publishing structured data or public contact links; sites without those fields may yield no business/product records. Broad site-specific adapters remain extension work.

## Architecture

```text
React + Vite
    | REST/JSON
Spring Boot API
    |-- job lifecycle
    |-- URL safety and extraction
    |-- website crawl module
    |-- Schema.org business lead extractor
    |-- Schema.org product/offer extractor
    |-- business discovery provider boundary (Google Places API New)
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
- `POST /api/v1/jobs/website` — general website extraction
- `POST /api/v1/jobs/business` — business details and public contact-link extraction
- `POST /api/v1/jobs/ecommerce` — structured product/offer extraction
- `GET /api/v1/discovery/status` — reports whether the configured discovery provider is ready
- `POST /api/v1/discovery/businesses` — searches businesses by a free-text category + location query

Each extraction-job POST accepts JSON such as `{"url":"https://example.com","maxPages":3}`. Business discovery accepts `{"query":"manufacturers in Bhopal, Madhya Pradesh","maxResults":10}` (1–20 results).
- `GET /api/v1/jobs/{id}`
- `GET /api/v1/jobs/{id}/results`
- `POST /api/v1/ai/extract` — optional AI extraction, body: `{"url":"https://example.com","maxPages":2,"instruction":"Extract a company profile"}`

## Business Discovery (Google Places API New)

Business Discovery is separate from website crawling. Enter a text query that includes both the business category and target location, for example `restaurants in Indore, Madhya Pradesh` or `manufacturers in Bhopal`. The backend calls Google Places Text Search (New) and returns business name, address, type, website, phone, rating and a Google Maps link when those fields are available. Results are returned to the browser and are not written to the OmniScrape database.

To enable it, enable Places API (New) and billing in Google Cloud, create an API key restricted to the Places API, then set these variables in the root `.env` file:

```dotenv
GOOGLE_PLACES_ENABLED=true
GOOGLE_MAPS_API_KEY=your-server-side-api-key
GOOGLE_PLACES_BASE_URL=https://places.googleapis.com/v1
```

Restart with `docker compose up --build`. Keep the key server-side; never add it to frontend variables or commit it. The discovery request asks Google for contact and rating fields as well as basic place data, so review current Places API field pricing and usage limits before running searches. Google Places content is subject to Google's attribution, caching, display and usage policies; do not treat it as unrestricted permanent lead data. Website enrichment should be performed separately against business websites where permitted.

## Optional AI provider

AI extraction is disabled by default. To enable it, set these variables in the backend environment (or in the root `.env` file when using Docker Compose):

```dotenv
AI_ENABLED=true
AI_BASE_URL=https://api.openai.com/v1
AI_API_KEY=your-provider-api-key
AI_MODEL=gpt-4o-mini
AI_TIMEOUT=45s
```

Then restart the backend. The dashboard's AI Extraction page accepts a URL and a natural-language extraction instruction. The API crawls up to three pages using the same URL safety, robots.txt and pacing rules, then submits page text to the configured OpenAI-compatible `/chat/completions` endpoint and expects JSON-object output. Provider usage may incur charges. Keep the key private; never commit it to Git. Use `AI_ENABLED=false` to disable the integration.

## Responsible-use and security notes

Use this software only for sources you are authorized to access. Review the target site's terms, published crawl guidance, rate limits, and applicable privacy/data-protection requirements. OmniScrape does not attempt to bypass authentication, CAPTCHAs, paywalls or bot protections.

The backend validates HTTP/HTTPS URLs, blocks local/private/reserved network destinations, checks robots.txt Allow/Disallow rules, paces requests at least 750 ms per origin, re-validates redirects, limits crawl depth/page count, applies timeouts and restricts response size. Crawl-delay extensions are not interpreted yet. Production deployments should additionally enforce network egress controls, TLS, authentication, API rate limits, audit logging and secrets management. URL/DNS checks are defense in depth, not a guarantee against every infrastructure-specific SSRF or DNS-rebinding scenario.

## License

MIT — see [LICENSE](LICENSE).
