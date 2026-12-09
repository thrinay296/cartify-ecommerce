/**
 * checkout.js — powers checkout.html: requires login, shows order summary
 * from localStorage cart, applies coupon, places the order via the API.
 */

let checkoutKey;
let checkoutFingerprint;
let appliedDiscount = 0;
let appliedCouponCode = null;

function renderSummary() {
  const items = getCartItems();
  const list = document.getElementById('checkout-items');

  list.innerHTML = items.map(i => `
    <div class="order-item-row">
      <span>${escapeHtml(i.name)} × ${i.quantity}</span>
      <span>$${(i.price * i.quantity).toFixed(2)}</span>
    </div>
  `).join('');

  const subtotal = getCartSubtotal();
  const shipping = subtotal >= 55 ? 0 : 5.99;
  const total = Math.max(0, subtotal - appliedDiscount + shipping);

  document.getElementById('sum-subtotal').textContent = `$${subtotal.toFixed(2)}`;
  document.getElementById('sum-discount').textContent = `-$${appliedDiscount.toFixed(2)}`;
  document.getElementById('sum-shipping').textContent = shipping === 0 ? 'FREE' : `$${shipping.toFixed(2)}`;
  document.getElementById('sum-total').textContent = `$${total.toFixed(2)}`;
}

document.addEventListener('DOMContentLoaded', () => {
  requireAuth();
  renderAuthHeader();
  loadSavedAddresses();
  updateCartBadge();

  if (getCartItems().length === 0) {
    document.getElementById('checkout-alert').innerHTML =
      '<div class="alert alert-error">Your cart is empty. <a href="/index.html">Go shopping</a>.</div>';
    document.getElementById('place-order-btn').disabled = true;
  }

  renderSummary();
  apiFetch('/payments/options').then(({ online }) => {
    if (!online) return;
    document.querySelectorAll('#paymentMethod option:not([value="cod"])').forEach(option => { option.disabled = false; });
  }).catch(() => { /* COD stays available when configuration is unreachable. */ });

  document.getElementById('apply-coupon-btn').addEventListener('click', async () => {
    const code = document.getElementById('couponCode').value.trim();
    const msg = document.getElementById('coupon-msg');
    if (!code) return;

    try {
      const result = await apiFetch('/coupons/validate', {
        method: 'POST',
        auth: true,
        body: { code, orderTotal: Number(getCartSubtotal().toFixed(2)) }
      });
      appliedDiscount = result.discountAmount;
      appliedCouponCode = result.code;
      msg.innerHTML = `<span style="color:var(--success);">Coupon applied: -$${appliedDiscount.toFixed(2)}</span>`;
      renderSummary();
    } catch (err) {
      appliedDiscount = 0;
      appliedCouponCode = null;
      msg.innerHTML = `<span style="color:var(--danger);">${escapeHtml(err.message)}</span>`;
      renderSummary();
    }
  });

  document.getElementById('place-order-btn').addEventListener('click', async () => {
    const alertBox = document.getElementById('checkout-alert');
    alertBox.innerHTML = '';

    const requiredFields = ['fullName', 'phone', 'line1', 'city', 'state', 'postalCode', 'country'];
    for (const field of requiredFields) {
      if (!document.getElementById(field).value.trim()) {
        alertBox.innerHTML = '<div class="alert alert-error">Please fill in all required shipping fields.</div>';
        document.getElementById(field).focus();
        return;
      }
    }

    const shippingAddress = {
      fullName: document.getElementById('fullName').value,
      phone: document.getElementById('phone').value,
      line1: document.getElementById('line1').value,
      line2: document.getElementById('line2').value,
      city: document.getElementById('city').value,
      state: document.getElementById('state').value,
      postalCode: document.getElementById('postalCode').value,
      country: document.getElementById('country').value
    };

    const items = getCartItems().map(i => ({ product: i.productId, quantity: i.quantity }));

    const btn = document.getElementById('place-order-btn');
    btn.disabled = true;
    btn.textContent = 'Placing order...';

    try {
      const body = { items, shippingAddress, paymentMethod: document.getElementById('paymentMethod').value,
        couponCode: appliedCouponCode };
      const fingerprint = JSON.stringify(body);
      if (checkoutFingerprint !== fingerprint) {
        checkoutKey = crypto.randomUUID();
        checkoutFingerprint = fingerprint;
      }
      const order = await apiFetch('/orders', {
        method: 'POST',
        auth: true,
        headers: { 'Idempotency-Key': checkoutKey },
        body
      });
      clearCartLocal();
      window.location.href = `/orders.html?placed=${order._id}`;
    } catch (err) {
      alertBox.innerHTML = `<div class="alert alert-error">${escapeHtml(err.message)}</div>`;
      btn.disabled = false;
      btn.textContent = 'Place Order';
    }
  });
});

async function loadSavedAddresses() {
  if (!isLoggedIn()) return;
  const select = document.getElementById('saved-address');
  try {
    const entries = await apiFetch('/addresses', { auth: true });
    if (!entries.length) return;
    for (const { id, address } of entries) {
      select.add(new Option(`${address.fullName} · ${address.line1}, ${address.city}`, id));
    }
    select.addEventListener('change', () => {
      const entry = entries.find(item => item.id === select.value);
      if (!entry) return;
      for (const [field, value] of Object.entries(entry.address)) {
        document.getElementById(field).value = value ?? '';
      }
    });
    document.getElementById('saved-address-group').hidden = false;
  } catch {
    // Checkout with a manually entered address remains available.
  }
}
