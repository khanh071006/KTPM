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
