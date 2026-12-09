/**
 * cart.js — cart lives entirely in localStorage so it survives reloads
 * without needing a login. Included on every page AFTER api.js + auth.js.
 */

const CART_KEY = 'cartify_spring_cart'; // array of { productId, name, price, image, quantity, stock }
const MAX_LINE_QUANTITY = 1000; // Matches the server's order-line limit.

function getCartItems() {
  const raw = localStorage.getItem(CART_KEY);
  return raw ? JSON.parse(raw) : [];
}

function saveCartItems(items) {
  localStorage.setItem(CART_KEY, JSON.stringify(items));
  updateCartBadge();
}

function addToCart(product, quantity = 1) {
  const limit = Math.min(product.stock, MAX_LINE_QUANTITY);
  if (limit < 1 || !Number.isInteger(quantity) || quantity < 1) return;
  const items = getCartItems();
  const existing = items.find(i => i.productId === product._id);

  if (existing) {
    existing.quantity = Math.min(existing.quantity + quantity, limit);
    existing.stock = product.stock;
  } else {
    items.push({
      productId: product._id,
      name: product.name,
      price: product.price,
      image: (product.images && product.images[0]) || '',
      quantity: Math.min(quantity, limit),
      stock: product.stock
    });
  }
  saveCartItems(items);
}

function updateCartQuantity(productId, quantity) {
  if (!Number.isFinite(quantity)) return;
  const items = getCartItems();
  const item = items.find(i => i.productId === productId);
  if (!item) return;
  const limit = Math.max(1, Math.min(item.stock, MAX_LINE_QUANTITY));
  item.quantity = Math.min(limit, Math.max(1, Math.trunc(quantity)));
  saveCartItems(items);
}

function removeFromCart(productId) {
  const items = getCartItems().filter(i => i.productId !== productId);
  saveCartItems(items);
}

function clearCartLocal() {
  localStorage.removeItem(CART_KEY);
  updateCartBadge();
}

function getCartCount() {
  return getCartItems().reduce((sum, i) => sum + i.quantity, 0);
}

function getCartSubtotal() {
  return getCartItems().reduce((sum, i) => sum + (i.price * i.quantity), 0);
}

// Updates the little count bubble on the cart icon in the header, if present
function updateCartBadge() {
  const badge = document.getElementById('cart-count');
  if (badge) badge.textContent = getCartCount();
}
