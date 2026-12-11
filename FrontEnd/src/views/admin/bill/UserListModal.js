import { displayLabel } from "variables/displayLabels";
import {
    Modal,
    ModalOverlay,
    ModalContent,
    ModalHeader,
    ModalBody,
    ModalFooter,
    ModalCloseButton,
    Button,
    Table,
    Thead,
    Tbody,
    Tr,
    Th,
    Td,
    Flex,
    Box,
    Text,
    useColorModeValue,
  } from "@chakra-ui/react";
  import { useState } from "react";
  
  const UserListModal = ({ isOpen, onClose, users }) => {
    const textColor = useColorModeValue("secondaryGray.900", "white");
    const itemsPerPage = 5;
    const [currentPage, setCurrentPage] = useState(1);
  
    const totalPages = Math.ceil(users.length / itemsPerPage);
    const startIndex = (currentPage - 1) * itemsPerPage;
    const displayedUsers = users.slice(startIndex, startIndex + itemsPerPage);
  
    return (
      <Modal isOpen={isOpen} onClose={onClose} size="6xl">
        <ModalOverlay />
        <ModalContent>
          <ModalHeader>Danh sách cư dân</ModalHeader>
          <ModalCloseButton aria-label="Đóng" />
          <ModalBody>
            <Table variant="simple">
              <Thead>
                <Tr>
                    <Th justifyContent="space-between" align="center" fontSize={{ sm: '10px', lg: '12px' }} color="gray.400">ID</Th>
                    <Th justifyContent="space-between" align="center" fontSize={{ sm: '10px', lg: '12px' }} color="gray.400">Họ và tên</Th>
                    <Th justifyContent="space-between" align="center" fontSize={{ sm: '10px', lg: '12px' }} color="gray.400">Email</Th>
                    <Th justifyContent="space-between" align="center" fontSize={{ sm: '10px', lg: '12px' }} color="gray.400">Số điện thoại</Th>
                    <Th justifyContent="space-between" align="center" fontSize={{ sm: '10px', lg: '12px' }} color="gray.400">Tuổi</Th>
                    <Th justifyContent="space-between" align="center" fontSize={{ sm: '10px', lg: '12px' }} color="gray.400">Giới tính</Th>
                    <Th justifyContent="space-between" align="center" fontSize={{ sm: '10px', lg: '12px' }} color="gray.400">Căn hộ</Th>
                
                </Tr>
              </Thead>
              <Tbody>
                {displayedUsers.map((user) => (
                  <Tr key={user.id}>
                    <Td color={textColor} fontSize="sm" fontWeight="700">{user.id}</Td>
                    <Td color={textColor} fontSize="sm" fontWeight="700">{user.fullName}</Td>
                    <Td color={textColor} fontSize="sm" fontWeight="700">{user.email}</Td>
                    <Td color={textColor} fontSize="sm" fontWeight="700">{user.phone}</Td>
                    <Td color={textColor} fontSize="sm" fontWeight="700">{user.age || "—"}</Td>
                    <Td color={textColor} fontSize="sm" fontWeight="700">{displayLabel(user.gender)}</Td>
                    <Td color={textColor} fontSize="sm" fontWeight="700">{user.apartmentNumbers.join(", ")}</Td>

                  </Tr>
                ))}
              </Tbody>
            </Table>
          </ModalBody>
          <ModalFooter>
  <Flex justify="space-between" w="100%">
    <Box>
      <Text color={textColor} fontSize="sm" fontWeight="700">
        Trang {currentPage} / {totalPages}
      </Text>
    </Box>
    <Flex gap={2}>
      <Button onClick={() => setCurrentPage((prev) => Math.max(prev - 1, 1))} isDisabled={currentPage === 1}>
        Trước
      </Button>
      {[...Array(totalPages)].map((_, index) => (
        <Button
        
          key={index + 1}
          onClick={() => setCurrentPage(index + 1)}
          variant={currentPage === index + 1 ? 'darkband' : 'outline'}
          color = 'dark'
        >
          {index + 1}
        </Button>
      ))}
      <Button onClick={() => setCurrentPage((prev) => Math.min(prev + 1, totalPages))} isDisabled={currentPage === totalPages}>
        Sau
      </Button>
    </Flex>
  </Flex>
</ModalFooter>

        </ModalContent>
      </Modal>
    );
  };
  
  export default UserListModal;