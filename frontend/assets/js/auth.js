/**
 * auth.js — token + user storage in localStorage, plus login-guard helpers.
 * Included on every page AFTER api.js.
 */

const TOKEN_KEY = 'cartify_spring_token';
const USER_KEY = 'cartify_spring_user';

function saveSession(data) {
  // data = { _id, name, email, role, token }
  localStorage.setItem(TOKEN_KEY, data.token);
  localStorage.setItem(USER_KEY, JSON.stringify({
    _id: data._id, name: data.name, email: data.email, role: data.role
  }));
}

function getToken() {
  return localStorage.getItem(TOKEN_KEY);
}

function getUser() {
  const raw = localStorage.getItem(USER_KEY);
  return raw ? JSON.parse(raw) : null;
}

function isLoggedIn() {
  return !!getToken();
}

function isAdmin() {
  const user = getUser();
  return !!user && user.role === 'admin';
}

function logout() {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(USER_KEY);
  window.location.href = '/login.html';
}

// Call at the top of any page that REQUIRES a logged-in user
function requireAuth() {
  if (!isLoggedIn()) {
    window.location.href = '/login.html';
  }
}

// Call at the top of any admin page
function requireAdmin() {
  if (!isLoggedIn() || !isAdmin()) {
    window.location.href = '/admin/login.html';
  }
}

// Updates the shared header (login/logout links, user name) on pages that have it
function renderAuthHeader() {
  const authArea = document.getElementById('auth-area');
  if (!authArea) return;

  const user = getUser();
  if (user) {
    authArea.innerHTML = `
      <span class="nav-user">Hi, ${escapeHtml(user.name.split(' ')[0])}</span>
      <a href="/account.html" class="nav-link">Account</a>
      <a href="/orders.html" class="nav-link">My Orders</a>
      <button id="logout-btn" class="nav-link nav-link-btn">Logout</button>
    `;
    document.getElementById('logout-btn').addEventListener('click', logout);
  } else {
    authArea.innerHTML = `
      <a href="/login.html" class="nav-link">Login</a>
      <a href="/register.html" class="nav-link">Register</a>
    `;
  }
}
