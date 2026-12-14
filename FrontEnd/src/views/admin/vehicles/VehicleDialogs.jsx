import { useRef, useState } from 'react';
import {
  Alert, AlertIcon, Button, FormControl, FormErrorMessage, FormLabel, Input,
  Modal, ModalBody, ModalCloseButton, ModalContent, ModalFooter, ModalHeader,
  ModalOverlay, Select, SimpleGrid, Stack, Text, Textarea,
} from '@chakra-ui/react';
import { deleteVehicle, generateParkingBills, saveVehicle } from 'services/vehiclesApi';

function ActionDialog({ title, action, colorScheme = 'blue', onClose, onSubmit, onSuccess, children }) {
  const [errors, setErrors] = useState({});
  const [message, setMessage] = useState('');
  const [saving, setSaving] = useState(false);
  const lock = useRef(false);

  async function submit(event) {
    event.preventDefault();
    if (lock.current) return;
    const values = Object.fromEntries(new FormData(event.currentTarget));
    if (typeof values.licensePlate === 'string' && !values.licensePlate.trim()) {
      setErrors({ licensePlate: 'Vui lòng nhập biển số.' });
      event.currentTarget.elements.licensePlate.focus();
      return;
    }

    lock.current = true;
    setSaving(true);
    setMessage('');
    setErrors({});
    try {
      onSuccess(await onSubmit(values));
    } catch (error) {
      setErrors(error.response?.data?.errors || {});
      setMessage(error.response?.data?.message || 'Thao tác thất bại. Vui lòng thử lại.');
    } finally {
      lock.current = false;
      setSaving(false);
    }
  }

  return (
    <Modal isOpen onClose={onClose} closeOnEsc={!saving} closeOnOverlayClick={!saving} scrollBehavior="inside">
      <ModalOverlay />
      <ModalContent as="form" onSubmit={submit}>
        <ModalHeader>{title}</ModalHeader>
        <ModalCloseButton aria-label="Đóng" isDisabled={saving} />
        <ModalBody>
          <Stack as="fieldset" spacing={4} disabled={saving}>
            {message && <Alert status="error" borderRadius="md"><AlertIcon />{message}</Alert>}
            {children(errors)}
          </Stack>
        </ModalBody>
        <ModalFooter gap={3}>
          <Button type="button" variant="ghost" onClick={onClose} isDisabled={saving}>Hủy</Button>
          <Button type="submit" colorScheme={colorScheme} isLoading={saving}>{action}</Button>
        </ModalFooter>
      </ModalContent>
    </Modal>
  );
}

