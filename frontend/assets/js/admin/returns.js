const NEXT_RETURN_STATUS = { pending: ['approved', 'rejected'], approved: ['refunded'] };

async function loadReturns(statusFilter = '') {
  const container = document.getElementById('returns-table');
  container.innerHTML = '<p class="loading">Loading...</p>';

  try {
    const query = statusFilter ? `?status=${statusFilter}` : '';
    const returns = await apiFetch(`/returns${query}`, { auth: true });

    if (returns.length === 0) {
      container.innerHTML = '<p class="empty-state">No return requests found.</p>';
      return;
    }

    container.innerHTML = `
      <table class="admin-table">
        <thead><tr><th>Order</th><th>Customer</th><th>Reason</th><th>Comment</th><th>Requested</th><th>Status</th></tr></thead>
        <tbody>
          ${returns.map(r => `
            <tr>
              <td>#${r.order ? r.order._id.slice(-8).toUpperCase() : 'N/A'}</td>
              <td>${r.user ? `${escapeHtml(r.user.name)}<br><span style="color:var(--text-muted);font-size:0.78rem;">${escapeHtml(r.user.email)}</span>` : 'N/A'}</td>
              <td>${escapeHtml(r.reason)}</td>
              <td>${escapeHtml(r.comment || '—')}</td>
              <td>${new Date(r.createdAt).toLocaleDateString()}</td>
              <td>
                <select data-return-id="${r._id}" class="return-status-select">
                  ${[r.status, ...(NEXT_RETURN_STATUS[r.status] || [])].map(s => `<option value="${s}" ${s === r.status ? 'selected' : ''}>${s}</option>`).join('')}
                </select>
              </td>
            </tr>
          `).join('')}
        </tbody>
      </table>
    `;

    container.querySelectorAll('.return-status-select').forEach(select => {
      select.addEventListener('change', async () => {
        try {
          await apiFetch(`/returns/${select.dataset.returnId}`, {
            method: 'PUT',
            auth: true,
            body: { status: select.value }
          });
          await loadReturns(document.getElementById("status-filter").value);
        } catch (err) {
          alert(err.message);
          loadReturns(document.getElementById('status-filter').value);
        }
      });
    });

  } catch (err) {
    container.innerHTML = `<p class="empty-state">Error loading returns: ${escapeHtml(err.message)}</p>`;
  }
}

document.addEventListener('DOMContentLoaded', () => {
  requireAdmin();
  document.getElementById('admin-logout').addEventListener('click', logout);

  loadReturns();

  document.getElementById('status-filter').addEventListener('change', (e) => {
    loadReturns(e.target.value);
  });
});
