import {
  GraduationCap, FerrisWheel, Users, Flame, Camera, Briefcase,
  Car, CarFront, Caravan, Bus, BusFront, Coffee, UtensilsCrossed, Cookie, Soup,
  Wallet, Hotel, Crown,
} from 'lucide-react';

export const TOUR_TYPES = [
  { id: 'STUDENT', label: 'Students', hint: 'Science centres, museums, safe drive limits', icon: GraduationCap, tone: 'peacock',
    defaults: { vehicle: 'SCHOOL_BUS', ownVehicle: false, adults: 40, children: 0, hotelTier: 'BUDGET', startTime: '05:00' } },
  { id: 'KIDS', label: 'Kids', hint: 'Zoos, parks, short drives, more breaks', icon: FerrisWheel, tone: 'coral',
    defaults: { vehicle: 'SUV', ownVehicle: true, adults: 2, children: 2, hotelTier: 'STANDARD', startTime: '07:00' } },
  { id: 'FAMILY', label: 'Family', hint: 'A bit of everything for every age', icon: Users, tone: 'marigold',
    defaults: { vehicle: 'CAR', ownVehicle: true, adults: 2, children: 2, hotelTier: 'STANDARD', startTime: '06:00' } },
  { id: 'PILGRIM', label: 'Pilgrimage', hint: 'Temples, darshan timings, pure veg food', icon: Flame, tone: 'saffron',
    defaults: { vehicle: 'SUV', ownVehicle: true, adults: 4, children: 0, hotelTier: 'STANDARD', startTime: '05:00', vegOnly: true } },
  { id: 'TOURIST', label: 'Sightseeing', hint: 'Forts, beaches, viewpoints and markets', icon: Camera, tone: 'leaf',
    defaults: { vehicle: 'CAR', ownVehicle: true, adults: 2, children: 0, hotelTier: 'STANDARD', startTime: '06:00' } },
  { id: 'BUSINESS', label: 'Business', hint: 'Work hours first, sights in the evening', icon: Briefcase, tone: 'slate',
    defaults: { vehicle: 'CAR', ownVehicle: true, adults: 1, children: 0, hotelTier: 'PREMIUM', startTime: '05:30' } },
];

export const VEHICLES = [
  { id: 'CAR', label: 'Car', seats: 4, speed: 65, icon: Car },
  { id: 'SUV', label: 'SUV', seats: 7, speed: 62, icon: CarFront },
  { id: 'TEMPO_TRAVELLER', label: 'Tempo Traveller', seats: 12, speed: 55, icon: Caravan },
  { id: 'MINI_BUS', label: 'Mini bus', seats: 26, speed: 50, icon: Bus },
  { id: 'SCHOOL_BUS', label: 'School bus', seats: 40, speed: 45, icon: BusFront },
];

export const MEALS = [
  { id: 'BREAKFAST', label: 'Breakfast', time: '8 am', icon: Coffee },
  { id: 'LUNCH', label: 'Lunch', time: '1 pm', icon: UtensilsCrossed },
  { id: 'SNACKS', label: 'Snacks', time: '5 pm', icon: Cookie },
  { id: 'DINNER', label: 'Dinner', time: '8:30 pm', icon: Soup },
];

export const TIERS = [
  { id: 'BUDGET', label: 'Budget', hint: '₹1,000–2,000 a room', icon: Wallet },
  { id: 'STANDARD', label: 'Comfort', hint: '₹2,500–4,500 a room', icon: Hotel },
  { id: 'PREMIUM', label: 'Premium', hint: '₹6,000+ a room', icon: Crown },
];

// One-click journeys shown under the hero. Each fills the whole form.
export const QUICK_PICKS = [
  { title: 'Tirumala darshan', from: 'HYD', to: 'TIR', art: 'temple', tour: 'PILGRIM',
    patch: { days: 3, vehicle: 'SUV', adults: 5, children: 0, vegOnly: true, hotelTier: 'STANDARD', startTime: '05:00' } },
  { title: 'Goa with the kids', from: 'MUM', to: 'GOI', art: 'beach', tour: 'FAMILY',
    patch: { days: 4, vehicle: 'CAR', adults: 2, children: 2, hotelTier: 'STANDARD', startTime: '06:00' } },
  { title: 'Science trip to Hyderabad', from: 'MUM', to: 'HYD', art: 'science', tour: 'STUDENT',
    patch: { days: 5, vehicle: 'SCHOOL_BUS', ownVehicle: false, adults: 40, children: 0, hotelTier: 'BUDGET', startTime: '05:00' } },
  { title: 'Mysuru palace & zoo', from: 'BLR', to: 'MYS', art: 'palace', tour: 'KIDS',
    patch: { days: 2, vehicle: 'SUV', adults: 2, children: 2, hotelTier: 'STANDARD', startTime: '07:00' } },
  { title: 'Taj Mahal day trip', from: 'DEL', to: 'AGR', art: 'dome', tour: 'TOURIST',
    patch: { days: 1, vehicle: 'CAR', adults: 2, children: 0, hotelTier: 'STANDARD', startTime: '06:00' } },
  { title: 'Kashi & Ganga aarti', from: 'LKO', to: 'VNS', art: 'ghat', tour: 'PILGRIM',
    patch: { days: 3, vehicle: 'SUV', adults: 4, children: 0, vegOnly: true, hotelTier: 'STANDARD', startTime: '05:00' } },
];
