/**
 * api.js — central place for the backend base URL and a fetch wrapper.
 * Every other script includes this file BEFORE it, and calls apiFetch(...)
 * instead of raw fetch() so auth headers + error handling stay consistent.
 */

// Auto-detect environment: localhost during dev, deployed URL in production.
// Change DEPLOYED_API_URL to your real Render URL once the backend is deployed.
const DEPLOYED_API_URL ='https://cartify-ecommerce-lb95.onrender.com/api';
const LOCAL_API_URL = 'http://localhost:5000/api';

const API_BASE_URL = (window.location.hostname === 'localhost' || window.location.hostname === '127.0.0.1')
  ? LOCAL_API_URL
  : DEPLOYED_API_URL;

/**
 * apiFetch — wraps fetch() with:
 *  - automatic API_BASE_URL prefixing
 *  - automatic Authorization header if a token is stored
 *  - automatic JSON body stringify + Content-Type header
 *  - consistent error throwing so callers can just try/catch
 */
async function apiFetch(path, { method = 'GET', body, auth = false, headers = {} } = {}) {
  const finalHeaders = { 'Content-Type': 'application/json', ...headers };

  if (auth) {
    const token = localStorage.getItem('cartify_token');
    if (token) finalHeaders['Authorization'] = `Bearer ${token}`;
  }

  let response;
  try {
    response = await fetch(`${API_BASE_URL}${path}`, {
      method,
      headers: finalHeaders,
      body: body ? JSON.stringify(body) : undefined
    });
  } catch (networkErr) {
    throw new Error('Could not reach the server. Please check your connection and try again.');
  }

  let data = null;
  try {
    data = await response.json();
  } catch (parseErr) {
    // some responses (204, etc) may have no body
  }

  if (!response.ok) {
    const message = (data && data.message) ? data.message : `Request failed (${response.status})`;
    throw new Error(message);
  }

  return data;
}
