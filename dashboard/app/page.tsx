"use client";
import { useEffect, useState, useRef } from "react";

const SUPABASE_URL = "https://qmhzsvoguifyqdzlfsyv.supabase.co";
const SUPABASE_KEY = "sb_publishable_no0jYXWwxPGm2-Oc9XwZFA_mGIgTcgx";

interface Beacon {
  id: string;
  mac: string;
  uuid: string | null;
  major: number | null;
  minor: number | null;
}

interface Reading {
  id: number;
  beacon_id: string;
  device_id: string;
  rssi: number;
  smoothed_rssi: number | null;
  estimated_distance: number | null;
  latitude: number | null;
  longitude: number | null;
  created_at: string;
}

async function supaFetch<T>(table: string, query = ""): Promise<T[]> {
  const res = await fetch(`${SUPABASE_URL}/rest/v1/${table}?${query}`, {
    headers: { apikey: SUPABASE_KEY, Authorization: `Bearer ${SUPABASE_KEY}` },
  });
  const data = await res.json();
  return Array.isArray(data) ? data : [];
}

export default function Dashboard() {
  const [mounted, setMounted] = useState(false);
  const [beacons, setBeacons] = useState<Beacon[]>([]);
  const [readings, setReadings] = useState<Reading[]>([]);
  const [selected, setSelected] = useState<string | null>(null);
  const [lastRefresh, setLastRefresh] = useState<Date>(new Date());
  const mapRef = useRef<HTMLDivElement>(null);
  const leafletMap = useRef<any>(null);
  const markersRef = useRef<any>(null);
  const LRef = useRef<any>(null);

  async function refresh() {
    const [b, r] = await Promise.all([
      supaFetch<Beacon>("beacons"),
      supaFetch<Reading>("beacon_readings", "order=id.desc&limit=500"),
    ]);
    setBeacons(b);
    setReadings(r);
    setLastRefresh(new Date());
  }

  useEffect(() => {
    setMounted(true);
    refresh();
    const iv = setInterval(refresh, 30_000);
    return () => clearInterval(iv);
  }, []);

  useEffect(() => {
    if (!mapRef.current || leafletMap.current) return;
    import("leaflet").then((mod) => {
      const L = mod.default || mod;
      LRef.current = L;
      const map = L.map(mapRef.current!).setView([-19.978, -43.983], 16);
      L.tileLayer("https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png", {
        attribution: "&copy; OpenStreetMap",
      }).addTo(map);
      markersRef.current = L.layerGroup().addTo(map);
      leafletMap.current = map;
      setTimeout(() => map.invalidateSize(), 100);
    }).catch((e) => console.error("Leaflet load failed:", e));
  }, [mounted]);

  useEffect(() => {
    const L = LRef.current;
    if (!markersRef.current || !L) return;
    markersRef.current.clearLayers();

    const latestByBeacon = new Map<string, Reading>();
    for (const r of readings) {
      if (r.latitude && r.longitude) {
        const existing = latestByBeacon.get(r.beacon_id);
        if (!existing || r.id > existing.id) latestByBeacon.set(r.beacon_id, r);
      }
    }

    latestByBeacon.forEach((r, beaconId) => {
      const beacon = beacons.find((b) => b.id === beaconId);
      const label = beacon?.uuid
        ? `${beacon.major}:${beacon.minor}`
        : beacon?.mac || beaconId.slice(0, 8);

      const icon = L.divIcon({
        className: "",
        html: `<div style="background:#6366f1;color:white;padding:4px 8px;border-radius:8px;font-size:12px;font-weight:600;white-space:nowrap;border:2px solid #818cf8;box-shadow:0 2px 8px rgba(0,0,0,0.3)">${label} (${r.rssi} dBm)</div>`,
        iconSize: [0, 0],
        iconAnchor: [0, 0],
      });

      L.marker([r.latitude!, r.longitude!], { icon })
        .on("click", () => setSelected(beaconId))
        .addTo(markersRef.current!);
    });

    if (latestByBeacon.size > 0) {
      const bounds = Array.from(latestByBeacon.values()).map(
        (r) => [r.latitude!, r.longitude!] as [number, number]
      );
      leafletMap.current?.fitBounds(bounds, { padding: [50, 50], maxZoom: 18 });
    }
  }, [beacons, readings]);

  const beaconReadings = selected
    ? readings.filter((r) => r.beacon_id === selected).slice(0, 50)
    : [];
  const selectedBeacon = beacons.find((b) => b.id === selected);

  const totalReadings = readings.length;
  const withGps = readings.filter((r) => r.latitude).length;

  const beaconList = beacons.length > 0 ? beacons : Array.from(
    new Map(readings.map((r) => [r.beacon_id, { id: r.beacon_id, mac: r.beacon_id.slice(0, 17), uuid: null, major: null, minor: null } as Beacon])).values()
  );
  const uniqueBeacons = beaconList.length;

  if (!mounted) return <div style={{ display: "flex", justifyContent: "center", alignItems: "center", height: "100vh", color: "#94a3b8" }}>Loading dashboard...</div>;

  return (
    <div style={{ display: "flex", flexDirection: "column", height: "100vh" }}>
      {/* Header */}
      <header style={{ padding: "12px 20px", background: "#1e293b", borderBottom: "1px solid #334155", display: "flex", justifyContent: "space-between", alignItems: "center" }}>
        <div style={{ display: "flex", alignItems: "center", gap: 12 }}>
          <h1 style={{ margin: 0, fontSize: 18, fontWeight: 700 }}>BLE Beacon Dashboard</h1>
          <span style={{ fontSize: 12, color: "#94a3b8" }}>Real-time tracking from China</span>
        </div>
        <div style={{ display: "flex", gap: 20, fontSize: 13 }}>
          <Stat label="Beacons" value={uniqueBeacons} />
          <Stat label="Readings" value={totalReadings} />
          <Stat label="With GPS" value={withGps} />
          <span style={{ color: "#94a3b8" }}>
            Last: {lastRefresh.toLocaleTimeString()}
          </span>
          <button onClick={refresh} style={{ background: "#6366f1", color: "white", border: "none", borderRadius: 6, padding: "4px 12px", cursor: "pointer", fontSize: 13 }}>
            Refresh
          </button>
        </div>
      </header>

      {/* Main */}
      <div style={{ display: "flex", flex: 1, overflow: "hidden" }}>
        {/* Map */}
        <div ref={mapRef} style={{ flex: 2, minHeight: 0 }} />

        {/* Sidebar */}
        <div style={{ flex: 1, background: "#1e293b", borderLeft: "1px solid #334155", overflow: "auto", minWidth: 360 }}>
          {selected ? (
            <div style={{ padding: 16 }}>
              <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 12 }}>
                <h2 style={{ margin: 0, fontSize: 16 }}>Beacon Detail</h2>
                <button onClick={() => setSelected(null)} style={{ background: "none", border: "none", color: "#94a3b8", cursor: "pointer", fontSize: 18 }}>✕</button>
              </div>
              <InfoRow label="ID" value={selected.slice(0, 12) + "…"} />
              {selectedBeacon && <InfoRow label="MAC" value={selectedBeacon.mac} />}
              {selectedBeacon?.uuid && <InfoRow label="UUID" value={selectedBeacon.uuid} />}
              {selectedBeacon?.major != null && <InfoRow label="Major" value={String(selectedBeacon.major)} />}
              {selectedBeacon?.minor != null && <InfoRow label="Minor" value={String(selectedBeacon.minor)} />}
              {(() => {
                const sc = scoreBeacon(beaconReadings, selectedBeacon ?? undefined);
                return sc.score > 0 ? (
                  <div style={{ marginTop: 12, padding: 12, background: "#1e293b", borderRadius: 8, border: `1px solid ${verdictColor(sc.verdict)}` }}>
                    <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 8 }}>
                      <span style={{ fontWeight: 700, fontSize: 15 }}>MIP Obras Tracking</span>
                      <span style={{ background: verdictColor(sc.verdict), color: "#000", padding: "3px 10px", borderRadius: 4, fontWeight: 700, fontSize: 13 }}>{sc.score}/100 — {sc.verdict}</span>
                    </div>
                    <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gap: 6, fontSize: 12 }}>
                      <span style={{ color: "#94a3b8" }}>Avg RSSI</span><span>{sc.avgRssi} dBm</span>
                      <span style={{ color: "#94a3b8" }}>Stability (σ)</span><span>{sc.stdDev} dBm</span>
                      <span style={{ color: "#94a3b8" }}>iBeacon</span><span>{sc.hasIbeacon ? "Yes" : "No"}</span>
                      <span style={{ color: "#94a3b8" }}>GPS Rate</span><span>{sc.gpsRate}%</span>
                      <span style={{ color: "#94a3b8" }}>Readings</span><span>{sc.readingCount}</span>
                    </div>
                  </div>
                ) : null;
              })()}
              <h3 style={{ fontSize: 14, marginTop: 16, marginBottom: 8, color: "#94a3b8" }}>Recent Readings ({beaconReadings.length})</h3>
              <table style={{ width: "100%", fontSize: 12, borderCollapse: "collapse" }}>
                <thead>
                  <tr style={{ color: "#94a3b8", textAlign: "left" }}>
                    <th style={th}>RSSI</th><th style={th}>Dist</th><th style={th}>Lat</th><th style={th}>Lng</th><th style={th}>Time</th>
                  </tr>
                </thead>
                <tbody>
                  {beaconReadings.map((r) => (
                    <tr key={r.id} style={{ borderTop: "1px solid #334155" }}>
                      <td style={td}>{r.rssi} dBm</td>
                      <td style={td}>{r.estimated_distance?.toFixed(1) ?? "—"} m</td>
                      <td style={td}>{r.latitude?.toFixed(4) ?? "—"}</td>
                      <td style={td}>{r.longitude?.toFixed(4) ?? "—"}</td>
                      <td style={td}>{new Date(r.created_at).toLocaleTimeString()}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          ) : (
            <div style={{ padding: 16 }}>
              <h2 style={{ margin: "0 0 12px", fontSize: 16 }}>Beacon Ranking ({beaconList.length})</h2>
              {beaconList
                .map((b) => ({ b, sc: scoreBeacon(readings.filter((r) => r.beacon_id === b.id), beacons.find((x) => x.id === b.id)) }))
                .sort((a, z) => z.sc.score - a.sc.score)
                .map(({ b, sc }) => {
                const latest = readings.find((r) => r.beacon_id === b.id);
                return (
                  <div
                    key={b.id}
                    onClick={() => setSelected(b.id)}
                    style={{ padding: 12, background: "#0f172a", borderRadius: 8, marginBottom: 8, cursor: "pointer", border: "1px solid #334155" }}
                  >
                    <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
                      <span style={{ fontWeight: 600, fontSize: 14 }}>{b.mac}</span>
                      <span style={{ background: verdictColor(sc.verdict), color: "#000", padding: "2px 8px", borderRadius: 4, fontSize: 11, fontWeight: 700 }}>{sc.score}pts — {sc.verdict}</span>
                    </div>
                    <div style={{ display: "flex", justifyContent: "space-between", marginTop: 4 }}>
                      <span style={{ color: rssiColor(latest?.rssi ?? -100), fontWeight: 600, fontSize: 13 }}>{latest?.rssi ?? "—"} dBm</span>
                      {latest?.estimated_distance != null && <span style={{ fontSize: 12, color: "#94a3b8" }}>{latest.estimated_distance.toFixed(1)} m</span>}
                    </div>
                    {b.uuid && (
                      <div style={{ fontSize: 11, color: "#64748b", marginTop: 2 }}>
                        {b.uuid.slice(0, 8)}… {b.major}:{b.minor}
                      </div>
                    )}
                  </div>
                );
              })}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}

function Stat({ label, value }: { label: string; value: number }) {
  return (
    <div style={{ textAlign: "center" }}>
      <div style={{ fontSize: 16, fontWeight: 700, color: "#6366f1" }}>{value}</div>
      <div style={{ fontSize: 11, color: "#94a3b8" }}>{label}</div>
    </div>
  );
}

function InfoRow({ label, value }: { label: string; value: string }) {
  return (
    <div style={{ display: "flex", justifyContent: "space-between", padding: "6px 0", borderBottom: "1px solid #334155", fontSize: 13 }}>
      <span style={{ color: "#94a3b8" }}>{label}</span>
      <span style={{ fontFamily: "monospace", fontSize: 12 }}>{value}</span>
    </div>
  );
}

function scoreBeacon(bReadings: Reading[], beacon: Beacon | undefined) {
  if (bReadings.length < 3) return { score: 0, verdict: "Insufficient data" as const, details: "Need at least 3 readings" };
  const rssis = bReadings.map((r) => r.rssi);
  const avgRssi = rssis.reduce((a, b) => a + b, 0) / rssis.length;
  const stdDev = Math.sqrt(rssis.map((r) => (r - avgRssi) ** 2).reduce((a, b) => a + b, 0) / rssis.length);
  const hasIbeacon = !!(beacon?.uuid && beacon.major != null && beacon.minor != null);
  const gpsRate = bReadings.filter((r) => r.latitude).length / bReadings.length;

  let score = 0;
  score += avgRssi > -60 ? 30 : avgRssi > -75 ? 20 : avgRssi > -85 ? 10 : 0;
  score += stdDev < 5 ? 25 : stdDev < 10 ? 15 : stdDev < 15 ? 5 : 0;
  score += hasIbeacon ? 25 : 0;
  score += Math.min(bReadings.length, 20) * 0.5;
  score += gpsRate * 10;

  const verdict = score >= 60 ? "Compatible" as const : score >= 35 ? "Marginal" as const : "Not suitable" as const;
  return { score: Math.round(score), verdict, avgRssi: Math.round(avgRssi), stdDev: Math.round(stdDev * 10) / 10, hasIbeacon, gpsRate: Math.round(gpsRate * 100), readingCount: bReadings.length };
}

function verdictColor(verdict: string) {
  if (verdict === "Compatible") return "#22c55e";
  if (verdict === "Marginal") return "#eab308";
  return "#ef4444";
}

function rssiColor(rssi: number): string {
  if (rssi > -50) return "#22c55e";
  if (rssi > -70) return "#eab308";
  return "#ef4444";
}

const th: React.CSSProperties = { padding: "4px 6px", fontWeight: 500 };
const td: React.CSSProperties = { padding: "4px 6px" };
