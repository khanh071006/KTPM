import { useEffect, useRef, useState } from 'react';
import {
  Alert, AlertIcon, Badge, Button, FormControl, FormErrorMessage, FormLabel, Heading,
  HStack, Input, Select, Stack, Table, TableContainer, Tbody, Td, Text, Th, Thead, Tr,
} from '@chakra-ui/react';
import Card from 'components/card/Card';
import { getUtilityBills, saveUtilityBills } from 'services/utilityBillsApi';

const columns = [
  { field: 'electricity', type: 'ELECTRICITY', label: 'Tiền điện' },
  { field: 'water', type: 'WATER', label: 'Tiền nước' },
  { field: 'internet', type: 'INTERNET', label: 'Internet' },
];
const maximumAmount = 100_000_000;
const money = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' });

function monthValue(date) {
  return date.getFullYear() + '-' + String(date.getMonth() + 1).padStart(2, '0');
}

function cellKey(apartmentNumber, field) {
  return apartmentNumber + ':' + field;
}

function getChanges(rows, drafts) {
  const items = [];
  const keys = [];
  const errors = {};

  for (const row of rows) {
    for (const column of columns) {
      const key = cellKey(row.apartmentNumber, column.field);
      const input = drafts[key]?.trim();
      const cell = row[column.field];
      if (!input || cell?.status === 'PAID' || cell?.status === 'PENDING') continue;
      const amount = Number(input);
      if (!/^\d+$/.test(input) || amount < 1 || amount > maximumAmount) {
        errors[key] = 'Nhập số nguyên từ 1 đến 100.000.000 ₫.';
      } else if (amount !== cell?.amount) {
        items.push({ apartmentNumber: row.apartmentNumber, type: column.type, amount });
        keys.push(key);
      }
    }
  }
  return { items, keys, errors };
}

function UtilityGrid({ rows, drafts, errors, disabled, onChange }) {
  return (
    <TableContainer className="bluemoon-table">
      <Table size="sm" aria-label="Bảng nhập tiền thu hộ">
        <Thead>
          <Tr>
            <Th scope="col">Căn hộ</Th>
            {columns.map(({ field, label }) => <Th key={field} scope="col">{label} (₫)</Th>)}
          </Tr>
        </Thead>
        <Tbody>
          {rows.map((row) => (
            <Tr key={row.apartmentNumber}>
              <Th scope="row">{row.apartmentNumber}</Th>
              {columns.map(({ field, label }) => {
                const cell = row[field];
                const key = cellKey(row.apartmentNumber, field);
                const original = String(cell?.amount ?? '');
                const paid = cell?.status === 'PAID';
                const pending = cell?.status === 'PENDING';
                return (
                  <Td key={field} minW="155px" verticalAlign="top">
                    <FormControl isInvalid={Boolean(errors[key])} isDisabled={disabled || paid || pending}>
                      <Input value={paid || pending ? original : drafts[key] ?? original} size="sm" inputMode="numeric"
                        aria-label={label + ' căn ' + row.apartmentNumber} placeholder="Chưa nhập"
                        onChange={(event) => onChange(key, event.target.value, original)}
                        onBlur={(event) => {
                          if (!event.target.value.trim()) onChange(key, original, original);
                        }} />
                      <FormErrorMessage whiteSpace="normal" maxW="245px">{errors[key]}</FormErrorMessage>
                      {cell && (
                        <Badge display="block" w="fit-content" mt={1} colorScheme={paid ? 'green' : 'orange'} textTransform="none">
                          {paid ? 'Đã nộp' : pending ? 'Chờ xác nhận CK' : 'Chưa nộp'}
                        </Badge>
                      )}
                    </FormControl>
                  </Td>
                );
              })}
            </Tr>
          ))}
        </Tbody>
      </Table>
    </TableContainer>
  );
}

