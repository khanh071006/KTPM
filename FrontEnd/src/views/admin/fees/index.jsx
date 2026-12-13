import {
  Alert, AlertIcon, Badge, Box, Button, Flex, FormControl, FormLabel, HStack, Input, Modal, ModalBody, ModalContent, ModalFooter, ModalHeader, ModalOverlay, Select, Text,
  Table, TableContainer, Tbody, Td, Th, Thead, Tr, useColorModeValue,
} from '@chakra-ui/react';
import { useEffect, useState } from 'react';
import { generateFeeBills, listFees } from '../../../services/feesApi';
import FeeActionDialog from './FeeActionDialog';
import FeeFormModal from './FeeFormModal';

const emptyFilters = { keyword: '', feeType: '' };
const feeTypeLabels = { MANDATORY: 'Bắt buộc', VOLUNTARY: 'Tự nguyện' };
const cycleLabels = { MONTHLY: 'Hằng tháng', ONE_TIME: 'Một lần' };
const currency = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' });

function formatUnitPrice(fee) {
  if (fee.calculationMethod === 'FREE_AMOUNT') return 'Hộ tự nhập';
  if (fee.unitPrice == null) return '—';
  const unit = fee.calculationMethod === 'PER_M2' ? '/m²' : '/hộ';
  return currency.format(fee.unitPrice) + unit;
}

function formatDueDate(fee) {
  if (fee.cycle === 'MONTHLY') return fee.dueDayOfMonth ? 'Ngày ' + fee.dueDayOfMonth + ' hằng tháng' : '—';
  return fee.endDate ? fee.endDate.split('-').reverse().join('/') : '—';
}
const billingMonthsBack = 3;
const billingMonthsAhead = 1;

function formatBillingPeriod(date) {
  const month = String(date.getMonth() + 1).padStart(2, '0');
  return `${date.getFullYear()}-${month}`;
}

function normalizeSearch(value) {
  return value.toLocaleLowerCase('vi').normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/đ/g, 'd');
}

