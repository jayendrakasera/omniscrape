# REST API reference

Base URL: http://localhost:8080

## Health and modules

- GET /api/health
- GET /api/v1/modules

## Create extraction jobs

All job-creation endpoints accept a JSON body like:

    {"url":"https://example.com","maxPages":3}

The page limit must be between 1 and 10.

- POST /api/v1/jobs/website
- POST /api/v1/jobs/business
- POST /api/v1/jobs/ecommerce

Each request returns HTTP 202 and a job object with an ID and status.

## Poll and retrieve results

- GET /api/v1/jobs/{id} — job status and error, if any.
- GET /api/v1/jobs/{id}/results — array of extracted page objects.

Each page contains:

- url, title, description
- headings, links, text
- businessLeads: detected organization/contact records
- products: detected structured product records

Business and product fields depend on the structured data exposed by the source page. Missing source data is returned as an empty array or empty field.

## Optional AI extraction

- `POST /api/v1/ai/extract` — accepts `url`, `maxPages` (1–3), and `instruction` (maximum 2,000 characters).
- Returns `model`, `pagesProcessed`, and the parsed JSON object in `data`.
- Returns HTTP 503 while AI is disabled or the API key is missing.
- The configured provider must support an OpenAI-compatible `/chat/completions` route and JSON-object response mode.

## Business Discovery (Google Places API New)

- `GET /api/v1/discovery/status` — returns provider name and whether it is configured.
- `POST /api/v1/discovery/businesses` — accepts `query` (3–200 characters; include category and location) and `maxResults` (1–20).

Example request:

    {"query":"restaurants in Indore, Madhya Pradesh","maxResults":10}

The response includes the normalized query, provider, result count, and place records. Available fields may include place ID, name, address, type, website, telephone, rating, Google Maps URL and coordinates. This is a live Google Places search, not a crawl of the Google Maps website. Configure `GOOGLE_PLACES_ENABLED=true` and `GOOGLE_MAPS_API_KEY` on the backend. The API key is never sent to the browser. Search results are not persisted by OmniScrape; follow Google Maps Platform policies for attribution, caching and use.
