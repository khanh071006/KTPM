import { displayLabel } from "variables/displayLabels";
import {
  Flex,
  Box,
  Table,
  Tbody,
  Td,
  Text,
  Th,
  Thead,
  Icon,
  Tr,
  Input,
  useColorModeValue,
  Button,
  useDisclosure,
  Checkbox,
  Modal,
  ModalOverlay,
  ModalContent,
  ModalHeader,
  ModalFooter,
  ModalBody,
  ModalCloseButton,
  Spinner,
} from '@chakra-ui/react';
import * as React from 'react';
import { 
  FiPlus, 
  FiFilter, 
  FiCheckSquare, 
  FiXSquare, 
  FiUserCheck, 
  FiTrash2, 
  FiBell, 
  FiDownload 
} from 'react-icons/fi';
import { useToast } from '@chakra-ui/react';
import {
  createColumnHelper,
  flexRender,
  getCoreRowModel,
  getSortedRowModel,
  useReactTable,
} from '@tanstack/react-table';
import axios from 'axios';
// Custom components
import Card from 'components/card/Card';
import Menu from 'components/menu/TableMenu';
import { IconButton } from '@chakra-ui/react';
import { MdCancel, MdCheckCircle } from 'react-icons/md';
import UserModal from './UserModal';
import UserFilterModal from './FilterModal';
import NotificationModal from './NotifModal';
import columnsIcon from './IconButton';
import ChangeHeadDialog from './ChangeHeadDialog';
import { matchesSearch } from 'variables/search';

const columnHelper = createColumnHelper();
const API_BASE_URL = process.env.REACT_APP_API_BASE_URL;

const activateAccount = async (globalId, toast) => {
  try {
      const token = localStorage.getItem('token');
      if (!token) {
          console.log('Authentication failed: No token found!');
          return;
      }

      const response = await axios.post(
          `${API_BASE_URL}/api/admin/users/activate/${globalId}`,
          {},
          {
              headers: {
                  Authorization: `Bearer ${token}`,
                  'Content-Type': 'application/json',
              },
          },
      );

      if (response.status === 200) {
          toast({
              title: 'Đã kích hoạt tài khoản',
              description: `Đã kích hoạt tài khoản ${globalId}.`,
              status: 'success',
              duration: 2000,
              isClosable: true,
          });
      }
  } catch (error) {
      console.error('Error activating account:', error);
      toast({
          title: 'Không thể kích hoạt tài khoản',
          description: 'Có lỗi khi kích hoạt tài khoản.',
          status: 'error',
          duration: 2000,
          isClosable: true,
      });
  }
};

const deactivateAccount = async (globalId, toast) => {
  try {
      const token = localStorage.getItem('token');
      if (!token) {
          console.log('Authentication failed: No token found!');
          return;
      }

      const response = await axios.post(
          `${API_BASE_URL}/api/admin/users/deactivate/${globalId}`,
          {},
          {
              headers: {
                  Authorization: `Bearer ${token}`,
                  'Content-Type': 'application/json',
              },
          },
      );

      if (response.status === 200) {
          toast({
              title: 'Đã hủy kích hoạt tài khoản',
              description: `Đã hủy kích hoạt tài khoản ${globalId}.`,
              status: 'success',
              duration: 2000,
              isClosable: true,
          });
      }
  } catch (error) {
      console.error('Error deactivating account:', error);
      toast({
          title: 'Không thể hủy kích hoạt',
          description: 'Có lỗi khi hủy kích hoạt tài khoản.',
          status: 'error',
          duration: 2000,
          isClosable: true,
      });
  }
};

const batchActivateAccounts = async (ids, toast, refreshData, tableData) => {
  try {
      const token = localStorage.getItem('token');
      if (!token) {
          console.log('Authentication failed: No token found!');
          return false;
      }

      const filteredIds = ids.filter(id => {
          const user = tableData.find(user => user.id === id);
          return user && user.name !== 'admin';
      });

      if (filteredIds.length === 0) {
          toast({
              title: 'Chưa chọn tài khoản hợp lệ',
              description: 'Không thể kích hoạt tài khoản quản trị.',
              status: 'warning',
              duration: 2000,
              isClosable: true,
          });
          return false;
      }

      const response = await axios.post(
          `${API_BASE_URL}/api/admin/users/batch/activate`,
          { ids: filteredIds },
          {
              headers: {
                  Authorization: `Bearer ${token}`,
                  'Content-Type': 'application/json',
              },
          },
      );

      if (response.status === 200) {
          toast({
              title: 'Đã kích hoạt tài khoản',
              description: `Đã kích hoạt ${filteredIds.length} tài khoản.`,
              status: 'success',
              duration: 2000,
              isClosable: true,
          });
          refreshData();
          return true;
      }
  } catch (error) {
      console.error('Error batch activating accounts:', error);
      toast({
          title: 'Không thể kích hoạt các tài khoản đã chọn',
          description: 'Có lỗi khi kích hoạt các tài khoản.',
          status: 'error',
          duration: 2000,
          isClosable: true,
      });
      return false;
  }
};

