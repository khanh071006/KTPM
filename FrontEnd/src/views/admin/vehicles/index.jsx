import { useCallback, useEffect, useState } from 'react';
import {
  Alert, AlertIcon, AlertTitle, Badge, Button, FormControl, FormLabel, Heading,
  HStack, Select, SimpleGrid, Stack, Stat, StatHelpText, StatLabel, StatNumber,
  Table, TableContainer, Tbody, Td, Text, Th, Thead, Tr,
} from '@chakra-ui/react';
import Card from 'components/card/Card';
import { listPaymentApartments } from 'services/paymentsApi';
import { getParkingFee, listVehicles } from 'services/vehiclesApi';
import { ParkingBillDialog, VehicleDeleteDialog, VehicleForm } from './VehicleDialogs';

const money = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' });
const columns = ['Biển số', 'Loại xe', 'Căn hộ', 'Ghi chú', 'Thao tác'];

function useResource(load, revision = 0) {
  const [attempt, setAttempt] = useState(0);
  const [result, setResult] = useState(null);

  useEffect(() => {
    const controller = new AbortController();
    load(controller.signal)
      .then((data) => {
        if (!controller.signal.aborted) setResult({ data, load, revision, attempt });
      })
      .catch(() => {
        if (!controller.signal.aborted) setResult({ failed: true, load, revision, attempt });
      });
    return () => controller.abort();
  }, [load, revision, attempt]);

  const current = result?.load === load && result.revision === revision && result.attempt === attempt
    ? result
    : {};
  return { ...current, retry: () => setAttempt((value) => value + 1) };
}

function LoadState({ resource, label }) {
  if (!resource.failed) return <Text role="status">Đang tải {label}…</Text>;
  return (
    <Alert status="error" gap={2} flexWrap="wrap" borderRadius="md">
      <AlertIcon />Không tải được {label}.
      <Button variant="outline" size="sm" onClick={resource.retry}>Thử lại</Button>
    </Alert>
  );
}

function ParkingSummary({ resource, onGenerate }) {
  const fee = resource.data;
  return (
    <Card className="bluemoon-panel" p={{ base: 4, md: 6 }} gap={4} minW={0}>
      <HStack justify="space-between" wrap="wrap">
        <Heading className="bluemoon-title" as="h2" size="md">Phí gửi xe hằng tháng</Heading>
        <Button className="bluemoon-primary" colorScheme="blue" isDisabled={!fee} onClick={onGenerate}>Tạo hóa đơn phí gửi xe</Button>
      </HStack>
      {fee ? (
        <SimpleGrid columns={{ base: 1, sm: 3 }} spacing={3}>
          <Stat className="bluemoon-stat" borderWidth="1px" borderRadius="md" p={3}>
            <StatLabel>Xe máy</StatLabel>
            <StatNumber>{fee.motorbikeCount}</StatNumber>
            <StatHelpText mb={0}>{money.format(fee.motorbikePrice)}/xe/tháng</StatHelpText>
          </Stat>
          <Stat className="bluemoon-stat" borderWidth="1px" borderRadius="md" p={3}>
            <StatLabel>Ô tô</StatLabel>
            <StatNumber>{fee.carCount}</StatNumber>
            <StatHelpText mb={0}>{money.format(fee.carPrice)}/xe/tháng</StatHelpText>
          </Stat>
          <Stat className="bluemoon-stat" borderWidth="1px" borderRadius="md" p={3}>
            <StatLabel>Tổng ước tính theo xe đăng ký</StatLabel>
            <StatNumber>{money.format(fee.expectedTotal)}</StatNumber>
            <StatHelpText mb={0}>{fee.householdCount} căn hộ có xe</StatHelpText>
          </Stat>
        </SimpleGrid>
      ) : <LoadState resource={resource} label="thông tin phí gửi xe" />}
    </Card>
  );
}

