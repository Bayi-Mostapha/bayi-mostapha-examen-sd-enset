const JSON_HEADERS = { 'Content-Type': 'application/json' };

async function request(path, options = {}) {
  let response;
  try {
    response = await fetch(path, options);
  } catch (error) {
    throw new Error('Service injoignable. Vérifiez que la passerelle est démarrée.');
  }

  if (response.status === 204) {
    return null;
  }

  const text = await response.text();
  let data = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch (error) {
      data = null;
    }
  }

  if (!response.ok) {
    const message = (data && data.message) || `Erreur HTTP ${response.status}`;
    throw new Error(message);
  }
  return data;
}

const body = (payload) => ({
  method: 'POST',
  headers: JSON_HEADERS,
  body: JSON.stringify(payload),
});

export const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));

/** The read model is eventually consistent: give it a moment, then refetch. */
export async function refetchSoon(load) {
  await sleep(300);
  try {
    await load();
  } catch (error) {
    await sleep(500);
    await load();
  }
}

export const api = {
  listBeneficiaries: () => request('/api/beneficiaries'),
  createBeneficiary: (beneficiary) => request('/api/beneficiaries', body(beneficiary)),
  updateBeneficiary: (id, beneficiary) =>
    request(`/api/beneficiaries/${id}`, { ...body(beneficiary), method: 'PUT' }),
  deleteBeneficiary: (id) => request(`/api/beneficiaries/${id}`, { method: 'DELETE' }),

  listTransfers: (status) =>
    request(`/api/transfers${status ? `?status=${encodeURIComponent(status)}` : ''}`),
  createTransfer: (transfer) => request('/api/transfers', body(transfer)),
  executeTransfer: (id) => request(`/api/transfers/${id}/execute`, { method: 'POST' }),
  rejectTransfer: (id, reason) => request(`/api/transfers/${id}/reject`, body({ reason })),
  cancelTransfer: (id) => request(`/api/transfers/${id}/cancel`, { method: 'POST' }),

  chat: (message, conversationId) => request('/api/chat', body({ message, conversationId })),
  chatTools: () => request('/api/chat/tools'),
};
