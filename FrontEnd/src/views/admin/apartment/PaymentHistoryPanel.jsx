import {
  Alert, AlertIcon, Badge, Box, Button, Heading, HStack, SimpleGrid, Spinner,
  Stack, Stat, StatHelpText, StatLabel, StatNumber, Table, TableContainer,
  Tbody, Td, Text, Th, Thead, Tr,
} from '@chakra-ui/react';
import { useEffect, useState } from 'react';
import { getApartmentPaymentHistory } from 'services/paymentsApi';

const money = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' });
const statusColors = { PAID: 'green', UNPAID: 'orange', OVERDUE: 'red' };

function formatDate(date) {
  return date ? date.split('-').reverse().join('/') : '—';
}

function formatAmount(amount) {
  return amount == null ? '—' : money.format(amount);
}

function HistoryTable({ title, columns, rows, emptyMessage }) {
  return (
    <Box>
      <Heading as="h3" size="sm" mb={3}>{title}</Heading>
      {rows.length ? (
        <TableContainer>
          <Table size="sm" aria-label={title}>
            <Thead>
              <Tr>
                {columns.map((column) => <Th key={column} scope="col">{column}</Th>)}
              </Tr>
            </Thead>
            <Tbody>{rows}</Tbody>
          </Table>
        </TableContainer>
      ) : (
        <Text fontSize="sm">{emptyMessage}</Text>
      )}
    </Box>
  );
}

export default function PaymentHistoryPanel({ apartmentNumber }) {
  const [history, setHistory] = useState(null);
  const [error, setError] = useState('');
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    const controller = new AbortController();

    getApartmentPaymentHistory(apartmentNumber, controller.signal)
      .then((data) => {
        if (!controller.signal.aborted) setHistory(data);
      })
      .catch((error) => {
        if (controller.signal.aborted) return;
        setError(
          error.response?.status === 404
            ? 'Không tìm thấy căn hộ hoặc API lịch sử chưa được triển khai.'
            : 'Không tải được lịch sử nộp tiền.',
        );
      });

    return () => controller.abort();
  }, [apartmentNumber, attempt]);

  if (error) {
    return (
      <Alert status="error" borderRadius="md" flexWrap="wrap" gap={2}>
        <AlertIcon />
        <Text>{error}</Text>
        <Button size="sm" variant="outline" onClick={() => {
          setError('');
          setAttempt((current) => current + 1);
        }}>
          Thử lại
        </Button>
      </Alert>
    );
  }

  if (!history) {
    return (
      <HStack role="status" py={4}>
        <Spinner size="sm" />
        <Text>Đang tải lịch sử nộp tiền…</Text>
      </HStack>
    );
  }

  return (
    <Stack spacing={6}>
      <SimpleGrid columns={{ base: 1, md: 3 }} spacing={4}>
        <Stat p={3} borderWidth="1px" borderRadius="md">
          <StatLabel>Đã nộp</StatLabel>
          <StatNumber>{formatAmount(history.paidAmount)}</StatNumber>
        </Stat>
        <Stat p={3} borderWidth="1px" borderRadius="md">
          <StatLabel>Còn nợ</StatLabel>
          <StatNumber>{formatAmount(history.unpaidAmount)}</StatNumber>
          <StatHelpText mb={0}>
            {history.unpaidCount} hóa đơn chưa nộp, {history.overdueCount} quá hạn
          </StatHelpText>
        </Stat>
        <Stat p={3} borderWidth="1px" borderRadius="md">
          <StatLabel>Đóng góp tự nguyện</StatLabel>
          <StatNumber>{formatAmount(history.contributionAmount)}</StatNumber>
        </Stat>
      </SimpleGrid>
      <HistoryTable
        title="Hóa đơn"
        columns={['Khoản thu', 'Kỳ thu', 'Số tiền', 'Hạn nộp', 'Trạng thái', 'Ngày nộp', 'Người nộp']}
        emptyMessage="Căn hộ này chưa có hóa đơn."
        rows={history.bills.map((bill) => (
          <Tr key={bill.billId}>
            <Td whiteSpace="normal" minW="140px">{bill.feeName || bill.description || '—'}</Td>
            <Td>{bill.billingPeriod || '—'}</Td>
            <Td>{formatAmount(bill.amount)}</Td>
            <Td>{formatDate(bill.dueDate)}</Td>
            <Td><Badge colorScheme={statusColors[bill.status]}>{bill.statusLabel}</Badge></Td>
            <Td>{formatDate(bill.paidDate)}</Td>
            <Td>{bill.payerName || '—'}</Td>
          </Tr>
        ))}
      />
      <HistoryTable
        title="Các khoản đóng góp tự nguyện"
        columns={['Đợt đóng góp', 'Số tiền', 'Ngày nộp', 'Người nộp', 'Ghi chú']}
        emptyMessage="Căn hộ này chưa có khoản đóng góp tự nguyện."
        rows={history.contributions.map((contribution) => (
          <Tr key={contribution.paymentId}>
            <Td whiteSpace="normal" minW="140px">{contribution.feeName || '—'}</Td>
            <Td>{formatAmount(contribution.amount)}</Td>
            <Td>{formatDate(contribution.paidDate)}</Td>
            <Td>{contribution.payerName || '—'}</Td>
            <Td whiteSpace="normal" minW="140px">{contribution.note || '—'}</Td>
          </Tr>
        ))}
      />
    </Stack>
  );
}
