import { useEffect, useState } from "react";
import { ArrowUpRight, Building2, Globe2, LoaderCircle, MapPin, Phone, Search, ShieldCheck, Star } from "lucide-react";
import { api } from "./api";

function BusinessDiscovery({ health }) {
  const [query, setQuery] = useState("restaurants in Indore, Madhya Pradesh");
  const [maxResults, setMaxResults] = useState("10");
  const [status, setStatus] = useState(null);
  const [results, setResults] = useState([]);
  const [searchedQuery, setSearchedQuery] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  useEffect(() => {
    api.discoveryStatus().then(setStatus).catch(() => setStatus({ configured: false }));
  }, []);

  async function handleSearch(event) {
    event.preventDefault();
    setError("");
    setResults([]);
    setBusy(true);
    try {
      const response = await api.searchBusinesses({ query: query.trim(), maxResults: Number(maxResults) });
      setResults(response.results || []);
      setSearchedQuery(response.query);
    } catch (requestError) {
      setError(requestError.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      <section className="section-heading">
        <div>
          <h2>Discover businesses by category and location</h2>
          <p>Search Google Places directly. No Google Maps website crawling is involved.</p>
        </div>
        <span className="section-meta"><MapPin size={14} /> PLACES API</span>
      </section>

      <section className="panel scrape-panel">
        <div className="panel-title">
          <div className="panel-title-icon"><Building2 size={18} /></div>
          <div><h3>Business discovery</h3><p>Google Places API (New) · Text Search</p></div>
          <span className={status?.configured ? "status-pill ready" : "status-pill planned"}>
            {status?.configured ? "CONNECTED" : "SETUP REQUIRED"}
          </span>
        </div>
        <form onSubmit={handleSearch}>
          <label htmlFor="discovery-query">BUSINESS TYPE + LOCATION</label>
          <div className="input-wrap">
            <Search size={17} />
            <input id="discovery-query" type="text" minLength={3} maxLength={200} required
              value={query} onChange={(event) => setQuery(event.target.value)}
              placeholder="e.g. manufacturers in Bhopal, Madhya Pradesh" />
          </div>
          <div className="form-bottom">
            <div>
              <label htmlFor="discovery-limit">MAX RESULTS (1–20)</label>
              <select id="discovery-limit" value={maxResults} onChange={(event) => setMaxResults(event.target.value)}>
                {[5, 10, 15, 20].map((number) => <option key={number} value={number}>{number} businesses</option>)}
              </select>
            </div>
            <button className="primary-button" disabled={busy || health !== "Connected" || !status?.configured}>
              {busy ? <LoaderCircle className="spin" size={17} /> : <Search size={17} />}
              Find businesses <ArrowUpRight size={15} />
            </button>
          </div>
        </form>
        <div className="fine-print"><ShieldCheck size={14} /> Search only businesses relevant to your query. Google Places API usage may incur charges.</div>
        {!status?.configured && (
          <div className="notice discovery-setup">
            <ShieldCheck size={17} />
            <div><strong>Google Places API is not configured yet.</strong><br />
              Add <code>GOOGLE_PLACES_ENABLED=true</code> and your <code>GOOGLE_MAPS_API_KEY</code> to the root <code>.env</code> file, enable Places API (New) and billing in Google Cloud, then restart Docker Compose. Keep the key on the backend; never put it in frontend code or commit it to Git.
            </div>
          </div>
        )}
        {error && <div className="error-banner">{error}</div>}
      </section>

      {searchedQuery && (
        <section className="panel discovery-results">
          <div className="job-heading">
            <div><span className="eyebrow">DISCOVERY RESULTS</span><h3>{searchedQuery}</h3></div>
            <span className="status-pill completed">{results.length} FOUND</span>
          </div>
          {results.length === 0 ? <p className="discovery-empty">No matching businesses were returned. Try a broader category or a more specific nearby location.</p> : (
            <div className="discovery-list">
              {results.map((place) => (
                <article className="discovery-card" key={place.placeId}>
                  <div className="discovery-card-heading">
                    <div className="discovery-icon"><Building2 size={18} /></div>
                    <div className="discovery-name"><strong>{place.name || "Unnamed business"}</strong><span>{(place.primaryType || place.types?.[0] || "Business").replaceAll("_", " ")}</span></div>
                    {place.googleMapsUrl && <a className="discovery-map-link" href={place.googleMapsUrl} target="_blank" rel="noreferrer">Maps <ArrowUpRight size={13} /></a>}
                  </div>
                  <div className="discovery-details">
                    {place.address && <span><MapPin size={14} /> {place.address}</span>}
                    {place.telephone && <a href={`tel:${place.telephone}`}><Phone size={14} /> {place.telephone}</a>}
                    {place.website && <a href={place.website} target="_blank" rel="noreferrer"><Globe2 size={14} /> Website <ArrowUpRight size={12} /></a>}
                    {place.rating != null && <span><Star size={14} /> {place.rating}{place.userRatingCount != null ? ` (${place.userRatingCount})` : ""}</span>}
                  </div>
                </article>
              ))}
            </div>
          )}
          <p className="discovery-attribution">Business information provided by Google. See Google Maps Platform terms and attribution requirements.</p>
        </section>
      )}
    </>
  );
}

export default BusinessDiscovery;
