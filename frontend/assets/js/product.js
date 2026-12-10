/**
 * product.js — powers product.html: reads ?id= from the URL, loads the
 * product + its reviews, wires up add-to-cart and the review form.
 */

function getProductIdFromUrl() {
  return new URLSearchParams(window.location.search).get('id');
}

function starString(rating) {
  const full = Math.round(rating);
  return '★'.repeat(full) + '☆'.repeat(5 - full);
}

async function loadProduct() {
  const container = document.getElementById('product-container');
  const productId = getProductIdFromUrl();

  if (!productId) {
    container.innerHTML = '<p class="empty-state">No product specified.</p>';
    return;
  }

  try {
    const product = await apiFetch(`/products/${productId}`);
    const img = (product.images && product.images[0]) || 'https://placehold.co/500x500?text=No+Image';

    const priceHtml = product.compareAtPrice && product.compareAtPrice > product.price
      ? `<span class="price-now" style="font-size:1.5rem;">$${product.price.toFixed(2)}</span> <span class="price-was">$${product.compareAtPrice.toFixed(2)}</span>`
      : `<span class="price-now" style="font-size:1.5rem;">$${product.price.toFixed(2)}</span>`;

    container.innerHTML = `
      <div style="display:grid;grid-template-columns:1fr 1fr;gap:40px;align-items:start;">
        <img src="${imageSrc(img, "https://placehold.co/300x300")}" style="border-radius:12px;width:100%;aspect-ratio:1/1;object-fit:cover;background:#eee;">
        <div>
          <div class="product-card-cat">${escapeHtml(product.category ? product.category.name : '')}</div>
          <h1 style="margin:8px 0;">${escapeHtml(product.name)}</h1>
          <div style="color:var(--accent);margin-bottom:10px;">${starString(product.rating)} <span style="color:var(--text-muted);font-size:0.85rem;">(${product.numReviews} reviews)</span></div>
          <div style="margin-bottom:16px;">${priceHtml}</div>
          <p style="color:var(--text-muted);margin-bottom:20px;">${escapeHtml(product.description || 'No description provided.')}</p>
          <p class="stock-tag ${product.stock <= 5 ? 'low' : ''}" style="margin-bottom:16px;">
            ${product.stock === 0 ? 'Out of stock' : `${product.stock} in stock`}
          </p>
          <div style="display:flex;gap:10px;align-items:center;">
            <div class="qty-control">
              <button type="button" id="qty-minus">-</button>
              <input type="number" id="qty-input" value="1" min="1" max="${product.stock}">
              <button type="button" id="qty-plus">+</button>
            </div>
            <button class="btn btn-primary" id="add-to-cart-btn" ${product.stock === 0 ? 'disabled' : ''}>Add to Cart</button>
          </div>
        </div>
      </div>
    `;

    document.getElementById('qty-minus').addEventListener('click', () => {
      const input = document.getElementById('qty-input');
      input.value = Math.max(1, Number(input.value) - 1);
    });
    document.getElementById('qty-plus').addEventListener('click', () => {
      const input = document.getElementById('qty-input');
      input.value = Math.min(product.stock, Number(input.value) + 1);
    });
    document.getElementById('add-to-cart-btn').addEventListener('click', () => {
      const qty = Number(document.getElementById('qty-input').value);
      addToCart(product, qty);
      const btn = document.getElementById('add-to-cart-btn');
      btn.textContent = 'Added ✓';
      setTimeout(() => { btn.textContent = 'Add to Cart'; }, 1200);
    });

    document.getElementById('reviews-section').style.display = 'block';
    loadReviews(productId);

    if (isLoggedIn()) {
      document.getElementById('review-form-panel').style.display = 'block';
    } else {
      document.getElementById('review-login-prompt').style.display = 'block';
    }

    document.getElementById('review-form').addEventListener('submit', async (e) => {
      e.preventDefault();
      const alertBox = document.getElementById('review-alert');
      alertBox.innerHTML = '';
      try {
        await apiFetch('/reviews', {
          method: 'POST',
          auth: true,
          body: {
            product: productId,
            rating: Number(document.getElementById('review-rating').value),
            comment: document.getElementById('review-comment').value
          }
        });
        alertBox.innerHTML = '<div class="alert alert-success">Thanks for your review!</div>';
        document.getElementById('review-comment').value = '';
        loadReviews(productId);
      } catch (err) {
        alertBox.innerHTML = `<div class="alert alert-error">${escapeHtml(err.message)}</div>`;
      }
    });

  } catch (err) {
    container.innerHTML = `<p class="empty-state">Could not load product: ${escapeHtml(err.message)}</p>`;
  }
}

async function loadReviews(productId) {
  const list = document.getElementById('review-list');
  try {
    const reviews = await apiFetch(`/reviews/product/${productId}`);
    if (reviews.length === 0) {
      list.innerHTML = '<p style="color:var(--text-muted);">No reviews yet — be the first!</p>';
      return;
    }
    list.innerHTML = reviews.map(r => `
      <div class="panel" style="margin-bottom:12px;">
        <div class="flex-between">
          <strong>${escapeHtml(r.userName)}</strong>
          <span style="color:var(--accent);">${starString(r.rating)}</span>
        </div>
        <p style="color:var(--text-muted);margin-top:6px;font-size:0.88rem;">${escapeHtml(r.comment || '')}</p>
      </div>
    `).join('');
  } catch (err) {
    list.innerHTML = `<p class="empty-state">Could not load reviews.</p>`;
  }
}

document.addEventListener('DOMContentLoaded', () => {
  renderAuthHeader();
  updateCartBadge();
  loadProduct();
});
