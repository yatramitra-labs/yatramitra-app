import { TOUR_TYPES, QUICK_PICKS } from '../options.js';

// Small original illustrations for each journey card (simple shapes, no photos needed).
const ART = {
  temple: (
    <g fill="currentColor">
      <path d="M70 96V62h8l4-10h12l4-10h4l4 10h12l4 10h8v34z" />
      <path d="M100 28l4 10h-8z" />
      <rect x="92" y="78" width="16" height="18" rx="8" fill="var(--art-bg)" />
    </g>
  ),
  beach: (
    <g fill="currentColor">
      <path d="M0 86q50-14 100 0t100 0v14H0z" opacity=".55" />
      <path d="M128 96c2-20 0-36-6-50l3-1c7 14 9 31 7 51z" />
      <path d="M124 46c-12-6-26-4-34 4 10-2 20 0 30 6-10-1-20 2-26 10 12-6 24-6 32-2 2-8 0-14-2-18z" />
      <circle cx="56" cy="40" r="12" opacity=".7" />
    </g>
  ),
  science: (
    <g fill="currentColor">
      <path d="M60 96a40 40 0 0 1 80 0z" />
      <rect x="96" y="40" width="8" height="18" rx="2" />
      <circle cx="100" cy="36" r="7" />
      <path d="M40 30l4 8 8 2-8 2-4 8-4-8-8-2 8-2zM156 46l3 6 6 2-6 2-3 6-3-6-6-2 6-2z" opacity=".8" />
    </g>
  ),
  palace: (
    <g fill="currentColor">
      <rect x="58" y="66" width="84" height="30" />
      <path d="M86 66a14 14 0 0 1 28 0zM60 66a8 8 0 0 1 16 0zM124 66a8 8 0 0 1 16 0z" />
      <rect x="96" y="40" width="8" height="14" />
      <path d="M92 54h16v12H92z" />
      <rect x="66" y="76" width="8" height="12" rx="4" fill="var(--art-bg)" />
      <rect x="96" y="76" width="8" height="20" rx="4" fill="var(--art-bg)" />
      <rect x="126" y="76" width="8" height="12" rx="4" fill="var(--art-bg)" />
    </g>
  ),
  dome: (
    <g fill="currentColor">
      <path d="M70 96V70h60v26z" />
      <path d="M78 70c0-22 44-22 44 0z" />
      <path d="M100 40v8" stroke="currentColor" strokeWidth="3" />
      <rect x="56" y="54" width="6" height="42" />
      <rect x="138" y="54" width="6" height="42" />
      <rect x="92" y="80" width="16" height="16" rx="8" fill="var(--art-bg)" />
    </g>
  ),
  ghat: (
    <g fill="currentColor">
      <path d="M0 96h200v-8H0zM20 88h160v-8H20zM40 80h120v-8H40z" opacity=".7" />
      <path d="M90 72V50h20v22z" />
      <path d="M86 50l14-16 14 16z" />
      <circle cx="40" cy="50" r="3" /><circle cx="160" cy="50" r="3" />
      <path d="M40 50l-3 6h6zM160 50l-3 6h6z" />
    </g>
  ),
};

export default function QuickPicks({ cities, onPick }) {
  const name = (code) => cities.find((c) => c.code === code)?.name || code;
  return (
    <section className="quick-picks" aria-labelledby="quick-title">
      <h2 id="quick-title">Start from a popular journey</h2>
      <div className="pick-row">
        {QUICK_PICKS.map((p) => {
          const tour = TOUR_TYPES.find((t) => t.id === p.tour);
          return (
            <button key={p.title} type="button" className={`pick art-${p.art}`} onClick={() => onPick(p)}>
              <svg className="pick-art" viewBox="0 0 200 100" aria-hidden="true">{ART[p.art]}</svg>
              <span className="pick-body">
                <strong>{p.title}</strong>
                <small>{name(p.from)} to {name(p.to)} · {p.patch.days} {p.patch.days === 1 ? 'day' : 'days'}</small>
                <span className="pick-tag">{tour.label}</span>
              </span>
            </button>
          );
        })}
      </div>
    </section>
  );
}