export default function UtilityBillEntry() {
  const [period, setPeriod] = useState(() => monthValue(new Date()));
  const [pendingPeriod, setPendingPeriod] = useState('');
  const [rows, setRows] = useState(null);
  const [drafts, setDrafts] = useState({});
  const [errors, setErrors] = useState({});
  const [notice, setNotice] = useState(null);
  const [loadError, setLoadError] = useState('');
  const [loading, setLoading] = useState(true);
  const [attempt, setAttempt] = useState(0);
  const [saving, setSaving] = useState(false);
  const saveLock = useRef(false);
  const now = new Date();
  const periods = Array.from({ length: 5 }, (_, index) =>
    monthValue(new Date(now.getFullYear(), now.getMonth() - 3 + index, 1)));
  const hasDrafts = Object.keys(drafts).length > 0;
  const hiddenRowErrors = notice?.rowErrors?.filter((error) =>
    !rows?.some((row) => row.apartmentNumber === error.apartmentNumber)
    || !columns.some((column) => column.type === error.type)) ?? [];

  useEffect(() => {
    const controller = new AbortController();
    getUtilityBills(period, controller.signal)
      .then(({ rows }) => {
        if (controller.signal.aborted) return;
        const editable = new Set(rows.flatMap((row) => columns
          .filter(({ field }) => !['PAID', 'PENDING'].includes(row[field]?.status))
          .map(({ field }) => cellKey(row.apartmentNumber, field))));
        setRows(rows);
        setDrafts((current) => Object.fromEntries(Object.entries(current).filter(([key]) => editable.has(key))));
        setLoading(false);
      })
      .catch((error) => {
        if (controller.signal.aborted) return;
        setLoadError(error.response?.data?.message || 'Không tải được bảng thu hộ.');
        setLoading(false);
      });
    return () => controller.abort();
  }, [period, attempt]);

  function refresh() {
    setLoadError('');
    setLoading(true);
    setAttempt((value) => value + 1);
  }

  function switchMonth(nextPeriod) {
    setPendingPeriod('');
    if (period === nextPeriod) return;
    setDrafts({});
    setErrors({});
    setNotice(null);
    setRows(null);
    setLoadError('');
    setLoading(true);
    setPeriod(nextPeriod);
  }

  function changeCell(key, value, original) {
    setDrafts((current) => {
      const next = { ...current };
      if (value === original) delete next[key];
      else next[key] = value;
      return next;
    });
    setErrors((current) => {
      if (!current[key]) return current;
      const next = { ...current };
      delete next[key];
      return next;
    });
  }

  async function submit(event) {
    event.preventDefault();
    if (saveLock.current || loading || loadError || !rows) return;

    const { items, keys, errors: localErrors } = getChanges(rows, drafts);
    const invalidCount = Object.keys(localErrors).length;
    setErrors(localErrors);
    if (!items.length) {
      setNotice(invalidCount
        ? { status: 'warning', message: 'Sửa các ô báo lỗi trước khi lưu.' }
        : { status: 'info', message: 'Không có số tiền mới để lưu.' });
      return;
    }

    saveLock.current = true;
    setSaving(true);
    setNotice(null);
    try {
      const result = await saveUtilityBills(period, items);
      const rowErrors = {};
      const failedRows = new Set();
      for (const error of result.errors) {
        const key = keys[error.row - 1];
        if (key) {
          failedRows.add(key);
          rowErrors[key] = error.message;
        }
      }
      setErrors({ ...localErrors, ...rowErrors });
      setDrafts((current) => {
        const next = { ...current };
        for (const key of keys) {
          if (!failedRows.has(key)) delete next[key];
        }
        return next;
      });
      const detail = [
        result.totalAmount > 0 && 'Tổng các hóa đơn vừa lưu ' + money.format(result.totalAmount),
        invalidCount > 0 && invalidCount + ' ô nhập sai chưa được gửi',
      ].filter(Boolean).join(' · ');
      setNotice({
        status: result.errors.length || invalidCount ? 'warning' : 'success',
        message: result.message,
        detail,
        rowErrors: result.errors,
      });
      refresh();
    } catch (error) {
      setNotice({ status: 'error', message: error.response?.data?.message || 'Không lưu được số tiền. Vui lòng thử lại.' });
      if (error.response?.status === 409) refresh();
    } finally {
      saveLock.current = false;
      setSaving(false);
    }
  }

  return (
    <Stack as="section" className="bluemoon-workspace" pt={{ base: '130px', md: '80px' }} spacing={4}>
      <Card as="form" className="bluemoon-panel" onSubmit={submit} p={{ base: 4, md: 6 }} minW={0} gap={4}>
        <HStack justify="space-between" flexWrap="wrap" gap={3}>
          <Heading className="bluemoon-title" as="h2" size="md">Bảng nhập tiền thu hộ</Heading>
          <Button className="bluemoon-primary" type="submit" colorScheme="blue" isLoading={saving}
            isDisabled={!hasDrafts || loading || Boolean(loadError) || Boolean(pendingPeriod)}>Lưu số tiền</Button>
        </HStack>
        <FormControl className="bluemoon-controls" maxW="260px">
          <FormLabel>Tháng thu hộ</FormLabel>
          <Select value={period} isDisabled={saving} onChange={(event) => {
            if (hasDrafts) setPendingPeriod(event.target.value);
            else switchMonth(event.target.value);
          }}>
            {periods.map((month) => <option key={month} value={month}>{month.slice(5)}/{month.slice(0, 4)}</option>)}
          </Select>
        </FormControl>
        {pendingPeriod && (
          <Alert status="warning" borderRadius="md" gap={2} flexWrap="wrap">
            <AlertIcon />Bạn có số tiền chưa lưu ở tháng này.
            <Button type="button" size="sm" onClick={() => setPendingPeriod('')}>Tiếp tục nhập</Button>
            <Button type="button" size="sm" variant="outline" onClick={() => switchMonth(pendingPeriod)}>
              Bỏ thay đổi và chuyển tháng
            </Button>
          </Alert>
        )}
        <Text fontSize="sm">Nhập số tiền nguyên đồng. Ô bỏ trống được bỏ qua khi lưu. Ô đã nộp được khóa.</Text>
        {notice && (
          <Alert status={notice.status} borderRadius="md">
            <AlertIcon />
            <Stack spacing={1}>
              <Text>{notice.message}</Text>
              {notice.detail && <Text fontSize="sm">{notice.detail}</Text>}
              {hiddenRowErrors.map((error) => <Text key={error.row} fontSize="sm">{error.message}</Text>)}
            </Stack>
          </Alert>
        )}
        {loading && <Text role="status">Đang tải bảng thu hộ…</Text>}
        {loadError && (
          <Alert status="error" borderRadius="md" gap={2} flexWrap="wrap">
            <AlertIcon />{loadError}
            <Button type="button" size="sm" variant="outline" onClick={refresh}>Tải lại</Button>
          </Alert>
        )}
        {rows?.length > 0 && (
          <UtilityGrid rows={rows} drafts={drafts} errors={errors} disabled={loading || saving || Boolean(loadError) || Boolean(pendingPeriod)} onChange={changeCell} />
        )}
        {rows?.length === 0 && <Text>Kỳ này chưa có căn hộ hoặc hóa đơn thu hộ.</Text>}
      </Card>
    </Stack>
  );
}
