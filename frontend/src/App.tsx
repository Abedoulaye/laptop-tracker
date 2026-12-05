import { useEffect, useMemo, useState } from "react";
import {
  ScatterChart,
  Scatter,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  Legend,
  ResponsiveContainer,
} from "recharts";
import type { TooltipContentProps } from "recharts";
import "./App.css";

const API_URL = import.meta.env.VITE_API_URL ?? "http://localhost:8080";

const TABLES = ["thinkpads", "dell_latitudes", "hp_elitebooks"] as const;
type TableName = (typeof TABLES)[number];

type Row = {
  item_id: string;
  title: string;
  price_value: number;
  condition: string;
  collected_at: string;
};

type Point = Row & {
  x: number;
  y: number;
  table: TableName;
};

const COLORS: Record<TableName, string> = {
  thinkpads: "#e11d48",
  dell_latitudes: "#2563eb",
  hp_elitebooks: "#16a34a",
};

const LABELS: Record<TableName, string> = {
  thinkpads: "ThinkPad",
  dell_latitudes: "Dell Latitude",
  hp_elitebooks: "HP EliteBook",
};

async function fetchTable(table: TableName, signal: AbortSignal): Promise<Point[]> {
  const res = await fetch(`${API_URL}/prices?table=${table}`, { signal });
  if (!res.ok) throw new Error(`${table}: HTTP ${res.status}`);
  const rows: Row[] = await res.json();
  return rows.map((r) => ({
    ...r,
    x: new Date(r.collected_at).getTime(),
    y: r.price_value,
    table,
  }));
}

function formatPrice(v: number) {
  // Adjust here if your price_value is in cents instead of dollars.
  return `$${v.toLocaleString(undefined, { maximumFractionDigits: 2 })}`;
}

function formatDate(v: number) {
  return new Date(v).toLocaleString(undefined, {
    month: "short",
    day: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
}

export default function App() {
  const [points, setPoints] = useState<Point[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [selected, setSelected] = useState<Point | null>(null);

  useEffect(() => {
    const ctrl = new AbortController();
    setLoading(true);
    setError(null);

    Promise.all(TABLES.map((t) => fetchTable(t, ctrl.signal)))
      .then((groups) => setPoints(groups.flat()))
      .catch((err: Error) => {
        if (err.name !== "AbortError") setError(err.message);
      })
      .finally(() => setLoading(false));

    return () => ctrl.abort();
  }, []);

  const byTable = useMemo(() => {
    const map: Record<TableName, Point[]> = {
      thinkpads: [],
      dell_latitudes: [],
      hp_elitebooks: [],
    };
    for (const p of points) map[p.table].push(p);
    return map;
  }, [points]);

  if (loading) return <div className="state">Loading…</div>;
  if (error) return <div className="state error">Failed to load: {error}</div>;
  if (points.length === 0)
    return (
      <div className="state">
        No data yet. Hit <code>POST /insert</code> on the backend and refresh.
      </div>
    );

  return (
    <div className="page">
      <header className="header">
        <h1>Laptop Price Tracker</h1>
        <p>{points.length.toLocaleString()} price snapshots</p>
      </header>

      <div className="chart-card">
        <ResponsiveContainer width="100%" height={520}>
          <ScatterChart margin={{ top: 16, right: 24, bottom: 56, left: 24 }}>
            <CartesianGrid strokeDasharray="3 3" />
            <XAxis
              type="number"
              dataKey="x"
              scale="time"
              domain={["dataMin", "dataMax"]}
              tickFormatter={formatDate}
              angle={-20}
              textAnchor="end"
              height={70}
            />
            <YAxis
              type="number"
              dataKey="y"
              tickFormatter={formatPrice}
              width={80}
            />
            <Tooltip content={<CustomTooltip />} />
            <Legend />
            {TABLES.map((table) => (
              <Scatter
                key={table}
                name={LABELS[table]}
                data={byTable[table]}
                fill={COLORS[table]}
                // Recharts passes either the point or an event depending on version;
                // handle both.
                onClick={(data: any) => {
                  const point: Point = data?.payload ?? data;
                  if (point?.item_id) setSelected(point);
                }}
              />
            ))}
          </ScatterChart>
        </ResponsiveContainer>
      </div>

      {selected && (
        <aside className="detail">
          <div className="detail-head">
            <span
              className="swatch"
              style={{ background: COLORS[selected.table] }}
            />
            <strong>{LABELS[selected.table]}</strong>
            <button onClick={() => setSelected(null)}>close</button>
          </div>
          <h2>{selected.title}</h2>
          <dl>
            <dt>Price</dt>
            <dd>{formatPrice(selected.price_value)}</dd>
            <dt>Condition</dt>
            <dd>{selected.condition}</dd>
            <dt>Collected</dt>
            <dd>{new Date(selected.collected_at).toLocaleString()}</dd>
            <dt>Item</dt>
            <dd className="mono">{selected.item_id}</dd>
          </dl>
        </aside>
      )}
    </div>
  );
}

function CustomTooltip({ active, payload, }: Partial<TooltipContentProps<number, string>>) {
  if (!active || !payload || payload.length === 0) return null;
  const p = payload[0].payload as Point;
  return (
    <div className="tooltip">
      <div className="tooltip-title">{p.title}</div>
      <div>
        {formatPrice(p.price_value)} · {p.condition}
      </div>
      <div className="tooltip-date">
        {new Date(p.collected_at).toLocaleString()}
      </div>
    </div>
  );
}