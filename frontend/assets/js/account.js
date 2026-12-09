document.addEventListener('DOMContentLoaded', async () => {
  if (!isLoggedIn()) {
    requireAuth();
    return;
  }
  renderAuthHeader();
  const status = document.getElementById('account-status');
  const profileForm = document.getElementById('profile-form');
  const addressForm = document.getElementById('address-form');
  const addressList = document.getElementById('address-list');
  const addressTitle = document.getElementById('address-title');
  let addressId = null;

  function resetAddress() {
    addressId = null;
    addressTitle.textContent = 'Add an address';
    addressForm.reset();
  }

  async function loadAddresses() {
    const entries = await apiFetch('/addresses', { auth: true });
    addressList.replaceChildren();
    if (!entries.length) addressList.textContent = 'No saved addresses yet.';
    for (const entry of entries) {
      const row = document.createElement('div');
      row.className = 'form-group';
      const description = document.createElement('p');
      const address = entry.address;
      description.textContent = `${address.fullName} · ${address.line1}, ${address.city}`;
      const edit = document.createElement('button');
      edit.type = 'button';
      edit.className = 'btn btn-outline btn-sm';
      edit.textContent = 'Edit';
      edit.addEventListener('click', () => {
        addressId = entry.id;
        addressTitle.textContent = 'Edit address';
        for (const [field, value] of Object.entries(address)) {
          addressForm.elements.namedItem(field).value = value ?? '';
        }
        addressForm.elements.namedItem('fullName').focus();
      });
      const remove = document.createElement('button');
      remove.type = 'button';
      remove.className = 'btn btn-outline btn-sm';
      remove.textContent = 'Remove';
      remove.addEventListener('click', async () => {
        if (!confirm('Remove this saved address?')) return;
        remove.disabled = true;
        try {
          await apiFetch(`/addresses/${entry.id}`, { method: 'DELETE', auth: true });
          if (addressId === entry.id) resetAddress();
          await loadAddresses();
          status.textContent = 'Address removed.';
        } catch (error) {
          status.textContent = error.message;
          remove.disabled = false;
        }
      });
      row.append(description, edit, ' ', remove);
      addressList.append(row);
    }
    addressForm.hidden = false;
  }

  profileForm.addEventListener('submit', async event => {
    event.preventDefault();
    const button = profileForm.querySelector('button');
    button.disabled = true;
    try {
      const profile = await apiFetch('/auth/me', {
        method: 'PUT', auth: true, body: { name: profileForm.elements.name.value },
      });
      saveSession({ ...profile, token: getToken() });
      renderAuthHeader();
      status.textContent = 'Name saved.';
    } catch (error) {
      status.textContent = error.message;
    } finally {
      button.disabled = false;
    }
  });

  addressForm.addEventListener('submit', async event => {
    event.preventDefault();
    const button = addressForm.querySelector('button[type="submit"], button:not([type])');
    button.disabled = true;
    try {
      await apiFetch(addressId ? `/addresses/${addressId}` : '/addresses', {
        method: addressId ? 'PUT' : 'POST', auth: true,
        body: Object.fromEntries(new FormData(addressForm)),
      });
      resetAddress();
      await loadAddresses();
      status.textContent = 'Address saved.';
    } catch (error) {
      status.textContent = error.message;
    } finally {
      button.disabled = false;
    }
  });
  document.getElementById('reset-address').addEventListener('click', resetAddress);

  const profile = apiFetch('/auth/me', { auth: true }).then(user => {
    profileForm.elements.name.value = user.name;
    profileForm.elements.email.value = user.email;
    profileForm.querySelector('button').disabled = false;
  });
  try {
    await Promise.all([profile, loadAddresses()]);
  } catch (error) {
    status.textContent = error.message;
    addressList.querySelector('.loading')?.remove();
  }
});
