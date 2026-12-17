import { useMemo } from 'react';

/**
 * Draws the route from real waypoint coordinates as a smooth curve.
 * A small bus drives along it; night halts get a moon marker; the destination pulses.
 */
const W = 520;
const H = 300;
const PAD = 46;

function project(points) {
  const lats = points.map((p) => p.lat);
  const lons = points.map((p) => p.lon);
  const midLat = (Math.min(...lats) + Math.max(...lats)) / 2;
  const kx = Math.cos((midLat * Math.PI) / 180);
  const xs = lons.map((l) => l * kx);
  const minX = Math.min(...xs);
  const maxX = Math.max(...xs);
  const minY = Math.min(...lats);
  const maxY = Math.max(...lats);
  const scale = Math.min((W - PAD * 2) / Math.max(maxX - minX, 0.01), (H - PAD * 2) / Math.max(maxY - minY, 0.01));
  const offX = (W - (maxX - minX) * scale) / 2;
  const offY = (H - (maxY - minY) * scale) / 2;
  return points.map((p, i) => ({ ...p, x: offX + (xs[i] - minX) * scale, y: H - (offY + (p.lat - minY) * scale) }));
}

// Catmull-Rom spline through the points, converted to cubic Béziers.
function smoothPath(pts) {
  if (pts.length === 2) {
    const [a, b] = pts;
    const mx = (a.x + b.x) / 2;
    const my = (a.y + b.y) / 2;
    const dx = b.x - a.x;
    const dy = b.y - a.y;
    return `M${a.x},${a.y} Q${mx - dy * 0.18},${my + dx * 0.18} ${b.x},${b.y}`;
  }
  let d = `M${pts[0].x},${pts[0].y}`;
  for (let i = 0; i < pts.length - 1; i++) {
    const p0 = pts[i - 1] || pts[i];
    const p1 = pts[i];
    const p2 = pts[i + 1];
    const p3 = pts[i + 2] || p2;
    const c1x = p1.x + (p2.x - p0.x) / 6;
    const c1y = p1.y + (p2.y - p0.y) / 6;
    const c2x = p2.x - (p3.x - p1.x) / 6;
    const c2y = p2.y - (p3.y - p1.y) / 6;
    d += ` C${c1x},${c1y} ${c2x},${c2y} ${p2.x},${p2.y}`;
  }
  return d;
}

export default function RouteMap({ route, stays, roundTrip }) {
  const { pts, path } = useMemo(() => {
    const projected = project(route.waypoints);
    return { pts: projected, path: smoothPath(projected) };
  }, [route]);
  const haltCities = new Set(stays.map((s) => s.cityName));
  const last = pts.length - 1;

  return (
    <figure className="route-map">
      <svg viewBox={`0 0 ${W} ${H}`} role="img" aria-label={`Route map from ${route.fromName} to ${route.toName}`}>
        <defs>
          <pattern id="grid" width="26" height="26" patternUnits="userSpaceOnUse">
            <path d="M26 0H0V26" fill="none" stroke="rgba(255,247,232,0.07)" strokeWidth="1" />
          </pattern>
        </defs>
        <rect width={W} height={H} rx="20" fill="url(#grid)" />
        <path d={path} className="map-road-base" />
        <path d={path} className="map-road-line" pathLength="1" />
        <path id="route-path" d={path} fill="none" stroke="none" />

        {pts.map((p, i) => {
          const end = i === 0 || i === last;
          const halt = !end && haltCities.has(p.name);
          const above = i % 2 === 0;
          return (
            <g key={p.code} className={`map-stop ${end ? 'end' : ''} ${i === last ? 'dest' : ''}`}>
              {i === last && <circle cx={p.x} cy={p.y} r="10" className="pulse" />}
              <circle cx={p.x} cy={p.y} r={end ? 8 : 5} />
              {halt && (
                <g transform={`translate(${p.x + 15},${above ? p.y + 16 : p.y - 16})`} className="moon">
                  <circle r="9" />
                  <path d="M2-5a5 5 0 1 0 3 9 6 6 0 0 1-3-9z" />
                </g>
              )}
              <text x={p.x} y={above ? p.y - 15 : p.y + 24} textAnchor="middle">{p.name}</text>
              <text x={p.x} y={above ? p.y - 30 : p.y + 38} textAnchor="middle" className="km">
                {i === 0 ? 'start' : `km ${Math.round(p.kmFromStart)}`}
              </text>
            </g>
          );
        })}

        <g className="map-bus">
          <rect x="-11" y="-6" width="22" height="12" rx="3" />
          <rect x="-7" y="-3" width="5" height="4" rx="1" className="win" />
          <rect x="1" y="-3" width="5" height="4" rx="1" className="win" />
          <animateMotion dur="9s" repeatCount="indefinite" rotate="auto" keyPoints="0;1" keyTimes="0;1" calcMode="linear">
            <mpath href="#route-path" />
          </animateMotion>
        </g>
      </svg>
      <figcaption>
        <span><i className="dot-start" /> Start</span>
        {stays.length > 0 && <span><i className="dot-moon" /> Night halt</span>}
        <span><i className="dot-dest" /> Destination</span>
        {roundTrip && <span>Same road back home</span>}
      </figcaption>
    </figure>
  );
}
