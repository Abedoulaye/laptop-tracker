import { useEffect, useMemo, useState } from "react";
import {
  ScatterChart, Scatter, XAxis, YAxis, CartesianGrid,
  Tooltip, ResponsiveContainer, ReferenceLine, ZAxis,
} from "recharts";

const API_URL = import.meta.env.VITE_API_URL ?? "http://localhost:8080";

const TABLES = ["thinkpads", "dell_latitudes", "hp_elitebooks"] as const;
type TableName = (typeof TABLES)[number];

type RawRow = {
  item_id: string;
  title: string;
  price_value: number;
  condition: string;
  collected_at: string;
};

type Point = RawRow & { x: number; y: number; table: TableName };

const META: Record<TableName, { label: string; color: string; glow: string }> = {
  thinkpads:      { label: "ThinkPad",      color: "#a78bfa", glow: "#8b5cf6" },
  dell_latitudes: { label: "Dell Latitude", color: "#67e8f9", glow: "#06b6d4" },
  hp_elitebooks:  { label: "HP EliteBook",  color: "#f9a8d4", glow: "#ec4899" },
};

async function fetchTable(table: TableName, signal: AbortSignal): Promise<(RawRow & { table: TableName })[]> {
  const res = await fetch(`${API_URL}/prices?table=${table}`, { signal });
  if (!res.ok) throw new Error(`${table}: HTTP ${res.status}`);
  const rows: RawRow[] = await res.json();
  return rows.map((r) => ({ ...r, table }));
}

function median(nums: number[]): number {
  if (!nums.length) return 0;
  const s = [...nums].sort((a, b) => a - b);
  return s[Math.floor(s.length / 2)];
}

async function loadAll(signal: AbortSignal): Promise<Point[]> {
  const groups = await Promise.all(TABLES.map((t) => fetchTable(t, signal)));
  const raw = groups.flat();
  const divisor = median(raw.map((r) => r.price_value)) > 1000 ? 100 : 1;
  return raw.map((r) => ({
    ...r,
    x: new Date(r.collected_at).getTime(),
    y: r.price_value / divisor,
  }));
}

const fmtPrice = (v: number) =>
  `$${v.toLocaleString(undefined, { maximumFractionDigits: 0 })}`;
