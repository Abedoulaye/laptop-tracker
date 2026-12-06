# Laptop Tracker

Live: https://laptop-tracker.150.136.250.125.sslip.io

![Screenshot](./frontend/public/screenshot-2026-12-06_08-56-24-chromium.png)

Tracks used laptop prices on eBay and plots them over time.
## What it does

A background job pulls current listings for three laptop families (ThinkPad,
Dell Latitude, HP EliteBook) from eBay's Browse API every six hours and stores
each result as a timestamped row. The frontend plots every snapshot on a scatter
chart — price on the y-axis, time on the x-axis — so cheap outliers are visible
at a glance. Clicking a dot shows the listing details and links to eBay.

Since prices are snapshotted rather than queried live, the chart builds up
history over time. Data collection started in December 2026.

## How it's built

- **Backend** — Go, standard library HTTP, no framework. Talks to Postgres via pgx.
- **Database** — Postgres, one table per laptop family, append-only (one row per listing per collection run).
- **Frontend** — React + TypeScript + Vite, charted with Recharts.
- **Deployment** — Oracle Cloud Free Tier (single ARM/x86 VM), systemd for the service, Caddy for HTTPS and static file serving, Postgres on the same box.

The Go service runs as a systemd unit and starts a ticker on boot. The first
collection runs immediately; subsequent ones every six hours. Caddy serves the
built frontend and reverse-proxies `/prices` and `/insert` to the Go process,
so frontend and API share an origin.