export default function FeeList() {
  const [fees, setFees] = useState(null);
  const [error, setError] = useState('');
  const [form, setForm] = useState(null);
  const [pendingAction, setPendingAction] = useState(null);
  const [billingDialog, setBillingDialog] = useState(null);
  const [billingError, setBillingError] = useState('');
  const [isGeneratingBills, setIsGeneratingBills] = useState(false);
  const [notice, setNotice] = useState(null);
  const [searchInput, setSearchInput] = useState('');
  const [filters, setFilters] = useState(emptyFilters);
  const [revision, setRevision] = useState(0);
  const hasFilters = Boolean(filters.keyword || filters.feeType);
  const tableBg = useColorModeValue('white', 'navy.700');
  const headerBg = useColorModeValue('#eaf2fc', 'whiteAlpha.100');
  const tableBorder = useColorModeValue('gray.200', 'whiteAlpha.200');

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
    setNotice(null);
    setForm({ fee });
  }

  function openBillingDialog(fee) {
    const today = new Date();
    const year = today.getFullYear();
    const month = today.getMonth();
    const periods = Array.from({ length: billingMonthsBack + billingMonthsAhead + 1 }, (_, index) =>
      formatBillingPeriod(new Date(year, month - billingMonthsBack + index, 1))
    );
    setNotice(null);
    setBillingError('');
    setBillingDialog({ fee, period: formatBillingPeriod(today), periods });
  }

  async function handleGenerateBills(event) {
    event.preventDefault();
    if (isGeneratingBills) return;

    const { fee, periods } = billingDialog;
    const monthly = fee.cycle === 'MONTHLY';
    const period = new FormData(event.currentTarget).get('period');
    if (monthly && !periods.includes(period)) {
      setBillingError('Vui lòng chọn tháng lập hóa đơn hợp lệ.');
      return;
    }

    setBillingError('');
    setIsGeneratingBills(true);
    try {
      const result = await generateFeeBills(fee.id, monthly ? period : undefined);
      setNotice({ message: result.message, status: result.createdCount === 0 ? 'info' : 'success' });
      setBillingDialog(null);
    } catch (requestError) {
      setBillingError(requestError.response?.data?.message || 'Không tạo được hóa đơn. Vui lòng thử lại.');
    } finally {
      setIsGeneratingBills(false);
    }
  }

  function handleFeeSaved() {
    setNotice({ message: form.fee ? 'Đã cập nhật khoản thu.' : 'Đã thêm khoản thu.', status: 'success' });
    setForm(null);
    setRevision((previous) => previous + 1);
  }

  function openFeeAction(type, fee) {
    setNotice(null);
    setPendingAction({ type, fee });
  }

  function handleFeeActionCompleted() {
    setNotice({ message: pendingAction.type === 'delete' ? 'Đã xóa khoản thu.' : 'Đã ngừng áp dụng khoản thu.', status: 'success' });
    setPendingAction(null);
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
    <Box as="section" className="bluemoon-workspace" pt={{ base: "130px", md: "80px" }}>
      <Flex className="bluemoon-panel bluemoon-toolbar" justify="space-between" align="center" wrap="wrap" gap={3} mb={4}>
        <Box as="h2" className="bluemoon-title">Danh sách khoản thu</Box>
        <Button
          colorScheme="blue"
          className="bluemoon-primary"
          isDisabled={fees === null}
          onClick={() => openFeeForm()}
        >
          Thêm khoản thu
        </Button>
      </Flex>
      <Flex as="form" role="search" className="bluemoon-controls" onSubmit={applyFilters} gap={3} mb={4} wrap="wrap" align="end">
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
        <Button type="submit" variant="outline" colorScheme="blue">Tìm kiếm</Button>
        {(hasFilters || searchInput) && (
          <Button type="button" variant="ghost" onClick={clearFilters}>Xóa bộ lọc</Button>
        )}
      </Flex>
      {notice && (
        <Alert status={notice.status} borderRadius="md" mb={4}>
          <AlertIcon />
          {notice.message}
        </Alert>
      )}
      {form && (
        <FeeFormModal fee={form.fee} onClose={() => setForm(null)} onSaved={handleFeeSaved} />
      )}
      {pendingAction && (
        <FeeActionDialog
          fee={pendingAction.fee}
          type={pendingAction.type}
          onClose={() => setPendingAction(null)}
          onCompleted={handleFeeActionCompleted}
        />
      )}
      {billingDialog && (
        <Modal
          isOpen
          isCentered
          scrollBehavior="inside"
          onClose={() => setBillingDialog(null)}
          closeOnEsc={!isGeneratingBills}
          closeOnOverlayClick={!isGeneratingBills}
        >
          <ModalOverlay />
          <ModalContent as="form" mx={4} noValidate onSubmit={handleGenerateBills}>
            <ModalHeader>Tạo hóa đơn hàng loạt</ModalHeader>
            <ModalBody>
              <Text fontWeight="semibold">{billingDialog.fee.name}</Text>
              <Text fontSize="sm" mt={1}>
                Tạo hóa đơn cho các căn hộ đang có người ở và bỏ qua căn đã có hóa đơn cùng kỳ.
              </Text>
              {billingDialog.fee.cycle === 'MONTHLY' && (
                <FormControl mt={4} isDisabled={isGeneratingBills}>
                  <FormLabel htmlFor="billing-period">Tháng lập hóa đơn</FormLabel>
                  <Select
                    id="billing-period"
                    name="period"
                    defaultValue={billingDialog.period}
                    onChange={() => setBillingError('')}
                  >
                    {billingDialog.periods.map((period) => (
                      <option key={period} value={period}>{period.slice(5)}/{period.slice(0, 4)}</option>
                    ))}
                  </Select>
                </FormControl>
              )}
              {billingError && (
                <Alert status="error" borderRadius="md" mt={3}>
                  <AlertIcon />
                  {billingError}
                </Alert>
              )}
            </ModalBody>
            <ModalFooter gap={3}>
              <Button type="button" onClick={() => setBillingDialog(null)} isDisabled={isGeneratingBills}>Đóng</Button>
              <Button type="submit" colorScheme="blue" isLoading={isGeneratingBills} loadingText="Đang tạo">
                Tạo hóa đơn
              </Button>
            </ModalFooter>
          </ModalContent>
        </Modal>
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
        <TableContainer className="bluemoon-table"
          role="region"
          aria-label="Danh sách khoản thu"
          tabIndex={0}
          overflowX="auto"
          whiteSpace="normal"
          bg={tableBg}
          borderWidth="1px"
          borderColor={tableBorder}
          borderRadius="lg"
        >
          <Table
            variant="simple"
            minW="800px"
            sx={{
              'th, td': { px: 4, py: 3, borderColor: tableBorder },
              'thead th': { bg: headerBg, fontSize: 'sm', textTransform: 'none', letterSpacing: 'normal' },
              'tbody tr:last-of-type > *': { borderBottomWidth: 0 },
            }}
          >
            <Thead>
              <Tr>
                <Th scope="col">Tên khoản thu</Th>
                <Th scope="col">Loại khoản thu</Th>
                <Th scope="col" isNumeric>Đơn giá</Th>
                <Th scope="col">Kỳ thu</Th>
                <Th scope="col">Hạn nộp</Th>
                <Th scope="col">Trạng thái</Th>
                <Th scope="col">Thao tác</Th>
              </Tr>
            </Thead>
            <Tbody>
              {fees.map((fee) => (
                <Tr key={fee.id} _hover={{ bg: headerBg }}>
                  <Td as="th" scope="row" fontWeight="semibold" overflowWrap="anywhere" maxW="300px">
                    {fee.name}
                  </Td>
                  <Td whiteSpace="nowrap">{feeTypeLabels[fee.feeType] ?? fee.feeType}</Td>
                  <Td isNumeric whiteSpace="nowrap">{formatUnitPrice(fee)}</Td>
                  <Td whiteSpace="nowrap">{cycleLabels[fee.cycle] ?? '—'}</Td>
                  <Td whiteSpace="nowrap">{formatDueDate(fee)}</Td>
                  <Td whiteSpace="nowrap">
                    <Badge colorScheme={fee.active ? 'green' : 'gray'} textTransform="none" py={1} px={2}>
                      {fee.active ? 'Đang áp dụng' : 'Ngừng áp dụng'}
                    </Badge>
                  </Td>
                  <Td>
                    <HStack spacing={1} flexWrap="wrap">
                      <Button size="sm" variant="ghost" aria-label={`Sửa ${fee.name}`} onClick={() => openFeeForm(fee)}>
                        Sửa
                      </Button>
                      {fee.active && (
                        <Button
                          size="sm"
                          variant="ghost"
                          colorScheme="orange"
                          aria-label={'Ngừng áp dụng ' + fee.name}
                          onClick={() => openFeeAction('deactivate', fee)}
                        >
                          Ngừng áp dụng
                        </Button>
                      )}
                      {!fee.systemFee && (
                        <Button
                          size="sm"
                          variant="ghost"
                          colorScheme="red"
                          aria-label={`Xóa ${fee.name}`}
                          onClick={() => openFeeAction('delete', fee)}
                        >
                          Xóa
                        </Button>
                      )}
                    {fee.feeType === 'MANDATORY' && fee.active &&
                      fee.unitPrice != null && fee.calculationMethod !== 'FREE_AMOUNT' && (
                        <Button
                          size="sm"
                          colorScheme="blue"
                          variant="outline"
                          h="auto"
                          minH={8}
                          py={1}
                          px={{ base: 2, md: 3 }}
                          maxW="full"
                          whiteSpace="normal"
                          aria-label={`Tạo hóa đơn cho kỳ này – ${fee.name}`}
                          onClick={() => openBillingDialog(fee)}
                        >
                          Tạo hóa đơn cho kỳ này
                        </Button>
                      )}
                    </HStack>
                  </Td>
                </Tr>
              ))}
            </Tbody>
          </Table>
        </TableContainer>
      )}
    </Box>
  );
}
