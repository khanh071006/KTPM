import { useCallback, useEffect, useState } from 'react';
import {
  Alert, AlertIcon, Badge, Box, Button, FormControl, FormLabel, Heading, HStack, Modal, ModalBody,
  ModalCloseButton, ModalContent, ModalFooter, ModalHeader, ModalOverlay, Select, Spinner, Stack, Table,
  TableContainer, Tbody, Td, Text, Textarea, Th, Thead, Tr, useToast,
} from '@chakra-ui/react';
import Card from 'components/card/Card';
import api from 'services/apiConfig';
import { FEEDBACK_CATEGORY, FEEDBACK_STATUS } from 'variables/labels';

/** Ban quản lý: hộp phản ánh của cư dân, cập nhật trạng thái và trả lời (cư dân nhận thông báo). */
export default function FeedbackInbox() {
  const toast = useToast();
  const [filter, setFilter] = useState('');
  const [data, setData] = useState(null);
  const [error, setError] = useState('');
  const [current, setCurrent] = useState(null);
  const [status, setStatus] = useState('IN_PROGRESS');
  const [reply, setReply] = useState('');
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState('');

  const load = useCallback(() => {
    setError('');
    api.get('/admin/feedback', { params: { status: filter || undefined } })
      .then(({ data: body }) => setData(body))
      .catch(() => setError('Không tải được phản ánh.'));
  }, [filter]);
  useEffect(load, [load]);

  const open = (f) => {
    setCurrent(f);
    setStatus(f.status === 'NEW' ? 'IN_PROGRESS' : f.status);
    setReply(f.reply || '');
    setFormError('');
  };

  const save = async () => {
    setSaving(true);
    setFormError('');
    try {
      await api.post(`/admin/feedback/${current.id}/respond`, { status, reply });
      toast({ title: 'Đã cập nhật phản ánh, cư dân sẽ nhận thông báo', status: 'success', duration: 3000, isClosable: true });
      setCurrent(null);
      load();
    } catch (e) {
      setFormError(e.response?.data?.message || 'Không lưu được.');
    } finally {
      setSaving(false);
    }
  };

  const counts = data?.counts || {};

  return (
    <Stack spacing={5} pt={{ base: '130px', md: '80px' }}>
      <HStack justify="space-between" flexWrap="wrap" gap={3}>
        <Heading size="md">Phản ánh của cư dân</Heading>
        <HStack spacing={2} flexWrap="wrap">
          {Object.entries(FEEDBACK_STATUS).map(([k, v]) => (
            <Badge key={k} colorScheme={v.color} fontSize="sm">{v.label}: {counts[k] ?? 0}</Badge>
          ))}
        </HStack>
      </HStack>
      <FormControl maxW="260px">
        <FormLabel>Lọc theo trạng thái</FormLabel>
        <Select value={filter} onChange={(e) => setFilter(e.target.value)}>
          <option value="">Tất cả</option>
          {Object.entries(FEEDBACK_STATUS).map(([k, v]) => <option key={k} value={k}>{v.label}</option>)}
        </Select>
      </FormControl>
      {error && <Alert status="error" borderRadius="md"><AlertIcon />{error}</Alert>}
      <Card p={5}>
        {!data ? <Box textAlign="center" py={8}><Spinner /></Box> : data.items.length === 0 ? (
          <Text color="gray.500">Không có phản ánh nào.</Text>
        ) : (
          <TableContainer>
            <Table size="sm">
              <Thead>
                <Tr><Th>#</Th><Th>Ngày gửi</Th><Th>Căn</Th><Th>Người gửi</Th><Th>Loại</Th><Th>Tiêu đề</Th><Th>Trạng thái</Th><Th></Th></Tr>
              </Thead>
              <Tbody>
                {data.items.map((f) => (
                  <Tr key={f.id}>
                    <Td>{f.id}</Td>
                    <Td>{new Date(f.createdAt).toLocaleDateString('vi-VN')}</Td>
                    <Td>{f.apartmentNumber}</Td>
                    <Td>{f.residentName}</Td>
                    <Td>{FEEDBACK_CATEGORY[f.category] || f.category}</Td>
                    <Td whiteSpace="normal" maxW="280px">{f.title}</Td>
                    <Td><Badge colorScheme={FEEDBACK_STATUS[f.status]?.color}>{FEEDBACK_STATUS[f.status]?.label || f.status}</Badge></Td>
                    <Td><Button size="xs" onClick={() => open(f)}>Xử lý</Button></Td>
                  </Tr>
                ))}
              </Tbody>
            </Table>
          </TableContainer>
        )}
      </Card>

      <Modal isOpen={Boolean(current)} onClose={() => setCurrent(null)} size="xl">
        <ModalOverlay />
        <ModalContent>
          <ModalHeader>Phản ánh #{current?.id}: {current?.title}</ModalHeader>
          <ModalCloseButton />
          <ModalBody>
            {current && (
              <Stack spacing={4}>
                <Text fontSize="sm" color="gray.500">
                  Căn {current.apartmentNumber} · {current.residentName} · {FEEDBACK_CATEGORY[current.category]} ·{' '}
                  {new Date(current.createdAt).toLocaleString('vi-VN')}
                </Text>
                <Box p={3} bg="gray.50" borderRadius="md"><Text whiteSpace="pre-wrap">{current.content}</Text></Box>
                {formError && <Alert status="error" borderRadius="md"><AlertIcon />{formError}</Alert>}
                <FormControl>
                  <FormLabel>Trạng thái</FormLabel>
                  <Select value={status} onChange={(e) => setStatus(e.target.value)}>
                    <option value="IN_PROGRESS">Đang xử lý</option>
                    <option value="RESOLVED">Đã xử lý</option>
                    <option value="REJECTED">Từ chối</option>
                  </Select>
                </FormControl>
                <FormControl isRequired={status !== 'IN_PROGRESS'}>
                  <FormLabel>Trả lời cư dân</FormLabel>
                  <Textarea rows={4} maxLength={2000} value={reply} onChange={(e) => setReply(e.target.value)}
                    placeholder="Nội dung sẽ gửi tới cư dân qua thông báo" />
                </FormControl>
              </Stack>
            )}
          </ModalBody>
          <ModalFooter gap={2}>
            <Button variant="ghost" onClick={() => setCurrent(null)}>Đóng</Button>
            <Button colorScheme="blue" isLoading={saving} onClick={save}
              isDisabled={status !== 'IN_PROGRESS' && !reply.trim()}>Lưu và báo cư dân</Button>
          </ModalFooter>
        </ModalContent>
      </Modal>
    </Stack>
  );
}
