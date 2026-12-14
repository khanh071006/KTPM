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

export async function deactivateFee(id) {
  const { data: fee } = await api.get('/admin/fees/' + id);
  if (!fee.active) return fee;

  // PUT nhận toàn bộ FeeRequest, nên giữ lại các giá trị mới nhất.
  const { name, feeType, calculationMethod, unitPrice, cycle,
    dueDayOfMonth, startDate, endDate, description } = fee;
  return updateFee(id, {
    name, feeType, calculationMethod, unitPrice, cycle,
    dueDayOfMonth, startDate, endDate, description,
    active: false,
  });
}

export async function getFeeConfig() {
  const { data } = await api.get('/admin/fee-config');
  return data;
}

export async function updateFeeConfig(values) {
  const { data } = await api.put('/admin/fee-config', values);
  return data;
}

export async function generateFeeBills(id, period) {
  const { data } = await api.post(`/admin/fees/${id}/bills`, period ? { period } : undefined);
  return data;
}
