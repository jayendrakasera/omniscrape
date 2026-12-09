import { useEffect, useState } from "react";
import {
  Activity, ArrowDownToLine, ArrowUpRight, Blocks, Bot, Building2, Check,
  ChevronRight, Clock3, Database, FileSearch, Globe2, Layers3, LoaderCircle,
  Menu, Plus, Search, Settings2, ShieldCheck, ShoppingBag, Sparkles, X, MapPin
} from "lucide-react";
import { api } from "./api";
import BusinessDiscovery from "./BusinessDiscovery";

const modules = [
  { id: "website", label: "Website crawler", description: "Extract page content, links, headings and metadata.", icon: Globe2, color: "blue", state: "Available", tag: "READY" },
  { id: "business", label: "Business leads", description: "Extract organization details and public contact links from structured website data.", icon: Building2, color: "violet", state: "Schema.org + contact links", tag: "READY" },
  { id: "discovery", label: "Business discovery", description: "Find businesses by category and location using Google Places.", icon: MapPin, color: "violet", state: "Google Places API (New)", tag: "API KEY" },
  { id: "ecommerce", label: "E-commerce data", description: "Extract product names, offers, prices and ratings from structured page data.", icon: ShoppingBag, color: "amber", state: "Schema.org product data", tag: "READY" },
  { id: "ai", label: "AI extraction", description: "Turn extracted content into structured, validated JSON.", icon: Bot, color: "green", state: "Optional · not configured", tag: "OPTIONAL" }
];

