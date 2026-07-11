const STATUS_OPTIONS = ['pending', 'processing', 'shipped', 'delivered', 'cancelled'];

async function loadAllOrders() {
  const container = document.getElementById('orders-table');
  try {
    const orders = await apiFetch('/orders', { auth: true });

    if (orders.length === 0) {
      container.innerHTML = '<p class="empty-state">No orders yet.</p>';
      return;
    }

    container.innerHTML = `
      <table class="admin-table">
        <thead><tr><th>Order</th><th>Customer</th><th>Items</th><th>Total</th><th>Payment</th><th>Status</th><th>Date</th></tr></thead>
        <tbody>
          ${orders.map(o => `
            <tr>
              <td>#${o._id.slice(-8).toUpperCase()}</td>
              <td>${o.user ? `${o.user.name}<br><span style="color:var(--text-muted);font-size:0.78rem;">${o.user.email}</span>` : 'N/A'}</td>
              <td>${o.order_items.length} item(s)</td>
              <td>$${o.totalPrice.toFixed(2)}</td>
              <td>${o.payment.method.toUpperCase()}</td>
              <td>
                <select data-order-id="${o._id}" class="status-select">
                  ${STATUS_OPTIONS.map(s => `<option value="${s}" ${s === o.status ? 'selected' : ''}>${s}</option>`).join('')}
                </select>
              </td>
              <td>${new Date(o.createdAt).toLocaleDateString()}</td>
            </tr>
          `).join('')}
        </tbody>
      </table>
    `;

    container.querySelectorAll('.status-select').forEach(select => {
      select.addEventListener('change', async () => {
        try {
          await apiFetch(`/orders/${select.dataset.orderId}/status`, {
            method: 'PUT',
            auth: true,
            body: { status: select.value, note: `Status updated to ${select.value}` }
          });
        } catch (err) {
          alert(err.message);
          loadAllOrders();
        }
      });
    });

  } catch (err) {
    container.innerHTML = `<p class="empty-state">Error loading orders: ${err.message}</p>`;
  }
}

document.addEventListener('DOMContentLoaded', () => {
  requireAdmin();
  document.getElementById('admin-logout').addEventListener('click', logout);
  loadAllOrders();
});
