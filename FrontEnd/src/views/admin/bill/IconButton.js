import { useState } from 'react';
import { MdDelete, MdCheckCircle, MdEdit, MdVisibility } from 'react-icons/md';
import { Icon, IconButton, Spinner, Flex, Text, Button, Modal, ModalOverlay, ModalContent, ModalHeader, ModalFooter, ModalBody, ModalCloseButton, useDisclosure } from '@chakra-ui/react';
import { createColumnHelper } from '@tanstack/react-table';

const columnHelper = createColumnHelper();
const API_BASE_URL = process.env.REACT_APP_API_BASE_URL;

const ActionsCell = ({ row, setData, toast, handleEdit, handleView }) => {
  const [status, setStatus] = useState('idle'); // "idle" | "loading" | "success"
  const [verifyStatus, setVerifyStatus] = useState('idle'); // For verify button
  const { isOpen, onOpen, onClose } = useDisclosure();

  const handleDelete = async () => {
    try {
      setStatus('loading');
      const token = localStorage.getItem('token');
      if (!token) {
        console.log('Authentication failed: No token found!');
        return;
      }

      const response = await fetch(`${API_BASE_URL}/api/admin/bills/${row.id}`, {
        method: 'DELETE',
        headers: {
          Authorization: `Bearer ${token}`,
          'Content-Type': 'application/json',
        },
      });

      if (!response.ok) {
        throw new Error((await response.text()) || 'An error occurred while deleting the bill.');
      }

      setStatus('success');
      setTimeout(() => {
        setData((prevData) => prevData.filter((user) => user.id !== row.id));
      }, 1000);

      toast({
        title: 'Đã xóa hóa đơn',
        description: `Đã xóa hóa đơn ${row.id}.`,
        status: 'success',
        duration: 500,
        isClosable: true,
      });
    } catch (error) {
      console.error('Error deleting bill:', error);
      setStatus('idle');
      toast({
        title: 'Không thể xóa',
        description: error.message,
        status: 'error',
        duration: 4000,
        isClosable: true,
      });
    }
  };

  const handleVerify = async () => {
    try {
      setVerifyStatus('loading');
      const token = localStorage.getItem('token');
      if (!token) {
        console.log('Authentication failed: No token found!');
        return;
      }

      const response = await fetch(`${API_BASE_URL}/api/admin/bills/${row.id}/confirm-payment`, {
        method: 'POST',
        headers: {
          Authorization: `Bearer ${token}`,
          'Content-Type': 'application/json',
        },
      });

      if (!response.ok) {
        throw new Error((await response.text()) || 'An error occurred while confirming the payment.');
      }

      setVerifyStatus('success');
      setData((prevData) =>
        prevData.map((item) =>
          item.id === row.id ? { ...item, status: 'PAID' } : item
        )
      );

      toast({
        title: 'Đã xác nhận thanh toán',
        description: `Đã xác nhận thanh toán hóa đơn ${row.id}.`,
        status: 'success',
        duration: 2000,
        isClosable: true,
      });
    } catch (error) {
      console.error('Error confirming payment:', error);
      setVerifyStatus('idle');
      toast({
        title: 'Không thể xác nhận',
        description: error.message,
        status: 'error',
        duration: 4000,
        isClosable: true,
      });
    } finally {
      onClose();
    }
  };

  return (
    <>
      <Flex gap={2} alignItems="center">
        <IconButton
          aria-label="Xem chi tiết"
          icon={<Icon as={MdVisibility} w="24px" h="24px" color="black.600" />}
          size="sm"
          variant="ghost"
          onClick={() => handleView(row.id)}
        />
        <IconButton
          aria-label="Chỉnh sửa"
          icon={<Icon as={MdEdit} w="24px" h="24px" color="blue.500" />}
          size="sm"
          variant="ghost"
          onClick={() => handleEdit(row.id)}
        />
        <IconButton
          aria-label="Xóa"
          icon={
            status === 'loading' ? (
              <Spinner size="sm" color="red.500" />
            ) : status === 'success' ? (
              <Icon as={MdCheckCircle} w="24px" h="24px" color="green.500" />
            ) : (
              <Icon as={MdDelete} w="24px" h="24px" color="red.500" />
            )
          }
          size="sm"
          variant="ghost"
          onClick={handleDelete}
          isDisabled={status === 'loading'}
        />
        {row.status === 'UNPAID' ? (
          <Button
            fontSize="sm"
            fontWeight="500"
            borderRadius="10px"
            px="15px"
            py="5px"

            colorScheme="green"
            onClick={onOpen}
            isLoading={verifyStatus === 'loading'}
          >
            Xác nhận
          </Button>
        ) : (
          <Button             fontSize="sm"
          fontWeight="500"
          borderRadius="10px"
          px="15px"
          py="5px" colorScheme="green" 
 isDisabled>
            Đã xác nhận
          </Button>
        )}
      </Flex>

      <Modal isOpen={isOpen} onClose={onClose}>
        <ModalOverlay />
        <ModalContent>
          <ModalHeader>Xác nhận thanh toán</ModalHeader>
          <ModalCloseButton aria-label="Đóng" />
          <ModalBody>
            <Text>Bạn có muốn xác nhận thanh toán hóa đơn này?</Text>
          </ModalBody>
          <ModalFooter>
            <Button variant="ghost" onClick={onClose} mr={3}>
              Hủy
            </Button>
            <Button colorScheme="green" onClick={handleVerify} isLoading={verifyStatus === 'loading'}>
              Xác nhận
            </Button>
          </ModalFooter>
        </ModalContent>
      </Modal>
    </>
  );
};

const columnsBillIcon = ({ setData, toast, handleEdit, handleView }) => {
  return [
    columnHelper.display({
      id: 'actions',
      header: () => (
        <Text fontSize={{ sm: '10px', lg: '12px' }} color="gray.400">
          Tùy chọn
        </Text>
      ),
      cell: (info) => (
        <ActionsCell
          row={info.row.original}
          setData={setData}
          toast={toast}
          handleEdit={handleEdit}
          handleView={handleView}
        />
      ),
    }),
  ];
};

export default columnsBillIcon;