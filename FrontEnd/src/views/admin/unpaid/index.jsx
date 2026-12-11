import {
  Alert,
  AlertIcon,
  Badge,
  Box,
  Button,
  Flex,
  FormControl,
  FormLabel,
  Heading,
  HStack,
  Input,
  Modal,
  ModalBody,
  ModalCloseButton,
  ModalContent,
  ModalFooter,
  ModalHeader,
  ModalOverlay,
  Select,
  Spinner,
  Table,
  Tbody,
  Td,
  Text,
  Textarea,
  Th,
  Thead,
  Tr,
  useToast,
} from '@chakra-ui/react';
import axios from 'axios';
import { useEffect, useState } from 'react';
import { listFees } from '../../../services/feesApi';

const API_BASE_URL = process.env.REACT_APP_API_URL || 'http://localhost:8080';

function formatMoney(value) {
  return `${Number(value || 0).toLocaleString('vi-VN')} đ`;
}

export default function UnpaidHouseholds() {
  const [fees, setFees] = useState([]);
  const [feeId, setFeeId] = useState('');
  const [period, setPeriod] = useState('');
  const [rows, setRows] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const [notiModal, setNotiModal] = useState(null); // { residentIds, title, defaultMessage }
  const [message, setMessage] = useState('');
  const [sending, setSending] = useState(false);
  const toast = useToast();

  async function fetchUnpaid(selectedFeeId = feeId, selectedPeriod = period) {
    setLoading(true);
    setError('');
    try {
      const token = localStorage.getItem('token');
      const params = {};
      if (selectedFeeId) params.feeId = selectedFeeId;
      if (selectedPeriod && selectedPeriod.trim()) params.period = selectedPeriod.trim();

      const res = await axios.get(`${API_BASE_URL}/api/admin/unpaid-households`, {
        params,
        headers: { Authorization: `Bearer ${token}` },
      });
      setRows(Array.isArray(res.data) ? res.data : []);
    } catch (err) {
      setError(err.response?.data?.message || 'Không tải được danh sách hộ chưa nộp.');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    listFees()
      .then((data) => setFees(Array.isArray(data) ? data : []))
      .catch(() => setFees([]));
    fetchUnpaid('', '');
  }, []);

  function handleFilterSubmit(e) {
    e.preventDefault();
    fetchUnpaid(feeId, period);
  }

  function handleReset() {
    setFeeId('');
    setPeriod('');
    fetchUnpaid('', '');
  }

  function openSingleNoti(row) {
    const ids = row.residentIds || [];
    if (ids.length === 0) {
      toast({
        title: 'Chưa có cư dân',
        description: `Căn hộ ${row.apartmentNumber} chưa gắn tài khoản cư dân để nhận thông báo.`,
        status: 'warning',
        duration: 3000,
        isClosable: true,
      });
      return;
    }
    const defaultMsg = `Nhắc nộp phí "${row.feeName}"${row.billingPeriod ? ` (kỳ ${row.billingPeriod})` : ''} cho căn hộ ${row.apartmentNumber}. Số tiền còn nợ: ${formatMoney(row.debtAmount)}. Vui lòng thanh toán đúng hạn.`;
    setMessage(defaultMsg);
    setNotiModal({
      residentIds: ids,
      title: `Gửi nhắc nộp - Căn hộ ${row.apartmentNumber}`,
    });
  }

  function openBatchNoti() {
    const allIds = Array.from(new Set(rows.flatMap((r) => r.residentIds || [])));
    if (allIds.length === 0) {
      toast({
        title: 'Không có người nhận',
        description: 'Không tìm thấy cư dân nào trong danh sách đang lọc để gửi thông báo.',
        status: 'warning',
        duration: 3000,
        isClosable: true,
      });
      return;
    }
    const defaultMsg = `Ban quản trị nhắc nộp các khoản phí còn nợ${period ? ` kỳ ${period}` : ''}. Vui lòng kiểm tra hóa đơn trong ứng dụng và thanh toán đúng hạn.`;
    setMessage(defaultMsg);
    setNotiModal({
      residentIds: allIds,
      title: `Gửi nhắc nộp hàng loạt (${allIds.length} cư dân)`,
    });
  }

  async function handleSendNotification() {
    if (!message.trim()) {
      toast({
        title: 'Thiếu nội dung',
        description: 'Vui lòng nhập nội dung thông báo.',
        status: 'error',
        duration: 3000,
        isClosable: true,
      });
      return;
    }

    setSending(true);
    try {
      const token = localStorage.getItem('token');
      await axios.post(
        `${API_BASE_URL}/api/admin/send-noti`,
        {
          residentIds: notiModal.residentIds,
          message: message.trim(),
        },
        {
          headers: {
            Authorization: `Bearer ${token}`,
            'Content-Type': 'application/json',
          },
        }
      );

      toast({
        title: 'Thành công',
        description: `Đã gửi thông báo nhắc nộp tới ${notiModal.residentIds.length} cư dân.`,
        status: 'success',
        duration: 3000,
        isClosable: true,
      });
      setNotiModal(null);
      setMessage('');
    } catch (err) {
      toast({
        title: 'Lỗi gửi thông báo',
        description: err.response?.data || 'Không thể gửi thông báo.',
        status: 'error',
        duration: 3000,
        isClosable: true,
      });
    } finally {
      setSending(false);
    }
  }

  const totalDebt = rows.reduce((sum, r) => sum + Number(r.debtAmount || 0), 0);

  return (
    <Box pt={{ base: '130px', md: '80px', xl: '80px' }}>
      <Box bg="white" borderRadius="16px" p={6} boxShadow="sm">
        <Flex justify="space-between" align="center" wrap="wrap" gap={4} mb={5}>
          <Box>
            <Heading size="md" mb={1}>
              Danh sách các hộ chưa nộp
            </Heading>
            <Text fontSize="sm" color="gray.600">
              Tổng số hóa đơn chưa nộp: <b>{rows.length}</b> — Tổng tiền còn nợ:{' '}
              <b>{formatMoney(totalDebt)}</b>
            </Text>
          </Box>
          <Button
            colorScheme="orange"
            onClick={openBatchNoti}
            isDisabled={rows.length === 0}
          >
            Gửi thông báo nhắc nộp tất cả
          </Button>
        </Flex>

        <Box as="form" onSubmit={handleFilterSubmit} mb={5}>
          <HStack spacing={4} align="flex-end" wrap="wrap">
            <FormControl maxW="280px">
              <FormLabel fontSize="sm">Khoản thu</FormLabel>
              <Select
                placeholder="Tất cả khoản thu"
                value={feeId}
                onChange={(e) => setFeeId(e.target.value)}
              >
                {fees.map((f) => (
                  <option key={f.id} value={f.id}>
                    {f.name}
                  </option>
                ))}
              </Select>
            </FormControl>

            <FormControl maxW="200px">
              <FormLabel fontSize="sm">Kỳ thu (yyyy-MM hoặc ONCE)</FormLabel>
              <Input
                placeholder="VD: 2026-12"
                value={period}
                onChange={(e) => setPeriod(e.target.value)}
              />
            </FormControl>

            <Button type="submit" colorScheme="blue">
              Lọc
            </Button>
            <Button variant="outline" onClick={handleReset}>
              Xóa lọc
            </Button>
          </HStack>
        </Box>

        {error && (
          <Alert status="error" mb={4} borderRadius="md">
            <AlertIcon />
            {error}
          </Alert>
        )}

        {loading ? (
          <Flex justify="center" py={10}>
            <Spinner />
          </Flex>
        ) : (
          <Box overflowX="auto">
            <Table variant="simple" size="sm">
              <Thead bg="gray.50">
                <Tr>
                  <Th>STT</Th>
                  <Th>Căn hộ</Th>
                  <Th>Chủ hộ</Th>
                  <Th>Khoản thu</Th>
                  <Th>Kỳ thu</Th>
                  <Th>Hạn nộp</Th>
                  <Th isNumeric>Số tiền còn nợ</Th>
                  <Th>Thao tác</Th>
                </Tr>
              </Thead>
              <Tbody>
                {rows.length === 0 ? (
                  <Tr>
                    <Td colSpan={8} textAlign="center" py={6} color="gray.500">
                      Không có hộ nào chưa nộp theo bộ lọc hiện tại.
                    </Td>
                  </Tr>
                ) : (
                  rows.map((row, idx) => (
                    <Tr key={row.billId}>
                      <Td>{idx + 1}</Td>
                      <Td fontWeight="bold">{row.apartmentNumber}</Td>
                      <Td>{row.headName}</Td>
                      <Td>{row.feeName}</Td>
                      <Td>
                        <Badge colorScheme="purple">{row.billingPeriod || '—'}</Badge>
                      </Td>
                      <Td>{row.dueDate || '—'}</Td>
                      <Td isNumeric fontWeight="semibold" color="red.600">
                        {formatMoney(row.debtAmount)}
                      </Td>
                      <Td>
                        <Button
                          size="xs"
                          colorScheme="blue"
                          onClick={() => openSingleNoti(row)}
                        >
                          Nhắc nộp
                        </Button>
                      </Td>
                    </Tr>
                  ))
                )}
              </Tbody>
            </Table>
          </Box>
        )}
      </Box>

      <Modal isOpen={Boolean(notiModal)} onClose={() => setNotiModal(null)}>
        <ModalOverlay />
        <ModalContent>
          <ModalHeader>{notiModal?.title}</ModalHeader>
          <ModalCloseButton />
          <ModalBody>
            <FormControl>
              <FormLabel>Nội dung thông báo nhắc nộp</FormLabel>
              <Textarea
                rows={4}
                value={message}
                onChange={(e) => setMessage(e.target.value)}
              />
            </FormControl>
          </ModalBody>
          <ModalFooter>
            <Button variant="ghost" mr={3} onClick={() => setNotiModal(null)}>
              Hủy
            </Button>
            <Button
              colorScheme="blue"
              isLoading={sending}
              onClick={handleSendNotification}
            >
              Gửi thông báo
            </Button>
          </ModalFooter>
        </ModalContent>
      </Modal>
    </Box>
  );
}