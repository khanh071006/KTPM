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
  Textarea,
  Th,
  Thead,
  Tr,
  useToast,
} from '@chakra-ui/react';
import { useEffect, useState } from 'react';
import api from '../../../services/apiConfig';
import { formatDate } from 'variables/displayLabels';

const CHANGE_LABELS = {
  MOVE_IN: { label: 'Chuyển đến', color: 'green' },
  MOVE_OUT: { label: 'Chuyển đi', color: 'red' },
  TEMPORARY_RESIDENCE: { label: 'Tạm trú', color: 'blue' },
  TEMPORARY_ABSENCE: { label: 'Tạm vắng', color: 'orange' },
};

const emptyForm = {
  residentId: '',
  apartmentNumber: '',
  changeType: 'MOVE_IN',
  startDate: '',
  endDate: '',
  reason: '',
};

export default function ResidentChanges() {
  const [rows, setRows] = useState([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const [filterResidentId, setFilterResidentId] = useState('');
  const [filterApartment, setFilterApartment] = useState('');
  const [filterType, setFilterType] = useState('');

  const [isOpen, setIsOpen] = useState(false);
  const [form, setForm] = useState(emptyForm);
  const [saving, setSaving] = useState(false);
  const [residents, setResidents] = useState([]);
  const toast = useToast();

  async function fetchHistory(rId = filterResidentId, apt = filterApartment, type = filterType) {
    setLoading(true);
    setError('');
    try {
      const token = localStorage.getItem('token');
      const params = {};
      if (rId && rId.trim()) params.residentId = rId.trim();
      if (apt && apt.trim()) params.apartmentNumber = apt.trim();
      if (type) params.changeType = type;

      const res = await api.get('/admin/resident-changes', { params });
      setRows(Array.isArray(res.data) ? res.data : []);
    } catch (err) {
      setError(err.response?.data?.message || 'Không tải được lịch sử biến đổi nhân khẩu.');
    } finally {
      setLoading(false);
    }
  }

  async function fetchResidents() {
      try {
        const res = await api.get('/residents/admin/filter');
        setResidents(Array.isArray(res.data) ? res.data : []);
      } catch {
        setResidents([]);
      }
    }

    useEffect(() => {
      fetchHistory('', '', '');
      fetchResidents();
    }, []);

  function handleFilter(e) {
    e.preventDefault();
    fetchHistory(filterResidentId, filterApartment, filterType);
  }

  function handleReset() {
    setFilterResidentId('');
    setFilterApartment('');
    setFilterType('');
    fetchHistory('', '', '');
  }

  async function handleSubmit() {
    if (!form.residentId || !form.apartmentNumber.trim() || !form.startDate) {
      toast({
        title: 'Thiếu thông tin',
        description: 'Vui lòng nhập mã cư dân, mã căn hộ và ngày bắt đầu.',
        status: 'error',
        duration: 3000,
        isClosable: true,
      });
      return;
    }

    setSaving(true);
    try {
      const token = localStorage.getItem('token');
      await api.post('/admin/resident-changes', {
           residentId: Number(form.residentId),
           apartmentNumber: form.apartmentNumber.trim(),
           changeType: form.changeType,
           startDate: form.startDate,
           endDate: form.endDate || null,
           reason: form.reason.trim() || null,
         });
      toast({
        title: 'Thành công',
        description: 'Đã ghi nhận biến đổi nhân khẩu.',
        status: 'success',
        duration: 3000,
        isClosable: true,
      });
      setIsOpen(false);
      setForm(emptyForm);
      fetchHistory();
    } catch (err) {
      toast({
        title: 'Lỗi',
        description: err.response?.data?.message || 'Không thể lưu biến đổi nhân khẩu.',
        status: 'error',
        duration: 3000,
        isClosable: true,
      });
    } finally {
      setSaving(false);
    }
  }

  return (
    <Box pt={{ base: '130px', md: '80px', xl: '80px' }}>
      <Box bg="white" borderRadius="16px" p={6} boxShadow="sm">
        <Flex justify="space-between" align="center" wrap="wrap" gap={4} mb={5}>
          <Heading size="md">Biến đổi nhân khẩu (Tạm trú / Tạm vắng)</Heading>
          <Button colorScheme="blue" onClick={() => setIsOpen(true)}>
            + Ghi nhận biến đổi
          </Button>
        </Flex>

        <Box as="form" onSubmit={handleFilter} mb={5}>
          <HStack spacing={4} align="flex-end" wrap="wrap">
            <FormControl maxW="180px">
              <FormLabel fontSize="sm">Mã cư dân</FormLabel>
              <Input
                placeholder="VD: 1"
                value={filterResidentId}
                onChange={(e) => setFilterResidentId(e.target.value)}
              />
            </FormControl>

            <FormControl maxW="180px">
              <FormLabel fontSize="sm">Mã căn hộ</FormLabel>
              <Input
                placeholder="VD: A0001"
                value={filterApartment}
                onChange={(e) => setFilterApartment(e.target.value)}
              />
            </FormControl>

            <FormControl maxW="200px">
              <FormLabel fontSize="sm">Loại biến đổi</FormLabel>
              <Select
                placeholder="Tất cả"
                value={filterType}
                onChange={(e) => setFilterType(e.target.value)}
              >
                <option value="MOVE_IN">Chuyển đến</option>
                <option value="MOVE_OUT">Chuyển đi</option>
                <option value="TEMPORARY_RESIDENCE">Tạm trú</option>
                <option value="TEMPORARY_ABSENCE">Tạm vắng</option>
              </Select>
            </FormControl>

            <Button type="submit" colorScheme="blue">
              Lọc lịch sử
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
                  <Th>Cư dân</Th>
                  <Th>Căn hộ</Th>
                  <Th>Loại biến đổi</Th>
                  <Th>Từ ngày</Th>
                  <Th>Đến ngày</Th>
                  <Th>Lý do</Th>
                  <Th>Người ghi nhận</Th>
                </Tr>
              </Thead>
              <Tbody>
                {rows.length === 0 ? (
                  <Tr>
                    <Td colSpan={8} textAlign="center" py={6} color="gray.500">
                      Chưa có lịch sử biến đổi nhân khẩu nào.
                    </Td>
                  </Tr>
                ) : (
                  rows.map((row, idx) => {
                    const info = CHANGE_LABELS[row.changeType] || { label: row.changeType, color: 'gray' };
                    return (
                      <Tr key={row.id}>
                        <Td>{idx + 1}</Td>
                        <Td fontWeight="semibold">
                          {row.residentName} (#{row.residentId})
                        </Td>
                        <Td>{row.apartmentNumber}</Td>
                        <Td>
                          <Badge colorScheme={info.color}>{info.label}</Badge>
                        </Td>
                        <Td>{formatDate(row.startDate)}</Td>
                        <Td>{formatDate(row.endDate)}</Td>
                        <Td>{row.reason || '—'}</Td>
                        <Td>{row.createdBy}</Td>
                      </Tr>
                    );
                  })
                )}
              </Tbody>
            </Table>
          </Box>
        )}
      </Box>

      <Modal isOpen={isOpen} onClose={() => setIsOpen(false)}>
        <ModalOverlay />
        <ModalContent>
          <ModalHeader>Ghi nhận biến đổi nhân khẩu</ModalHeader>
          <ModalCloseButton />
          <ModalBody>
            <FormControl mb={3} isRequired>
              <FormLabel>Cư dân</FormLabel>
              <Select
                placeholder="-- Chọn cư dân --"
                value={form.residentId}
                onChange={(e) => setForm({ ...form, residentId: e.target.value })}
              >
                {residents.map((r) => (
                  <option key={r.id} value={r.id}>
                    {r.fullName} (#{r.id}{r.apartmentNumbers ? ` - ${r.apartmentNumbers}` : ''})
                  </option>
                ))}
              </Select>
            </FormControl>

            <FormControl mb={3} isRequired>
              <FormLabel>Mã căn hộ</FormLabel>
              <Input
                placeholder="VD: A0001"
                value={form.apartmentNumber}
                onChange={(e) => setForm({ ...form, apartmentNumber: e.target.value })}
              />
            </FormControl>

            <FormControl mb={3} isRequired>
              <FormLabel>Loại biến đổi</FormLabel>
              <Select
                value={form.changeType}
                onChange={(e) => setForm({ ...form, changeType: e.target.value })}
              >
                <option value="MOVE_IN">Chuyển đến</option>
                <option value="MOVE_OUT">Chuyển đi</option>
                <option value="TEMPORARY_RESIDENCE">Tạm trú</option>
                <option value="TEMPORARY_ABSENCE">Tạm vắng</option>
              </Select>
            </FormControl>

            <FormControl mb={3} isRequired>
              <FormLabel>Từ ngày</FormLabel>
              <Input
                type="date"
                value={form.startDate}
                onChange={(e) => setForm({ ...form, startDate: e.target.value })}
              />
            </FormControl>

            <FormControl
              mb={3}
              isRequired={
                form.changeType === 'TEMPORARY_RESIDENCE' ||
                form.changeType === 'TEMPORARY_ABSENCE'
              }
            >
              <FormLabel>Đến ngày (bắt buộc nếu Tạm trú / Tạm vắng)</FormLabel>
              <Input
                type="date"
                value={form.endDate}
                onChange={(e) => setForm({ ...form, endDate: e.target.value })}
              />
            </FormControl>

            <FormControl>
              <FormLabel>Lý do</FormLabel>
              <Textarea
                rows={3}
                value={form.reason}
                onChange={(e) => setForm({ ...form, reason: e.target.value })}
              />
            </FormControl>
          </ModalBody>
          <ModalFooter>
            <Button variant="ghost" mr={3} onClick={() => setIsOpen(false)}>
              Hủy
            </Button>
            <Button colorScheme="blue" isLoading={saving} onClick={handleSubmit}>
              Lưu biến đổi
            </Button>
          </ModalFooter>
        </ModalContent>
      </Modal>
    </Box>
  );
}