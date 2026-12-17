import { useState } from 'react';
import {
  Flag, Route, Coffee, UtensilsCrossed, Fuel, BedDouble, DoorOpen, Camera, Flame, Briefcase, ShoppingBag,
  MapPinned, House, Star, TriangleAlert, Lightbulb, Printer, Navigation,
} from 'lucide-react';
import { rupees, hm, duration, prettyDate, km } from '../format.js';
import RouteMap from './RouteMap.jsx';
import useCountUp from '../hooks/useCountUp.js';

const EVENT_STYLE = {
  START: { icon: Flag, tone: 'indigo' },
  DRIVE: { icon: Route, tone: 'road' },
  BREAK: { icon: Coffee, tone: 'sand' },
  MEAL: { icon: UtensilsCrossed, tone: 'marigold' },
  FUEL: { icon: Fuel, tone: 'sand' },
  CHECK_IN: { icon: BedDouble, tone: 'peacock' },
  CHECK_OUT: { icon: DoorOpen, tone: 'peacock' },
  SIGHTSEEING: { icon: Camera, tone: 'coral' },
  TEMPLE_VISIT: { icon: Flame, tone: 'saffron' },
  BUSINESS: { icon: Briefcase, tone: 'slate' },
  FREE_TIME: { icon: ShoppingBag, tone: 'sand' },
  ARRIVE: { icon: MapPinned, tone: 'indigo' },
  RETURN_HOME: { icon: House, tone: 'indigo' },
};

const BUDGET_COLORS = {
  VEHICLE: '#231a5c', TOLLS: '#6c5fc7', FOOD: '#f6a623', STAY: '#18a5a7', TICKETS: '#ff6b4a', BUFFER: '#c9bfa6',
};

function Stat({ label, value, format, big }) {
  const n = useCountUp(value, 1000);
  return <div className={big ? 'big' : ''}><dt>{label}</dt><dd>{format(n)}</dd></div>;
}

function Rating({ value }) {
  if (value == null) return null;
  return <span className="rating"><Star size={13} fill="currentColor" /> {value.toFixed(1)}</span>;
}

function HotelCard({ place, chosen }) {
  return (
    <div className={`hotel ${chosen ? 'chosen' : ''}`}>
      <div className="hotel-top">
        <strong>{place.name}</strong>
        <Rating value={place.rating} />
      </div>
      <div className="hotel-meta">
        {place.tier && <span className={`tier-pill t-${place.tier.toLowerCase()}`}>{place.tier.toLowerCase()}</span>}
        {place.priceMin != null && <span>{rupees(place.priceMin)}<small> / room / night</small></span>}
      </div>
      {place.amenities && <p>{place.amenities}</p>}
      {place.sampleData && <span className="sample">Sample listing</span>}
    </div>
  );
}

function RoadSegment({ ev }) {
  return (
    <li className="road-seg">
      <span className="road-time">{hm(ev.time)}</span>
      <div className="road-strip" aria-hidden="true" />
      <div className="road-text">
        <Navigation size={14} />
        <span><strong>{ev.title.replace(/^Drive /, '')}</strong> {ev.detail}</span>
      </div>
    </li>
  );
}

function Stop({ ev }) {
  const style = EVENT_STYLE[ev.type] || EVENT_STYLE.START;
  const Icon = style.icon;
  const hasEnd = ev.endTime && ev.endTime !== ev.time;
  return (
    <li className={`stop tone-${style.tone}`}>
      <span className="milestone" title={hasEnd ? `${hm(ev.time)} to ${hm(ev.endTime)}` : hm(ev.time)}>
        <span className="milestone-cap" />
        <span className="milestone-time">{hm(ev.time)}</span>
        {hasEnd && <span className="milestone-end">{hm(ev.endTime)}</span>}
      </span>
      <div className="stop-card">
        <div className="stop-head">
          <span className="stop-icon"><Icon size={18} /></span>
          <div className="stop-title">
            <strong>{ev.title}</strong>
            <small>{ev.location}{ev.kmMark != null && ev.type !== 'START' ? ` · km ${Math.round(ev.kmMark)}` : ''}</small>
          </div>
          {ev.cost != null && <span className="stop-cost">{rupees(ev.cost)}</span>}
        </div>
        {ev.detail && <p className="stop-detail">{ev.detail}</p>}
        {ev.place && ev.type !== 'CHECK_IN' && ev.place.rating != null && (
          <div className="stop-place"><Rating value={ev.place.rating} />
            {ev.place.openTime && ev.place.closeTime && ev.type !== 'MEAL' && (
              <span>Open {hm(ev.place.openTime)}–{hm(ev.place.closeTime)}</span>)}
            {ev.place.sampleData && <span className="sample">Sample listing</span>}
          </div>
        )}
        {ev.type === 'CHECK_IN' && ev.options?.length > 0 && (
          <div className="hotel-options">
            {ev.options.map((p, i) => <HotelCard key={p.id ?? i} place={p} chosen={i === 0} />)}
          </div>
        )}
      </div>
    </li>
  );
}

function DayView({ day }) {
  const highlights = day.events.filter((e) => e.type === 'SIGHTSEEING' || e.type === 'TEMPLE_VISIT');
  return (
    <section className="day" aria-label={`Day ${day.day}`}>
      <header className="day-head">
        <div>
          <span className="day-number">Day {day.day}{day.date ? ` · ${prettyDate(day.date)}` : ''}</span>
          <h3>{day.title}</h3>
          <p>{day.summary}</p>
        </div>
        <span className="day-cost">{rupees(day.estimatedCost)}<small>this day</small></span>
      </header>
      {highlights.length > 0 && (
        <ul className="highlights" aria-label="Highlights">
          {highlights.map((h) => {
            const Icon = EVENT_STYLE[h.type].icon;
            return <li key={h.title} className={`tone-${EVENT_STYLE[h.type].tone}`}><Icon size={14} /> {h.title}</li>;
          })}
        </ul>
      )}
      <ol className="highway">
        {day.events.map((ev, i) => (ev.type === 'DRIVE' ? <RoadSegment key={i} ev={ev} /> : <Stop key={i} ev={ev} />))}
      </ol>
    </section>
  );
}