export function VehicleForm({ vehicle, apartments, onClose, onSaved }) {
  const apartment = apartments.some(({ apartmentNumber }) => apartmentNumber === vehicle?.apartmentNumber)
    ? vehicle.apartmentNumber
    : '';

  return (
    <ActionDialog title={vehicle ? 'Sửa phương tiện' : 'Thêm phương tiện'} action="Lưu"
      onClose={onClose} onSuccess={onSaved}
      onSubmit={(values) => saveVehicle({
        ...values,
        licensePlate: values.licensePlate.trim(),
        note: values.note.trim() || null,
        cardNumber: values.cardNumber.trim() || null,
        parkingZone: values.parkingZone.trim() || null,
        parkingSlot: values.parkingSlot.trim() || null,
        ownerName: values.ownerName.trim() || null,
      }, vehicle?.id)}>
      {(errors) => (
        <>
          <FormControl isRequired isInvalid={Boolean(errors.licensePlate)}>
            <FormLabel>Biển số</FormLabel>
            <Input name="licensePlate" placeholder="30A-123.45" maxLength={20} defaultValue={vehicle?.licensePlate} />
            <FormErrorMessage>{errors.licensePlate}</FormErrorMessage>
          </FormControl>
          <SimpleGrid columns={{ base: 1, sm: 2 }} spacing={3}>
            <FormControl isRequired isInvalid={Boolean(errors.type)}>
              <FormLabel>Loại xe</FormLabel>
              <Select name="type" placeholder="Chọn loại xe" defaultValue={vehicle?.type || ''}>
                <option value="XE_MAY">Xe máy</option>
                <option value="O_TO">Ô tô</option>
              </Select>
              <FormErrorMessage>{errors.type}</FormErrorMessage>
            </FormControl>
            <FormControl isRequired isInvalid={Boolean(errors.apartmentNumber)}>
              <FormLabel>Căn hộ</FormLabel>
              <Select name="apartmentNumber" placeholder="Chọn căn hộ" defaultValue={apartment}>
                {apartments.map(({ apartmentNumber }) => (
                  <option key={apartmentNumber} value={apartmentNumber}>{apartmentNumber}</option>
                ))}
              </Select>
              <FormErrorMessage>{errors.apartmentNumber}</FormErrorMessage>
            </FormControl>
          </SimpleGrid>
          <SimpleGrid columns={{ base: 1, sm: 2 }} spacing={3}>
            <FormControl isInvalid={Boolean(errors.ownerName)}>
              <FormLabel>Chủ xe</FormLabel>
              <Input name="ownerName" maxLength={100} placeholder="Người đứng tên" defaultValue={vehicle?.ownerName || ''} />
              <FormErrorMessage>{errors.ownerName}</FormErrorMessage>
            </FormControl>
            <FormControl isInvalid={Boolean(errors.cardNumber)}>
              <FormLabel>Số thẻ gửi xe</FormLabel>
              <Input name="cardNumber" maxLength={20} placeholder="VD: T-0012" defaultValue={vehicle?.cardNumber || ''} />
              <FormErrorMessage>{errors.cardNumber}</FormErrorMessage>
            </FormControl>
            <FormControl isInvalid={Boolean(errors.parkingZone)}>
              <FormLabel>Khu đỗ</FormLabel>
              <Input name="parkingZone" list="parking-zones" maxLength={20} placeholder="VD: B1" defaultValue={vehicle?.parkingZone || ''} />
              <datalist id="parking-zones">
                <option value="B1">Hầm B1</option>
                <option value="B2">Hầm B2</option>
                <option value="NGOAI">Bãi ngoài trời</option>
              </datalist>
              <FormErrorMessage>{errors.parkingZone}</FormErrorMessage>
            </FormControl>
            <FormControl isInvalid={Boolean(errors.parkingSlot)}>
              <FormLabel>Vị trí</FormLabel>
              <Input name="parkingSlot" maxLength={20} placeholder="VD: 015" defaultValue={vehicle?.parkingSlot || ''} />
              <FormErrorMessage>{errors.parkingSlot}</FormErrorMessage>
            </FormControl>
          </SimpleGrid>
          <FormControl isInvalid={Boolean(errors.note)}>
            <FormLabel>Ghi chú</FormLabel>
            <Textarea name="note" maxLength={255} defaultValue={vehicle?.note || ''} />
            <FormErrorMessage>{errors.note}</FormErrorMessage>
          </FormControl>
        </>
      )}
    </ActionDialog>
  );
}

export function VehicleDeleteDialog({ vehicle, onClose, onDeleted }) {
  return (
    <ActionDialog title="Xóa phương tiện" action="Xóa xe" colorScheme="red"
      onClose={onClose} onSuccess={onDeleted} onSubmit={() => deleteVehicle(vehicle.id)}>
      {() => (
        <>
          <Text>Xóa xe <strong>{vehicle.licensePlate}</strong> của căn hộ <strong>{vehicle.apartmentNumber}</strong>?</Text>
          <Text fontSize="sm">Xe sẽ không được tính trong các lần lập hóa đơn sau. Hóa đơn đã lập vẫn giữ nguyên.</Text>
        </>
      )}
    </ActionDialog>
  );
}

function formatPeriod(date) {
  return date.getFullYear() + '-' + String(date.getMonth() + 1).padStart(2, '0');
}

export function ParkingBillDialog({ onClose, onGenerated }) {
  const now = new Date();
  const periods = Array.from({ length: 5 }, (_, index) =>
    formatPeriod(new Date(now.getFullYear(), now.getMonth() - 3 + index, 1)));

  return (
    <ActionDialog title="Tạo hóa đơn phí gửi xe" action="Tạo hóa đơn" onClose={onClose}
      onSuccess={onGenerated} onSubmit={({ period }) => generateParkingBills(period)}>
      {(errors) => (
        <>
          <FormControl isRequired isInvalid={Boolean(errors.period)}>
            <FormLabel>Tháng lập hóa đơn</FormLabel>
            <Select name="period" defaultValue={formatPeriod(now)}>
              {periods.map((period) => <option key={period} value={period}>{period.slice(5)}/{period.slice(0, 4)}</option>)}
            </Select>
            <FormErrorMessage>{errors.period}</FormErrorMessage>
          </FormControl>
          <Text fontSize="sm">Áp dụng cho mọi căn hộ đang có người ở và đã đăng ký xe. Các căn đã có hóa đơn phí gửi xe trong tháng này sẽ được bỏ qua.</Text>
        </>
      )}
    </ActionDialog>
  );
}
