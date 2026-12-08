# Architecture notes

## Application shape

OmniScrape is a modular monolith:

- React + Vite provides the browser dashboard.
- Spring Boot exposes REST APIs and manages scrape-job lifecycle.
- PostgreSQL stores job metadata and JSON results; Flyway owns schema changes.
- Jsoup fetches and parses HTML.
- A bounded in-process worker pool executes jobs asynchronously.

The frontend uses a same-origin /api path. In development, Vite proxies it to port 8080. In Docker, Nginx proxies it to the backend service.

## Module capabilities

| Module | Current behavior | Source limitation |
|---|---|---|
| Website | Bounded, same-origin page crawl; title, description, headings, links and text | HTML pages only; no JavaScript rendering |
| Business | Schema.org organization/local-business JSON-LD and public mailto/tel anchors | A page must publish these fields; no directory-specific connector |
| E-commerce | Schema.org Product, Offer and AggregateRating JSON-LD | No universal product parser; target templates differ |
| AI | Optional OpenAI-compatible chat-completions adapter; bounded page fetch followed by prompt-based JSON extraction | Disabled by default; requires user-supplied provider configuration and may incur charges |

## Job lifecycle

1. The API validates an HTTP/HTTPS URL and its resolved addresses.
2. The job is persisted as QUEUED.
3. A bounded asynchronous worker marks it RUNNING.
4. The crawler fetches pages sequentially, follows only same-origin links, and revalidates redirect destinations.
5. Extracted pages are stored in the job's JSONB result document.
6. The job is marked COMPLETED or FAILED.

The current worker queue is in-process. Jobs survive in PostgreSQL, but queued/running tasks are not automatically resumed after a process crash. A durable queue and recovery worker are future work.

## Security boundaries

The URL validator permits HTTP/HTTPS and standard ports only, rejects embedded credentials, localhost and private/reserved IP ranges, and rechecks redirects. The crawler retrieves robots.txt, applies matching Allow/Disallow rules, and paces requests at least 750 ms per origin. Crawl-delay extensions are not interpreted yet. Cross-origin redirects are rejected. These controls reduce risk but do not create a complete security boundary: DNS may change between validation and connection. Use network egress restrictions in any hosted environment.

AI provider credentials are read from environment variables and are never stored in the database. Keep the API key in an untracked local `.env` file or deployment secret store. There is no user authentication, multi-tenancy, API quota system, distributed rate limiter, or production secrets-management setup in this first release. Keep the API private/local until those controls are added. Only crawl sources you are authorized to access, and review each source's terms and published crawling guidance.
