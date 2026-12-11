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
} from '@chakra-ui/react';
import * as React from 'react';
import { MdCheckCircle } from 'react-icons/md';
import { WarningIcon } from '@chakra-ui/icons';
import axios from 'axios';

const API_BASE_URL = process.env.REACT_APP_API_BASE_URL;

export default function ApartmentFilterModal({ isOpen, onClose, onFilterSuccess }) {
  const toast = useToast();
  const textColor = useColorModeValue('secondaryGray.900', 'white');
  const brandStars = useColorModeValue('brand.500', 'brand.400');
  const [filters, setFilters] = React.useState({
    apartmentNumber: '',
    roomNumber: '',
    floors: '',
    minArea: '',
    maxArea: '',
    status: '',
    type: '',
    filterLogic: 'AND',
  });
  const [isFiltering, setIsFiltering] = React.useState(false);
  const [filterSuccess, setFilterSuccess] = React.useState(false);
  const [error, setError] = React.useState([]);

  const fetchFilteredData = async () => {
    setIsFiltering(true);
    setFilterSuccess(false);
    setError([]);
    try {
      const token = localStorage.getItem('token');
      if (!token) {
        throw new Error('Token not found');
      }

      // Chuyển dấu phẩy thành dấu | trước khi gửi API
      const filterParams = Object.entries(filters).reduce((acc, [key, value]) => {
        if (value !== '' && value !== null) {
          if (['floors', 'status', 'type'].includes(key)) {
            acc[key] = value.replace(/,/g, '|');
          } else {
            acc[key] = value;
          }
        }
        return acc;
      }, {});

      const response = await axios.get(`${API_BASE_URL}/api/apartments/filter`, {
        headers: {
          Authorization: `Bearer ${token}`,
        },
        params: filterParams,
      });

      const newData = response.data.data || response.data;
      if (newData.length === 0) {
        toast({
          title: 'Chưa có căn hộ phù hợp',
          description: 'Không có căn hộ phù hợp với bộ lọc.',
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
      console.error('Error fetching apartments:', error);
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
      roomNumber: '',
      floors: '',
      minArea: '',
      maxArea: '',
      status: '',
      type: '',
      filterLogic: 'AND',
    });
    setError([]);
  };

  return (
    <Modal isOpen={isOpen} onClose={onClose} size="5xl">
      <ModalOverlay />
      <ModalContent>
        <ModalHeader>Lọc căn hộ</ModalHeader>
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
                    Số phòng<Text color={brandStars}>*</Text>
                  </FormLabel>
                  <Input
                    name="roomNumber"
                    value={filters.roomNumber}
                    onChange={handleFilterChange}
                    placeholder="Nhập số phòng"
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
                    Diện tích tối thiểu<Text color={brandStars}>*</Text>
                  </FormLabel>
                  <Input
                    name="minArea"
                    type="number"
                    value={filters.minArea}
                    onChange={handleFilterChange}
                    placeholder="Nhập diện tích tối thiểu"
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
                    Diện tích tối đa<Text color={brandStars}>*</Text>
                  </FormLabel>
                  <Input
                    name="maxArea"
                    type="number"
                    value={filters.maxArea}
                    onChange={handleFilterChange}
                    placeholder="Nhập diện tích tối đa"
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
                    placeholder="Nhập mã trạng thái, ví dụ VACANT,OCCUPIED"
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
                    Loại<Text color={brandStars}>*</Text>
                  </FormLabel>
                  <Input
                    name="type"
                    value={filters.type}
                    onChange={handleFilterChange}
                    placeholder="Nhập mã loại căn hộ, ví dụ PENHOUSE,KIOT,STANDARD"
                    variant="auth"
                    fontSize="sm"
                    ms={{ base: '0px', md: '0px' }}
                    mb="24px"
                    fontWeight="500"
                    size="lg"
                  />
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