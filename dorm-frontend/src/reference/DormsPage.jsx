import { useState, useMemo } from "react";

// Replace with your real data from your backend.
// lat/lng are used to show the dorm on the map (right-click a place in Google Maps to copy them).
// If a dorm has no photo, the card shows a simple house placeholder.
const SAMPLE_DORMS = [
  { id: 1, name: "keeiadorm", location: "Canizares St, Dumlog, Talisay City", price: 2000, km: 0.8, wifi: true, lat: 10.2605, lng: 123.8328, photo: "" },
  { id: 2, name: "DormDorm", location: "Canizares St, Dumlog, Talisay City", price: 3500, km: 1.2, wifi: true, lat: 10.2589, lng: 123.8351, photo: "" },
  { id: 3, name: "Green Haven", location: "Gen. Maxilom Ave, Cebu City", price: 4200, km: 2.5, wifi: false, lat: 10.3157, lng: 123.8854, photo: "" },
];

const CHIPS = [
  { id: "cheap", label: "Under ₱3,000" },
  { id: "near", label: "Near campus" },
  { id: "wifi", label: "With WiFi" },
];

const MAIN_TABS = ["Dorms", "Rooms", "My Matches", "Compare"];
const MORE_TABS = ["Students", "Reviews", "Study Tracker"];

export default function DormsPage({ user = "keeia", role = "STUDENT" }) {
  const [tab, setTab] = useState("Dorms");
  const [query, setQuery] = useState("");
  const [sort, setSort] = useState("default");
  const [chips, setChips] = useState([]);
  const [saved, setSaved] = useState([1, 2]);
  const [selectedId, setSelectedId] = useState(null);
  const [showMap, setShowMap] = useState(false); // phones only
  const [menu, setMenu] = useState(null); // "more" | "user" | null

  const toggle = (list, setList, v) =>
    setList(list.includes(v) ? list.filter((x) => x !== v) : [...list, v]);

  const dorms = useMemo(() => {
    let list = SAMPLE_DORMS.filter((d) =>
      (d.name + d.location).toLowerCase().includes(query.toLowerCase())
    );
    if (chips.includes("cheap")) list = list.filter((d) => d.price < 3000);
    if (chips.includes("near")) list = list.filter((d) => d.km <= 1.5);
    if (chips.includes("wifi")) list = list.filter((d) => d.wifi);
    if (sort === "low") list = [...list].sort((a, b) => a.price - b.price);
    if (sort === "high") list = [...list].sort((a, b) => b.price - a.price);
    return list;
  }, [query, chips, sort]);

  const selected = dorms.find((d) => d.id === selectedId) || dorms[0];
  const mapUrl = selected
    ? `https://www.openstreetmap.org/export/embed.html?bbox=${selected.lng - 0.012},${selected.lat - 0.008},${selected.lng + 0.012},${selected.lat + 0.008}&layer=mapnik&marker=${selected.lat},${selected.lng}`
    : "";

  return (
    <div className="en">
      <style>{css}</style>

      <header className="en-header">
        <div className="en-top">
          <div className="en-logo">🏠 EduNest</div>
          <div className="en-dd">
            <button className="en-userbtn" onClick={() => setMenu(menu === "user" ? null : "user")}>
              <span className="en-avatar">{user[0].toUpperCase()}</span>
              {user} ▾
            </button>
            {menu === "user" && (
              <div className="en-menu right">
                <div className="en-role">{role}</div>
                <button onClick={() => { setTab("Preferences"); setMenu(null); }}>Preferences</button>
                <button onClick={() => setMenu(null)}>Log out</button>
              </div>
            )}
          </div>
        </div>
        <nav className="en-tabs">
          {MAIN_TABS.map((t) => (
            <button key={t} className={"en-tab" + (tab === t ? " active" : "")} onClick={() => { setTab(t); setMenu(null); }}>
              {t}
            </button>
          ))}
          <div className="en-dd">
            <button
              className={"en-tab" + (MORE_TABS.includes(tab) ? " active" : "")}
              onClick={() => setMenu(menu === "more" ? null : "more")}
            >
              {MORE_TABS.includes(tab) ? tab : "More"} ▾
            </button>
            {menu === "more" && (
              <div className="en-menu">
                {MORE_TABS.map((t) => (
                  <button key={t} onClick={() => { setTab(t); setMenu(null); }}>{t}</button>
                ))}
              </div>
            )}
          </div>
        </nav>
      </header>

      <main className="en-main">
        <h1>Find your home near campus</h1>
        <p className="en-sub">Browse dorms, save your favorites, and message owners directly.</p>

        <div className="en-search">
          <input
            placeholder="Search by dorm name or area"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
          />
          <select value={sort} onChange={(e) => setSort(e.target.value)}>
            <option value="default">Sort: Default</option>
            <option value="low">Price: Low to high</option>
            <option value="high">Price: High to low</option>
          </select>
          <button className="en-map" onClick={() => setShowMap(!showMap)}>{showMap ? "☰ List" : "📍 Map"}</button>
        </div>

        <div className="en-chips">
          {CHIPS.map((c) => (
            <button
              key={c.id}
              className={"en-chip" + (chips.includes(c.id) ? " on" : "")}
              onClick={() => toggle(chips, setChips, c.id)}
            >
              {c.label}
            </button>
          ))}
        </div>

        <div className={"en-split" + (showMap ? " show-map" : "")}>
          <section className="en-list">
            {dorms.length === 0 ? (
              <p className="en-empty">No dorms match your search. Try removing a filter.</p>
            ) : (
              <div className="en-grid">
                {dorms.map((d) => (
                  <article
                    className={"en-card" + (selected && selected.id === d.id ? " selected" : "")}
                    key={d.id}
                    onClick={() => setSelectedId(d.id)}
                  >
                    <div className="en-img">
                      {d.photo ? <img src={d.photo} alt={d.name} /> : <span>🏠</span>}
                      <span className="en-badge">New</span>
                      <button
                        className="en-heart"
                        aria-label="Save dorm"
                        onClick={(e) => { e.stopPropagation(); toggle(saved, setSaved, d.id); }}
                      >
                        {saved.includes(d.id) ? "❤️" : "🤍"}
                      </button>
                    </div>
                    <div className="en-body">
                      <h3>{d.name}</h3>
                      <p className="en-loc">{d.location}</p>
                      <p className="en-price">
                        ₱{d.price.toLocaleString()} <small>/ month</small>
                      </p>
                      <p className="en-meta">
                        🚶 {d.km} km to campus {d.wifi && "· 📶 WiFi"}
                      </p>
                      <button className="en-msg" onClick={(e) => e.stopPropagation()}>Message owner</button>
                    </div>
                  </article>
                ))}
              </div>
            )}
            <p className="en-more">More dorms coming soon!</p>
          </section>

          <aside className="en-mapbox">
            {selected ? (
              <>
                <iframe title="Dorm map" src={mapUrl} loading="lazy" />
                <div className="en-maplabel">📍 {selected.name}</div>
              </>
            ) : (
              <div className="en-mapempty">Pick a dorm to see it on the map</div>
            )}
          </aside>
        </div>
      </main>

      <footer className="en-footer">EduNest · Made by students, for students · © 2026</footer>
    </div>
  );
}

