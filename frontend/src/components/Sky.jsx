// The dawn sky behind the whole app: most YatraMitra trips start before sunrise.
// Stars fade in the upper sky, birds and kites drift, and a small bus rolls along the road
// below a skyline of Indian architecture.

const STARS = Array.from({ length: 46 }, (_, i) => ({
  x: (i * 37.3) % 100,
  y: ((i * 53.7) % 38) + 1,
  r: i % 7 === 0 ? 2.2 : i % 3 === 0 ? 1.5 : 1,
  d: (i % 9) * 0.6,
}));

function Cloud({ className }) {
  return (
    <svg className={`cloud ${className}`} viewBox="0 0 200 80">
      <path d="M30 60h140a24 24 0 0 0 0-48 34 34 0 0 0-64-6 26 26 0 0 0-46 14A22 22 0 0 0 30 60z" />
    </svg>
  );
}

function Kite({ className, color }) {
  return (
    <svg className={`kite ${className}`} viewBox="0 0 60 120">
      <path d="M30 2 56 34 30 70 4 34z" fill={color} />
      <path d="M30 2v68M4 34h52" stroke="#fff3d6" strokeWidth="2" />
      <path d="M30 70c-6 12 8 18 0 30s6 14 2 18" stroke="#fff3d6" strokeWidth="1.5" fill="none" />
    </svg>
  );
}

export default function Sky() {
  return (
    <div className="sky" aria-hidden="true">
      <svg className="stars" preserveAspectRatio="none" viewBox="0 0 100 100">
        {STARS.map((s, i) => (
          <circle key={i} cx={s.x} cy={s.y} r={s.r / 10} style={{ animationDelay: `${s.d}s` }} />
        ))}
      </svg>
      <div className="sun" />
      <Cloud className="c1" />
      <Cloud className="c2" />
      <Cloud className="c3" />
      <svg className="birds" viewBox="0 0 120 40">
        <path d="M0 20q6-8 12 0q6-8 12 0" /><path d="M30 10q5-7 10 0q5-7 10 0" /><path d="M54 24q4-6 8 0q4-6 8 0" />
      </svg>
      <Kite className="k1" color="#ff6b4a" />
      <Kite className="k2" color="#18a5a7" />
      <div className="hills" />
      {/* Original skyline silhouettes: minarets, a gopuram, a dome, an arch gateway, palms */}
      <svg className="skyline" viewBox="0 0 1200 120" preserveAspectRatio="xMidYMax slice">
        <path d="M0 120V96h40v-8h18v8h30V80l8-6 8 6v16h22V70h6V54l5-6 5 6v16h6v26h44V86q16-24 32 0v10h26V60h4l3-10 3 10h4v36h30
          l6-30h4l2-12h8l2 12h4l6 30h12V82h50v-8q25-22 50 0v8h20v14h40V72h6l4-10 4 10h6v24h28q2-14 14-18 12 4 14 18h40V84h10V66l6-6 6 6v18h10v12
          h44V74l10-12 10 12v22h36q8-30 24-36v-6h4v6q16 6 24 36h40V86h30V64h4V48l4-6 4 6v16h4v32h40V78q14-20 28 0v18h44V84l8-8 8 8v12h60V120z" />
        <g className="palm"><path d="M1130 96c2-16 0-28-4-38l3-1c5 10 6 23 4 39z" /><path d="M1127 58c-10-5-20-3-26 3 8-2 15 0 22 5-8-1-15 2-19 8 9-5 18-5 24-2 1-6 0-10-1-14z" /></g>
        <g className="palm"><path d="M64 96c2-14 0-24-4-32l3-1c5 9 6 20 4 33z" /><path d="M61 64c8-6 18-6 24 0-8-1-15 1-20 6 8 0 14 3 18 8-9-4-17-4-22-1-1-5-1-9 0-13z" /></g>
      </svg>
      <div className="horizon-road">
        <svg className="mini-bus" viewBox="0 0 64 30">
          <rect x="2" y="4" width="56" height="18" rx="5" fill="#f6a623" />
          <rect x="8" y="8" width="9" height="7" rx="1.5" fill="#231a5c" />
          <rect x="20" y="8" width="9" height="7" rx="1.5" fill="#231a5c" />
          <rect x="32" y="8" width="9" height="7" rx="1.5" fill="#231a5c" />
          <rect x="44" y="8" width="11" height="7" rx="1.5" fill="#231a5c" />
          <circle cx="15" cy="24" r="4.5" fill="#1a1440" /><circle cx="46" cy="24" r="4.5" fill="#1a1440" />
        </svg>
      </div>
    </div>
  );
}
