import {
  Alert, AlertIcon, Badge, Box, Button, Heading, SimpleGrid, Spinner, Stack, Tab, TabList, TabPanel,
  TabPanels, Table, TableContainer, Tabs, Tbody, Td, Text, Th, Thead, Tr,
} from '@chakra-ui/react';
import Card from 'components/card/Card';
import {
  APARTMENT_STATUS, APARTMENT_TYPE, BILL_STATUS, CHANGE_TYPE, RESIDENT_STATUS, date, label, money,
} from 'variables/labels';
import useHousehold from './useHousehold';

function Info({ name, value }) {
  return (
    <Box>
      <Text fontSize="xs" color="gray.500">{name}</Text>
      <Text fontWeight="600">{value ?? '—'}</Text>
    </Box>
  );
}

function SimpleTable({ headers, rows, empty }) {
  if (!rows.length) return <Text color="gray.500">{empty}</Text>;
  return (
    <TableContainer>
      <Table size="sm">
        <Thead><Tr>{headers.map((h) => <Th key={h}>{h}</Th>)}</Tr></Thead>
        <Tbody>{rows}</Tbody>
      </Table>
    </TableContainer>
  );
}

function ApartmentCard({ a }) {
  return (
    <Card p={5}>
      <Heading size="md" mb={4}>Căn hộ {a.apartmentNumber}</Heading>
      <SimpleGrid columns={{ base: 2, md: 5 }} spacing={4} mb={5}>
        <Info name="Tầng" value={a.floor} />
        <Info name="Diện tích" value={a.area != null ? a.area + ' m²' : null} />
        <Info name="Loại căn" value={label(APARTMENT_TYPE, a.type)} />
        <Info name="Tình trạng" value={label(APARTMENT_STATUS, a.status)} />
        <Info name="Còn phải nộp" value={money(a.unpaidTotal)} />
      </SimpleGrid>

      <Tabs variant="enclosed" isLazy>
        <TabList flexWrap="wrap">
          <Tab>Thành viên ({a.members.length})</Tab>
          <Tab>Xe ({a.vehicles.length})</Tab>
          <Tab>Hóa đơn ({a.bills.length})</Tab>
          <Tab>Biến động ({a.changes.length})</Tab>
        </TabList>
        <TabPanels>
          <TabPanel px={0}>
            <SimpleTable headers={['Họ tên', 'Quan hệ với chủ hộ', 'Giới tính', 'Ngày sinh', 'Cư trú']}
              empty="Chưa có thành viên." rows={a.members.map((m) => (
                <Tr key={m.id}>
                  <Td>{m.fullName}{m.isMe && <Badge ml={2} colorScheme="blue">Bạn</Badge>}</Td>
                  <Td>{m.householdHead ? <Badge colorScheme="purple">Chủ hộ</Badge> : (m.relationshipToHead || '—')}</Td>
                  <Td>{m.gender || '—'}</Td>
                  <Td>{date(m.dateOfBirth)}</Td>
                  <Td>{label(RESIDENT_STATUS, m.status)}</Td>
                </Tr>
              ))} />
          </TabPanel>
          <TabPanel px={0}>
            <SimpleTable headers={['Biển số', 'Loại', 'Chủ xe', 'Số thẻ', 'Khu đỗ', 'Vị trí']}
              empty="Hộ chưa đăng ký xe. Liên hệ nhà xe để đăng ký." rows={a.vehicles.map((v) => (
                <Tr key={v.id}>
                  <Td fontWeight="600">{v.licensePlate}</Td>
                  <Td>{v.typeLabel}</Td>
                  <Td>{v.ownerName || '—'}</Td>
                  <Td>{v.cardNumber || 'Chưa cấp'}</Td>
                  <Td>{v.parkingZone || 'Chưa xếp'}</Td>
                  <Td>{v.parkingSlot || '—'}</Td>
                </Tr>
              ))} />
          </TabPanel>
          <TabPanel px={0}>
            <SimpleTable headers={['Mã', 'Khoản', 'Kỳ', 'Hạn nộp', 'Số tiền', 'Trạng thái']}
              empty="Chưa có hóa đơn." rows={a.bills.map((b) => (
                <Tr key={b.id}>
                  <Td>#{b.id}</Td>
                  <Td whiteSpace="normal">{b.description}</Td>
                  <Td>{b.billingPeriod || '—'}</Td>
                  <Td color={b.overdue ? 'red.500' : undefined}>{date(b.dueDate)}</Td>
                  <Td isNumeric>{money(b.amount)}</Td>
                  <Td>
                    <Badge colorScheme={BILL_STATUS[b.status].color}>{BILL_STATUS[b.status].label}</Badge>
                    {b.overdue && <Badge ml={1} colorScheme="red">Quá hạn</Badge>}
                  </Td>
                </Tr>
              ))} />
          </TabPanel>
          <TabPanel px={0}>
            <SimpleTable headers={['Loại', 'Người', 'Từ ngày', 'Đến ngày', 'Lý do']}
              empty="Chưa có biến động nhân khẩu." rows={a.changes.map((c, i) => (
                <Tr key={i}>
                  <Td>{label(CHANGE_TYPE, c.changeType)}</Td>
                  <Td>{c.residentName || '—'}</Td>
                  <Td>{date(c.startDate)}</Td>
                  <Td>{date(c.endDate)}</Td>
                  <Td whiteSpace="normal">{c.reason || '—'}</Td>
                </Tr>
              ))} />
          </TabPanel>
        </TabPanels>
      </Tabs>
    </Card>
  );
}

/** "Hộ của tôi": căn hộ, thành viên, xe và chỗ đỗ, hóa đơn, biến động nhân khẩu. */
export default function MyHousehold() {
  const { data, error, reload } = useHousehold();

  return (
    <Stack spacing={5} pt={{ base: '130px', md: '80px' }}>
      {error && (
        <Alert status="error" borderRadius="md"><AlertIcon />{error}
          <Button size="sm" ml={3} variant="outline" onClick={reload}>Thử lại</Button>
        </Alert>
      )}
      {!data && !error && <Box textAlign="center" py={10}><Spinner /></Box>}
      {data && data.apartments.length === 0 && (
        <Alert status="info" borderRadius="md"><AlertIcon />Tài khoản chưa gắn với căn hộ nào. Vui lòng liên hệ Ban quản lý.</Alert>
      )}
      {data && data.apartments.map((a) => <ApartmentCard key={a.apartmentNumber} a={a} />)}
    </Stack>
  );
}
