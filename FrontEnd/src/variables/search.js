/** Đưa về chữ thường, bỏ dấu tiếng Việt: gõ "nguyen" vẫn tìm ra "Nguyễn". */
export function normalizeSearch(value) {
  return String(value ?? '')
    .toLocaleLowerCase('vi')
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/đ/g, 'd')
    .trim();
}

/**
 * Một dòng có khớp từ khoá không: so trên mọi giá trị của dòng (bỏ qua null),
 * không phân biệt hoa thường và dấu. Từ khoá toàn chữ số (như CCCD) được bỏ khoảng trắng.
 */
export function matchesSearch(item, term) {
  let keyword = normalizeSearch(term);
  if (!keyword) return true;
  if (/^[\d\s]+$/.test(keyword)) keyword = keyword.replace(/\s+/g, '');
  const matches = (value) =>
    value !== null && value !== undefined && normalizeSearch(value).includes(keyword);
  return Object.values(item).some((value) =>
    Array.isArray(value) ? value.some(matches) : matches(value),
  );
}
