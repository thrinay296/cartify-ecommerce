/**
 * home.js — powers index.html: loads categories for the filter sidebar,
 * loads products with current filters, renders the grid, handles search.
 */

let currentPage = 1;
let latestRequest = 0;
let currentFilters = { category: '', search: '', minPrice: '', maxPrice: '', sort: '' };

function renderProductCard(product) {
  const img = (product.images && product.images[0]) || 'https://placehold.co/300x300?text=No+Image';
  const stockLabel = product.stock === 0
    ? '<span class="stock-tag low">Out of stock</span>'
    : product.stock <= 5
      ? `<span class="stock-tag low">Only ${product.stock} left</span>`
      : `<span class="stock-tag">${product.stock} in stock</span>`;

  const priceHtml = product.compareAtPrice && product.compareAtPrice > product.price
    ? `<span class="price-now">$${product.price.toFixed(2)}</span><span class="price-was">$${product.compareAtPrice.toFixed(2)}</span>`
    : `<span class="price-now">$${product.price.toFixed(2)}</span>`;

  return `
    <div class="product-card">
      <a href="/product.html?id=${product._id}">
        <img src="${imageSrc(img, "https://placehold.co/300x300")}" class="product-card-img" alt="${escapeHtml(product.name)}">
      </a>
      <div class="product-card-body">
        <div class="product-card-cat">${escapeHtml(product.category ? product.category.name : '')}</div>
        <a href="/product.html?id=${product._id}">
          <div class="product-card-title">${escapeHtml(product.name)}</div>
        </a>
        <div class="product-card-price">${priceHtml}</div>
        ${stockLabel}
        <button class="btn btn-primary btn-block mt-20" data-add-id="${product._id}" ${product.stock === 0 ? 'disabled' : ''}>
          ${product.stock === 0 ? 'Out of Stock' : 'Add to Cart'}
        </button>
      </div>
    </div>
  `;
}

async function loadCategories() {
  try {
    const categories = await apiFetch('/categories?withActiveProducts=true');
    const list = document.getElementById('category-list');
    categories.forEach(cat => {
      const label = document.createElement('label');
      label.innerHTML = `<input type="radio" name="category" value="${cat._id}"> ${escapeHtml(cat.name)}`;
      list.appendChild(label);
    });
  } catch (err) {
    console.error('Failed to load categories:', err.message);
  }
}

async function loadProducts() {
  const request = ++latestRequest;
  const grid = document.getElementById('product-grid');
  const pages = document.getElementById('catalog-pages');
  pages.hidden = true;
  grid.innerHTML = '<p class="loading">Loading products...</p>';

  const params = new URLSearchParams();
  if (currentFilters.category) params.set('category', currentFilters.category);
  if (currentFilters.search) params.set('search', currentFilters.search);
  if (currentFilters.minPrice) params.set('minPrice', currentFilters.minPrice);
  if (currentFilters.maxPrice) params.set('maxPrice', currentFilters.maxPrice);
  if (currentFilters.sort) params.set('sort', currentFilters.sort);
  params.set('limit', '24');
  params.set('page', String(currentPage));

  try {
    const data = await apiFetch(`/products?${params.toString()}`);
    if (request !== latestRequest) return;
    pages.hidden = data.pages <= 1;
    document.getElementById('previous-page').disabled = data.page <= 1;
    document.getElementById('next-page').disabled = data.page >= data.pages;
    document.getElementById('catalog-page-label').textContent = 'Page ' + data.page + ' of ' + data.pages;
    if (data.products.length === 0) {
      grid.innerHTML = '<p class="empty-state">No products match your filters. Try adjusting them.</p>';
      return;
    }
    grid.innerHTML = data.products.map(renderProductCard).join('');

    grid.querySelectorAll('[data-add-id]').forEach(btn => {
      btn.addEventListener('click', async () => {
        const product = data.products.find(p => p._id === btn.dataset.addId);
        addToCart(product, 1);
        btn.textContent = 'Added ✓';
        setTimeout(() => { btn.textContent = 'Add to Cart'; }, 1200);
      });
    });
  } catch (err) {
    if (request !== latestRequest) return;
    grid.innerHTML = `<p class="empty-state">Could not load products: ${escapeHtml(err.message)}</p>`;
  }
}

document.addEventListener('DOMContentLoaded', () => {
  renderAuthHeader();
  updateCartBadge();
  document.getElementById('previous-page').addEventListener('click', () => {
    currentPage--;
    loadProducts();
  });
  document.getElementById('next-page').addEventListener('click', () => {
    currentPage++;
    loadProducts();
  });
  loadCategories();
  loadProducts();

  document.getElementById('apply-filters').addEventListener('click', () => {
    const checked = document.querySelector('input[name="category"]:checked');
    currentFilters.category = checked ? checked.value : '';
    currentFilters.minPrice = document.getElementById('min-price').value;
    currentFilters.maxPrice = document.getElementById('max-price').value;
    currentFilters.sort = document.getElementById('sort-select').value;
    currentPage = 1;
    loadProducts();
  });

  document.getElementById('search-form').addEventListener('submit', (e) => {
    e.preventDefault();
    currentFilters.search = document.getElementById('search-input').value.trim();
    currentPage = 1;
    loadProducts();
  });
});
