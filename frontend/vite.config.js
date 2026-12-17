import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// In development the Vite server forwards API calls to the three Spring Boot services.
// In production, put the same path routing in front of the app (nginx / ingress).
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api/places': process.env.PLACES_SERVICE_URL || 'http://localhost:8081',
      '/api/routes': process.env.ROUTE_SERVICE_URL || 'http://localhost:8082',
      '/api/trips': process.env.TRIP_PLANNER_URL || 'http://localhost:8083',
    },
  },
});
