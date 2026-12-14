import { useEffect, useState } from 'react';
import {
  Alert, AlertIcon, Box, Button, Image, Modal, ModalBody, ModalCloseButton, ModalContent,
  ModalFooter, ModalHeader, ModalOverlay, Spinner, Stack, Text, Textarea, useToast,
} from '@chakra-ui/react';
import api from 'services/apiConfig';

const money = new Intl.NumberFormat('vi-VN');

/**
 * Thanh toán một hóa đơn bằng chuyển khoản: hiện mã VietQR (nếu Ban quản lý đã cấu hình tài khoản nhận),
 * cư dân chuyển xong bấm "Tôi đã chuyển khoản", hóa đơn chờ thu ngân xác nhận.
 */
const PaymentModal = ({ isOpen, onClose, id, onReported }) => {
  const toast = useToast();
  const [info, setInfo] = useState(null);
  const [error, setError] = useState('');
  const [note, setNote] = useState('');
  const [sending, setSending] = useState(false);

  useEffect(() => {
    if (!isOpen || !id) return;
    setInfo(null);
    setError('');
    setNote('');
    api.get(`/user/bills/${id}/payment-info`)
      .then(({ data }) => setInfo(data))
      .catch((e) => setError(e.response?.data?.message || 'Không tải được thông tin thanh toán.'));
  }, [isOpen, id]);

  const report = async () => {
    setSending(true);
    try {
      await api.post(`/user/bills/${id}/report-transfer`, { note });
      toast({ title: 'Đã báo chuyển khoản', description: 'Thu ngân sẽ đối chiếu và xác nhận.', status: 'success', duration: 3000, isClosable: true });
      onReported && onReported();
      onClose();
    } catch (e) {
      toast({ title: 'Chưa gửi được', description: e.response?.data?.message || 'Vui lòng thử lại.', status: 'error', duration: 4000, isClosable: true });
    } finally {
      setSending(false);
    }
  };

  const paid = info?.status === 'PAID';
  const pending = info?.transferPending;

  return (
    <Modal isOpen={isOpen} onClose={onClose} size="lg">
      <ModalOverlay />
      <ModalContent>
        <ModalHeader>Thanh toán hóa đơn</ModalHeader>
        <ModalCloseButton />
        <ModalBody>
          {error && <Alert status="error" borderRadius="md"><AlertIcon />{error}</Alert>}
          {!error && !info && <Box textAlign="center" py={8}><Spinner /></Box>}
          {info && (
            <Stack spacing={3}>
              <Text>Căn hộ <b>{info.apartmentNumber}</b> · Mã hóa đơn <b>#{info.billId}</b></Text>
              <Text fontSize="2xl" fontWeight="700">{money.format(info.amount)} đ</Text>

              {paid && <Alert status="success" borderRadius="md"><AlertIcon />Hóa đơn đã được nộp.</Alert>}
              {pending && (
                <Alert status="info" borderRadius="md"><AlertIcon />
                  Bạn đã báo chuyển khoản lúc {new Date(info.transferReportedAt).toLocaleString('vi-VN')}. Đang chờ thu ngân xác nhận.
                </Alert>
              )}
              {info.transferRejectReason && !pending && !paid && (
                <Alert status="warning" borderRadius="md"><AlertIcon />
                  Lần báo trước bị từ chối: {info.transferRejectReason}
                </Alert>
              )}

              {!paid && !pending && (
                <>
                  {info.bankConfigured ? (
                    <Stack align="center" spacing={1}>
                      <Image src={info.qrImageUrl} alt="Mã VietQR" maxW="260px" />
                      <Text fontSize="sm">{info.accountName} · STK {info.accountNo} ({info.bankId})</Text>
                    </Stack>
                  ) : (
                    <Alert status="warning" borderRadius="md"><AlertIcon />
                      Ban quản lý chưa cấu hình tài khoản nhận nên chưa có mã QR. Bạn có thể nộp tại quầy thu ngân.
                    </Alert>
                  )}
                  {info.bankConfigured && <Box borderWidth="1px" borderRadius="md" p={3}>
                    <Text fontSize="sm" color="gray.500">Nội dung chuyển khoản (ghi đúng để thu ngân đối chiếu)</Text>
                    <Text fontWeight="700">{info.content}</Text>
                  </Box>}
                  {info.bankConfigured && <Textarea
                    placeholder="Ghi chú cho thu ngân (không bắt buộc), ví dụ mã giao dịch ngân hàng"
                    value={note}
                    maxLength={500}
                    onChange={(e) => setNote(e.target.value)}
                  />}
                </>
              )}
            </Stack>
          )}
        </ModalBody>
        <ModalFooter gap={2}>
          <Button variant="ghost" onClick={onClose}>Đóng</Button>
          {info?.bankConfigured && !paid && !pending && (
            <Button colorScheme="green" onClick={report} isLoading={sending}>Tôi đã chuyển khoản</Button>
          )}
        </ModalFooter>
      </ModalContent>
    </Modal>
  );
};

export default PaymentModal;
