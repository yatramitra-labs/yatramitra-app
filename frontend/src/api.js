// All calls are relative, so the same build works behind any domain or ingress.
async function request(url, options) {
  let response;
  try {
    response = await fetch(url, options);
  } catch {
    throw new Error('Cannot reach YatraMitra right now. Check your connection and try again.');
  }
  const isJson = (response.headers.get('content-type') || '').includes('json');
  const body = isJson ? await response.json() : null;
  if (!response.ok) {
    throw new Error(body?.detail || `Request failed (${response.status}). Please try again.`);
  }
  return body;
}

export const getCities = () => request('/api/places/cities');

export const getRoute = (from, to, signal) =>
  request(`/api/routes?from=${encodeURIComponent(from)}&to=${encodeURIComponent(to)}`, { signal });

export const planTrip = (payload) =>
  request('/api/trips/plan', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  });
