import { useEffect, useState } from 'react';
import { Link as RouterLink } from 'react-router-dom';
import {
  Alert, AlertIcon, Box, Button, Heading, SimpleGrid, Spinner, Stack, Stat,
  StatHelpText, StatLabel, StatNumber, Table, TableContainer, Tbody, Td, Text, Th, Thead, Tr,
} from '@chakra-ui/react';
import Card from 'components/card/Card';
import api from 'services/apiConfig';

/** Trang tổng quan của quản trị hệ thống: chỉ số liệu tài khoản và phân quyền. */
export default function AccountOverview() {
  const [stats, setStats] = useState(null);
  const [error, setError] = useState('');

  const load = () => {
    setError('');
    api.get('/admin/users/stats')
      .then(({ data }) => setStats(data))
      .catch(() => setError('Không tải được số liệu tài khoản.'));
  };

  useEffect(load, []);

  if (error) {
    return (
      <Alert status="error" borderRadius="md" mt={4}>
        <AlertIcon />{error}
        <Button size="sm" ms={3} variant="outline" onClick={load}>Thử lại</Button>
      </Alert>
    );
  }
  if (!stats) {
    return <Box textAlign="center" py={16}><Spinner size="lg" /></Box>;
  }

  const cards = [
    { label: 'Tổng tài khoản', value: stats.total },
    { label: 'Đang hoạt động', value: stats.active, help: 'Đăng nhập được' },
    { label: 'Bị khóa / chờ kích hoạt', value: stats.inactive },
    { label: 'Tài khoản nhân viên', value: stats.staff, help: 'Ban quản lý, thu ngân, nhà xe, quản trị' },
    { label: 'Tài khoản cư dân', value: stats.residents },
  ];

  return (
    <Stack spacing={5} pt={{ base: '110px', md: '70px' }} maxW="1200px" mx="auto">
      <Box>
        <Heading size="md">Tổng quan tài khoản</Heading>
        <Text color="gray.500" fontSize="sm">
          Quản trị hệ thống chỉ quản lý tài khoản và phân quyền. Nghiệp vụ tòa nhà do Ban quản lý, thu ngân và nhà xe đảm nhận.
        </Text>
      </Box>

      <SimpleGrid columns={{ base: 1, sm: 2, lg: 5 }} spacing={4}>
        {cards.map((c) => (
          <Card key={c.label} p={4}>
            <Stat>
              <StatLabel color="gray.500">{c.label}</StatLabel>
              <StatNumber fontSize="2xl">{c.value}</StatNumber>
              {c.help && <StatHelpText mb={0}>{c.help}</StatHelpText>}
            </Stat>
          </Card>
        ))}
      </SimpleGrid>

      <Card p={5}>
        <Heading size="sm" mb={3}>Số tài khoản theo vai trò</Heading>
        <TableContainer>
          <Table size="sm">
            <Thead>
              <Tr><Th>Vai trò</Th><Th>Mã</Th><Th isNumeric>Số tài khoản</Th></Tr>
            </Thead>
            <Tbody>
              {stats.byRole.map((r) => (
                <Tr key={r.role}>
                  <Td>{r.label}</Td>
                  <Td>{r.role}</Td>
                  <Td isNumeric>{r.count}</Td>
                </Tr>
              ))}
            </Tbody>
          </Table>
        </TableContainer>
        <Button as={RouterLink} to="/admin/resident" mt={4} size="sm" colorScheme="brand">
          Quản lý tài khoản và phân quyền
        </Button>
      </Card>
    </Stack>
  );
}
