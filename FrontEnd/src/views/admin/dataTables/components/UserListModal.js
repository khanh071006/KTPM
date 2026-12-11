import {
  Alert, AlertIcon, Box, Button, Flex, HStack, Modal, ModalBody,
  ModalCloseButton, ModalContent, ModalHeader, ModalOverlay, Spinner,
  Tab, Table, TableContainer, TabList, TabPanel, TabPanels, Tabs,
  Tbody, Td, Text, Th, Thead, Tr,
} from '@chakra-ui/react';
import { useState } from 'react';
import { displayLabel } from 'variables/displayLabels';

const itemsPerPage = 5;
const columns = ['ID', 'Họ và tên', 'Email', 'Số điện thoại', 'Tuổi', 'Giới tính', 'Căn hộ'];

function ResidentList({ users, error }) {
  const [page, setPage] = useState(1);

  if (error) {
    return <Alert status="error"><AlertIcon />{error}</Alert>;
  }

  if (users === null) {
    return <HStack role="status"><Spinner size="sm" /><Text>Đang tải danh sách cư dân…</Text></HStack>;
  }

  if (!users.length) {
    return <Text>Căn hộ này chưa có cư dân.</Text>;
  }

  const totalPages = Math.ceil(users.length / itemsPerPage);
  const currentPage = Math.min(page, totalPages);
  const start = (currentPage - 1) * itemsPerPage;

  return (
    <>
      <TableContainer>
        <Table size="sm" aria-label="Danh sách cư dân">
          <Thead>
            <Tr>{columns.map((column) => <Th key={column} scope="col">{column}</Th>)}</Tr>
          </Thead>
          <Tbody>
            {users.slice(start, start + itemsPerPage).map((user) => (
              <Tr key={user.id}>
                <Td>{user.id}</Td>
                <Td>{user.fullName}</Td>
                <Td>{user.email}</Td>
                <Td>{user.phone}</Td>
                <Td>{user.age ?? '—'}</Td>
                <Td>{displayLabel(user.gender)}</Td>
                <Td>{user.apartmentNumbers.join(', ')}</Td>
              </Tr>
            ))}
          </Tbody>
        </Table>
      </TableContainer>
      {totalPages > 1 && (
        <Flex mt={4} gap={3} wrap="wrap" justify="space-between" align="center">
          <Text>Trang {currentPage} / {totalPages}</Text>
          <HStack>
            <Button size="sm" onClick={() => setPage(currentPage - 1)} isDisabled={currentPage === 1}>
              Trước
            </Button>
            <Button size="sm" onClick={() => setPage(currentPage + 1)} isDisabled={currentPage === totalPages}>
              Sau
            </Button>
          </HStack>
        </Flex>
      )}
    </>
  );
}

export default function UserListModal({ isOpen, onClose, users, error, apartmentNumber, paymentHistory }) {
  return (
    <Modal isOpen={isOpen} onClose={onClose} size="6xl" scrollBehavior="inside">
      <ModalOverlay />
      <ModalContent>
        <ModalHeader>{paymentHistory ? `Chi tiết căn hộ ${apartmentNumber}` : 'Danh sách cư dân'}</ModalHeader>
        <ModalCloseButton aria-label="Đóng" />
        <ModalBody pb={6}>
          {paymentHistory ? (
            <Tabs isLazy>
              <TabList>
                <Tab>Danh sách cư dân</Tab>
                <Tab>Lịch sử nộp tiền</Tab>
              </TabList>
              <TabPanels>
                <TabPanel px={0}><ResidentList users={users} error={error} /></TabPanel>
                <TabPanel px={0}>{paymentHistory}</TabPanel>
              </TabPanels>
            </Tabs>
          ) : (
            <Box><ResidentList users={users} error={error} /></Box>
          )}
        </ModalBody>
      </ModalContent>
    </Modal>
  );
}