function Donut({ lines, total }) {
  const R = 54;
  const C = 2 * Math.PI * R;
  let offset = 0;
  return (
    <svg viewBox="0 0 140 140" className="donut" role="img" aria-label="Budget split by category">
      <circle cx="70" cy="70" r={R} className="donut-track" />
      {lines.filter((l) => l.amount > 0).map((l) => {
        const len = (l.amount / total) * C;
        const seg = (
          <circle key={l.key} cx="70" cy="70" r={R} stroke={BUDGET_COLORS[l.key]}
            strokeDasharray={`${Math.max(len - 2, 0.5)} ${C}`} strokeDashoffset={-offset} className="donut-seg" />
        );
        offset += len;
        return seg;
      })}
    </svg>
  );
}

function Budget({ budget, travellers }) {
  const total = budget.total || 1;
  const shown = useCountUp(budget.total, 1100);
  return (
    <section className="panel budget">
      <h3>Budget</h3>
      <div className="budget-visual">
        <Donut lines={budget.lines} total={total} />
        <div className="budget-total">
          <strong>{rupees(Math.round(shown))}</strong>
          <span>{rupees(budget.perPerson)} per person</span>
          <span>{travellers} travellers</span>
        </div>
      </div>
      <ul className="budget-lines">
        {budget.lines.map((l) => (
          <li key={l.key}>
            <span className="swatch" style={{ background: BUDGET_COLORS[l.key] }} />
            <div><strong>{l.label}</strong><small>{l.note}</small></div>
            <span className="amount">{rupees(l.amount)}</span>
          </li>
        ))}
      </ul>
    </section>
  );
}

export default function Results({ plan, onEdit }) {
  const [active, setActive] = useState(0);
  const day = plan.dayPlans[active];
  const ret = plan.returnRoute ? ' and back' : '';

  return (
    <div className="results">
      <section className="summary">
        <div className="summary-info">
        <div className="summary-route">
          <span className="tour-badge">{plan.tourLabel}</span>
          <h2>{plan.from.name} to {plan.to.name}{ret}</h2>
          <p>
            {plan.days} {plan.days === 1 ? 'day' : 'days'}
            {plan.startDate ? `, from ${prettyDate(plan.startDate)}` : ''} · {plan.vehicle.count > 1 ? `${plan.vehicle.count} × ` : ''}{plan.vehicle.label}
            {plan.route.highway ? ` · ${plan.route.highway}` : ''}
          </p>
        </div>
        <dl className="milestones">
          <Stat label="Distance" value={plan.totals.distanceKm} format={km} />
          <Stat label="On the road" value={plan.totals.driveMinutes} format={duration} />
          <Stat label="Places to see" value={plan.totals.sightseeingStops} format={(n) => Math.round(n)} />
          <Stat label="Hotel nights" value={plan.totals.nights} format={(n) => Math.round(n)} />
          <Stat label="Total budget" value={plan.budget.total} format={(n) => rupees(Math.round(n))} big />
        </dl>
        <div className="summary-actions">
          <button type="button" className="ghost" onClick={onEdit}>Change trip details</button>
          <button type="button" className="ghost" onClick={() => window.print()}><Printer size={16} /> Print plan</button>
        </div>
        </div>
        <RouteMap route={plan.route} stays={plan.stays} roundTrip={!!plan.returnRoute} />
      </section>

      {plan.warnings.length > 0 && (
        <div className="notice warn" role="status">
          <TriangleAlert size={20} />
          <ul>{plan.warnings.map((w) => <li key={w}>{w}</li>)}</ul>
        </div>
      )}

      <div className="results-grid">
        <div>
          <nav className="day-tabs" aria-label="Days">
            {plan.dayPlans.map((d, i) => (
              <button key={d.day} type="button" className={i === active ? 'active' : ''} aria-current={i === active}
                onClick={() => setActive(i)}>
                <strong>Day {d.day}</strong>
                <small>{d.date ? prettyDate(d.date) : d.overnightCity || ''}</small>
              </button>
            ))}
          </nav>
          <DayView day={day} />
          <div className="print-only">
            {plan.dayPlans.filter((_, i) => i !== active).map((d) => <DayView key={d.day} day={d} />)}
          </div>
        </div>

        <aside className="side">
          <Budget budget={plan.budget} travellers={plan.travellers.total} />
          {plan.stays.length > 0 && (
            <section className="panel">
              <h3>Where you stay</h3>
              <ol className="stays">
                {plan.stays.map((s) => (
                  <li key={s.night}>
                    <span className="night">Night {s.night}</span>
                    <div><strong>{s.hotel.name}</strong><small>{s.cityName} · {s.rooms} {s.rooms === 1 ? 'room' : 'rooms'}</small></div>
                    <span className="amount">{rupees(s.total)}</span>
                  </li>
                ))}
              </ol>
            </section>
          )}
          <section className="panel tips">
            <h3><Lightbulb size={18} /> Good to know</h3>
            <ul>{plan.tips.map((t) => <li key={t}>{t}</li>)}</ul>
          </section>
        </aside>
      </div>
    </div>
  );
}