function App() {
  const [active, setActive] = useState("overview");
  const [url, setUrl] = useState("https://example.com");
  const [maxPages, setMaxPages] = useState("3");
  const [job, setJob] = useState(null);
  const [results, setResults] = useState([]);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [health, setHealth] = useState("Checking");
  const [aiPrompt, setAiPrompt] = useState("Extract the main entities, important facts, contact information and a short summary. Return fields named summary, entities, facts, and contact_details.");
  const [aiResult, setAiResult] = useState(null);
  const [aiBusy, setAiBusy] = useState(false);

  useEffect(() => {
    let active = true;
    const checkHealth = async () => {
      try {
        await api.health();
        if (active) setHealth("Connected");
      } catch {
        if (active) setHealth("Offline");
      }
    };
    checkHealth();
    const timer = window.setInterval(checkHealth, 4000);
    return () => {
      active = false;
      window.clearInterval(timer);
    };
  }, []);

  useEffect(() => {
    if (!job) return undefined;
    if (job.status === "COMPLETED") {
      api.getResults(job.id).then((pages) => setResults(Array.isArray(pages) ? pages : []))
        .catch((pollError) => setError(pollError.message));
      return undefined;
    }
    if (job.status === "FAILED") return undefined;
    const timer = window.setInterval(async () => {
      try {
        const latest = await api.getJob(job.id);
        setJob(latest);
        if (latest.status === "COMPLETED") {
          const pages = await api.getResults(job.id);
          setResults(Array.isArray(pages) ? pages : []);
        }
      } catch (pollError) {
        setError(pollError.message);
      }
    }, 1500);
    return () => window.clearInterval(timer);
  }, [job?.id, job?.status]);

  async function startScrape(event) {
    event.preventDefault();
    setError("");
    setResults([]);
    setJob(null);
    setBusy(true);
    try {
      const create = active === "business" ? api.createBusinessJob
        : active === "ecommerce" ? api.createEcommerceJob : api.createWebsiteJob;
      const created = await create({ url: url.trim(), maxPages: Number(maxPages) });
      setJob(created);
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setBusy(false);
    }
  }

  async function startAiExtraction(event) {
    event.preventDefault();
    setError("");
    setAiResult(null);
    setAiBusy(true);
    try {
      const result = await api.aiExtract({
        url: url.trim(),
        maxPages: Math.min(Number(maxPages), 3),
        instruction: aiPrompt.trim()
      });
      setAiResult(result);
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setAiBusy(false);
    }
  }


  function exportJson() {
    const blob = new Blob([JSON.stringify(results, null, 2)], { type: "application/json" });
    const objectUrl = URL.createObjectURL(blob);
    const anchor = document.createElement("a");
    anchor.href = objectUrl;
    anchor.download = "omniscrape-results.json";
    anchor.click();
    URL.revokeObjectURL(objectUrl);
  }

  function exportCsv() {
    const rows = [];
    for (const page of results) {
      rows.push({ type: "page", sourceUrl: page.url, name: page.title });
      for (const lead of page.businessLeads || []) {
        rows.push({ type: "business", sourceUrl: lead.sourceUrl, name: lead.name,
          website: lead.website, email: lead.email, telephone: lead.telephone, address: lead.address });
      }
      for (const product of page.products || []) {
        rows.push({ type: "product", sourceUrl: product.sourceUrl, name: product.name,
          website: product.productUrl, image: product.imageUrl, price: product.price,
          currency: product.currency, availability: product.availability,
          rating: product.rating, reviewCount: product.reviewCount });
      }
    }
    const columns = ["type", "sourceUrl", "name", "website", "email", "telephone", "address",
      "image", "price", "currency", "availability", "rating", "reviewCount"];
    const quote = (value) => `"${String(value ?? "").replaceAll('"', '""')}"`;
    const csv = [columns.map(quote).join(","), ...rows.map((row) => columns.map((key) => quote(row[key])).join(","))].join("\n");
    const blob = new Blob(["\uFEFF", csv], { type: "text/csv;charset=utf-8" });
    const objectUrl = URL.createObjectURL(blob);
    const anchor = document.createElement("a");
    anchor.href = objectUrl;
    anchor.download = "omniscrape-results.csv";
    anchor.click();
    URL.revokeObjectURL(objectUrl);
  }

  const currentModule = modules.find((item) => item.id === active);
  const pageTitle = active === "overview" ? "Overview" : currentModule?.label || "Overview";

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand">
          <div className="brand-mark"><Blocks size={21} /></div>
          <span>omni<span className="brand-light">scrape</span></span>
          <span className="brand-version">BETA</span>
        </div>

        <div className="workspace-label">WORKSPACE</div>
        <button className={active === "overview" ? "nav-item active" : "nav-item"} onClick={() => setActive("overview")}>
          <Layers3 size={17} /> Overview
        </button>

        <div className="workspace-label section-label">EXTRACTION TOOLS</div>
        {modules.map((item) => (
          <button key={item.id} className={active === item.id ? "nav-item active" : "nav-item"} onClick={() => setActive(item.id)}>
            <item.icon size={17} /> {item.label} <span className="nav-dot" />
          </button>
        ))}

        <div className="sidebar-bottom">
          <div className="help-card">
            <div className="help-icon"><ShieldCheck size={17} /></div>
            <strong>Responsible extraction</strong>
            <p>Use sources you are authorized to access. Review the README for setup and API guidance.</p>
            <a href="https://github.com/jayendrakasera/omniscrape" target="_blank" rel="noreferrer">Repository <ArrowUpRight size={13} /></a>
          </div>
          <button className="nav-item"><Settings2 size={17} /> Settings <span className="soon">ROADMAP</span></button>
          <div className="profile">
            <div className="avatar">OS</div>
            <div><strong>OmniScrape workspace</strong><span>Local development</span></div>
            <Menu size={17} />
          </div>
        </div>
      </aside>

      <main className="main">
        <header className="topbar">
          <div className="breadcrumb">Workspace <ChevronRight size={14} /><strong>{pageTitle}</strong></div>
          <div className="top-actions">
            <div className={health === "Connected" ? "connection online" : "connection"}><span /> API {health}</div>
            <button className="icon-button" title="Search"><Search size={17} /></button>
            <div className="avatar small">OS</div>
          </div>
        </header>

        <div className="content">
          <section className="welcome-row">
            <div>
              <div className="eyebrow"><Sparkles size={13} /> YOUR DATA, DISCOVERED</div>
              <h1>{active === "overview" ? "Your extraction workspace" : pageTitle}</h1>
              <p>{active === "overview" ? "Collect, structure and explore web data from one focused workspace." : currentModule?.description}</p>
            </div>
            <div className="date-chip"><Activity size={15} /> Modular workspace</div>
          </section>

          {active === "discovery" ? <BusinessDiscovery health={health} /> : active === "ai" ? (
            <>
              <section className="section-heading">
                <div><h2>Extract with AI</h2><p>Fetch up to three permitted pages, then ask a configured AI provider to return structured JSON.</p></div>
                <span className="section-meta"><Bot size={14} /> OPTIONAL PROVIDER</span>
              </section>
              <section className="panel scrape-panel">
                <div className="panel-title">
                  <div className="panel-title-icon"><Bot size={18} /></div>
                  <div><h3>AI structured extraction</h3><p>OpenAI-compatible chat completions · JSON output</p></div>
                  <span className="status-pill planned">OPTIONAL</span>
                </div>
                <form onSubmit={startAiExtraction}>
                  <label htmlFor="ai-target-url">SOURCE WEBSITE URL</label>
                  <div className="input-wrap">
                    <Globe2 size={17} />
                    <input id="ai-target-url" type="url" required value={url} onChange={(event) => setUrl(event.target.value)} placeholder="https://example.com" />
                  </div>
                  <label htmlFor="ai-instruction" className="ai-instruction-label">WHAT SHOULD AI EXTRACT?</label>
                  <textarea id="ai-instruction" className="ai-textarea" value={aiPrompt} onChange={(event) => setAiPrompt(event.target.value)} maxLength={2000} required />
                  <div className="form-bottom">
                    <div>
                      <label htmlFor="ai-page-limit">MAX PAGES (AI LIMIT: 3)</label>
                      <select id="ai-page-limit" value={maxPages} onChange={(event) => setMaxPages(event.target.value)}>
                        {[1, 2, 3].map((number) => <option key={number} value={number}>{number} pages</option>)}
                      </select>
                    </div>
                    <button className="primary-button" disabled={aiBusy || health !== "Connected"}>
                      {aiBusy ? <LoaderCircle className="spin" size={17} /> : <Sparkles size={17} />}
                      Run AI extraction <ArrowUpRight size={15} />
                    </button>
                  </div>
                </form>
                <div className="fine-print"><ShieldCheck size={14} /> Requires AI_ENABLED=true and AI_API_KEY on the backend · AI API usage may incur charges</div>
                {error && <div className="error-banner"><X size={16} /> {error}</div>}
              </section>
              {aiResult && <section className="panel ai-result-panel">
                <div className="job-heading"><div><span className="eyebrow">STRUCTURED AI OUTPUT</span><h3>{aiResult.model} · {aiResult.pagesProcessed} pages</h3></div><span className="status-pill completed">COMPLETED</span></div>
                <pre className="ai-json">{JSON.stringify(aiResult.data, null, 2)}</pre>
                <button className="secondary-button export-button" onClick={() => {
                  const blob = new Blob([JSON.stringify(aiResult.data, null, 2)], { type: "application/json" });
                  const objectUrl = URL.createObjectURL(blob);
                  const anchor = document.createElement("a");
                  anchor.href = objectUrl;
                  anchor.download = "omniscrape-ai-result.json";
                  anchor.click();
                  URL.revokeObjectURL(objectUrl);
                }}><ArrowDownToLine size={16} /> Export JSON</button>
              </section>}
            </>
          ) : (
            <>
              <section className="stats-grid">
                <div className="stat-card">
                  <div className="stat-top"><span>API STATUS</span><Activity size={16} /></div>
                  <strong className="stat-value">{health}</strong>
                  <span className="stat-foot"><span className="live-dot" /> Backend connection</span>
                </div>
                <div className="stat-card">
                  <div className="stat-top"><span>ACTIVE JOB</span><Clock3 size={16} /></div>
                  <strong className="stat-value">{job && !["COMPLETED", "FAILED"].includes(job.status) ? "1 running" : "0 running"}</strong>
                  <span className="stat-foot">Bounded worker pool</span>
                </div>
                <div className="stat-card">
                  <div className="stat-top"><span>PAGES EXTRACTED</span><FileSearch size={16} /></div>
                  <strong className="stat-value">{results.length}</strong>
                  <span className="stat-foot">Latest completed job</span>
                </div>
                <div className="stat-card">
                  <div className="stat-top"><span>STORAGE</span><Database size={16} /></div>
                  <strong className="stat-value">PostgreSQL</strong>
                  <span className="stat-foot">Persistent job history</span>
                </div>
              </section>

              <section className="section-heading">
                <div><h2>{active === "business" ? "Find business details" : active === "ecommerce" ? "Extract product data" : "Start extracting"}</h2><p>{active === "business" ? "Extract Schema.org organization details and public email/telephone links." : active === "ecommerce" ? "Extract Schema.org Product and Offer data from permitted product pages." : "Run a bounded crawl against a public website you are permitted to access."}</p></div>
                <span className="section-meta"><ShieldCheck size={14} /> Safe crawl defaults</span>
              </section>

              <section className="panel scrape-panel">
                <div className="panel-title">
                  <div className="panel-title-icon"><Globe2 size={18} /></div>
                  <div><h3>{active === "business" ? "Business lead extractor" : active === "ecommerce" ? "Product data extractor" : "Website crawler"}</h3><p>{active === "business" ? "Parse structured organization data and public contact links." : active === "ecommerce" ? "Parse structured product, offer and rating data." : "Extract page structure and readable content with Jsoup."}</p></div>
                  <span className="status-pill ready">READY</span>
                </div>

                <form onSubmit={startScrape}>
                  <label htmlFor="target-url">{active === "business" ? "BUSINESS WEBSITE OR DIRECTORY URL" : active === "ecommerce" ? "PRODUCT PAGE OR CATALOG URL" : "TARGET WEBSITE URL"}</label>
                  <div className="input-wrap">
                    <Globe2 size={17} />
                    <input id="target-url" type="url" required value={url} onChange={(event) => setUrl(event.target.value)} placeholder="https://example.com" />
                  </div>
                  <div className="form-bottom">
                    <div>
                      <label htmlFor="page-limit">MAX PAGES</label>
                      <select id="page-limit" value={maxPages} onChange={(event) => setMaxPages(event.target.value)}>
                        {[1, 2, 3, 5, 10].map((number) => <option key={number} value={number}>{number} pages</option>)}
                      </select>
                    </div>
                    <button className="primary-button" disabled={busy || health !== "Connected"}>
                      {busy ? <LoaderCircle className="spin" size={17} /> : <Plus size={17} />}
                      Start extraction <ArrowUpRight size={15} />
                    </button>
                  </div>
                </form>

                <div className="fine-print"><ShieldCheck size={14} /> HTTP/HTTPS only · Same-origin crawl · Private network targets blocked</div>
                {error && <div className="error-banner"><X size={16} /> {error}</div>}
              </section>

              {job && (
                <section className="panel job-panel">
                  <div className="job-heading">
                    <div><span className="eyebrow">LATEST EXTRACTION</span><h3>{job.inputUrl}</h3></div>
                    <span className={`status-pill ${job.status.toLowerCase()}`}>{job.status}</span>
                  </div>
                  {job.errorMessage && <div className="error-banner">{job.errorMessage}</div>}
                  {job.status === "COMPLETED" && results.length > 0 && (
                    <div className="export-actions">
                      <button className="secondary-button export-button" onClick={exportJson}><ArrowDownToLine size={16} /> Export JSON</button>
                      <button className="secondary-button export-button" onClick={exportCsv}><ArrowDownToLine size={16} /> Export CSV</button>
                    </div>
                  )}
                  {results.map((result) => (
                    <article className="result-row" key={result.url}>
                      <div className="result-main">
                        <strong>{result.title || "Untitled page"}</strong>
                        <a href={result.url} target="_blank" rel="noreferrer">{result.url}</a>
                        <p>{result.description || result.text?.slice(0, 220) || "No description extracted."}</p>
                      </div>
                      <span>{result.headings?.length || 0} headings</span>
                      {result.businessLeads?.map((lead, index) => (
                        <div className="structured-result" key={`lead-${index}`}>
                          <strong>{lead.name}</strong>
                          <p>{[lead.email, lead.telephone, lead.address].filter(Boolean).join(" · ") || "No public contact fields found"}</p>
                        </div>
                      ))}
                      {result.products?.map((product, index) => (
                        <div className="structured-result" key={`product-${index}`}>
                          <strong>{product.name}</strong>
                          <p>{[product.price && `${product.price} ${product.currency || ""}`, product.availability, product.rating && `Rating ${product.rating}`].filter(Boolean).join(" · ") || product.description}</p>
                        </div>
                      ))}
                    </article>
                  ))}
                </section>
              )}

              <section className="section-heading modules-heading">
                <div><h2>Extraction modules</h2><p>One workspace. Five ways to discover and structure useful data.</p></div>
                <span className="section-meta">5 MODULES</span>
              </section>
              <section className="module-grid">
                {modules.map((item) => (
                  <button key={item.id} className="module-card" onClick={() => setActive(item.id)}>
                    <div className={`module-icon ${item.color}`}><item.icon size={20} /></div>
                    <div className="module-card-title">
                      <h3>{item.label}</h3>
                      <span className={["website", "business", "ecommerce"].includes(item.id) ? "status-pill ready" : "status-pill planned"}>{item.tag}</span>
                    </div>
                    <p>{item.description}</p>
                    <div className="module-card-foot"><span>{item.state}</span><ChevronRight size={16} /></div>
                  </button>
                ))}
              </section>
            </>
          )}

          <footer>
            <span>OMNISCRAPE <span className="footer-separator">/</span> WEB DATA WORKSPACE</span>
            <span>Built for responsible extraction.</span>
          </footer>
        </div>
      </main>
    </div>
  );
}

export default App;
