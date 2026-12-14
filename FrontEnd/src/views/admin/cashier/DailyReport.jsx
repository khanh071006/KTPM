import { useCallback, useEffect, useState } from 'react';
import {
  Alert, AlertIcon, Badge, Box, Button, FormControl, FormLabel, Heading, HStack, Input, SimpleGrid, Spinner,
  Stack, Stat, StatLabel, StatNumber, Table, TableContainer, Tbody, Td, Text, Th, Thead, Tr,
} from '@chakra-ui/react';
import Card from 'components/card/Card';
import api from 'services/apiConfig';
import { money } from 'variables/labels';

const today = () => {
  const d = new Date();
  return d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0');
};

function GroupTable({ title, keyName, label, rows }) {
  return (
    <Card p={5}>
      <Heading size="sm" mb={3}>{title}</Heading>
      {rows.length === 0 ? <Text color="gray.500">Không có dữ liệu.</Text> : (
        <TableContainer>
          <Table size="sm">
            <Thead><Tr><Th>{label}</Th><Th isNumeric>Số phiếu</Th><Th isNumeric>Số tiền</Th></Tr></Thead>
            <Tbody>
              {rows.map((r) => (
                <Tr key={r[keyName]}><Td>{r[keyName]}</Td><Td isNumeric>{r.count}</Td><Td isNumeric>{money(r.total)}</Td></Tr>
              ))}
            </Tbody>
          </Table>
        </TableContainer>
      )}
    </Card>
  );
}

/** Báo cáo cuối ngày của thu ngân: tổng thu, tiền mặt và chuyển khoản, theo người thu và theo khoản. */
export default function DailyReport() {
  const [day, setDay] = useState(today());
  const [report, setReport] = useState(null);
  const [error, setError] = useState('');

  const load = useCallback(() => {
    setReport(null);
    setError('');
    api.get('/admin/cashier/daily-report', { params: { date: day } })
      .then(({ data }) => setReport(data))
      .catch(() => setError('Không tải được báo cáo.'));
  }, [day]);

  useEffect(load, [load]);

  return (
    <Stack spacing={5}>
      <HStack align="end" spacing={3}>
        <FormControl maxW="220px">
          <FormLabel>Ngày</FormLabel>
          <Input type="date" value={day} max={today()} onChange={(e) => setDay(e.target.value)} />
        </FormControl>
        <Button variant="outline" onClick={load}>Tải lại</Button>
        <Button variant="outline" onClick={() => window.print()} isDisabled={!report}>In báo cáo</Button>
      </HStack>
      {error && <Alert status="error" borderRadius="md"><AlertIcon />{error}</Alert>}
      {!report && !error && <Box textAlign="center" py={8}><Spinner /></Box>}
      {report && (
        <>
          <SimpleGrid columns={{ base: 2, md: report.unknown ? 5 : 4 }} spacing={4}>
            <Stat as={Card} p={4}><StatLabel>Tổng thu</StatLabel><StatNumber>{money(report.total)}</StatNumber></Stat>
            <Stat as={Card} p={4}><StatLabel>Số phiếu</StatLabel><StatNumber>{report.count}</StatNumber></Stat>
            <Stat as={Card} p={4}><StatLabel>Tiền mặt tại quầy</StatLabel><StatNumber>{money(report.cash)}</StatNumber></Stat>
            <Stat as={Card} p={4}><StatLabel>Chuyển khoản</StatLabel><StatNumber>{money(report.transfer)}</StatNumber></Stat>
            {report.unknown > 0 && (
              <Stat as={Card} p={4}><StatLabel>Chưa xác định</StatLabel><StatNumber>{money(report.unknown)}</StatNumber></Stat>
            )}
          </SimpleGrid>
          <SimpleGrid columns={{ base: 1, lg: 2 }} spacing={5}>
            <GroupTable title="Theo người thu" keyName="collectedBy" label="Tài khoản" rows={report.byCollector} />
            <GroupTable title="Theo khoản thu" keyName="feeName" label="Khoản thu" rows={report.byFee} />
          </SimpleGrid>
          <Card p={5}>
            <Heading size="sm" mb={3}>Chi tiết phiếu thu</Heading>
            {report.items.length === 0 ? <Text color="gray.500">Chưa có phiếu thu nào trong ngày.</Text> : (
              <TableContainer>
                <Table size="sm">
                  <Thead>
                    <Tr><Th>Giờ</Th><Th>Số phiếu</Th><Th>Căn</Th><Th>Khoản thu</Th><Th>Người nộp</Th><Th>Hình thức</Th><Th>Thu ngân</Th><Th isNumeric>Số tiền</Th></Tr>
                  </Thead>
                  <Tbody>
                    {report.items.map((r) => (
                      <Tr key={r.id}>
                        <Td>{r.time ? new Date(r.time).toLocaleTimeString('vi-VN', { hour: '2-digit', minute: '2-digit' }) : ''}</Td>
                        <Td>{r.id}</Td>
                        <Td>{r.apartmentNumber}</Td>
                        <Td>{r.feeName}</Td>
                        <Td>{r.payerName}</Td>
                        <Td><Badge colorScheme={r.method === 'TRANSFER' ? 'purple' : r.method === 'CASH' ? 'green' : 'gray'}>{r.method === 'TRANSFER' ? 'Chuyển khoản' : r.method === 'CASH' ? 'Tiền mặt' : 'Chưa xác định'}</Badge></Td>
                        <Td>{r.collectedBy}</Td>
                        <Td isNumeric>{money(r.amount)}</Td>
                      </Tr>
                    ))}
                  </Tbody>
                </Table>
              </TableContainer>
            )}
          </Card>
        </>
      )}
    </Stack>
  );
}
