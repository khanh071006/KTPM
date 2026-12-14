import { useCallback, useEffect, useState } from 'react';
import {
  Alert, AlertIcon, Badge, Box, Button, FormControl, FormLabel, Heading, HStack, Input, Select, SimpleGrid,
  Spinner, Stack, Text, Textarea, useToast,
} from '@chakra-ui/react';
import Card from 'components/card/Card';
import api from 'services/apiConfig';
import { FEEDBACK_CATEGORY, FEEDBACK_STATUS } from 'variables/labels';
import useHousehold from 'views/user/household/useHousehold';

const empty = { apartmentNumber: '', category: '', title: '', content: '' };

/** Cư dân gửi phản ánh / yêu cầu cho Ban quản lý và theo dõi trả lời. */
export default function ResidentFeedback() {
  const toast = useToast();
  const { data: household } = useHousehold();
  const apartments = (household?.apartments || []).map((a) => a.apartmentNumber);
  const [form, setForm] = useState(empty);
  const [items, setItems] = useState(null);
  const [error, setError] = useState('');
  const [sending, setSending] = useState(false);

  const load = useCallback(() => {
    api.get('/user/feedback').then(({ data }) => setItems(data))
      .catch(() => setError('Không tải được danh sách phản ánh.'));
  }, []);
  useEffect(load, [load]);

  useEffect(() => {
    if (apartments.length === 1 && !form.apartmentNumber) {
      setForm((f) => ({ ...f, apartmentNumber: apartments[0] }));
    }
  }, [apartments, form.apartmentNumber]);

  const set = (key) => (e) => setForm((f) => ({ ...f, [key]: e.target.value }));

  const submit = async (e) => {
    e.preventDefault();
    setSending(true);
    setError('');
    try {
      await api.post('/user/feedback', form);
      toast({ title: 'Đã gửi phản ánh', description: 'Ban quản lý sẽ phản hồi qua thông báo.', status: 'success', duration: 3000, isClosable: true });
      setForm({ ...empty, apartmentNumber: form.apartmentNumber });
      load();
    } catch (err) {
      setError(err.response?.data?.message || 'Không gửi được. Vui lòng thử lại.');
    } finally {
      setSending(false);
    }
  };

  return (
    <Stack spacing={5} pt={{ base: '130px', md: '80px' }}>
      <Card p={5} as="form" onSubmit={submit}>
        <Heading size="sm" mb={4}>Gửi phản ánh, yêu cầu tới Ban quản lý</Heading>
        {error && <Alert status="error" borderRadius="md" mb={3}><AlertIcon />{error}</Alert>}
        <SimpleGrid columns={{ base: 1, md: 2 }} spacing={4}>
          <FormControl isRequired>
            <FormLabel>Căn hộ</FormLabel>
            <Select placeholder="Chọn căn hộ" value={form.apartmentNumber} onChange={set('apartmentNumber')}>
              {apartments.map((a) => <option key={a} value={a}>{a}</option>)}
            </Select>
          </FormControl>
          <FormControl isRequired>
            <FormLabel>Loại</FormLabel>
            <Select placeholder="Chọn loại" value={form.category} onChange={set('category')}>
              {Object.entries(FEEDBACK_CATEGORY).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
            </Select>
          </FormControl>
        </SimpleGrid>
        <FormControl isRequired mt={4}>
          <FormLabel>Tiêu đề</FormLabel>
          <Input maxLength={200} value={form.title} onChange={set('title')} placeholder="VD: Vòi nước bếp bị rò rỉ" />
        </FormControl>
        <FormControl isRequired mt={4}>
          <FormLabel>Nội dung</FormLabel>
          <Textarea maxLength={2000} rows={4} value={form.content} onChange={set('content')}
            placeholder="Mô tả cụ thể, thời gian thuận tiện để Ban quản lý liên hệ…" />
        </FormControl>
        <HStack justify="flex-end" mt={4}>
          <Button type="submit" colorScheme="blue" isLoading={sending}
            isDisabled={!form.apartmentNumber || !form.category || !form.title.trim() || !form.content.trim()}>
            Gửi phản ánh
          </Button>
        </HStack>
      </Card>

      <Card p={5}>
        <Heading size="sm" mb={4}>Phản ánh đã gửi</Heading>
        {!items ? <Box textAlign="center" py={6}><Spinner /></Box> : items.length === 0 ? (
          <Text color="gray.500">Bạn chưa gửi phản ánh nào.</Text>
        ) : (
          <Stack spacing={4}>
            {items.map((f) => (
              <Box key={f.id} borderWidth="1px" borderRadius="md" p={4}>
                <HStack justify="space-between" flexWrap="wrap" mb={1}>
                  <Text fontWeight="700">{f.title}</Text>
                  <Badge colorScheme={FEEDBACK_STATUS[f.status]?.color}>{FEEDBACK_STATUS[f.status]?.label || f.status}</Badge>
                </HStack>
                <Text fontSize="xs" color="gray.500" mb={2}>
                  #{f.id} · Căn {f.apartmentNumber} · {FEEDBACK_CATEGORY[f.category] || f.category} · {new Date(f.createdAt).toLocaleString('vi-VN')}
                </Text>
                <Text whiteSpace="pre-wrap">{f.content}</Text>
                {f.reply && (
                  <Box mt={3} p={3} bg="blue.50" borderRadius="md">
                    <Text fontSize="sm" fontWeight="600">Ban quản lý trả lời ({new Date(f.repliedAt).toLocaleString('vi-VN')}):</Text>
                    <Text fontSize="sm" whiteSpace="pre-wrap">{f.reply}</Text>
                  </Box>
                )}
              </Box>
            ))}
          </Stack>
        )}
      </Card>
    </Stack>
  );
}
