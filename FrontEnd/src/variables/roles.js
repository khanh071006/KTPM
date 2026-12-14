// Vai trò của tài khoản (khớp com.example.demo.security.Roles ở backend).
export const ROLES = {
  ADMIN: 'ROLE_ADMIN',
  MANAGER: 'ROLE_MANAGER',
  CASHIER: 'ROLE_CASHIER',
  PARKING: 'ROLE_PARKING',
  USER: 'ROLE_USER',
};

export const STAFF_ROLES = [ROLES.ADMIN, ROLES.MANAGER, ROLES.CASHIER, ROLES.PARKING];

export const ROLE_LABELS = {
  ADMIN: 'Quản trị hệ thống',
  MANAGER: 'Ban quản lý',
  CASHIER: 'Thu ngân',
  PARKING: 'Quản lý nhà xe',
  USER: 'Cư dân',
};

/** Vai trò trong token đang lưu, dạng ROLE_xxx; null nếu chưa đăng nhập hoặc token hỏng. */
export function getCurrentRole() {
  const token = localStorage.getItem('token');
  if (!token) return null;
  try {
    const payload = JSON.parse(atob(token.split('.')[1]));
    return payload.role || payload?.authorities?.[0]?.authority || null;
  } catch (e) {
    return null;
  }
}

export function isStaffRole(role) {
  return STAFF_ROLES.includes(role);
}

/** Trang mở đầu tiên sau khi đăng nhập, theo vai trò. */
export function homePathFor(role) {
  switch (role) {
    case ROLES.ADMIN:
      return '/admin/accounts-overview';
    case ROLES.MANAGER:
      return '/admin/data-tables';
    case ROLES.CASHIER:
      return '/admin/payments';
    case ROLES.PARKING:
      return '/admin/vehicles';
    case ROLES.USER:
      return '/user/profile';
    default:
      return '/auth/sign-in';
  }
}

/** Route không khai báo roles thì ai trong layout cũng thấy. */
export function canAccessRoute(route, role) {
  return !route.roles || route.roles.includes(role);
}

export function roleLabel(role) {
  if (!role) return '';
  const key = role.startsWith('ROLE_') ? role.slice(5) : role;
  return ROLE_LABELS[key] || role;
}