const css = `
@import url('https://fonts.googleapis.com/css2?family=Nunito:wght@400;600;700;800&display=swap');
.en { --green:#234e3e; --green-d:#1a3b2f; --cream:#f4f0e6; --card:#fffdf8; --ink:#1f2a25; --muted:#6b756f; --gold:#f2c14e;
  font-family:'Nunito',sans-serif; background:var(--cream); color:var(--ink); min-height:100vh; display:flex; flex-direction:column; }
.en * { box-sizing:border-box; font-family:inherit; }
.en button { cursor:pointer; border:none; }

.en-header { background:var(--green); color:#fff; padding:14px 32px 0; }
.en-top { display:flex; justify-content:space-between; align-items:center; margin-bottom:14px; }
.en-logo { font-size:22px; font-weight:800; }
.en-dd { position:relative; }
.en-userbtn { background:rgba(255,255,255,.12); color:#fff; padding:5px 12px 5px 5px; border-radius:999px; font-size:14px; font-weight:600; display:flex; align-items:center; gap:8px; }
.en-userbtn:hover { background:rgba(255,255,255,.2); }
.en-avatar { width:28px; height:28px; border-radius:50%; background:var(--gold); color:var(--ink); display:grid; place-items:center; font-weight:800; }
.en-menu { position:absolute; top:100%; left:0; z-index:20; min-width:170px; background:#fff; color:var(--ink); border-radius:12px; padding:6px; box-shadow:0 8px 24px rgba(0,0,0,.2); margin-top:4px; }
.en-menu.right { left:auto; right:0; margin-top:8px; }
.en-menu button { display:block; width:100%; text-align:left; background:none; padding:10px 12px; border-radius:8px; font-size:14px; font-weight:600; color:var(--ink); }
.en-menu button:hover { background:var(--cream); }
.en-role { padding:6px 12px; font-size:12px; color:var(--muted); font-weight:700; }
.en-tabs { display:flex; gap:6px; flex-wrap:wrap; }
.en-tab { background:transparent; color:#cfe3d8; padding:10px 16px; border-radius:12px 12px 0 0; font-size:14px; font-weight:600; }
.en-tab:hover { color:#fff; }
.en-tab.active { background:var(--cream); color:var(--green); }

.en-main { width:100%; max-width:1320px; margin:0 auto; padding:36px 24px 20px; flex:1; }
.en-main h1 { font-size:32px; font-weight:800; margin:0 0 4px; color:var(--green); }
.en-sub { color:var(--muted); margin:0 0 22px; }

.en-search { display:flex; gap:10px; flex-wrap:wrap; background:var(--card); padding:10px; border-radius:16px; box-shadow:0 2px 10px rgba(0,0,0,.06); }
.en-search input, .en-search select { border:none; background:var(--cream); border-radius:10px; padding:12px 14px; font-size:15px; outline:none; }
.en-search input { flex:1; min-width:200px; }
.en-search input:focus, .en-search select:focus { box-shadow:0 0 0 2px var(--green); }
.en-map { background:var(--green); color:#fff; padding:0 22px; border-radius:10px; font-weight:700; font-size:15px; }
.en-map:hover { background:var(--green-d); }

.en-chips { display:flex; gap:8px; flex-wrap:wrap; margin:14px 0 26px; }
.en-chip { background:var(--card); color:var(--green); border:1.5px solid #cfd9d2 !important; padding:7px 14px; border-radius:999px; font-size:14px; font-weight:600; }
.en-chip.on { background:var(--green); color:#fff; border-color:var(--green) !important; }

.en-split { display:grid; grid-template-columns:minmax(0,1.15fr) minmax(0,1fr); gap:24px; align-items:start; }
.en-grid { display:grid; grid-template-columns:repeat(auto-fill,minmax(220px,1fr)); gap:18px; }
.en-card { cursor:pointer; }
.en-card.selected { outline:3px solid var(--green); }
.en-mapbox { position:sticky; top:16px; height:calc(100vh - 32px); min-height:420px; border-radius:16px; overflow:hidden; background:#dfe8e1; box-shadow:0 2px 10px rgba(0,0,0,.08); }
.en-mapbox iframe { width:100%; height:100%; border:0; display:block; }
.en-maplabel { position:absolute; left:14px; bottom:14px; background:#fff; padding:8px 14px; border-radius:999px; font-weight:800; font-size:14px; box-shadow:0 2px 8px rgba(0,0,0,.2); }
.en-mapempty { height:100%; display:grid; place-items:center; color:var(--muted); }
.en-card { background:var(--card); border-radius:16px; overflow:hidden; box-shadow:0 2px 10px rgba(0,0,0,.06); display:flex; flex-direction:column; transition:transform .15s, box-shadow .15s; }
.en-card:hover { transform:translateY(-4px); box-shadow:0 8px 20px rgba(0,0,0,.12); }
.en-img { position:relative; height:160px; background:linear-gradient(135deg,#dfe8e1,#c5d6ca); display:grid; place-items:center; font-size:48px; }
.en-img img { width:100%; height:100%; object-fit:cover; }
.en-badge { position:absolute; top:12px; left:12px; background:var(--gold); color:var(--ink); font-size:12px; font-weight:800; padding:4px 10px; border-radius:999px; }
.en-heart { position:absolute; top:10px; right:10px; width:34px; height:34px; border-radius:50%; background:#fff; font-size:16px; box-shadow:0 1px 4px rgba(0,0,0,.2); }

.en-body { padding:16px; display:flex; flex-direction:column; flex:1; }
.en-body h3 { margin:0; font-size:18px; font-weight:800; }
.en-loc { margin:2px 0 10px; color:var(--muted); font-size:14px; }
.en-price { margin:0; font-size:22px; font-weight:800; color:var(--green); }
.en-price small { font-size:13px; font-weight:600; color:var(--muted); }
.en-meta { margin:6px 0 14px; font-size:13px; color:var(--muted); }
.en-msg { margin-top:auto; background:var(--green); color:#fff; padding:10px; border-radius:10px; font-weight:700; font-size:14px; }
.en-msg:hover { background:var(--green-d); }

.en-empty, .en-more { text-align:center; color:var(--muted); margin-top:28px; }
.en-footer { text-align:center; padding:20px; font-size:13px; color:var(--muted); border-top:1px solid #e2dccd; }

@media (max-width:900px) {
  .en-split { grid-template-columns:1fr; }
  .en-mapbox { display:none; position:static; height:70vh; }
  .en-split.show-map .en-mapbox { display:block; }
  .en-split.show-map .en-list { display:none; }
}
@media (min-width:901px) { .en-map { display:none; } }
@media (max-width:600px) { .en-header { padding:12px 16px 0; } .en-main { padding:24px 16px; } .en-tabs { overflow-x:auto; flex-wrap:nowrap; } .en-tab { white-space:nowrap; } }
`;
