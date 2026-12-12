import { useState } from 'react';
import { MdDelete, MdCheckCircle, MdEdit, MdVisibility } from 'react-icons/md';
import { Icon, IconButton, Spinner, Flex, Text } from '@chakra-ui/react';
import { createColumnHelper } from '@tanstack/react-table';
import { useToast } from '@chakra-ui/react';

const columnHelper = createColumnHelper();
const API_BASE_URL = process.env.REACT_APP_API_BASE_URL;

const ActionsCell = ({ row, setData, toast, handleEdit, handleView, tableData }) => {
  const [status, setStatus] = useState('idle'); // "idle" | "loading" | "success"
  const isAdmin = row.name === 'admin';

  const handleDelete = async () => {
    if (isAdmin) {
      toast({
        title: 'Không thể thực hiện thao tác',
        description: 'Không thể xóa tài khoản quản trị.',
        status: 'warning',
        duration: 2000,
        isClosable: true,
      });
      return;
    }

    try {
      setStatus('loading'); // Hiện icon loading
      const token = localStorage.getItem('token');
      if (!token) {
        console.log('Authentication failed: No token found!');
        return;
      }

      const response = await fetch(`${API_BASE_URL}/api/admin/users/delete/${row.id}`, {
        method: 'POST',
        headers: {
          Authorization: `Bearer ${token}`,
          'Content-Type': 'application/json',
        },
      });
      if (!response.ok) {
        // Ví dụ: chủ hộ còn thành viên thì backend chặn (400) kèm lý do
        setStatus('idle');
        toast({
          title: 'Không thể xóa',
          description: (await response.text()) || 'Có lỗi khi xóa dữ liệu.',
          status: 'error',
          duration: 5000,
          isClosable: true,
        });
        return;
      }

      setStatus('success'); // Chuyển icon thành check-circle

      setTimeout(() => {
        setData((prevData) => prevData.filter((user) => user.id !== row.id));
      }, 1000); // 1s sau mới xóa hàng

      toast({
        title: 'Đã xóa tài khoản',
        description: `Đã xóa tài khoản ${row.id}.`,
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
        onClick={() => handleView(row.id)}
      />
      <IconButton
        aria-label="Chỉnh sửa"
        icon={<Icon as={MdEdit} w="24px" h="24px" color="blue.500" />}
        size="sm"
        variant="ghost"
        onClick={() => handleEdit(row.id)}
        isDisabled={isAdmin}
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
        isDisabled={isAdmin || status === 'loading'}
      />
    </Flex>
  );
};

const columnsIcon = ({ setData, toast, handleEdit, handleView, tableData }) => {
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
          tableData={tableData}
        />
      ),
    }),
  ];
};

export default columnsIcon;