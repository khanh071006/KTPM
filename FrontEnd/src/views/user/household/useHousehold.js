import { useCallback, useEffect, useState } from 'react';
import api from 'services/apiConfig';

/** Tải dữ liệu "Hộ của tôi" (GET /api/user/household) dùng chung cho trang chủ và trang hộ gia đình. */
export default function useHousehold() {
  const [data, setData] = useState(null);
  const [error, setError] = useState('');

  const load = useCallback(() => {
    setError('');
    api.get('/user/household')
      .then(({ data: body }) => setData(body))
      .catch(() => setError('Không tải được thông tin hộ gia đình.'));
  }, []);

  useEffect(load, [load]);
  return { data, error, reload: load };
}
