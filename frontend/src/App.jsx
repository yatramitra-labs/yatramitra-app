import { useEffect, useRef, useState } from 'react';
import { Compass, TriangleAlert } from 'lucide-react';
import Sky from './components/Sky.jsx';
import PlannerForm from './components/PlannerForm.jsx';
import Results from './components/Results.jsx';
import TripTicket from './components/TripTicket.jsx';
import QuickPicks from './components/QuickPicks.jsx';
import RoadLoader from './components/RoadLoader.jsx';
import { TOUR_TYPES } from './options.js';
import { getCities, planTrip } from './api.js';

function nextSaturday() {
  const d = new Date();
  d.setDate(d.getDate() + ((6 - d.getDay() + 7) % 7 || 7));
  return d.toISOString().slice(0, 10);
}

const INITIAL = {
  tourType: 'FAMILY',
  fromCity: 'HYD',
  toCity: 'TIR',
  days: 3,
  startDate: nextSaturday(),
  startTime: '06:00',
  vehicle: 'CAR',
  ownVehicle: true,
  adults: 2,
  children: 2,
  meals: ['BREAKFAST', 'LUNCH', 'SNACKS', 'DINNER'],
  vegOnly: false,
  hotelTier: 'STANDARD',
  includeReturn: true,
};

export default function App() {
  const [cities, setCities] = useState([]);
  const [form, setForm] = useState(INITIAL);
  const [plan, setPlan] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const resultsRef = useRef(null);
  const formRef = useRef(null);

  useEffect(() => {
    getCities().then(setCities).catch((e) => setError(e.message));
  }, []);

  const pickJourney = (pick) => {
    const tour = TOUR_TYPES.find((t) => t.id === pick.tour);
    setForm((f) => ({ ...f, vegOnly: false, ownVehicle: true, ...tour.defaults, tourType: pick.tour,
      fromCity: pick.from, toCity: pick.to, ...pick.patch }));
    formRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' });
  };

  const submit = async () => {
    setLoading(true);
    requestAnimationFrame(() => resultsRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' }));
    setError('');
    try {
      const result = await planTrip(form);
      setPlan(result);
      requestAnimationFrame(() => resultsRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' }));
    } catch (e) {
      setError(e.message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <>
      <Sky />
      <div className="page">
        <header className="topbar">
          <a className="brand" href="/">
            <span className="brand-mark"><Compass size={22} /></span>
            YatraMitra
          </a>
          <span className="topbar-note">Road trips across India, planned day by day</span>
        </header>

        <main>
          <section className="hero" ref={formRef}>
            <div className="hero-copy">
              <h1>Your whole journey, planned to the minute.</h1>
              <p>
                Tell us who is travelling, where to and for how many days. We plan the drive, breakfast and lunch stops,
                fuel, hotels on the way, the places worth seeing and what it will all cost.
              </p>
              <TripTicket form={form} cities={cities} />
            </div>
            <div className="hero-form">
              <PlannerForm form={form} setForm={setForm} cities={cities} loading={loading} onSubmit={submit} />
              {error && (
                <div className="notice error" role="alert">
                  <TriangleAlert size={20} /> <span>{error}</span>
                </div>
              )}
            </div>
          </section>

          <div ref={resultsRef} className="results-anchor">
            {loading && <RoadLoader />}
            {!loading && plan && (
              <Results plan={plan} onEdit={() => formRef.current?.scrollIntoView({ behavior: 'smooth' })} />
            )}
          </div>

          {cities.length > 0 && <QuickPicks cities={cities} onPick={pickJourney} />}
        </main>

        <footer className="footer">
          Distances, timings, fees and prices are estimates for planning. Hotels, restaurants and fuel stations marked
          “sample listing” are practice data. Please confirm before you travel.
        </footer>
      </div>
    </>
  );
}
