import { useEffect, useState } from 'react';

const MESSAGES = [
  'Checking the road and the best halts',
  'Finding breakfast and lunch stops',
  'Looking up temple and museum timings',
  'Picking hotels for the night',
  'Adding up fuel, tolls and food',
];

/** Shown while a plan is being built: a bus rolling along a highway. */
export default function RoadLoader() {
  const [i, setI] = useState(0);
  useEffect(() => {
    const t = setInterval(() => setI((n) => (n + 1) % MESSAGES.length), 900);
    return () => clearInterval(t);
  }, []);
  return (
    <div className="road-loader" role="status" aria-live="polite">
      <div className="loader-road">
        <svg className="loader-bus" viewBox="0 0 64 30" aria-hidden="true">
          <rect x="2" y="4" width="56" height="18" rx="5" fill="#f6a623" />
          <rect x="8" y="8" width="9" height="7" rx="1.5" fill="#231a5c" />
          <rect x="20" y="8" width="9" height="7" rx="1.5" fill="#231a5c" />
          <rect x="32" y="8" width="9" height="7" rx="1.5" fill="#231a5c" />
          <rect x="44" y="8" width="11" height="7" rx="1.5" fill="#231a5c" />
          <circle cx="15" cy="24" r="4.5" fill="#1a1440" /><circle cx="46" cy="24" r="4.5" fill="#1a1440" />
        </svg>
      </div>
      <p>{MESSAGES[i]}…</p>
    </div>
  );
}
