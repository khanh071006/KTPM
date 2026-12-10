import { Alert, Box, Button, Flex, FormControl, FormLabel, HStack, Input, Select } from '@chakra-ui/react';
import { useEffect, useState } from 'react';
import { listFees } from '../../../services/feesApi';
import DeleteFeeDialog from './DeleteFeeDialog';
import FeeFormModal from './FeeFormModal';

const emptyFilters = { keyword: '', feeType: '' };
const feeTypeLabels = { MANDATORY: 'Bắt buộc', VOLUNTARY: 'Tự nguyện' };

function normalizeSearch(value) {
  return value.toLocaleLowerCase('vi').normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/đ/g, 'd');
}

export default function FeeList() {
  const [fees, setFees] = useState(null);
  const [error, setError] = useState('');
  const [form, setForm] = useState(null);
  const [feeToDelete, setFeeToDelete] = useState(null);
  const [notice, setNotice] = useState('');
  const [searchInput, setSearchInput] = useState('');
  const [filters, setFilters] = useState(emptyFilters);
  const [revision, setRevision] = useState(0);
  const hasFilters = Boolean(filters.keyword || filters.feeType);

  function applyFilters(event) {
    event.preventDefault();
    setFilters((previous) => ({ ...previous, keyword: searchInput.trim() }));
  }

  function changeFeeType(event) {
    setFilters({ keyword: searchInput.trim(), feeType: event.target.value });
  }

  function clearFilters() {
    setSearchInput('');
    setFilters(emptyFilters);
  }

  function openFeeForm(fee = null) {
    setNotice('');
    setForm({ fee });
  }

  function handleFeeSaved() {
    setNotice(form.fee ? 'Đã cập nhật khoản thu.' : 'Đã thêm khoản thu.');
    setForm(null);
    setRevision((previous) => previous + 1);
  }

  function handleFeeDeleted() {
    setNotice('Đã xóa khoản thu.');
    setFeeToDelete(null);
    setRevision((previous) => previous + 1);
  }

  useEffect(() => {
    let cancelled = false;
    const keyword = normalizeSearch(filters.keyword);
    setFees(null);
    setError('');

    listFees({
      keyword: filters.keyword || undefined,
      feeType: filters.feeType || undefined,
    })
      .then((data) => {
        if (cancelled) return;
        // API cũng tìm trong mô tả, còn ô này chỉ tìm theo tên.
        setFees(keyword ? data.filter((fee) => normalizeSearch(fee.name).includes(keyword)) : data);
      })
      .catch(() => {
        if (!cancelled) setError('Không tải được danh sách khoản thu.');
      });

    return () => {
      cancelled = true;
    };
  }, [filters, revision]);

  return (
    <Box as="section" pt={{ base: "130px", md: "80px" }}>
      <Flex justify="flex-end" mb={4}>
        <Button
          colorScheme="blue"
          isDisabled={fees === null}
          onClick={() => openFeeForm()}
        >
          Thêm khoản thu
        </Button>
      </Flex>
      <Flex as="form" role="search" onSubmit={applyFilters} gap={3} mb={4} wrap="wrap" align="end">
        <FormControl w={{ base: '100%', md: '260px' }}>
          <FormLabel htmlFor="fee-keyword">Tìm theo tên khoản thu</FormLabel>
          <Input id="fee-keyword" type="search" value={searchInput} onChange={(event) => setSearchInput(event.target.value)} />
        </FormControl>
        <FormControl w={{ base: '100%', md: '180px' }}>
          <FormLabel htmlFor="fee-type">Loại khoản thu</FormLabel>
          <Select id="fee-type" value={filters.feeType} onChange={changeFeeType}>
            <option value="">Tất cả</option>
            {Object.entries(feeTypeLabels).map(([value, label]) => (
              <option key={value} value={value}>{label}</option>
            ))}
          </Select>
        </FormControl>
        <Button type="submit" colorScheme="blue">Tìm kiếm</Button>
        {(hasFilters || searchInput) && (
          <Button type="button" variant="ghost" onClick={clearFilters}>Xóa bộ lọc</Button>
        )}
      </Flex>
      {notice && <Alert status="success" mb={4}>{notice}</Alert>}
      {form && (
        <FeeFormModal fee={form.fee} onClose={() => setForm(null)} onSaved={handleFeeSaved} />
      )}
      {feeToDelete && (
        <DeleteFeeDialog
          fee={feeToDelete}
          onClose={() => setFeeToDelete(null)}
          onDeleted={handleFeeDeleted}
        />
      )}
      {error ? (
        <p role="alert">{error}</p>
      ) : fees === null ? (
        <p role="status">Đang tải danh sách...</p>
      ) : fees.length === 0 ? (
        <p role="status">
          {hasFilters ? 'Không tìm thấy khoản thu phù hợp.' : 'Chưa có khoản thu.'}
        </p>
      ) : (
        <table>
          <thead>
            <tr>
              <th scope="col">Tên khoản thu</th>
              <th scope="col">Loại khoản thu</th>
              <th scope="col">Thao tác</th>
            </tr>
          </thead>
          <tbody>
            {fees.map((fee) => (
              <tr key={fee.id}>
                <td>{fee.name}</td>
                <td>{feeTypeLabels[fee.feeType] ?? fee.feeType}</td>
                <td>
                  <HStack spacing={1}>
                    <Button size="sm" variant="ghost" aria-label={`Sửa ${fee.name}`} onClick={() => openFeeForm(fee)}>
                      Sửa
                    </Button>
                    {!fee.systemFee && (
                      <Button
                        size="sm"
                        variant="ghost"
                        colorScheme="red"
                        aria-label={`Xóa ${fee.name}`}
                        onClick={() => {
                          setNotice('');
                          setFeeToDelete(fee);
                        }}
                      >
                        Xóa
                      </Button>
                    )}
                  </HStack>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </Box>
  );
}
