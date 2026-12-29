// Able City frontend — plain JS, no build step. Talks to the Spring Boot REST API.
let token = localStorage.getItem('ablecity_token') || '';

const $ = id => document.getElementById(id);

async function api(path, options = {}) {
  const res = await fetch(path, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: 'Bearer ' + token } : {}),
      ...(options.headers || {})
    }
  });
  const data = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(data.error || (res.status === 403 || res.status === 400 ? 'Invalid input: username min 3 characters, password min 6 characters.' : 'Request failed: ' + res.status));
  return data;
}

async function auth(endpoint) {
  $('auth-msg').textContent = '';
  const u = $('username').value.trim(), p = $('password').value;
  if (u.length < 3) { $('auth-msg').textContent = 'Username must be at least 3 characters.'; return; }
  if (p.length < 6) { $('auth-msg').textContent = 'Password must be at least 6 characters.'; return; }
  $('auth-msg').textContent = 'Please wait... (free server may take up to a minute to wake)';
  try {
    const data = await api(endpoint, {
      method: 'POST',
      body: JSON.stringify({ username: $('username').value.trim(), password: $('password').value })
    });
    token = data.token;
    localStorage.setItem('ablecity_token', token);
    await showRouteSection();
  } catch (e) {
    $('auth-msg').textContent = e.message;
  }
}

async function showRouteSection() {
  const places = await api('/api/places');
  const options = places.map(p =>
    `<option value="${p.id}">${p.name} (${p.category})${p.accessibleEntrance ? ' ♿' : ''}</option>`).join('');
  $('from-place').innerHTML = options;
  $('to-place').innerHTML = options;
  if (places.length > 3) $('to-place').selectedIndex = 3; // Public Library demo default
  $('auth-section').classList.add('hidden');
  $('route-section').classList.remove('hidden');
}

async function calculateRoute() {
  $('route-msg').textContent = '';
  $('result').innerHTML = '';
  try {
    const r = await api('/api/routes', {
      method: 'POST',
      body: JSON.stringify({
        fromPlaceId: Number($('from-place').value),
        toPlaceId: Number($('to-place').value),
        wheelchairMode: $('wheelchair').checked
      })
    });
    $('result').innerHTML = `
      <p class="score">${r.accessibilityScore}/100</p>
      <p><strong>${r.summary}</strong></p>
      <p>Path: ${r.path.join(' → ')}</p>
      ${r.legs.map(l => `<div class="leg"><strong>${l.from} → ${l.to}</strong><br>
        ${l.distanceMeters} m · slope ${l.slopePercent}% · ${l.surface.toLowerCase()} · ${l.note}</div>`).join('')}`;
  } catch (e) {
    $('route-msg').textContent = e.message;
  }
}

$('login-btn').addEventListener('click', () => auth('/api/auth/login'));
$('register-btn').addEventListener('click', () => auth('/api/auth/register'));
$('route-btn').addEventListener('click', calculateRoute);
if (token) showRouteSection().catch(() => { token = ''; localStorage.removeItem('ablecity_token'); });
