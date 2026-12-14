import { useEffect, useState } from 'react';
import {
  Alert, AlertIcon, Badge, Box, Button, Heading, HStack, Input, Modal, ModalBody, ModalCloseButton,
  ModalContent, ModalFooter, ModalHeader, ModalOverlay, Spinner, Stack, Table, TableContainer, Tbody,
  Td, Text, Th, Thead, Tr, useDisclosure, useToast,
} from '@chakra-ui/react';
import Card from 'components/card/Card';
import api from 'services/apiConfig';

const money = new Intl.NumberFormat('vi-VN');

/** Thu ngân: các chuyển khoản cư dân đã báo, chờ đối chiếu sao kê để xác nhận hoặc từ chối. */
export default function CashierTransfers() {
  const toast = useToast();
  const [rows, setRows] = useState(null);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(null);
  const [rejecting, setRejecting] = useState(null);
  const [reason, setReason] = useState('');
  const rejectModal = useDisclosure();

  const load = () => {
    setError('');
    api.get('/admin/cashier/pending-transfers')
      .then(({ data }) => setRows(data))
      .catch(() => setError('Không tải được danh sách chuyển khoản chờ xác nhận.'));
  };
  useEffect(load, []);

  const notify = (ok, title, e) => toast({
    title, description: ok ? undefined : (e?.response?.data?.message || 'Vui lòng thử lại.'),
    status: ok ? 'success' : 'error', duration: 3000, isClosable: true,
  });

  const confirm = async (row) => {
    setBusy(row.billId);
    try {
      await api.post(`/admin/cashier/transfers/${row.billId}/confirm`);
      notify(true, `Đã xác nhận HĐ #${row.billId}`);
      load();
    } catch (e) {
      notify(false, 'Không xác nhận được', e);
    } finally {
      setBusy(null);
    }
  };

  const openReject = (row) => {
    setRejecting(row);
    setReason('');
    rejectModal.onOpen();
  };

  const reject = async () => {
    setBusy(rejecting.billId);
    try {
      await api.post(`/admin/cashier/transfers/${rejecting.billId}/reject`, { reason });
      notify(true, `Đã từ chối HĐ #${rejecting.billId}`);
      rejectModal.onClose();
      load();
    } catch (e) {
      notify(false, 'Không từ chối được', e);
    } finally {
      setBusy(null);
    }
  };

  const total = (rows || []).reduce((s, r) => s + (r.amount || 0), 0);

  return (
    <Stack spacing={5} pt={{ base: '110px', md: '70px' }}>
      <Box>
        <Heading size="md">Chuyển khoản chờ xác nhận</Heading>
        <Text color="gray.500" fontSize="sm">
          Đối chiếu nội dung và số tiền với sao kê ngân hàng rồi xác nhận. Hóa đơn khoản thu được ghi phiếu thu như thu tại quầy.
        </Text>
      </Box>
      {error && <Alert status="error" borderRadius="md"><AlertIcon />{error}</Alert>}
      {!rows && !error && <Box textAlign="center" py={10}><Spinner /></Box>}
      {rows && (
        <Card p={5}>
          <HStack mb={3} spacing={4}>
            <Badge colorScheme="orange" fontSize="sm">{rows.length} giao dịch chờ</Badge>
            <Text fontSize="sm">Tổng {money.format(total)} đ</Text>
            <Button size="xs" variant="outline" onClick={load}>Tải lại</Button>
          </HStack>
          {rows.length === 0 ? (
            <Text color="gray.500">Không có chuyển khoản nào đang chờ.</Text>
          ) : (
            <TableContainer>
              <Table size="sm">
                <Thead>
                  <Tr>
                    <Th>HĐ</Th><Th>Căn</Th><Th>Khoản</Th><Th isNumeric>Số tiền</Th>
                    <Th>Người báo</Th><Th>Lúc</Th><Th>Nội dung CK / ghi chú</Th><Th></Th>
                  </Tr>
                </Thead>
                <Tbody>
                  {rows.map((r) => (
                    <Tr key={r.billId}>
                      <Td>#{r.billId}</Td>
                      <Td>{r.apartmentNumber}</Td>
                      <Td>{r.description}{r.billingPeriod ? ` (${r.billingPeriod})` : ''}</Td>
                      <Td isNumeric>{money.format(r.amount)}</Td>
                      <Td>{r.reporterName}</Td>
                      <Td>{r.reportedAt ? new Date(r.reportedAt).toLocaleString('vi-VN') : ''}</Td>
                      <Td whiteSpace="normal" maxW="260px">
                        <Text fontSize="xs">{r.transferContent}</Text>
                        {r.note && <Text fontSize="xs" color="gray.500">{r.note}</Text>}
                      </Td>
                      <Td>
                        <HStack>
                          <Button size="xs" colorScheme="green" isLoading={busy === r.billId} onClick={() => confirm(r)}>Xác nhận</Button>
                          <Button size="xs" variant="outline" colorScheme="red" onClick={() => openReject(r)}>Từ chối</Button>
                        </HStack>
                      </Td>
                    </Tr>
                  ))}
                </Tbody>
              </Table>
            </TableContainer>
          )}
        </Card>
      )}

      <Modal isOpen={rejectModal.isOpen} onClose={rejectModal.onClose}>
        <ModalOverlay />
        <ModalContent>
          <ModalHeader>Từ chối chuyển khoản HĐ #{rejecting?.billId}</ModalHeader>
          <ModalCloseButton />
          <ModalBody>
            <Input placeholder="Lý do (cư dân sẽ thấy), ví dụ: chưa thấy tiền về, sai số tiền" value={reason}
              onChange={(e) => setReason(e.target.value)} maxLength={500} />
          </ModalBody>
          <ModalFooter gap={2}>
            <Button variant="ghost" onClick={rejectModal.onClose}>Hủy</Button>
            <Button colorScheme="red" onClick={reject} isDisabled={!reason.trim()} isLoading={busy === rejecting?.billId}>Từ chối</Button>
          </ModalFooter>
        </ModalContent>
      </Modal>
    </Stack>
  );
}
