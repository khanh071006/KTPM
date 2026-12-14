import { useCallback, useEffect, useState } from 'react';
import {
  Alert, AlertIcon, Badge, Box, Button, Heading, HStack, Progress, SimpleGrid, Spinner, Stack, Stat,
  StatHelpText, StatLabel, StatNumber, Table, TableContainer, Tbody, Td, Text, Th, Thead, Tr,
} from '@chakra-ui/react';
import { useNavigate } from 'react-router-dom';
import Card from 'components/card/Card';
import api from 'services/apiConfig';
import { APARTMENT_STATUS, APARTMENT_TYPE, CHANGE_TYPE, RESIDENT_STATUS, label, money } from 'variables/labels';

function Tile({ title, value, help, color }) {
  return (
    <Stat as={Card} p={4}>
      <StatLabel>{title}</StatLabel>
      <StatNumber color={color}>{value}</StatNumber>
      {help && <StatHelpText mb={0}>{help}</StatHelpText>}
    </Stat>
  );
}

/** Thanh tỉ lệ cho một nhóm (căn theo tình trạng, nhân khẩu theo cư trú...). */
function Bars({ title, data, labels, colors = {} }) {
  const entries = Object.entries(data || {});
  const total = entries.reduce((s, [, v]) => s + v, 0);
  return (
    <Card p={5}>
      <Heading size="sm" mb={3}>{title}</Heading>
      {total === 0 ? <Text color="gray.500">Chưa có dữ liệu.</Text> : (
        <Stack spacing={3}>
          {entries.map(([k, v]) => (
            <Box key={k}>
              <HStack justify="space-between" fontSize="sm">
                <Text>{labels ? label(labels, k) : k}</Text>
                <Text fontWeight="600">{v} ({Math.round((v * 100) / total)}%)</Text>
              </HStack>
              <Progress value={(v * 100) / total} size="sm" borderRadius="full" colorScheme={colors[k] || 'blue'} />
            </Box>
          ))}
        </Stack>
      )}
    </Card>
  );
}

