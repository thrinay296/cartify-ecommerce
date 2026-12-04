const NEXT_ORDER_STATUS = { pending: ['processing', 'cancelled'], processing: ['shipped', 'cancelled'], shipped: ['delivered'] };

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
              <td>${o.user ? `${escapeHtml(o.user.name)}<br><span style="color:var(--text-muted);font-size:0.78rem;">${escapeHtml(o.user.email)}</span>` : 'N/A'}</td>
              <td>${o.order_items.length} item(s)</td>
              <td>$${o.totalPrice.toFixed(2)}</td>
              <td>${o.payment.method.toUpperCase()} (${o.payment.status})</td>
              <td>
                <select data-order-id="${o._id}" class="status-select">
                  ${[o.status, ...(NEXT_ORDER_STATUS[o.status] || [])].map(s => `<option value="${s}" ${s === o.status ? 'selected' : ''}>${s}</option>`).join('')}
                </select>
                ${o.status === 'cancelled' && o.payment.status === 'paid' && o.payment.transactionId
                  ? `<button class="btn btn-outline btn-sm" data-refund-order="${o._id}">Request full test refund</button>` : ''}
              </td>
              <td>${new Date(o.createdAt).toLocaleDateString()}</td>
            </tr>
          `).join('')}
        </tbody>
      </table>
    `;

    container.querySelectorAll('[data-refund-order]').forEach(button => {
      button.addEventListener('click', async () => {
        if (!confirm('Request a full Razorpay test refund for this order?')) return;
        button.disabled = true;
        try {
          await apiFetch('/payments/' + button.dataset.refundOrder + '/refund', { method: 'POST', auth: true });
          await loadAllOrders();
        } catch (error) {
          alert(error.message);
          button.disabled = false;
        }
      });
    });
    container.querySelectorAll('.status-select').forEach(select => {
      select.addEventListener('change', async () => {
        try {
          await apiFetch(`/orders/${select.dataset.orderId}/status`, {
            method: 'PUT',
            auth: true,
            body: { status: select.value, note: `Status updated to ${select.value}` }
          });
          await loadAllOrders();
        } catch (err) {
          alert(err.message);
          loadAllOrders();
        }
      });
    });

  } catch (err) {
    container.innerHTML = `<p class="empty-state">Error loading orders: ${escapeHtml(err.message)}</p>`;
  }
}

document.addEventListener('DOMContentLoaded', () => {
  requireAdmin();
  document.getElementById('admin-logout').addEventListener('click', logout);
  loadAllOrders();
});
