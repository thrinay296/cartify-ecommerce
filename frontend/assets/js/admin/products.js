let allCategories = [];
let productPage = 1;

async function loadCategories() {
  allCategories = await apiFetch('/categories');

  const chips = document.getElementById('category-chips');
  chips.innerHTML = allCategories.map(c => `
    <span class="badge badge-processing" style="cursor:pointer;" data-del-cat="${c._id}">${escapeHtml(c.name)} ✕</span>
  `).join('') || '<span style="color:var(--text-muted);font-size:0.85rem;">No categories yet.</span>';

  chips.querySelectorAll('[data-del-cat]').forEach(chip => {
    chip.addEventListener('click', async () => {
      if (!confirm('Delete this category? Products must be moved to another category first.')) return;
      try {
        await apiFetch(`/categories/${chip.dataset.delCat}`, { method: 'DELETE', auth: true });
        loadCategories();
      } catch (err) {
        alert(err.message);
      }
    });
  });

  const select = document.getElementById('p-category');
  select.innerHTML = allCategories.map(c => `<option value="${c._id}">${escapeHtml(c.name)}</option>`).join('');
}

async function loadProducts() {
  const container = document.getElementById('products-table');
  try {
    const data = await apiFetch('/admin/products?limit=25&page=' + productPage, { auth: true });

    if (data.products.length === 0) {
      container.innerHTML = '<p class="empty-state">No products yet. Add your first one above.</p>';
      return;
    }

    container.innerHTML = `
      <table class="admin-table">
        <thead><tr><th>Name</th><th>Category</th><th>Price</th><th>Stock</th><th>Rating</th><th>Actions</th></tr></thead>
        <tbody>
          ${data.products.map(p => `
            <tr>
              <td>${escapeHtml(p.name)}</td>
              <td>${escapeHtml(p.category ? p.category.name : '—')}</td>
              <td>$${p.price.toFixed(2)}</td>
              <td>${p.stock}</td>
              <td>${p.rating.toFixed(1)} ★ (${p.numReviews})</td>
              <td>
                <button class="btn btn-outline btn-sm" data-edit="${p._id}">Edit</button>
                <button class="btn btn-danger btn-sm" data-delete="${p._id}" ${p.isActive ? "" : "disabled"}>${p.isActive ? "Deactivate" : "Inactive"}</button>
              </td>
            </tr>
          `).join('')}
        </tbody>
      </table>
    `;

    container.querySelectorAll('[data-edit]').forEach(btn => {
      btn.addEventListener('click', () => {
        const product = data.products.find(p => p._id === btn.dataset.edit);
        openForm(product);
      });
    });

    container.querySelectorAll('[data-delete]').forEach(btn => {
      btn.addEventListener('click', async () => {
        if (!confirm('Deactivate this product?')) return;
        try {
          await apiFetch(`/products/${btn.dataset.delete}`, { method: 'DELETE', auth: true });
          loadProducts();
        } catch (err) {
          alert(err.message);
        }
      });
    });

  } catch (err) {
    container.innerHTML = `<p class="empty-state">Error loading products: ${escapeHtml(err.message)}</p>`;
  }
}

function openForm(product = null) {
  document.getElementById('product-form-panel').style.display = 'block';
  document.getElementById('form-title').textContent = product ? 'Edit Product' : 'New Product';
  document.getElementById('product-form-alert').innerHTML = '';
  document.getElementById('product-id').value = product ? product._id : '';
  document.getElementById('p-name').value = product ? product.name : '';
  document.getElementById('p-description').value = product ? product.description : '';
  document.getElementById('p-price').value = product ? product.price : '';
  document.getElementById('p-compare').value = product && product.compareAtPrice ? product.compareAtPrice : '';
  document.getElementById('p-stock').value = product ? product.stock : '';
  document.getElementById('p-image').value = product && product.images[0] ? product.images[0] : '';
  document.getElementById('p-active').checked = product ? product.isActive : true;
  document.getElementById('p-featured').checked = product ? product.isFeatured : false;
  document.getElementById('p-category').value = product && product.category ? product.category._id : (allCategories[0] ? allCategories[0]._id : '');
  window.scrollTo({ top: 0, behavior: 'smooth' });
}

function closeForm() {
  document.getElementById('product-form-panel').style.display = 'none';
  document.getElementById('product-form').reset();
}

document.addEventListener('DOMContentLoaded', async () => {
  requireAdmin();
  document.getElementById('admin-logout').addEventListener('click', logout);

  document.getElementById('admin-product-prev').addEventListener('click', () => {
    productPage--;
    loadProducts();
  });
  document.getElementById('admin-product-next').addEventListener('click', () => {
    productPage++;
    loadProducts();
  });
  await loadCategories();
  await loadProducts();

  document.getElementById('new-product-btn').addEventListener('click', () => openForm(null));
  document.getElementById('cancel-form-btn').addEventListener('click', closeForm);

  document.getElementById('add-category-btn').addEventListener('click', async () => {
    const name = document.getElementById('new-category-name').value.trim();
    if (!name) return;
    try {
      await apiFetch('/categories', { method: 'POST', auth: true, body: { name } });
      document.getElementById('new-category-name').value = '';
      loadCategories();
    } catch (err) {
      alert(err.message);
    }
  });

  document.getElementById('product-form').addEventListener('submit', async (e) => {
    e.preventDefault();
    const alertBox = document.getElementById('product-form-alert');
    alertBox.innerHTML = '';

    const id = document.getElementById('product-id').value;
    const payload = {
      name: document.getElementById('p-name').value,
      description: document.getElementById('p-description').value,
      price: Number(document.getElementById('p-price').value),
      compareAtPrice: document.getElementById('p-compare').value ? Number(document.getElementById('p-compare').value) : null,
      category: document.getElementById('p-category').value,
      stock: Number(document.getElementById('p-stock').value),
      images: document.getElementById('p-image').value ? [document.getElementById('p-image').value] : [],
      isActive: document.getElementById('p-active').checked,
      isFeatured: document.getElementById('p-featured').checked
    };

    try {
      if (id) {
        await apiFetch(`/products/${id}`, { method: 'PUT', auth: true, body: payload });
      } else {
        await apiFetch('/products', { method: 'POST', auth: true, body: payload });
      }
      closeForm();
      loadProducts();
    } catch (err) {
      alertBox.innerHTML = `<div class="alert alert-error">${escapeHtml(err.message)}</div>`;
    }
  });
});
