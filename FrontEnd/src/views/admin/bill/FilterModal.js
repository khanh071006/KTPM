import {
    Flex,
    FormControl,
    FormLabel,
    Input,
    Modal,
    ModalOverlay,
    ModalContent,
    ModalHeader,
    ModalBody,
    ModalFooter,
    Button,
    RadioGroup,
    Radio,
    HStack,
    Spinner,
    useToast,
    useColorModeValue,
    Box,
    Text,
    Select,
  } from '@chakra-ui/react';
  import * as React from 'react';
  import { MdCheckCircle } from 'react-icons/md';
  import { WarningIcon } from '@chakra-ui/icons';
  import axios from 'axios';
  
  const API_BASE_URL = process.env.REACT_APP_API_BASE_URL;
  
  export default function BillFilterModal({ isOpen, onClose, onFilterSuccess }) {
    const toast = useToast();
    const textColor = useColorModeValue('secondaryGray.900', 'white');
    const brandStars = useColorModeValue('brand.500', 'brand.400');
    const [filters, setFilters] = React.useState({
      apartmentNumber: '',
      description: '',
      minAmount: '',
      maxAmount: '',
      billType: '',
      fromDueDate: '',
      toDueDate: '',
      status: '',
      floors: '',
      filterLogic: 'AND',
    });
    const [isFiltering, setIsFiltering] = React.useState(false);
    const [filterSuccess, setFilterSuccess] = React.useState(false);
    const [error, setError] = React.useState([]);
  
    const billTypeOptions = [
      'FIXED_COST',
      'SERVICE_COST',
      'CONTRIBUTION',
      'ELECTRICITY',
      'WATER',
      'OTHER',
    ];
  
    const fetchFilteredData = async () => {
      setIsFiltering(true);
      setFilterSuccess(false);
      setError([]);
      try {
        const token = localStorage.getItem('token');
        if (!token) {
          throw new Error('Token not found');
        }
  
        // Chuyển dấu phẩy thành dấu | cho floors
        const filterParams = Object.entries(filters).reduce((acc, [key, value]) => {
          if (value !== '' && value !== null) {
            if (key === 'floors') {
              acc[key] = value.replace(/,/g, '|');
            } else {
              acc[key] = value;
            }
          }
          return acc;
        }, {});
  
        const response = await axios.get(`${API_BASE_URL}/api/bills/filter`, {
          headers: {
            Authorization: `Bearer ${token}`,
          },
          params: filterParams,
        });
  
        const newData = response.data.data || response.data;
        if (newData.length === 0) {
          toast({
            title: 'Chưa có hóa đơn phù hợp',
            description: 'Không có hóa đơn phù hợp với bộ lọc.',
            status: 'info',
            duration: 5000,
            isClosable: true,
          });
        }
        setFilterSuccess(true);
        setTimeout(() => {
          setIsFiltering(false);
          setFilterSuccess(false);
          onFilterSuccess(newData);
          onClose();
        }, 1000);
      } catch (error) {
        console.error('Error fetching bills:', error);
        const errorMessage = error.message || 'An error occurred while applying filters.';
        setError([errorMessage]);
        setIsFiltering(false);
      }
    };
  
    const handleFilterChange = (e) => {
      const { name, value } = e.target;
      setFilters((prev) => ({
        ...prev,
        [name]: value,
      }));
    };
  
    const handleFilterLogicChange = (value) => {
      setFilters((prev) => ({
        ...prev,
        filterLogic: value,
      }));
    };
  
    const handleFilterSubmit = (e) => {
      e.preventDefault();
      fetchFilteredData();
    };
  
    const handleResetFilters = () => {
      setFilters({
        apartmentNumber: '',
        description: '',
        minAmount: '',
        maxAmount: '',
        billType: '',
        fromDueDate: '',
        toDueDate: '',
        status: '',
        floors: '',
        filterLogic: 'AND',
      });
      setError([]);
    };
  
    return (
      <Modal isOpen={isOpen} onClose={onClose} size="5xl">
        <ModalOverlay />
        <ModalContent>
          <ModalHeader>Lọc hóa đơn</ModalHeader>
          <ModalBody>
            <form onSubmit={handleFilterSubmit}>
              <Flex direction="row" w="100%" gap="20px">
                <Box flex="1">
                  <FormControl>
                    <FormLabel
                      display="flex"
                      ms="4px"
                      fontSize="sm"
                      fontWeight="500"
                      color={textColor}
                      mb="8px"
                    >
                      Mã căn hộ<Text color={brandStars}>*</Text>
                    </FormLabel>
                    <Input
                      name="apartmentNumber"
                      value={filters.apartmentNumber}
                      onChange={handleFilterChange}
                      placeholder="Nhập mã căn hộ"
                      variant="auth"
                      fontSize="sm"
                      ms={{ base: '0px', md: '0px' }}
                      mb="24px"
                      fontWeight="500"
                      size="lg"
                    />
                  </FormControl>
                  <FormControl>
                    <FormLabel
                      display="flex"
                      ms="4px"
                      fontSize="sm"
                      fontWeight="500"
                      color={textColor}
                      mb="8px"
                    >
                      Mô tả<Text color={brandStars}>*</Text>
                    </FormLabel>
                    <Input
                      name="description"
                      value={filters.description}
                      onChange={handleFilterChange}
                      placeholder="Nhập mô tả"
                      variant="auth"
                      fontSize="sm"
                      ms={{ base: '0px', md: '0px' }}
                      mb="24px"
                      fontWeight="500"
                      size="lg"
                    />
                  </FormControl>
                  <FormControl>
                    <FormLabel
                      display="flex"
                      ms="4px"
                      fontSize="sm"
                      fontWeight="500"
                      color={textColor}
                      mb="8px"
                    >
                      Số tiền tối thiểu<Text color={brandStars}>*</Text>
                    </FormLabel>
                    <Input
                      name="minAmount"
                      type="number"
                      value={filters.minAmount}
                      onChange={handleFilterChange}
                      placeholder="Nhập số tiền tối thiểu"
                      variant="auth"
                      fontSize="sm"
                      ms={{ base: '0px', md: '0px' }}
                      mb="24px"
                      fontWeight="500"
                      size="lg"
                    />
                  </FormControl>
                  <FormControl>
                    <FormLabel
                      display="flex"
                      ms="4px"
                      fontSize="sm"
                      fontWeight="500"
                      color={textColor}
                      mb="8px"
                    >
                      Số tiền tối đa<Text color={brandStars}>*</Text>
                    </FormLabel>
                    <Input
                      name="maxAmount"
                      type="number"
                      value={filters.maxAmount}
                      onChange={handleFilterChange}
                      placeholder="Nhập số tiền tối đa"
                      variant="auth"
                      fontSize="sm"
                      ms={{ base: '0px', md: '0px' }}
                      mb="24px"
                      fontWeight="500"
                      size="lg"
                    />
                  </FormControl>
                  <FormControl>
                    <FormLabel
                      display="flex"
                      ms="4px"
                      fontSize="sm"
                      fontWeight="500"
                      color={textColor}
                      mb="8px"
                    >
                      Loại hóa đơn<Text color={brandStars}>*</Text>
                    </FormLabel>
                    <Select
                      name="billType"
                      value={filters.billType}
                      onChange={handleFilterChange}
                      placeholder="Chọn loại hóa đơn"
                      variant="auth"
                      fontSize="sm"
                      ms={{ base: '0px', md: '0px' }}
                      mb="24px"
                      fontWeight="500"
                      size="lg"
                    >
                      {billTypeOptions.map((type) => (
                        <option key={type} value={type}>
                          {type}
                        </option>
                      ))}
                    </Select>
                  </FormControl>
                </Box>
                <Box flex="1">
                  <FormControl>
                    <FormLabel
                      display="flex"
                      ms="4px"
                      fontSize="sm"
                      fontWeight="500"
                      color={textColor}
                      mb="8px"
                    >
                      Hạn nộp từ ngày<Text color={brandStars}>*</Text>
                    </FormLabel>
                    <Input
                      name="fromDueDate"
                      type="date"
                      value={filters.fromDueDate}
                      onChange={handleFilterChange}
                      placeholder="Chọn ngày bắt đầu"
                      variant="auth"
                      fontSize="sm"
                      ms={{ base: '0px', md: '0px' }}
                      mb="24px"
                      fontWeight="500"
                      size="lg"
                    />
                  </FormControl>
                  <FormControl>
                    <FormLabel
                      display="flex"
                      ms="4px"
                      fontSize="sm"
                      fontWeight="500"
                      color={textColor}
                      mb="8px"
                    >
                      Hạn nộp đến ngày<Text color={brandStars}>*</Text>
                    </FormLabel>
                    <Input
                      name="toDueDate"
                      type="date"
                      value={filters.toDueDate}
                      onChange={handleFilterChange}
                      placeholder="Chọn ngày kết thúc"
                      variant="auth"
                      fontSize="sm"
                      ms={{ base: '0px', md: '0px' }}
                      mb="24px"
                      fontWeight="500"
                      size="lg"
                    />
                  </FormControl>
                  <FormControl>
                    <FormLabel
                      display="flex"
                      ms="4px"
                      fontSize="sm"
                      fontWeight="500"
                      color={textColor}
                      mb="8px"
                    >
                      Trạng thái<Text color={brandStars}>*</Text>
                    </FormLabel>
                    <Input
                      name="status"
                      value={filters.status}
                      onChange={handleFilterChange}
                      placeholder="Nhập trạng thái"
                      variant="auth"
                      fontSize="sm"
                      ms={{ base: '0px', md: '0px' }}
                      mb="24px"
                      fontWeight="500"
                      size="lg"
                    />
                  </FormControl>
                  <FormControl>
                    <FormLabel
                      display="flex"
                      ms="4px"
                      fontSize="sm"
                      fontWeight="500"
                      color={textColor}
                      mb="8px"
                    >
                      Tầng<Text color={brandStars}>*</Text>
                    </FormLabel>
                    <Input
                      name="floors"
                      value={filters.floors}
                      onChange={handleFilterChange}
                      placeholder="Nhập tầng, ví dụ 1,2,3"
                      variant="auth"
                      fontSize="sm"
                      ms={{ base: '0px', md: '0px' }}
                      mb="24px"
                      fontWeight="500"
                      size="lg"
                    />
                  </FormControl>
                  <FormControl>
                    <FormLabel
                      display="flex"
                      ms="4px"
                      fontSize="sm"
                      fontWeight="500"
                      color={textColor}
                      mb="8px"
                    >
                      Điều kiện lọc<Text color={brandStars}>*</Text>
                    </FormLabel>
                    <RadioGroup
                      name="filterLogic"
                      value={filters.filterLogic}
                      onChange={handleFilterLogicChange}
                    >
                      <HStack spacing="24px">
                        <Radio value="AND" fontSize="sm">
                          Đồng thời
                        </Radio>
                        <Radio value="OR" fontSize="sm">
                          Hoặc
                        </Radio>
                      </HStack>
                    </RadioGroup>
                  </FormControl>
                  {error.length > 0 && (
                    <Box ms="4px" mb="8px">
                      {error.map((errMsg, index) => (
                        <Text
                          key={index}
                          fontSize="sm"
                          fontWeight="bold"
                          color="red.500"
                          display="flex"
                          alignItems="center"
                        >
                          <WarningIcon boxSize={4} color="red.500" mr={2} />
                          {errMsg}
                        </Text>
                      ))}
                    </Box>
                  )}
                </Box>
              </Flex>
            </form>
          </ModalBody>
          <ModalFooter>
            <Button
              variant="whiteBrand"
              color="dark"
              fontSize="sm"
              fontWeight="500"
              borderRadius="10px"
              px="15px"
              py="5px"
              mr={3}
              onClick={handleResetFilters}
            >
              Đặt lại
            </Button>
            <Button
              variant="darkBrand"
              color="white"
              fontSize="sm"
              fontWeight="500"
              borderRadius="10px"
              px="15px"
              py="5px"
              onClick={handleFilterSubmit}
              isDisabled={isFiltering}
              leftIcon={
                isFiltering ? (
                  <Spinner size="sm" />
                ) : filterSuccess ? (
                  <MdCheckCircle />
                ) : null
              }
            >
              {isFiltering ? 'Đang lọc…' : filterSuccess ? 'Thành công' : 'Lọc'}
            </Button>
          </ModalFooter>
        </ModalContent>
      </Modal>
    );
  }