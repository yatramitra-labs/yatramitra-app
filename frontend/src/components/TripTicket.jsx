import { useEffect, useState } from 'react';
import { CalendarDays, Users, Gauge, Route as RouteIcon, RotateCcw } from 'lucide-react';
import { getRoute } from '../api.js';
import { TOUR_TYPES, VEHICLES, MEALS, TIERS } from '../options.js';
import { duration, prettyDate } from '../format.js';
import useCountUp from '../hooks/useCountUp.js';

/**
 * A boarding-pass style preview of the trip that updates while the form is being filled.
 * Distance comes live from route-service; drive time is a quick estimate from the vehicle's average speed.
 */
export default function TripTicket({ form, cities }) {
  const [route, setRoute] = useState(null);
  const from = cities.find((c) => c.code === form.fromCity);
  const to = cities.find((c) => c.code === form.toCity);
  const tour = TOUR_TYPES.find((t) => t.id === form.tourType);
  const vehicle = VEHICLES.find((v) => v.id === form.vehicle);
  const tier = TIERS.find((t) => t.id === form.hotelTier);
  const TourIcon = tour.icon;
  const VehicleIcon = vehicle.icon;

  useEffect(() => {
    if (!form.fromCity || !form.toCity || form.fromCity === form.toCity) {
      setRoute(null);
      return undefined;
    }
    const ctrl = new AbortController();
    const timer = setTimeout(() => {
      getRoute(form.fromCity, form.toCity, ctrl.signal).then(setRoute).catch(() => setRoute(null));
    }, 150);
    return () => {
      clearTimeout(timer);
      ctrl.abort();
    };
  }, [form.fromCity, form.toCity]);

  const distance = useCountUp(route?.distanceKm || 0);
  const people = form.adults + form.children;
  const driveMinutes = route ? (route.distanceKm / vehicle.speed) * 60 : 0;
  const stops = route ? route.waypoints.slice(1, -1) : [];

  return (
    <article className={`ticket tone-${tour.tone}`} aria-label="Trip preview">
      <header className="ticket-head">
        <span className="ticket-tour"><TourIcon size={18} /> {tour.label}</span>
        <span className="ticket-date"><CalendarDays size={15} /> {form.startDate ? prettyDate(form.startDate) : 'Any day'} · {form.startTime}</span>
      </header>

      <div className="ticket-cities">
        <div className="ticket-city">
          <span className="code">{form.fromCity || '---'}</span>
          <span className="name">{from?.name || 'From'}</span>
        </div>
        <div className="ticket-path" aria-hidden="true">
          <span className="dash" />
          <span className="ticket-vehicle"><VehicleIcon size={20} /></span>
          {form.includeReturn && <RotateCcw size={14} className="ticket-return" />}
        </div>
        <div className="ticket-city right">
          <span className="code">{form.toCity || '---'}</span>
          <span className="name">{to?.name || 'To'}</span>
        </div>
      </div>

      <p className="ticket-via">
        {stops.length > 0 ? `via ${stops.map((s) => s.name).join(', ')}` : route ? 'Direct drive' : 'Choose two different cities'}
      </p>

      <div className="ticket-perforation" aria-hidden="true" />

      <dl className="ticket-stats">
        <div><dt><RouteIcon size={14} /> One way</dt><dd>{route ? `${Math.round(distance).toLocaleString('en-IN')} km` : '—'}</dd></div>
        <div><dt><Gauge size={14} /> Driving</dt><dd>{route ? `~${duration(driveMinutes)}` : '—'}</dd></div>
        <div><dt><CalendarDays size={14} /> Days</dt><dd>{form.days}</dd></div>
        <div><dt><Users size={14} /> People</dt><dd>{people}</dd></div>
      </dl>

      <footer className="ticket-foot">
        <span className="ticket-meals">
          {MEALS.map((m) => {
            const Icon = m.icon;
            const on = form.meals.includes(m.id);
            return <Icon key={m.id} size={16} className={on ? 'on' : ''} aria-label={`${m.label} ${on ? 'included' : 'not included'}`} />;
          })}
        </span>
        <span>{tier.label} stay{form.vegOnly ? ' · pure veg' : ''}</span>
        <span className="barcode" aria-hidden="true" />
      </footer>
    </article>
  );
}
