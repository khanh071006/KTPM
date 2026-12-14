import { useEffect, useState } from 'react';
import {
  Alert,
  AlertIcon,
  Box,
  Button,
  FormControl,
  FormErrorMessage,
  FormHelperText,
  FormLabel,
  Input,
  Select,
  SimpleGrid,
  Stack,
  Text,
  Textarea,
  useColorModeValue,
} from '@chakra-ui/react';
import { listFees } from '../../../services/feesApi';
import { getBillIssuedDate, listPaymentApartments, listUnpaidBills, recordPayment } from '../../../services/paymentsApi';

const money = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' });

function today() {
  return new Date().toLocaleDateString('sv-SE');
}

function billLabel(bill) {
  const period = bill.billingPeriod === 'ONCE' ? 'Một lần' : bill.billingPeriod;
  const dueDate = bill.dueDate?.split('-').reverse().join('/');
  return [period, money.format(bill.amount), dueDate && 'hạn ' + dueDate].filter(Boolean).join(' · ');
}

export default function RecordPayment() {
  const [options, setOptions] = useState(null);
  const [optionsError, setOptionsError] = useState('');
  const [optionsRevision, setOptionsRevision] = useState(0);
  const [feeId, setFeeId] = useState('');
  const [apartmentNumber, setApartmentNumber] = useState('');
  const [billId, setBillId] = useState('');
  const [billDate, setBillDate] = useState(null);
  const [bills, setBills] = useState(null);
  const [billsError, setBillsError] = useState('');
  const [billsRevision, setBillsRevision] = useState(0);
  const [payerName, setPayerName] = useState('');
  const [paidDate, setPaidDate] = useState(today);
  const [note, setNote] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});
  const [saveError, setSaveError] = useState('');
  const [receipt, setReceipt] = useState(null);
  const [saving, setSaving] = useState(false);
  const cardBg = useColorModeValue('white', 'navy.700');
  const canLoadBills = Boolean(feeId && apartmentNumber);
  const selectedBill = bills?.find((bill) => String(bill.billId) === billId);
  const onceBillId = selectedBill?.billingPeriod === 'ONCE' ? selectedBill.billId : null;
  const billDateResult = billDate?.id === onceBillId ? billDate : null;
  const dateLimit = onceBillId ? billDateResult?.date : selectedBill && selectedBill.billingPeriod + '-01';
  const currentDate = today();

  useEffect(() => {
    let cancelled = false;
    setOptionsError('');

    Promise.all([listFees({ feeType: 'MANDATORY' }), listPaymentApartments()])
      .then(([fees, apartments]) => {
        if (!cancelled) setOptions({ fees, apartments });
      })
      .catch(() => {
        if (!cancelled) setOptionsError('Không tải được khoản thu hoặc căn hộ. Vui lòng thử lại.');
      });

    return () => {
      cancelled = true;
    };
  }, [optionsRevision]);

  useEffect(() => {
    if (!feeId || !apartmentNumber) return;

    let cancelled = false;
    listUnpaidBills(feeId, apartmentNumber)
      .then((data) => {
        if (!cancelled) setBills(data);
      })
      .catch(() => {
        if (!cancelled) setBillsError('Không tải được hóa đơn chưa nộp. Vui lòng thử lại.');
      });

    return () => {
      cancelled = true;
    };
  }, [feeId, apartmentNumber, billsRevision]);

  useEffect(() => {
    if (onceBillId === null) return;

    let cancelled = false;
    getBillIssuedDate(onceBillId)
      .then((date) => {
        if (!cancelled) setBillDate({ id: onceBillId, date });
      })
      .catch(() => {
        if (!cancelled) setBillDate({ id: onceBillId, error: true });
      });
    return () => {
      cancelled = true;
    };
  }, [onceBillId]);

  function chooseBill(event) {
    setBillId(event.target.value);
    setBillDate(null);
    setFieldErrors({});
    setSaveError('');
  }

  function clearBillSelection() {
    setBillId('');
    setBillDate(null);
    setBills(null);
    setBillsError('');
  }

  function changeSelection(setSelection, value) {
    setSelection(value);
    clearBillSelection();
    setFieldErrors({});
    setReceipt(null);
    setSaveError('');
  }

  function refreshBills() {
    clearBillSelection();
    setBillsRevision((previous) => previous + 1);
  }

  async function handleSubmit(event) {
    event.preventDefault();
    if (!selectedBill || !dateLimit || saving) return;

    const errors = {};
    if (!payerName.trim()) errors.payerName = 'Vui lòng nhập tên người nộp.';
    if (!paidDate) errors.paidDate = 'Vui lòng nhập ngày nộp hợp lệ.';
    else if (paidDate > today()) errors.paidDate = 'Ngày nộp không được sau hôm nay.';
    else if (paidDate < dateLimit) errors.paidDate = onceBillId
      ? 'Ngày nộp không được trước ngày lập hóa đơn.'
      : 'Ngày nộp không được trước ngày đầu kỳ thu.';

    setFieldErrors(errors);
    setSaveError('');
    setReceipt(null);
    if (Object.keys(errors).length > 0) return;

    setSaving(true);
    try {
      const payment = await recordPayment({
        billId: selectedBill.billId,
        payerName: payerName.trim(),
        paidDate,
        amount: selectedBill.amount,
        note: note.trim() || null,
      });
      setReceipt(payment);
      setPayerName('');
      setNote('');
      refreshBills();
    } catch (error) {
      const data = error.response?.data;
      const errorsByField = data?.errors ?? {};
      setFieldErrors(errorsByField);
      if (Object.keys(errorsByField).length === 0) {
        setSaveError(data?.message || 'Không ghi nhận được khoản nộp. Vui lòng thử lại.');
      }
      if (error.response?.status === 404 || error.response?.status === 409) refreshBills();
    } finally {
      setSaving(false);
    }
  }

  return (
    <Box as="section" className="bluemoon-workspace" pt={{ base: '130px', md: '80px' }}>
      <Stack as="form" className="bluemoon-panel" noValidate onSubmit={handleSubmit} spacing={5} bg={cardBg} borderRadius="16px" p={{ base: 4, md: 6 }}>
        {optionsError && (
          <Alert status="error" borderRadius="md">
            <AlertIcon />
            <Text flex="1">{optionsError}</Text>
            <Button type="button" size="sm" onClick={() => setOptionsRevision((previous) => previous + 1)}>Tải lại</Button>
          </Alert>
        )}
        {!options && !optionsError && <Text role="status">Đang tải khoản thu và căn hộ...</Text>}
        {receipt && (
          <Alert status="success" borderRadius="md">
            <AlertIcon />
            Đã nộp {money.format(receipt.amount)} · Căn hộ {receipt.apartmentNumber} · Phiếu thu #{receipt.id}
          </Alert>
        )}
        {saveError && <Alert status="error" borderRadius="md"><AlertIcon />{saveError}</Alert>}

        <SimpleGrid columns={{ base: 1, md: 2 }} spacing={4} className="bluemoon-controls">
          <Box as="h2" className="bluemoon-title" gridColumn="1 / -1">Hóa đơn cần thu</Box>
            <FormControl isRequired isDisabled={!options?.fees.length || saving}>
            <FormLabel>Khoản thu</FormLabel>
            <Select
              value={feeId}
              placeholder={options && !options.fees.length ? 'Chưa có khoản thu bắt buộc' : 'Chọn khoản thu'}
              onChange={(event) => changeSelection(setFeeId, event.target.value)}
            >
              {options?.fees.map((fee) => <option key={fee.id} value={fee.id}>{fee.name}</option>)}
            </Select>
          </FormControl>
          <FormControl isRequired isDisabled={!options?.apartments.length || saving}>
            <FormLabel>Căn hộ</FormLabel>
            <Select
              value={apartmentNumber}
              placeholder={options && !options.apartments.length ? 'Chưa có căn hộ' : 'Chọn căn hộ'}
              onChange={(event) => changeSelection(setApartmentNumber, event.target.value)}
            >
              {options?.apartments.map((apartment) => (
                <option key={apartment.apartmentNumber} value={apartment.apartmentNumber}>{apartment.apartmentNumber}</option>
              ))}
            </Select>
          </FormControl>
          <FormControl isRequired isDisabled={!bills?.length || saving} isInvalid={Boolean(fieldErrors.billId)}>
            <FormLabel>Hóa đơn chưa nộp</FormLabel>
            <Select value={billId} onChange={chooseBill} placeholder="Chọn hóa đơn">
              {bills?.map((bill) => <option key={bill.billId} value={bill.billId} disabled={bill.transferPending}>{billLabel(bill)}{bill.transferPending ? " · Chờ xác nhận chuyển khoản" : ""}</option>)}
            </Select>
            <FormErrorMessage>{fieldErrors.billId}</FormErrorMessage>
          </FormControl>
          <FormControl isReadOnly isInvalid={Boolean(fieldErrors.amount)}>
            <FormLabel>Số tiền nộp</FormLabel>
            <Input value={selectedBill ? money.format(selectedBill.amount) : ''} placeholder="Theo hóa đơn đã chọn" />
            <FormErrorMessage>{fieldErrors.amount}</FormErrorMessage>
          </FormControl>
        </SimpleGrid>

        {!canLoadBills && <Text color="gray.500">Chọn khoản thu và căn hộ để xem hóa đơn chưa nộp.</Text>}
        {canLoadBills && bills === null && !billsError && <Text role="status">Đang tải hóa đơn...</Text>}
        {canLoadBills && bills?.length === 0 && <Text role="status">Không có hóa đơn chưa nộp.</Text>}
        {billsError && (
          <Alert status="error" borderRadius="md">
            <AlertIcon />
            <Text flex="1">{billsError}</Text>
            <Button type="button" size="sm" onClick={refreshBills}>Tải lại</Button>
          </Alert>
        )}

        <SimpleGrid columns={{ base: 1, md: 2 }} spacing={4} className="bluemoon-controls">
          <Box as="h2" className="bluemoon-title" gridColumn="1 / -1">Thông tin nộp tiền</Box>
            <FormControl isRequired isDisabled={saving} isInvalid={Boolean(fieldErrors.payerName)}>
            <FormLabel>Người nộp</FormLabel>
            <Input
              name="payerName"
              value={payerName}
              maxLength={255}
              onChange={(event) => {
                setPayerName(event.target.value);
                setFieldErrors((previous) => ({ ...previous, payerName: undefined }));
              }}
            />
            <FormErrorMessage role="alert">{fieldErrors.payerName}</FormErrorMessage>
          </FormControl>
          <FormControl isRequired isDisabled={saving} isInvalid={Boolean(fieldErrors.paidDate)}>
            <FormLabel>Ngày nộp</FormLabel>
            <Input
              name="paidDate"
              type="date"
              min={dateLimit}
              max={currentDate}
              value={paidDate}
              onChange={(event) => {
                setPaidDate(event.target.value);
                setFieldErrors((previous) => ({ ...previous, paidDate: undefined }));
              }}
            />
            {dateLimit && <FormHelperText>Ngày nộp sớm nhất: {dateLimit.split('-').reverse().join('/')}</FormHelperText>}
            {onceBillId && !billDateResult && <FormHelperText>Đang kiểm tra ngày lập hóa đơn...</FormHelperText>}
            {billDateResult?.error && (
              <FormHelperText role="alert">Không tải được ngày lập hóa đơn. Chọn lại hóa đơn để thử lại.</FormHelperText>
            )}
            <FormErrorMessage role="alert">{fieldErrors.paidDate}</FormErrorMessage>
          </FormControl>
        </SimpleGrid>
        <FormControl isDisabled={saving} isInvalid={Boolean(fieldErrors.note)}>
          <FormLabel>Ghi chú</FormLabel>
          <Textarea name="note" value={note} maxLength={500} onChange={(event) => setNote(event.target.value)} />
          <FormErrorMessage>{fieldErrors.note}</FormErrorMessage>
        </FormControl>

        <Button className="bluemoon-primary" type="submit" colorScheme="blue" alignSelf="flex-end" isDisabled={!selectedBill || !dateLimit} isLoading={saving}>
          Ghi nhận thu phí
        </Button>
      </Stack>
    </Box>
  );
}
