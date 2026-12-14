import {
  Alert, AlertIcon, Badge, Box, Button, Flex, Heading, SimpleGrid, Spinner, Stack, Stat, StatHelpText,
  StatLabel, StatNumber, Table, TableContainer, Tbody, Td, Text, Th, Thead, Tr,
} from '@chakra-ui/react';
import { useNavigate } from 'react-router-dom';
import Card from 'components/card/Card';
import { BILL_STATUS, date, money } from 'variables/labels';
import useHousehold from 'views/user/household/useHousehold';

/** Trang chủ cư dân: tình hình nộp phí, xe của hộ và thông báo mới, lấy từ dữ liệu thật. */
export default function HomePage() {
  const navigate = useNavigate();
  const { data, error, reload } = useHousehold();

  if (error) {
    return (
      <Box pt={{ base: '130px', md: '80px' }}>
        <Alert status="error" borderRadius="md"><AlertIcon />{error}
          <Button size="sm" ml={3} variant="outline" onClick={reload}>Thử lại</Button>
        </Alert>
      </Box>
    );
  }
  if (!data) return <Box pt="120px" textAlign="center"><Spinner /></Box>;

  const apartments = data.apartments || [];
  const unpaid = apartments.flatMap((a) => a.bills.filter((b) => b.status !== 'PAID')
    .map((b) => ({ ...b, apartmentNumber: a.apartmentNumber })));
  const vehicles = apartments.flatMap((a) => a.vehicles);

  return (
    <Stack spacing={5} pt={{ base: '130px', md: '80px' }}>
      <Box>
        <Heading size="md">Xin chào, {data.fullName}</Heading>
        <Text color="gray.500" fontSize="sm">
          {apartments.length
            ? 'Căn hộ: ' + apartments.map((a) => a.apartmentNumber).join(', ')
            : 'Tài khoản chưa gắn với căn hộ nào. Vui lòng liên hệ Ban quản lý.'}
        </Text>
      </Box>

      <SimpleGrid columns={{ base: 1, sm: 2, lg: 4 }} spacing={4}>
        <Stat as={Card} p={4}>
          <StatLabel>Còn phải nộp</StatLabel>
          <StatNumber color={data.unpaidTotal > 0 ? 'orange.500' : 'green.500'}>{money(data.unpaidTotal)}</StatNumber>
          <StatHelpText mb={0}>{data.unpaidCount} hóa đơn</StatHelpText>
        </Stat>
        <Stat as={Card} p={4}>
          <StatLabel>Quá hạn</StatLabel>
          <StatNumber color={data.overdueCount ? 'red.500' : undefined}>{data.overdueCount}</StatNumber>
          <StatHelpText mb={0}>hóa đơn đã quá hạn nộp</StatHelpText>
        </Stat>
        <Stat as={Card} p={4}>
          <StatLabel>Chờ xác nhận</StatLabel>
          <StatNumber>{data.pendingCount}</StatNumber>
          <StatHelpText mb={0}>chuyển khoản chờ thu ngân</StatHelpText>
        </Stat>
        <Stat as={Card} p={4}>
          <StatLabel>Thông báo chưa đọc</StatLabel>
          <StatNumber>{data.unreadNotifications}</StatNumber>
          <StatHelpText mb={0}>từ Ban quản lý</StatHelpText>
        </Stat>
      </SimpleGrid>

      <SimpleGrid columns={{ base: 1, xl: 2 }} spacing={5}>
        <Card p={5}>
          <Flex justify="space-between" align="center" mb={3}>
            <Heading size="sm">Hóa đơn cần nộp</Heading>
            <Button size="sm" colorScheme="blue" onClick={() => navigate('/user/payment')}>Đi tới thanh toán</Button>
          </Flex>
          {unpaid.length === 0 ? <Text color="green.500">Hộ của bạn đã nộp đủ. Cảm ơn bạn!</Text> : (
            <TableContainer>
              <Table size="sm">
                <Thead><Tr><Th>Khoản</Th><Th>Căn</Th><Th>Hạn nộp</Th><Th isNumeric>Số tiền</Th><Th>Trạng thái</Th></Tr></Thead>
                <Tbody>
                  {unpaid.slice(0, 6).map((b) => (
                    <Tr key={b.id}>
                      <Td whiteSpace="normal">{b.description}{b.billingPeriod ? ` (${b.billingPeriod})` : ''}</Td>
                      <Td>{b.apartmentNumber}</Td>
                      <Td color={b.overdue ? 'red.500' : undefined}>{date(b.dueDate)}{b.overdue ? ' · quá hạn' : ''}</Td>
                      <Td isNumeric>{money(b.amount)}</Td>
                      <Td><Badge colorScheme={BILL_STATUS[b.status].color}>{BILL_STATUS[b.status].label}</Badge></Td>
                    </Tr>
                  ))}
                </Tbody>
              </Table>
            </TableContainer>
          )}
          {unpaid.length > 6 && <Text fontSize="sm" mt={2}>… và {unpaid.length - 6} hóa đơn khác</Text>}
        </Card>

        <Card p={5}>
          <Flex justify="space-between" align="center" mb={3}>
            <Heading size="sm">Xe của hộ</Heading>
            <Button size="sm" variant="outline" onClick={() => navigate('/user/household')}>Xem hộ của tôi</Button>
          </Flex>
          {vehicles.length === 0 ? <Text color="gray.500">Hộ chưa đăng ký xe nào.</Text> : (
            <TableContainer>
              <Table size="sm">
                <Thead><Tr><Th>Biển số</Th><Th>Loại</Th><Th>Thẻ</Th><Th>Chỗ đỗ</Th></Tr></Thead>
                <Tbody>
                  {vehicles.map((v) => (
                    <Tr key={v.id}>
                      <Td fontWeight="600">{v.licensePlate}</Td>
                      <Td>{v.typeLabel}</Td>
                      <Td>{v.cardNumber || '—'}</Td>
                      <Td>{v.parkingZone ? v.parkingZone + (v.parkingSlot ? ' - ' + v.parkingSlot : '') : 'Chưa xếp chỗ'}</Td>
                    </Tr>
                  ))}
                </Tbody>
              </Table>
            </TableContainer>
          )}
        </Card>
      </SimpleGrid>

      <Card p={5}>
        <Heading size="sm" mb={3}>Thông báo gần đây</Heading>
        {data.recentNotifications.length === 0 ? <Text color="gray.500">Chưa có thông báo.</Text> : (
          <Stack spacing={2}>
            {data.recentNotifications.map((n, i) => (
              <Flex key={i} justify="space-between" gap={3} borderBottomWidth="1px" pb={2}>
                <Text fontWeight={n.read ? 'normal' : '600'}>{n.message}</Text>
                <Text fontSize="sm" color="gray.500" whiteSpace="nowrap">{date(n.createdAt)}</Text>
              </Flex>
            ))}
          </Stack>
        )}
      </Card>
    </Stack>
  );
}