const fmtPriceLong = (v: number) =>
  `$${v.toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
const fmtDate = (v: number) =>
  new Date(v).toLocaleDateString(undefined, { month: "short", day: "numeric" });
const fmtDateTime = (v: number | string) =>
  new Date(v).toLocaleString(undefined, { month: "short", day: "numeric", hour: "2-digit", minute: "2-digit" });

export default function App() {
  const [points, setPoints] = useState<Point[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [selected, setSelected] = useState<Point | null>(null);
  const [visible, setVisible] = useState<Record<TableName, boolean>>({
    thinkpads: true, dell_latitudes: true, hp_elitebooks: true,
  });

  useEffect(() => {
    const ctrl = new AbortController();
    setLoading(true);
    setError(null);
    loadAll(ctrl.signal)
      .then(setPoints)
      .catch((e: Error) => { if (e.name !== "AbortError") setError(e.message); })
      .finally(() => setLoading(false));
    return () => ctrl.abort();
  }, []);

  const filtered = useMemo(() => points.filter((p) => visible[p.table]), [points, visible]);

  const byTable = useMemo(() => {
    const m: Record<TableName, Point[]> = { thinkpads: [], dell_latitudes: [], hp_elitebooks: [] };
    for (const p of filtered) m[p.table].push(p);
    return m;
  }, [filtered]);

  const stats = useMemo(() => {
    if (!filtered.length) return null;
    const ys = filtered.map((p) => p.y);
    const min = Math.min(...ys);
    const best = filtered.find((p) => p.y === min)!;
    return { count: filtered.length, min, median: median(ys), best };
  }, [filtered]);

  const toggle = (t: TableName) => setVisible((v) => ({ ...v, [t]: !v[t] }));
  const countFor = (t: TableName) => points.filter((p) => p.table === t).length;

  if (loading) return (
    <div className="app app--center">
      <div className="loader"><div className="loader-ring" /><p>Scanning market data…</p></div>
    </div>
  );
  if (error) return <div className="app app--center"><div className="err-box">⚠ {error}</div></div>;

  return (
    <div className="app">
      <div className="ambient" aria-hidden>
        <div className="ambient-orb ambient-orb--1" />
        <div className="ambient-orb ambient-orb--2" />
      </div>

      <header className="hero">
        <div className="brand"><span className="brand-mark">◈</span><span>Laptop Price Radar</span></div>
        <h1>Find the outlier.</h1>
        <p className="hero-sub">Every price snapshot, plotted live. Click any point to inspect the listing.</p>
      </header>

      {stats && (
        <section className="stats">
          <Stat label="Snapshots" value={stats.count.toLocaleString()} hint="data points" />
          <Stat label="Median" value={fmtPrice(stats.median)} hint="typical price" />
          <Stat label="Cheapest" value={fmtPrice(stats.min)} hint={stats.best.title} accent="emerald" />
          <Stat label="Families" value={String(TABLES.filter((t) => visible[t]).length)} hint={`of ${TABLES.length} tracked`} />
        </section>
      )}

      <section className="filters">
        {TABLES.map((t) => (
          <button
            key={t}
            className={`chip ${visible[t] ? "chip--on" : ""}`}
            style={{ ["--chip-color" as any]: META[t].color, ["--chip-glow" as any]: META[t].glow }}
            onClick={() => toggle(t)}
          >
            <span className="chip-dot" />
            {META[t].label}
            <span className="chip-count">{countFor(t)}</span>
          </button>
        ))}
      </section>

      <section className="chart-card">
        <div className="chart-card-head">
          <h2>Price × Time</h2>
          <span className="chart-hint">click any dot to inspect</span>
        </div>
        <div className="chart-body">
          <ResponsiveContainer width="100%" height={520}>
            <ScatterChart margin={{ top: 20, right: 24, bottom: 20, left: 10 }}>
              <defs>
                {TABLES.map((t) => (
                  <radialGradient key={t} id={`grad-${t}`} cx="50%" cy="50%" r="50%">
                    <stop offset="0%" stopColor={META[t].color} stopOpacity={1} />
                    <stop offset="60%" stopColor={META[t].glow} stopOpacity={0.85} />
                    <stop offset="100%" stopColor={META[t].glow} stopOpacity={0.25} />
                  </radialGradient>
                ))}
              </defs>
              <CartesianGrid strokeDasharray="2 6" stroke="rgba(255,255,255,0.05)" />
              <XAxis
                type="number" dataKey="x" scale="time"
                domain={["dataMin", "dataMax"]}
                tickFormatter={fmtDate}
                stroke="rgba(255,255,255,0.3)"
                tick={{ fontSize: 11, fill: "rgba(255,255,255,0.5)" }}
                tickLine={false}
                axisLine={{ stroke: "rgba(255,255,255,0.08)" }}
              />
              <YAxis
                type="number" dataKey="y"
                tickFormatter={fmtPrice}
                stroke="rgba(255,255,255,0.3)"
                tick={{ fontSize: 11, fill: "rgba(255,255,255,0.5)" }}
                tickLine={false}
                axisLine={{ stroke: "rgba(255,255,255,0.08)" }}
                width={70}
              />
              <ZAxis range={[55, 55]} />
              {stats && (
                <ReferenceLine
                  y={stats.median}
                  stroke="rgba(255,255,255,0.15)"
                  strokeDasharray="4 4"
                  label={{ value: "median", position: "insideLeft", fill: "rgba(255,255,255,0.35)", fontSize: 10 }}
                />
              )}
              <Tooltip
                cursor={{ strokeDasharray: "3 3", stroke: "rgba(255,255,255,0.15)" }}
                content={<CustomTooltip />}
              />
              {TABLES.map((t) => visible[t] && (
                <Scatter
                  key={t}
                  name={META[t].label}
                  data={byTable[t]}
                  fill={`url(#grad-${t})`}
                  onClick={(d: any) => {
                    const p: Point = d?.payload ?? d;
                    if (p?.item_id) setSelected(p);
                  }}
                />
              ))}
            </ScatterChart>
          </ResponsiveContainer>
        </div>
        <div className="legend">
          {TABLES.map((t) => (
            <span key={t} className="legend-item">
              <span className="legend-dot" style={{ background: META[t].glow, boxShadow: `0 0 10px ${META[t].glow}` }} />
              {META[t].label}
            </span>
          ))}
        </div>
      </section>

      {selected && (
        <>
          <div className="drawer-backdrop" onClick={() => setSelected(null)} />
          <aside className="drawer">
            <div className="drawer-head">
              <span className="drawer-badge" style={{ background: META[selected.table].glow }}>
                {META[selected.table].label}
              </span>
              <button className="drawer-close" onClick={() => setSelected(null)} aria-label="Close">×</button>
            </div>
            <h2 className="drawer-title">{selected.title}</h2>
            <div className="drawer-price">{fmtPriceLong(selected.y)}</div>
            <dl className="drawer-meta">
              <div><dt>Condition</dt><dd>{selected.condition}</dd></div>
              <div><dt>Collected</dt><dd>{fmtDateTime(selected.x)}</dd></div>
              <div><dt>Item ID</dt><dd className="mono">{selected.item_id}</dd></div>
            </dl>
            <a
              className="drawer-cta"
              href={`https://www.ebay.com/itm/${selected.item_id.split("|")[1]}`}
              target="_blank" rel="noreferrer"
            >
              View on eBay →
            </a>
          </aside>
        </>
      )}
    </div>
  );
}

function Stat({ label, value, hint, accent }: { label: string; value: string; hint?: string; accent?: "emerald" }) {
  return (
    <div className={`stat ${accent ? `stat--${accent}` : ""}`}>
      <span className="stat-label">{label}</span>
      <span className="stat-value">{value}</span>
      {hint && <span className="stat-hint">{hint}</span>}
    </div>
  );
}

function CustomTooltip({ active, payload }: any) {
  if (!active || !payload?.length) return null;
  const p = payload[0].payload as Point;
  return (
    <div className="tt" style={{ ["--tt-color" as any]: META[p.table].glow }}>
      <div className="tt-badge" style={{ background: META[p.table].glow }}>{META[p.table].label}</div>
      <div className="tt-title">{p.title}</div>
      <div className="tt-price">{fmtPriceLong(p.y)}</div>
      <div className="tt-meta">{p.condition} · {fmtDateTime(p.x)}</div>
    </div>
  );
}