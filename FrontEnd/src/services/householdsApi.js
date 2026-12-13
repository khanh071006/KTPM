import api from './apiConfig';

export async function getHousehold(apartmentNumber, signal) {
  const { data } = await api.get('/admin/households/' + encodeURIComponent(apartmentNumber), { signal });
  return data;
}

export async function changeHouseholdHead(apartmentNumber, request) {
  const { data } = await api.put('/admin/households/' + encodeURIComponent(apartmentNumber) + '/head', request);
  return data;
}
