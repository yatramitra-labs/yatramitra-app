import { useEffect, useMemo, useRef, useState } from 'react';
import { MapPin, Search, ChevronDown, Sparkles } from 'lucide-react';

/** Searchable city picker. Popular destinations are marked with a sparkle. */
export default function CitySelect({ label, cities, value, onChange, exclude }) {
  const [open, setOpen] = useState(false);
  const [query, setQuery] = useState('');
  const box = useRef(null);
  const selected = cities.find((c) => c.code === value);

  useEffect(() => {
    const close = (e) => box.current && !box.current.contains(e.target) && setOpen(false);
    document.addEventListener('mousedown', close);
    return () => document.removeEventListener('mousedown', close);
  }, []);

  const list = useMemo(() => {
    const q = query.trim().toLowerCase();
    return cities
      .filter((c) => c.code !== exclude)
      .filter((c) => !q || c.name.toLowerCase().includes(q) || c.state.toLowerCase().includes(q));
  }, [cities, query, exclude]);

  const choose = (code) => {
    onChange(code);
    setOpen(false);
    setQuery('');
  };

  return (
    <div className="city-select" ref={box}>
      <span className="field-label">{label}</span>
      <button type="button" className="city-trigger" onClick={() => setOpen((o) => !o)} aria-expanded={open}>
        <MapPin size={20} />
        <span className="city-trigger-text">
          <strong>{selected ? selected.name : 'Choose a city'}</strong>
          {selected && <small>{selected.state}</small>}
        </span>
        <ChevronDown size={18} className={open ? 'flip' : ''} />
      </button>
      {open && (
        <div className="city-menu" role="listbox">
          <label className="city-search">
            <Search size={16} />
            <input autoFocus placeholder="Search city or state" value={query} onChange={(e) => setQuery(e.target.value)}
              onKeyDown={(e) => { if (e.key === 'Enter' && list[0]) choose(list[0].code); if (e.key === 'Escape') setOpen(false); }} />
          </label>
          <ul>
            {list.map((c) => (
              <li key={c.code}>
                <button type="button" role="option" aria-selected={c.code === value}
                  className={c.code === value ? 'active' : ''} onClick={() => choose(c.code)}>
                  <span>{c.name}<small>{c.state}</small></span>
                  {c.destination && <Sparkles size={14} aria-label="Popular destination" />}
                </button>
              </li>
            ))}
            {list.length === 0 && <li className="empty">No city matches “{query}”</li>}
          </ul>
        </div>
      )}
    </div>
  );
}
