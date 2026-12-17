import { ArrowLeftRight, Minus, Plus, Leaf, RotateCcw, Sparkles, CalendarDays, Clock } from 'lucide-react';
import CitySelect from './CitySelect.jsx';
import { TOUR_TYPES, VEHICLES, MEALS, TIERS } from '../options.js';

function Stepper({ label, value, min, max, onChange, suffix }) {
  return (
    <div className="stepper">
      <span className="field-label">{label}</span>
      <div className="stepper-box">
        <button type="button" aria-label={`Fewer ${label}`} onClick={() => onChange(Math.max(min, value - 1))} disabled={value <= min}>
          <Minus size={18} />
        </button>
        <output aria-live="polite">{value}{suffix && <small>{suffix}</small>}</output>
        <button type="button" aria-label={`More ${label}`} onClick={() => onChange(Math.min(max, value + 1))} disabled={value >= max}>
          <Plus size={18} />
        </button>
      </div>
    </div>
  );
}

function Toggle({ checked, onChange, children }) {
  return (
    <label className={`toggle ${checked ? 'on' : ''}`}>
      <input type="checkbox" checked={checked} onChange={(e) => onChange(e.target.checked)} />
      <span className="toggle-track"><span className="toggle-dot" /></span>
      {children}
    </label>
  );
}

export default function PlannerForm({ form, setForm, cities, loading, onSubmit }) {
  const set = (patch) => setForm((f) => ({ ...f, ...patch }));
  const people = form.adults + form.children;
  const vehicle = VEHICLES.find((v) => v.id === form.vehicle);
  const vehiclesNeeded = Math.ceil(people / vehicle.seats);

  const chooseTour = (tour) => set({ tourType: tour.id, vegOnly: false, ...tour.defaults });
  const toggleMeal = (id) =>
    set({ meals: form.meals.includes(id) ? form.meals.filter((m) => m !== id) : [...form.meals, id] });

  return (
    <form className="planner" onSubmit={(e) => { e.preventDefault(); onSubmit(); }}>
      <fieldset>
        <legend>Who is travelling?</legend>
        <div className="tour-grid">
          {TOUR_TYPES.map((t) => {
            const Icon = t.icon;
            const active = form.tourType === t.id;
            return (
              <button key={t.id} type="button" className={`tour-card tone-${t.tone} ${active ? 'active' : ''}`}
                aria-pressed={active} onClick={() => chooseTour(t)}>
                <span className="tour-icon"><Icon size={26} strokeWidth={1.8} /></span>
                <strong>{t.label}</strong>
                <small>{t.hint}</small>
              </button>
            );
          })}
        </div>
      </fieldset>

      <fieldset>
        <legend>Where to?</legend>
        <div className="route-row">
          <CitySelect label="From" cities={cities} value={form.fromCity} exclude={form.toCity}
            onChange={(c) => set({ fromCity: c })} />
          <button type="button" className="swap" aria-label="Swap from and to"
            onClick={() => set({ fromCity: form.toCity, toCity: form.fromCity })}>
            <ArrowLeftRight size={18} />
          </button>
          <CitySelect label="To" cities={cities} value={form.toCity} exclude={form.fromCity}
            onChange={(c) => set({ toCity: c })} />
        </div>
        <div className="when-row">
          <Stepper label="Days" value={form.days} min={1} max={14} onChange={(days) => set({ days })} />
          <label className="field">
            <span className="field-label">Start date</span>
            <span className="input-icon"><CalendarDays size={18} />
              <input type="date" value={form.startDate} onChange={(e) => set({ startDate: e.target.value })} /></span>
          </label>
          <label className="field">
            <span className="field-label">Leave home at</span>
            <span className="input-icon"><Clock size={18} />
              <input type="time" value={form.startTime} step={900} onChange={(e) => set({ startTime: e.target.value })} /></span>
          </label>
        </div>
        <Toggle checked={form.includeReturn} onChange={(includeReturn) => set({ includeReturn })}>
          <RotateCcw size={16} /> Plan the return journey too
        </Toggle>
      </fieldset>

      <fieldset>
        <legend>How are you going?</legend>
        <div className="chip-row">
          {VEHICLES.map((v) => {
            const Icon = v.icon;
            return (
              <button key={v.id} type="button" className={`chip ${form.vehicle === v.id ? 'active' : ''}`}
                aria-pressed={form.vehicle === v.id} onClick={() => set({ vehicle: v.id })}>
                <Icon size={18} /> {v.label} <small>{v.seats} seats</small>
              </button>
            );
          })}
        </div>
        <div className="segmented" role="radiogroup" aria-label="Vehicle ownership">
          <button type="button" role="radio" aria-checked={form.ownVehicle} className={form.ownVehicle ? 'active' : ''}
            onClick={() => set({ ownVehicle: true })}>Our own vehicle (pay for fuel)</button>
          <button type="button" role="radio" aria-checked={!form.ownVehicle} className={!form.ownVehicle ? 'active' : ''}
            onClick={() => set({ ownVehicle: false })}>Hire with driver</button>
        </div>
        <div className="people-row">
          <Stepper label={form.tourType === 'STUDENT' ? 'Students & teachers' : 'Adults'} value={form.adults} min={0} max={200}
            onChange={(adults) => set({ adults })} />
          <Stepper label="Children" value={form.children} min={0} max={200} onChange={(children) => set({ children })} />
          <p className={`capacity ${vehiclesNeeded > 1 ? 'warn' : ''}`}>
            {people === 0 ? 'Add at least one traveller.'
              : vehiclesNeeded > 1 ? `${people} people need ${vehiclesNeeded} × ${vehicle.label.toLowerCase()}.`
              : `${people} of ${vehicle.seats} seats used.`}
          </p>
        </div>
      </fieldset>

      <fieldset>
        <legend>Food and stay</legend>
        <div className="chip-row">
          {MEALS.map((m) => {
            const Icon = m.icon;
            const on = form.meals.includes(m.id);
            return (
              <button key={m.id} type="button" className={`chip meal ${on ? 'active' : ''}`} aria-pressed={on}
                onClick={() => toggleMeal(m.id)}>
                <Icon size={18} /> {m.label} <small>{m.time}</small>
              </button>
            );
          })}
        </div>
        <Toggle checked={form.vegOnly} onChange={(vegOnly) => set({ vegOnly })}>
          <Leaf size={16} /> Pure veg restaurants only
        </Toggle>
        <div className="tier-row">
          {TIERS.map((t) => {
            const Icon = t.icon;
            return (
              <button key={t.id} type="button" className={`tier ${form.hotelTier === t.id ? 'active' : ''}`}
                aria-pressed={form.hotelTier === t.id} onClick={() => set({ hotelTier: t.id })}>
                <Icon size={20} />
                <strong>{t.label}</strong>
                <small>{t.hint}</small>
              </button>
            );
          })}
        </div>
      </fieldset>

      <button type="submit" className="plan-button" disabled={loading || people === 0 || !form.fromCity || !form.toCity}>
        {loading ? <span className="loader" aria-hidden="true" /> : <Sparkles size={20} />}
        {loading ? 'Planning your journey…' : 'Plan my journey'}
      </button>
    </form>
  );
}