const batchDeleteAccounts = async (ids, toast, refreshData, tableData) => {
  try {
      const token = localStorage.getItem('token');
      if (!token) {
          console.log('Authentication failed: No token found!');
          return false;
      }

      const filteredIds = ids.filter(id => {
          const user = tableData.find(user => user.id === id);
          return user && user.name !== 'admin';
      });

      if (filteredIds.length === 0) {
          toast({
              title: 'Chưa chọn tài khoản hợp lệ',
              description: 'Không thể xóa tài khoản quản trị.',
              status: 'warning',
              duration: 2000,
              isClosable: true,
          });
          return false;
      }

      const response = await axios.post(
          `${API_BASE_URL}/api/admin/users/batch/delete`,
          { ids: filteredIds },
          {
              headers: {
                  Authorization: `Bearer ${token}`,
                  'Content-Type': 'application/json',
              },
          },
      );

      if (response.status === 200) {
          const { deletedCount = 0, errors = [] } = response.data || {};
          toast({
              title: errors.length ? 'Một số tài khoản không xóa được' : 'Đã xóa các tài khoản',
              description: `Đã xóa ${deletedCount} tài khoản.` + (errors.length ? ' ' + errors.join(' ') : ''),
              status: errors.length ? 'warning' : 'success',
              duration: errors.length ? 6000 : 2000,
              isClosable: true,
          });
          refreshData();
          return true;
      }
  } catch (error) {
      console.error('Error batch deleting accounts:', error);
      toast({
          title: 'Không thể xóa các tài khoản đã chọn',
          description: 'Có lỗi khi xóa các tài khoản.',
          status: 'error',
          duration: 2000,
          isClosable: true,
      });
      return false;
  }
};

const batchNotifyAccounts = async (ids, message, toast) => {
  try {
      const token = localStorage.getItem('token');
      if (!token) {
          console.log('Authentication failed: No token found!');
          return false;
      }

      const response = await axios.post(
          `${API_BASE_URL}/api/admin/users/batch/notify`,
          { ids, message },
          {
              headers: {
                  Authorization: `Bearer ${token}`,
                  'Content-Type': 'application/json',
              },
          },
      );

      if (response.status === 200) {
          toast({
              title: 'Đã gửi thông báo',
              description: `Đã gửi thông báo cho ${ids.length} người.`,
              status: 'success',
              duration: 2000,
              isClosable: true,
          });
          return true;
      }
  } catch (error) {
      console.error('Error sending batch notifications:', error);
      toast({
          title: 'Không thể gửi thông báo',
          description: 'Có lỗi khi gửi thông báo.',
          status: 'error',
          duration: 2000,
          isClosable: true,
      });
      return false;
  }
};

const exportToExcel = async (toast) => {
  try {
      const token = localStorage.getItem('token');
      if (!token) {
          console.log('Authentication failed: No token found!');
          return;
      }

      const response = await axios.get(`${API_BASE_URL}/api/export/users`, {
          headers: {
              Authorization: `Bearer ${token}`,
          },
          responseType: 'blob',
      });

      const url = window.URL.createObjectURL(new Blob([response.data]));
      const link = document.createElement('a');
      link.href = url;
      link.setAttribute('download', 'users.xlsx');
      document.body.appendChild(link);
      link.click();
      document.body.removeChild(link);

      toast({
          title: 'Đã xuất dữ liệu',
          description: 'Đã xuất danh sách tài khoản sang Excel.',
          status: 'success',
          duration: 2000,
          isClosable: true,
      });
  } catch (error) {
      console.error('Error exporting to Excel:', error);
      toast({
          title: 'Không thể xuất dữ liệu',
          description: 'Có lỗi khi xuất tệp Excel.',
          status: 'error',
          duration: 2000,
          isClosable: true,
      });
  }
};

