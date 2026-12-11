import api from './apiConfig';

export async function listFees(params = {}) {
  const { data } = await api.get('/admin/fees', { params });
  return data;
}

export async function createFee(fee) {
  const { data } = await api.post('/admin/fees', fee);
  return data;
}

export async function updateFee(id, fee) {
  const { data } = await api.put(`/admin/fees/${id}`, fee);
  return data;
}

export async function deleteFee(id) {
  await api.delete(`/admin/fees/${id}`);
}

export async function generateFeeBills(id, period) {
  const { data } = await api.post(`/admin/fees/${id}/bills`, period ? { period } : undefined);
  return data;
}
