import api from './apiConfig';

export async function listVehicles(apartmentNumber, signal, keyword) {
  const { data } = await api.get('/admin/vehicles', {
    params: { apartmentNumber: apartmentNumber || undefined, keyword: keyword || undefined },
    signal,
  });
  return data;
}

export async function saveVehicle(vehicle, id) {
  const response = id == null
    ? await api.post('/admin/vehicles', vehicle)
    : await api.put('/admin/vehicles/' + id, vehicle);
  return response.data;
}

export async function deleteVehicle(id) {
  await api.delete('/admin/vehicles/' + id);
}

export async function getParkingStats(signal) {
  const { data } = await api.get('/admin/vehicles/stats', { signal });
  return data;
}

export async function listMyVehicles(signal) {
  const { data } = await api.get('/user/vehicles', { signal });
  return data;
}

export async function getParkingFee(signal) {
  const { data } = await api.get('/admin/vehicles/parking-fee', { signal });
  return data;
}

export async function generateParkingBills(period) {
  const { data } = await api.post('/admin/vehicles/parking-bills', { period });
  return data;
}
