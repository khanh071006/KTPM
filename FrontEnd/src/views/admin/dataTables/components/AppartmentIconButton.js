import { useState } from 'react';
import { MdDelete, MdCheckCircle, MdEdit, MdVisibility } from 'react-icons/md';
import { Icon, IconButton, Spinner, Flex, Text } from '@chakra-ui/react';
import { createColumnHelper } from '@tanstack/react-table';

const columnHelper = createColumnHelper();
const API_BASE_URL = process.env.REACT_APP_API_BASE_URL;
const ActionsCell = ({ row, setData, toast, handleEdit, handleView }) => {
  const [status, setStatus] = useState('idle'); // "idle" | "loading" | "success"

  const handleDelete = async () => {
    try {
      setStatus('loading'); // Hiện icon loading
      const token = localStorage.getItem('token');
      if (!token) {
        console.log('Authentication failed: No token found!');
        return;
      }

      await fetch(`${API_BASE_URL}/api/admin/apartment-list/delete/${row.id}`, {
        method: 'DELETE',
        headers: {
          Authorization: `Bearer ${token}`,
          'Content-Type': 'application/json',
        },
      });

      setStatus('success'); // Chuyển icon thành check-circle

      setTimeout(() => {
        setData((prevData) => prevData.filter((user) => user.id !== row.id));
      }, 1000); // 1s sau mới xóa hàng

      toast({
        title: 'Đã xóa căn hộ',
        description: `Đã xóa căn hộ ${row.id}.`,
        status: 'success',
        duration: 500,
        isClosable: true,
      });
    } catch (error) {
      console.error('Error deleting user:', error);
      setStatus('idle'); // Trả lại icon Delete nếu lỗi
      toast({
        title: 'Không thể xóa',
        description: 'Có lỗi khi xóa dữ liệu.',
        status: 'error',
        duration: 2000,
        isClosable: true,
      });
    }
  };

  return (
    <Flex>
      <IconButton
        aria-label="Xem chi tiết"
        icon={<Icon as={MdVisibility} w="24px" h="24px" color="black.600" />}
        size="sm"
        variant="ghost"
        onClick={() => handleView(row.id, row.apartmentNumber)}
      />
      <IconButton
        aria-label="Chỉnh sửa"
        icon={<Icon as={MdEdit} w="24px" h="24px" color="blue.500" />}
        size="sm"
        variant="ghost"
        onClick={() => handleEdit(row.id)}
      />
    </Flex>
  );
};

const columnsDataIcon = ({ setData, toast, handleEdit, handleView }) => {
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

export default columnsDataIcon;
