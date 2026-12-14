import api from './apiConfig';

export async function getStatistics(filters, signal) {
  const { data } = await api.get('/admin/statistics/overview', { params: filters, signal });
  return data;
}

export async function exportStatistics(filters) {
  const { data } = await api.get('/admin/statistics/export', { params: filters, responseType: 'blob' });
  return data;
}