const toggleStatus = (id, accessor, setOriginalData, setData, tableData, toast) => {
  const user = tableData.find(user => user.id === id);
  if (user && user.name === 'admin') {
      toast({
          title: 'Không thể thực hiện thao tác',
          description: 'Không thể đổi trạng thái tài khoản quản trị.',
          status: 'warning',
          duration: 2000,
          isClosable: true,
      });
      return;
  }

  setOriginalData((prevData) =>
      prevData.map((item) =>
          item.id === id ? { ...item, [accessor]: !item[accessor] } : item,
      ),
  );

  setData((prevData) =>
      prevData.map((item) =>
          item.id === id ? { ...item, [accessor]: !item[accessor] } : item,
      ),
  );
};

const generateColumns = (
  columnsConfig,
  textColor,
  setData,
  setOriginalData,
  toggleStatus,
  toast,
  handleEdit,
  handleView,
  formData,
  selectedRows,
  setSelectedRows,
  tableData,
) => {
  return [
      columnHelper.display({
          id: 'select',
          header: () => (
              <Text fontSize={{ sm: '10px', lg: '12px' }} color="gray.400">
                  Chọn
              </Text>
          ),
          cell: ({ row }) => {
              const isAdmin = row.original.name === 'admin';
              // Defensive check to ensure selectedRows is an array
              const safeSelectedRows = Array.isArray(selectedRows) ? selectedRows : [];
              return (
                  <Checkbox
                      isChecked={safeSelectedRows.includes(row.original.id)}
                      onChange={() => {
                          if (isAdmin) {
                              toast({
                                  title: 'Không thể chọn tài khoản',
                                  description: 'Không thể chọn tài khoản quản trị.',
                                  status: 'warning',
                                  duration: 2000,
                                  isClosable: true,
                              });
                              return;
                          }
                          setSelectedRows((prev) => {
                              // Ensure prev is an array
                              const safePrev = Array.isArray(prev) ? prev : [];
                              return safePrev.includes(row.original.id)
                                  ? safePrev.filter((id) => id !== row.original.id)
                                  : [...safePrev, row.original.id];
                          });
                      }}
                      isDisabled={isAdmin}
                  />
              );
          },
      }),
      ...columnsConfig.map(({ Header, accessor }) =>
          columnHelper.accessor(accessor, {
              id: accessor,
              header: () => (
                  <Text fontSize={{ sm: '10px', lg: '12px' }} color="gray.400">
                      {Header}
                  </Text>
              ),
              cell: (info) => {
                  const row = info.row.original;
                  const cellValue = info.getValue();
                  const isAdmin = row.name === 'admin';

                  if (typeof cellValue === 'boolean') {
                      return (
                          <Flex
                              align="center"
                              cursor={isAdmin ? 'not-allowed' : 'pointer'}
                              onClick={() => {
                                  if (isAdmin) {
                                      toast({
                                          title: 'Không thể thực hiện thao tác',
                                          description: 'Không thể đổi trạng thái tài khoản quản trị.',
                                          status: 'warning',
                                          duration: 2000,
                                          isClosable: true,
                                      });
                                      return;
                                  }
                                  if (cellValue) {
                                      deactivateAccount(row.id, toast);
                                  } else {
                                      activateAccount(row.id, toast);
                                  }
                                  toggleStatus(row.id, accessor, setOriginalData, setData, tableData, toast);
                              }}
                          >
                              <IconButton
                                  aria-label={cellValue ? 'Đã kích hoạt' : 'Chưa kích hoạt'}
                                  icon={
                                      <Icon
                                          w="24px"
                                          h="24px"
                                          me="5px"
                                          color={cellValue ? 'green.500' : 'red.500'}
                                          as={cellValue ? MdCheckCircle : MdCancel}
                                      />
                                  }
                                  size="sm"
                                  variant="ghost"
                                  mr="8px"
                                  isDisabled={isAdmin}
                              />
                              <Text color={textColor} fontSize="sm" fontWeight="700">
                                  {cellValue ? 'Đã kích hoạt' : 'Chưa kích hoạt'}
                              </Text>
                          </Flex>
                      );
                  }

                  return (
                      <Text color={textColor} fontSize="sm" fontWeight="700">
                          {['status', 'role'].includes(accessor) ? displayLabel(cellValue) : cellValue}
                      </Text>
                  );
              },
          }),
      ),
      ...columnsIcon({ setData, toast, handleEdit, handleView, formData, tableData }),
  ];
};

