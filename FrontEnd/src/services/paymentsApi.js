import api from './apiConfig';

export async function listPaymentApartments() {
  const { data } = await api.get('/apartments/list');
  return data;
}

export async function listUnpaidBills(feeId, apartmentNumber) {
  const { data } = await api.get('/admin/payments/unpaid-bills', {
    params: { feeId, apartmentNumber },
  });
  return data;
}

export async function recordPayment(payment) {
  const { data } = await api.post('/admin/payments', payment);
  return data;
}

export async function getBillIssuedDate(billId) {
  const { data } = await api.get('/admin/bills/' + billId);
  const date = data.createdAt?.slice(0, 10);
  if (!date) throw new Error('Bill issue date is missing.');
  return date;
}

export async function getApartmentPaymentHistory(apartmentNumber, signal) {
  const encodedNumber = encodeURIComponent(apartmentNumber);
  const { data } = await api.get('/admin/apartments/' + encodedNumber + '/payment-history', { signal });
  return data;
}
