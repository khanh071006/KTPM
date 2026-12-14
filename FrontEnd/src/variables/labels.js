// Nhãn tiếng Việt cho các giá trị enum backend trả về
export const APARTMENT_STATUS = { OCCUPIED: 'Đang ở', RENT: 'Cho thuê', VACANT: 'Trống' };
export const APARTMENT_TYPE = { KIOT: 'Ki-ốt', STANDARD: 'Tiêu chuẩn', PENHOUSE: 'Áp mái' };
export const RESIDENT_STATUS = { THUONGTRU: 'Thường trú', TAMTRU: 'Tạm trú', TAMVANG: 'Tạm vắng' };
export const CHANGE_TYPE = {
  MOVE_IN: 'Chuyển đến',
  MOVE_OUT: 'Chuyển đi',
  TEMPORARY_RESIDENCE: 'Tạm trú',
  TEMPORARY_ABSENCE: 'Tạm vắng',
};
export const BILL_STATUS = {
  PAID: { label: 'Đã nộp', color: 'green' },
  PENDING: { label: 'Chờ xác nhận', color: 'yellow' },
  UNPAID: { label: 'Chưa nộp', color: 'orange' },
};

export const money = (v) => new Intl.NumberFormat('vi-VN').format(Math.round(v || 0)) + ' đ';
export const date = (v) => (v ? new Date(v).toLocaleDateString('vi-VN') : '—');
export const label = (map, v) => (v && map[v]) || v || '—';

export const FEEDBACK_CATEGORY = {
  REPAIR: 'Sửa chữa, hỏng hóc',
  COMPLAINT: 'Khiếu nại',
  SUGGESTION: 'Góp ý',
  FEE: 'Thắc mắc về phí',
  OTHER: 'Khác',
};
export const FEEDBACK_STATUS = {
  NEW: { label: 'Mới', color: 'blue' },
  IN_PROGRESS: { label: 'Đang xử lý', color: 'yellow' },
  RESOLVED: { label: 'Đã xử lý', color: 'green' },
  REJECTED: { label: 'Từ chối', color: 'red' },
};