export default function ColumnTable({ tableData, columnsConfig, refreshData }) {
  const [sorting, setSorting] = React.useState([]);
  const { isOpen: isChangeHeadOpen, onOpen: openChangeHead, onClose: closeChangeHead } = useDisclosure();
  const textColor = useColorModeValue('secondaryGray.900', 'white');
  const borderColor = useColorModeValue('gray.200', 'whiteAlpha.100');
  const toast = useToast();
  const [data, setData] = React.useState([]);
  const [originalData, setOriginalData] = React.useState([]);
  const [error, setError] = React.useState([]);
  const [currentPage, setCurrentPage] = React.useState(1);
  const [isVisible, setIsVisible] = React.useState(true);
  const [isLoading, setIsLoading] = React.useState(true);
  const rowsPerPage = 5;
  const [idEdit, setIdEdit] = React.useState(0);
  const [mode, setMode] = React.useState('');
  const { isOpen, onOpen, onClose } = useDisclosure();
  const { isOpen: isFilterOpen, onOpen: onFilterOpen, onClose: onFilterClose } = useDisclosure();
  const [newUser, setNewUser] = React.useState({
      name: '',
      password: '',
      role: '',
      fullName: '',
      age: '',
      phone: '',
      email: '',
      status: '',
      apartmentNumbers: '',
  });
  const [selectedRows, setSelectedRows] = React.useState([]);
  const [isFiltered, setIsFiltered] = React.useState(false);
  // Mã tài khoản của bộ lọc đang áp dụng (null = không lọc). Giữ qua các lần danh sách tự tải lại,
  // chỉ xóa khi người dùng bấm Bỏ lọc.
  const filterUserIdsRef = React.useRef(null);
  const applyActiveFilter = (rows) => {
      const ids = filterUserIdsRef.current;
      return ids ? rows.filter((user) => ids.has(user.id)) : rows;
  };
  const {
      isOpen: isActivateModalOpen,
      onOpen: onActivateModalOpen,
      onClose: onActivateModalClose,
  } = useDisclosure();
  const {
      isOpen: isDeleteModalOpen,
      onOpen: onDeleteModalOpen,
      onClose: onDeleteModalClose,
  } = useDisclosure();
  const {
      isOpen: isNotifyModalOpen,
      onOpen: onNotifyModalOpen,
      onClose: onNotifyModalClose,
  } = useDisclosure();
  const {
      isOpen: isNotificationModalOpen,
      onOpen: onNotificationModalOpen,
      onClose: onNotificationModalClose,
  } = useDisclosure();
  const [searchTerm, setSearchTerm] = React.useState('');

  // Debounce search term to prevent excessive filtering
  const debounce = (func, wait) => {
      let timeout;
      return (...args) => {
          clearTimeout(timeout);
          timeout = setTimeout(() => func(...args), wait);
      };
  };

  React.useEffect(() => {
      setIsLoading(true);
      if (Array.isArray(tableData) && tableData.length > 0) {
          const rows = applyActiveFilter(tableData);
          setOriginalData(rows);
          setData(rows);
          setIsLoading(false);
      } else {
          console.warn('tableData is not an array or is empty, showing loading state');
          setIsLoading(true);
      }
  }, [tableData]);

  // API lọc trả về cư dân (id là mã cư dân, userId là mã tài khoản), còn bảng này là danh sách tài khoản
  // (id là mã tài khoản). Chỉ dùng kết quả lọc để chọn dòng, dữ liệu hiển thị vẫn lấy từ danh sách tài khoản,
  // để các nút Sửa, Xóa, Kích hoạt luôn tác động đúng tài khoản.
  const handleFilterSuccess = (residents) => {
      const userIds = new Set(
          (Array.isArray(residents) ? residents : [])
              .map((resident) => resident.userId)
              .filter((id) => id !== null && id !== undefined),
      );
      filterUserIdsRef.current = userIds;
      const rows = (Array.isArray(tableData) ? tableData : []).filter((user) => userIds.has(user.id));
      if (residents?.length > 0 && rows.length === 0) {
          toast({
              title: 'Chưa có tài khoản phù hợp',
              description: 'Có cư dân khớp bộ lọc nhưng chưa có tài khoản đăng nhập.',
              status: 'info',
              duration: 5000,
              isClosable: true,
          });
      }
      setOriginalData(rows);
      setData(rows);
      setSelectedRows([]);
      setCurrentPage(1);
      setIsFiltered(true);
      setIsLoading(false);
  };

  const handleClearFilter = () => {
      filterUserIdsRef.current = null;
      const rows = Array.isArray(tableData) ? tableData : [];
      setOriginalData(rows);
      setData(rows);
      setSelectedRows([]);
      setCurrentPage(1);
      setIsFiltered(false);
  };

  const submitUserData = async (
      url,
      method,
      formData,
      expectedResponse,
      successTitle,
  ) => {
      setError([]);
      console.log(
          `${method === 'POST' ? 'Saving' : 'Editing'} user:`,
          JSON.stringify(formData),
      );

      const token = localStorage.getItem('token');

      try {
          const response = await fetch(url, {
              method,
              headers: {
                  'Content-Type': 'application/json',
                  Authorization: `Bearer ${token}`,
              },
              body: JSON.stringify(formData),
          });

          const rawData = await response.text();
          console.log('Raw response:', rawData);

          if (response.status === 200) {
              toast({
                  title: successTitle,
                  status: 'success',
                  duration: 2000,
                  isClosable: true,
              });
              refreshData();
              onClose();
              return true;
          }

          let data;
          try {
              data = JSON.parse(rawData);
          } catch (jsonError) {
              data = { message: rawData };
          }

          if (!response.ok) {
              const errorMessages =
                  data && typeof data === 'object'
                      ? Object.values(data)
                      : ['Operation failed'];
              setError(errorMessages);
              return false;
          }
          return false;
      } catch (err) {
          console.error('Fetch Error:', err);
          let errorMessage = 'Không thể xử lý yêu cầu. Vui lòng thử lại.';
          if (
              err.message.includes('Failed to fetch') ||
              err.message.includes('NetworkError')
          ) {
              errorMessage = 'Không thể xử lý yêu cầu. Vui lòng thử lại.';
          } else {
              errorMessage = err.message;
          }

          if (errorMessage.includes(' | ')) {
              setError(errorMessage.split(' | '));
          } else {
              setError([errorMessage]);
          }
          return false;
      }
  };

  const handleSubmit = async (formData) => {
      const formattedData = {
          ...formData,
          apartmentNumbers: formData.apartmentNumbers
              ? formData.apartmentNumbers
                  .split(',')
                  .map((num) => num.trim())
                  .filter((num) => num)
              : null,
      };
      console.log('form = ', formattedData);
      if (mode === 'create') {
          return await submitUserData(
              `${API_BASE_URL}/api/admin/users/add`,
              'POST',
              formattedData,
              'Đã thêm tài khoản',
              'Creation Successful!',
          );
      } else if (mode === 'edit') {
          if (formattedData.name === 'admin') {
              toast({
                  title: 'Không thể thực hiện thao tác',
                  description: 'Không thể sửa tài khoản quản trị.',
                  status: 'warning',
                  duration: 2000,
                  isClosable: true,
              });
              return false;
          }
          return await submitUserData(
              `${API_BASE_URL}/api/admin/users/edit/${idEdit}`,
              'POST',
              formattedData,
              'Đã cập nhật tài khoản',
              'Updating Successful!',
          );
      }
      return false;
  };

  const handleView = async (id) => {
      try {
          const token = localStorage.getItem('token');
          const response = await fetch(
              `${API_BASE_URL}/api/admin/users/resident-info/${id}`,
              {
                  method: 'GET',
                  headers: {
                      Authorization: `Bearer ${token}`,
                      'Content-Type': 'application/json',
                  },
              },
          );
          const rawData = await response.text();
          console.log('rawData from view = ', rawData);
          let data = JSON.parse(rawData);
          setNewUser({ ...data, status: data.status });
          setMode('view');
          onOpen();
      } catch (error) {
          console.error('Error viewing user:', error);
          toast({
              title: 'Thao tác thất bại',
              description: 'Không thể xem thông tin tài khoản.',
              status: 'error',
              duration: 2000,
              isClosable: true,
          });
      }
  };

  const handleEdit = async (id) => {
      try {
          const token = localStorage.getItem('token');
          const response = await fetch(
              `${API_BASE_URL}/api/admin/users/edit/${id}`,
              {
                  method: 'GET',
                  headers: {
                      Authorization: `Bearer ${token}`,
                      'Content-Type': 'application/json',
                  },
              },
          );
          const rawData = await response.json();
          console.log('rawData = ', rawData);
          let data = rawData.resident;
          if (data.name === 'admin') {
              toast({
                  title: 'Không thể thực hiện thao tác',
                  description: 'Không thể sửa tài khoản quản trị.',
                  status: 'warning',
                  duration: 2000,
                  isClosable: true,
              });
              return;
          }
          setNewUser({ ...data, status: data.status });
          setMode('edit');
          setIdEdit(id);
          onOpen();
      } catch (error) {
          console.error('Error editing user:', error);
          toast({
              title: 'Thao tác thất bại',
              description: 'Không thể sửa tài khoản.',
              status: 'error',
              duration: 2000,
              isClosable: true,
          });
      }
  };

  // Debounced search handler
  const debouncedSetSearch = React.useCallback(
      debounce((value) => {
          setSearchTerm(value);
          setCurrentPage(1);
      }, 300),
      [],
  );

  React.useEffect(() => {
      setIsLoading(true);
      if (Array.isArray(tableData)) {
          const rows = applyActiveFilter(tableData);
          setOriginalData(rows);
          setData(rows);
          setIsLoading(false);
      } else {
          console.warn('tableData is not an array, skipping update');
          setIsLoading(false);
      }
  }, [tableData]);

  const toggleStatusHandler = (id, accessor) =>
      toggleStatus(id, accessor, setOriginalData, setData, tableData, toast);

  // Tính từ các ô đang chọn thực tế, nên Lọc, Bỏ lọc, tải lại hay thao tác hàng loạt đều không làm nút lệch trạng thái.
  const isAllSelected = React.useMemo(() => {
      const selectable = data.filter((row) => row.name !== 'admin').map((row) => row.id);
      return selectable.length > 0 && selectable.every((id) => selectedRows.includes(id));
  }, [data, selectedRows]);

  const handleToggleSelectAll = () => {
      if (isAllSelected) {
          setSelectedRows([]);
      } else {
          const validRows = data.filter(row => row.name !== 'admin').map(row => row.id);
          setSelectedRows(validRows);
          if (data.some(row => row.name === 'admin')) {
              toast({
                  title: 'Không thể chọn tài khoản',
                  description: 'Không thể chọn tài khoản quản trị.',
                  status: 'warning',
                  duration: 2000,
                  isClosable: true,
              });
          }
      }
  };

  const handleBatchActivate = async () => {
      if (selectedRows.length === 0) {
          toast({
              title: 'Chưa chọn tài khoản',
              description: 'Chọn ít nhất một tài khoản để kích hoạt.',
              status: 'warning',
              duration: 2000,
              isClosable: true,
          });
          return;
      }
      onActivateModalOpen();
  };

  const confirmBatchActivate = async () => {
      const success = await batchActivateAccounts(selectedRows, toast, refreshData, tableData);
      if (success) {
          setSelectedRows([]);
          onActivateModalClose();
      }
  };

  const handleBatchDelete = async () => {
      if (selectedRows.length === 0) {
          toast({
              title: 'Chưa chọn tài khoản',
              description: 'Chọn ít nhất một tài khoản để xóa.',
              status: 'warning',
              duration: 2000,
              isClosable: true,
          });
          return;
      }
      onDeleteModalOpen();
  };

  const confirmBatchDelete = async () => {
      const success = await batchDeleteAccounts(selectedRows, toast, refreshData, tableData);
      if (success) {
          setSelectedRows([]);
          onDeleteModalClose();
      }
  };

  const handleBatchNotify = async () => {
      if (selectedRows.length === 0) {
          toast({
              title: 'Chưa chọn tài khoản',
              description: 'Chọn ít nhất một người nhận thông báo.',
              status: 'warning',
              duration: 2000,
              isClosable: true,
          });
          return;
      }
      onNotifyModalOpen();
  };

  const handleConfirmNotify = () => {
      // Save selected user IDs to localStorage
      localStorage.setItem('ids', JSON.stringify(selectedRows));
      // Close the confirmation modal and open NotificationModal
      onNotifyModalClose();
      onNotificationModalOpen();
  };

  const columns = generateColumns(
      columnsConfig,
      textColor,
      setData,
      setOriginalData,
      toggleStatusHandler,
      toast,
      handleEdit,
      handleView,
      newUser,
      selectedRows,
      setSelectedRows,
      tableData,
  );

  const filteredData = React.useMemo(() => {
      if (searchTerm.trim() === '') {
          return originalData;
      }
      return originalData.filter((item) => matchesSearch(item, searchTerm));
  }, [searchTerm, originalData]);

  const table = useReactTable({
      data: filteredData,
      columns,
      state: { sorting },
      onSortingChange: setSorting,
      getCoreRowModel: getCoreRowModel(),
      getSortedRowModel: getSortedRowModel(),
  });

  const totalPages = Math.ceil(table.getRowModel().rows.length / rowsPerPage);
  const paginatedRows = table
      .getRowModel()
      .rows.slice((currentPage - 1) * rowsPerPage, currentPage * rowsPerPage);

  return (
      <Card
          flexDirection="column"
          w="100%"
          px="0px"
          overflowX={{ sm: 'scroll', lg: 'hidden' }}
      >
          <Flex px="25px" mb="8px" justifyContent="space-between" align="center">
              <Text
                  color={textColor}
                  fontSize="22px"
                  fontWeight="700"
                  lineHeight="100%"
              >
                  Danh sách tài khoản cư dân
              </Text>
          </Flex>

          <Flex px="25px" mb="12px" justifyContent="space-between" align="center">
              <Flex align="center" gap="8px" flexWrap="wrap">
                  <Button
                      leftIcon={<FiPlus />}
                      variant="darkBrand"
                      color="white"
                      fontSize="sm"
                      fontWeight="500"
                      borderRadius="10px"
                      px="15px"
                      py="5px"
                      onClick={() => {
                          onOpen();
                          setMode('create');
                          setNewUser({
                              name: '',
                              password: '',
                              role: '',
                              fullName: '',
                              age: '',
                              phone: '',
                              email: '',
                              status: '',
                              apartmentNumbers: '',
                          });
                      }}
                  >
                      Thêm tài khoản
                  </Button>
                  <Button size="sm" variant="outline" colorScheme="blue" onClick={openChangeHead}>
                      Đổi chủ hộ
                  </Button>
                  <Button
                      leftIcon={isAllSelected ? <FiXSquare /> : <FiCheckSquare />}
                      variant="darkBrand"
                      color="white"
                      fontSize="sm"
                      fontWeight="500"
                      borderRadius="10px"
                      px="15px"
                      py="5px"
                      onClick={handleToggleSelectAll}
                  >
                      {isAllSelected ? 'Bỏ chọn tất cả' : 'Chọn tất cả'}
                  </Button>
                  <Button
                      leftIcon={<FiUserCheck />}
                      variant="darkBrand"
                      color="white"
                      fontSize="sm"
                      fontWeight="500"
                      borderRadius="10px"
                      px="15px"
                      py="5px"
                      onClick={handleBatchActivate}
                  >
                      Kích hoạt
                  </Button>
                  <Button
                      leftIcon={<FiTrash2 />}
                      variant="darkBrand"
                      color="white"
                      fontSize="sm"
                      fontWeight="500"
                      borderRadius="10px"
                      px="15px"
                      py="5px"
                      onClick={handleBatchDelete}
                  >
                      Xóa
                  </Button>
                  <Button
                      leftIcon={<FiFilter />}
                      variant="darkBrand"
                      color="white"
                      fontSize="sm"
                      fontWeight="500"
                      borderRadius="10px"
                      px="15px"
                      py="5px"
                      onClick={onFilterOpen}
                  >
                      Lọc
                  </Button>
                  {isFiltered && (
                      <Button
                          leftIcon={<FiXSquare />}
                          variant="outline"
                          colorScheme="brand"
                          fontSize="sm"
                          fontWeight="500"
                          borderRadius="10px"
                          px="15px"
                          py="5px"
                          onClick={handleClearFilter}
                      >
                          Bỏ lọc ({originalData.length} tài khoản)
                      </Button>
                  )}
              </Flex>
              <Box w={{ base: '100%', md: '300px' }}>
                  <Input
                      placeholder="Tìm theo họ tên, CCCD, tên đăng nhập…"
                      onChange={(e) => debouncedSetSearch(e.target.value)}
                      size="sm"
                      bg="whiteAlpha.800"
                      borderRadius="8px"
                      _placeholder={{ color: 'gray.500' }}
                  />
              </Box>
          </Flex>

          {isVisible && (
              <>
                  {isLoading || !tableData || tableData.length === 0 ? (
                      <Flex justify="center" align="center" py="20px">
                          <Spinner
                              thickness="4px"
                              speed="0.65s"
                              emptyColor="gray.200"
                              color="blue.500"
                              size="xl"
                          />
                      </Flex>
                  ) : (
                      <>
                          <Table variant="simple" color="gray.500" mb="24px" mt="12px">
                              <Thead>
                                  {table.getHeaderGroups().map((headerGroup) => (
                                      <Tr key={headerGroup.id}>
                                          {headerGroup.headers.map((header) => (
                                              <Th
                                                  key={header.id}
                                                  pe="10px"
                                                  borderColor={borderColor}
                                                  cursor="pointer"
                                                  onClick={header.column.getToggleSortingHandler()}
                                              >
                                                  <Flex
                                                      justifyContent="space-between"
                                                      align="center"
                                                      fontSize={{ sm: '10px', lg: '12px' }}
                                                      color="gray.400"
                                                  >
                                                      {flexRender(
                                                          header.column.columnDef.header,
                                                          header.getContext(),
                                                      )}
                                                  </Flex>
                                              </Th>
                                          ))}
                                      </Tr>
                                  ))}
                              </Thead>
                              <Tbody>
                                  {paginatedRows.map((row) => (
                                      <Tr key={row.id}>
                                          {row.getVisibleCells().map((cell) => (
                                              <Td
                                                  key={cell.id}
                                                  fontSize={{ sm: '14px' }}
                                                  minW={{ sm: '150px', md: '200px', lg: 'auto' }}
                                                  borderColor="transparent"
                                              >
                                                  {flexRender(
                                                      cell.column.columnDef.cell,
                                                      cell.getContext(),
                                                  )}
                                              </Td>
                                          ))}
                                      </Tr>
                                  ))}
                              </Tbody>
                          </Table>
                          <Flex justifyContent="center" mt={4} mb={4}>
                              <Button
                                  onClick={() => setCurrentPage((prev) => Math.max(prev - 1, 1))}
                                  isDisabled={currentPage === 1}
                                  mr={2}
                                  size="sm"
                                  variant="outline"
                              >
                                  Trước
                              </Button>
                              {[...Array(totalPages)].map((_, index) => (
                                  <Button
                                      key={index + 1}
                                      onClick={() => setCurrentPage(index + 1)}
                                      variant={currentPage === index + 1 ? 'solid' : 'outline'}
                                      mx={1}
                                      size="sm"
                                  >
                                      {index + 1}
                                  </Button>
                              ))}
                              <Button
                                  onClick={() =>
                                      setCurrentPage((prev) => Math.min(prev + 1, totalPages))
                                  }
                                  isDisabled={currentPage === totalPages}
                                  ml={2}
                                  size="sm"
                                  variant="outline"
                              >
                                  Sau
                              </Button>
                          </Flex>
                      </>
                  )}
              </>
          )}

          <UserModal
              isOpen={isOpen}
              onClose={onClose}
              userData={newUser}
              mode={mode}
              onSubmit={handleSubmit}
              error={error}
          />

          {isChangeHeadOpen && (
              <ChangeHeadDialog onClose={closeChangeHead} onSaved={(household) => {
                  closeChangeHead();
                  toast({ title: household.message || 'Đã cập nhật chủ hộ.', status: 'success', isClosable: true });
                  refreshData();
              }} />
          )}

          <UserFilterModal
              isOpen={isFilterOpen}
              onClose={onFilterClose}
              onFilterSuccess={handleFilterSuccess}
          />

          <Modal isOpen={isActivateModalOpen} onClose={onActivateModalClose}>
              <ModalOverlay />
              <ModalContent>
                  <ModalHeader>Xác nhận kích hoạt</ModalHeader>
                  <ModalCloseButton aria-label="Đóng" />
                  <ModalBody>
                      Bạn có muốn kích hoạt {selectedRows.length} tài khoản?
                  </ModalBody>
                  <ModalFooter>
                      <Button variant="ghost" mr={3} onClick={onActivateModalClose}>
                          Hủy
                      </Button>
                      <Button
                          bg="gray.700"
                          color="white"
                          onClick={confirmBatchActivate}
                      >
                          Kích hoạt
                      </Button>
                  </ModalFooter>
              </ModalContent>
          </Modal>

          <Modal isOpen={isDeleteModalOpen} onClose={onDeleteModalClose}>
              <ModalOverlay />
              <ModalContent>
                  <ModalHeader>Xác nhận xóa</ModalHeader>
                  <ModalCloseButton aria-label="Đóng" />
                  <ModalBody>
                      Bạn có muốn xóa {selectedRows.length} tài khoản?
                  </ModalBody>
                  <ModalFooter>
                      <Button variant="ghost" mr={3} onClick={onDeleteModalClose}>
                          Hủy
                      </Button>
                      <Button
                          bg="gray.700"
                          color="white"
                          onClick={confirmBatchDelete}
                      >
                          Xóa
                      </Button>
                  </ModalFooter>
              </ModalContent>
          </Modal>

          <Modal isOpen={isNotifyModalOpen} onClose={onNotifyModalClose}>
              <ModalOverlay />
              <ModalContent>
                  <ModalHeader>Xác nhận gửi thông báo</ModalHeader>
                  <ModalCloseButton aria-label="Đóng" />
                  <ModalBody>
                      Bạn có muốn gửi thông báo cho {selectedRows.length} tài khoản?
                  </ModalBody>
                  <ModalFooter>
                      <Button variant="ghost" mr={3} onClick={onNotifyModalClose}>
                          Hủy
                      </Button>
                      <Button
                          bg="gray.700"
                          color="white"
                          onClick={handleConfirmNotify}
                      >
                          Gửi thông báo
                      </Button>
                  </ModalFooter>
              </ModalContent>
          </Modal>

          <NotificationModal
              isOpen={isNotificationModalOpen}
              onClose={() => {
                  onNotificationModalClose();
                  setSelectedRows([]);
              }}
              tableData={tableData}
          />
      </Card>
  );
}