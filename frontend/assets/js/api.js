/**
 * api.js — central place for the backend base URL and a fetch wrapper.
 * Every other script includes this file BEFORE it, and calls apiFetch(...)
 * instead of raw fetch() so auth headers + error handling stay consistent.
 */

const API_BASE_URL = '/api';

function escapeHtml(value) {
  return String(value).replace(/[&<>"']/g, char => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
  })[char]);
}

function imageSrc(value, fallback) {
  try {
    const url = new URL(value);
    if (url.protocol === 'https:' || url.protocol === 'http:') return escapeHtml(url.href);
  } catch {
    // Fall back for blank or invalid URLs.
  }
  return escapeHtml(fallback);
}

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
    const token = localStorage.getItem('cartify_spring_token');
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
    if (auth && response.status === 401
        && finalHeaders.Authorization === `Bearer ${localStorage.getItem('cartify_spring_token')}`) {
      localStorage.removeItem('cartify_spring_token');
      localStorage.removeItem('cartify_spring_user');
      window.location.assign(window.location.pathname.startsWith('/admin/') ? '/admin/login.html' : '/login.html');
    }
    const message = (data && data.message) ? data.message : `Request failed (${response.status})`;
    throw new Error(message);
  }

  return data;
}