export default function VehiclesPage() {
  const [apartmentNumber, setApartmentNumber] = useState('');
  const [revision, setRevision] = useState(0);
  const [dialog, setDialog] = useState(null);
  const [notice, setNotice] = useState(null);
  const loadVehicles = useCallback((signal) => listVehicles(apartmentNumber, signal), [apartmentNumber]);
  const vehicles = useResource(loadVehicles, revision);
  const parking = useResource(getParkingFee, revision);
  const apartments = useResource(listPaymentApartments);
  const eligible = apartments.data?.filter((apartment) => apartment.status !== 'VACANT') ?? [];

  function open(nextDialog) {
    setNotice(null);
    setDialog(nextDialog);
  }

  function close() {
    setDialog(null);
  }

  function vehicleChanged(message) {
    close();
    setNotice({ message, status: 'success' });
    setRevision((current) => current + 1);
  }

  function billsGenerated(result) {
    close();
    setNotice({
      message: result.message,
      status: result.createdCount > 0 ? 'success' : 'info',
      details: result.createdCount > 0
        ? 'Tổng hóa đơn mới ' + money.format(result.totalAmount) + ' · Hạn nộp ' + result.dueDate.split('-').reverse().join('/')
        : '',
    });
  }

  return (
    <Stack as="section" className="bluemoon-workspace" pt={{ base: '130px', md: '80px' }} spacing={4}>
      {notice && (
        <Alert status={notice.status} role="status" borderRadius="md">
          <AlertIcon />
          <Stack spacing={0}>
            <AlertTitle>{notice.message}</AlertTitle>
            {notice.details && <Text fontSize="sm">{notice.details}</Text>}
          </Stack>
        </Alert>
      )}
      <ParkingSummary resource={parking} onGenerate={() => open({ kind: 'billing' })} />
      <Card className="bluemoon-panel" p={{ base: 4, md: 6 }} gap={4} minW={0}>
        <HStack justify="space-between" gap={3} wrap="wrap">
          <Heading className="bluemoon-title" as="h2" size="md">Danh sách phương tiện</Heading>
          <Button className="bluemoon-primary" colorScheme="blue" isDisabled={!eligible.length} onClick={() => open({ kind: 'edit' })}>
            Thêm phương tiện
          </Button>
        </HStack>
        {apartments.data ? (
          <FormControl className="bluemoon-controls" maxW="320px">
            <FormLabel>Lọc theo căn hộ</FormLabel>
            <Select value={apartmentNumber} onChange={(event) => setApartmentNumber(event.target.value)}>
              <option value="">Tất cả căn hộ</option>
              {apartments.data.map(({ apartmentNumber }) => (
                <option key={apartmentNumber} value={apartmentNumber}>{apartmentNumber}</option>
              ))}
            </Select>
          </FormControl>
        ) : <LoadState resource={apartments} label="danh sách căn hộ" />}
        {apartments.data && !eligible.length && <Text fontSize="sm">Chưa có căn hộ đang có người ở để đăng ký xe.</Text>}
        {!vehicles.data ? <LoadState resource={vehicles} label="danh sách phương tiện" /> : (
          vehicles.data.length ? (
            <TableContainer className="bluemoon-table">
              <Table size="sm" aria-label="Danh sách phương tiện">
                <Thead><Tr>{columns.map((column) => <Th key={column} scope="col">{column}</Th>)}</Tr></Thead>
                <Tbody>
                  {vehicles.data.map((vehicle) => (
                    <Tr key={vehicle.id}>
                      <Td fontWeight="semibold">{vehicle.licensePlate}</Td>
                      <Td><Badge colorScheme={vehicle.type === 'O_TO' ? 'purple' : 'blue'}>{vehicle.typeLabel}</Badge></Td>
                      <Td>{vehicle.apartmentNumber}</Td>
                      <Td whiteSpace="normal" overflowWrap="anywhere" minW="120px">{vehicle.note || '—'}</Td>
                      <Td>
                        <HStack>
                          <Button size="sm" variant="ghost" aria-label={'Sửa xe ' + vehicle.licensePlate}
                            isDisabled={!eligible.length} onClick={() => open({ kind: 'edit', vehicle })}>Sửa</Button>
                          <Button size="sm" variant="ghost" colorScheme="red" aria-label={'Xóa xe ' + vehicle.licensePlate}
                            onClick={() => open({ kind: 'delete', vehicle })}>Xóa</Button>
                        </HStack>
                      </Td>
                    </Tr>
                  ))}
                </Tbody>
              </Table>
            </TableContainer>
          ) : <Text>{apartmentNumber ? 'Căn hộ này chưa có phương tiện.' : 'Chưa có phương tiện.'}</Text>
        )}
      </Card>
      {dialog?.kind === 'edit' && (
        <VehicleForm vehicle={dialog.vehicle} apartments={eligible} onClose={close}
          onSaved={(vehicle) => vehicleChanged((dialog.vehicle ? 'Đã cập nhật xe ' : 'Đã thêm xe ') + vehicle.licensePlate + '.')} />
      )}
      {dialog?.kind === 'delete' && (
        <VehicleDeleteDialog vehicle={dialog.vehicle} onClose={close}
          onDeleted={() => vehicleChanged('Đã xóa xe ' + dialog.vehicle.licensePlate + '.')} />
      )}
      {dialog?.kind === 'billing' && <ParkingBillDialog onClose={close} onGenerated={billsGenerated} />}
    </Stack>
  );
}
