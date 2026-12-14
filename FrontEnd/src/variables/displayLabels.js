const displayLabels = {
  OCCUPIED: 'Đang có người ở',
  VACANT: 'Đang trống',
  RENT: 'Đang cho thuê',
  PENHOUSE: 'Căn hộ áp mái',
  STANDARD: 'Căn hộ tiêu chuẩn',
  KIOT: 'Ki-ốt',
  PAID: 'Đã thanh toán',
  UNPAID: 'Chưa thanh toán',
  PENDING: 'Đang chờ xử lý',
  IN_PROGRESS: 'Đang xử lý',
  OVERDUE: 'Quá hạn',
  FIXED_COST: 'Phí quản lý',
  SERVICE_COST: 'Phí dịch vụ',
  CONTRIBUTION: 'Đóng góp',
  ELECTRICITY: 'Tiền điện',
  WATER: 'Tiền nước',
  INTERNET: 'Internet',
  PARKING: 'Phí gửi xe',
  OTHER: 'Khác',
  THUONGTRU: 'Thường trú',
  TAMTRU: 'Tạm trú',
  TAMVANG: 'Tạm vắng',
  ADMIN: 'Quản trị',
  USER: 'Cư dân',
  ROLE_ADMIN: 'Quản trị',
  ROLE_USER: 'Cư dân',
  male: 'Nam',
  female: 'Nữ',
};

export function displayLabel(value) {
  return Object.hasOwn(displayLabels, value) ? displayLabels[value] : (value ?? '—');
}

const moneyFormat = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND', maximumFractionDigits: 0 });

/** 390000 -> "390.000 ₫"; giá trị rỗng -> "—". */
export function formatMoney(value) {
  if (value === null || value === undefined || value === '') return '—';
  const number = Number(value);
  return Number.isFinite(number) ? moneyFormat.format(number) : String(value);
}

/**
 * "2026-12-24" -> "24/12/2026"; "2026-12-14T14:12:54.9" -> "14/12/2026 14:12".
 * Tách chuỗi thay vì new Date() để ngày không bị lệch theo múi giờ của trình duyệt.
 */
export function formatDate(value) {
  if (!value) return '—';
  const match = String(value).match(/^(\d{4})-(\d{2})-(\d{2})(?:[T ](\d{2}):(\d{2}))?/);
  if (!match) return String(value);
  const [, year, month, day, hour, minute] = match;
  return hour ? `${day}/${month}/${year} ${hour}:${minute}` : `${day}/${month}/${year}`;
}
