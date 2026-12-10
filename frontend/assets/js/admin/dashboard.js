document.addEventListener('DOMContentLoaded', async () => {
  requireAdmin();
  const user = getUser();
  document.getElementById('admin-name').textContent = user ? user.name : '';

  document.getElementById('admin-logout').addEventListener('click', logout);

  try {
    const [productsData, orders, returns] = await Promise.all([
      apiFetch('/products?limit=1'),
      apiFetch('/orders', { auth: true }),
      apiFetch('/returns?status=pending', { auth: true })
    ]);

    const orderValue = orders.reduce((sum, o) => sum + o.totalPrice, 0);

    const statCards = document.querySelectorAll('.stat-card .value');
    statCards[0].textContent = productsData.total;
    statCards[1].textContent = orders.length;
    statCards[2].textContent = returns.length;
    statCards[3].textContent = `$${orderValue.toFixed(2)}`;

    const recent = orders.slice(0, 8);
    document.getElementById('recent-orders').innerHTML = recent.length ? `
      <table class="admin-table">
        <thead><tr><th>Order</th><th>Customer</th><th>Total</th><th>Status</th><th>Date</th></tr></thead>
        <tbody>
          ${recent.map(o => `
            <tr>
              <td>#${o._id.slice(-8).toUpperCase()}</td>
              <td>${escapeHtml(o.user ? o.user.name : 'N/A')}</td>
              <td>$${o.totalPrice.toFixed(2)}</td>
              <td><span class="badge badge-${o.status}">${o.status}</span></td>
              <td>${new Date(o.createdAt).toLocaleDateString()}</td>
            </tr>
          `).join('')}
        </tbody>
      </table>
    ` : '<p class="empty-state">No orders yet.</p>';

  } catch (err) {
    document.getElementById('recent-orders').innerHTML = `<p class="empty-state">Error loading dashboard: ${escapeHtml(err.message)}</p>`;
  }
});