/** Tổng quan tòa nhà cho Ban quản lý: căn hộ, hộ, nhân khẩu, biến động, xe, công nợ. */
export default function BuildingOverview() {
  const navigate = useNavigate();
  const [data, setData] = useState(null);
  const [error, setError] = useState('');

  const load = useCallback(() => {
    setError('');
    api.get('/admin/building/overview')
      .then(({ data: body }) => setData(body))
      .catch(() => setError('Không tải được tổng quan tòa nhà.'));
  }, []);
  useEffect(load, [load]);

  if (error) {
    return (
      <Alert status="error" borderRadius="md"><AlertIcon />{error}
        <Button size="sm" ml={3} variant="outline" onClick={load}>Thử lại</Button>
      </Alert>
    );
  }
  if (!data) return <Box textAlign="center" py={8}><Spinner /></Box>;

  const { apartments: a, residents: r, movements, vehicles: v, finance: f } = data;

  return (
    <Stack spacing={5}>
      <Heading as="h2" size="md">Tổng quan tòa nhà</Heading>

      <SimpleGrid columns={{ base: 2, md: 3, xl: 6 }} spacing={4}>
        <Tile title="Căn hộ" value={a.total} help={`Lấp đầy ${a.occupancyRate}%`} />
        <Tile title="Hộ đang ở" value={a.households} help={`${a.byStatus.RENT} căn cho thuê`} />
        <Tile title="Nhân khẩu" value={r.total} help={`${r.householdHeads} chủ hộ`} />
        <Tile title="Phương tiện" value={v.total} help={`${v.cars} ô tô · ${v.motorbikes} xe máy`} />
        <Tile title="Đã thu tháng này" value={money(f.collectedThisMonth)} color="green.500" />
        <Tile title="Còn phải thu" value={money(f.unpaidTotal)} help={`${f.unpaidCount} hóa đơn · ${f.pendingTransfers} chờ xác nhận CK`}
          color={f.unpaidTotal > 0 ? 'orange.500' : undefined} />
      </SimpleGrid>

      <SimpleGrid columns={{ base: 1, md: 2, xl: 4 }} spacing={5}>
        <Bars title="Căn hộ theo tình trạng" data={a.byStatus} labels={APARTMENT_STATUS}
          colors={{ OCCUPIED: 'green', RENT: 'purple', VACANT: 'gray' }} />
        <Bars title="Căn hộ theo loại" data={a.byType} labels={APARTMENT_TYPE} />
        <Bars title="Nhân khẩu theo cư trú" data={r.byStatus} labels={RESIDENT_STATUS}
          colors={{ THUONGTRU: 'green', TAMTRU: 'orange', TAMVANG: 'gray' }} />
        <Bars title="Nhân khẩu theo giới tính" data={r.byGender} />
      </SimpleGrid>

      <SimpleGrid columns={{ base: 1, xl: 2 }} spacing={5}>
        <Card p={5}>
          <HStack justify="space-between" mb={3}>
            <Heading size="sm">Nợ quá hạn theo tuổi nợ</Heading>
            <Badge colorScheme={f.overdueTotal > 0 ? 'red' : 'green'}>{money(f.overdueTotal)} · {f.overdueCount} HĐ</Badge>
          </HStack>
          <TableContainer>
            <Table size="sm">
              <Thead><Tr><Th>Quá hạn (ngày)</Th><Th isNumeric>Số hóa đơn</Th><Th isNumeric>Số tiền</Th></Tr></Thead>
              <Tbody>
                {f.overdueAging.map((b) => (
                  <Tr key={b.range}><Td>{b.range}</Td><Td isNumeric>{b.count}</Td><Td isNumeric>{money(b.amount)}</Td></Tr>
                ))}
              </Tbody>
            </Table>
          </TableContainer>
        </Card>
        <Card p={5}>
          <HStack justify="space-between" mb={3}>
            <Heading size="sm">Căn nợ nhiều nhất</Heading>
            <Button size="xs" variant="outline" onClick={() => navigate('/admin/unpaid-households')}>Xem hộ chưa nộp</Button>
          </HStack>
          {f.topDebtors.length === 0 ? <Text color="green.500">Không căn nào còn nợ.</Text> : (
            <TableContainer>
              <Table size="sm">
                <Thead><Tr><Th>Căn</Th><Th isNumeric>Số HĐ</Th><Th isNumeric>Còn nợ</Th><Th isNumeric>Trong đó quá hạn</Th></Tr></Thead>
                <Tbody>
                  {f.topDebtors.map((d) => (
                    <Tr key={d.apartmentNumber}>
                      <Td fontWeight="600">{d.apartmentNumber}</Td>
                      <Td isNumeric>{d.bills}</Td>
                      <Td isNumeric>{money(d.amount)}</Td>
                      <Td isNumeric color={d.overdueAmount > 0 ? 'red.500' : undefined}>{money(d.overdueAmount)}</Td>
                    </Tr>
                  ))}
                </Tbody>
              </Table>
            </TableContainer>
          )}
        </Card>
      </SimpleGrid>

      <SimpleGrid columns={{ base: 1, xl: 2 }} spacing={5}>
        <Card p={5}>
          <Heading size="sm" mb={3}>Biến động nhân khẩu 6 tháng gần nhất</Heading>
          <TableContainer>
            <Table size="sm">
              <Thead>
                <Tr><Th>Tháng</Th>{Object.keys(CHANGE_TYPE).map((k) => <Th key={k} isNumeric>{CHANGE_TYPE[k]}</Th>)}</Tr>
              </Thead>
              <Tbody>
                {movements.map((m) => (
                  <Tr key={m.month}>
                    <Td>{m.month.slice(5)}/{m.month.slice(0, 4)}</Td>
                    {Object.keys(CHANGE_TYPE).map((k) => <Td key={k} isNumeric>{m[k] || 0}</Td>)}
                  </Tr>
                ))}
              </Tbody>
            </Table>
          </TableContainer>
        </Card>
        <Card p={5}>
          <Heading size="sm" mb={3}>Theo tầng</Heading>
          <TableContainer maxH="320px" overflowY="auto">
            <Table size="sm">
              <Thead><Tr><Th>Tầng</Th><Th isNumeric>Tổng</Th><Th isNumeric>Đang ở</Th><Th isNumeric>Cho thuê</Th><Th isNumeric>Trống</Th></Tr></Thead>
              <Tbody>
                {a.byFloor.map((fl) => (
                  <Tr key={fl.floor}>
                    <Td>{fl.floor}</Td><Td isNumeric>{fl.total}</Td><Td isNumeric>{fl.occupied}</Td>
                    <Td isNumeric>{fl.rent}</Td><Td isNumeric>{fl.vacant}</Td>
                  </Tr>
                ))}
              </Tbody>
            </Table>
          </TableContainer>
        </Card>
      </SimpleGrid>
    </Stack>
  );
}
