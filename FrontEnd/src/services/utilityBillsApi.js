import api from './apiConfig';

export async function getUtilityBills(period, signal) {
  const { data } = await api.get('/admin/utility-bills', { params: { period }, signal });
  return data;
}

export async function saveUtilityBills(period, items) {
  const { data } = await api.post('/admin/utility-bills', { period, items });
  return data;
}
