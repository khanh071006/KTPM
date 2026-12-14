import {
  Modal,
  ModalOverlay,
  ModalContent,
  ModalHeader,
  ModalBody,
  ModalFooter,
  ModalCloseButton,
  Button,
  FormControl,
  FormLabel,
  Input,
  Select,
  Flex,
  Box,
  Text,
  useColorModeValue,
} from '@chakra-ui/react';
import { useState, useEffect } from 'react';
import { WarningIcon } from '@chakra-ui/icons';

const AppartmentModal = ({ isOpen, onClose, mode, userData, onSubmit, error }) => {
  const brandStars = useColorModeValue('brand.500', 'brand.400');
  const textColor = useColorModeValue('secondaryGray.900', 'white');
  const [formData, setFormData] = useState({
      ...(mode !== 'view' ? { apartmentNumber: '' } : {}),
      ...(mode !== 'view' ? { roomNumber: '' } : {}),
      ...(mode !== 'view' ? { floor: '' } : {}),
      ...(mode !== 'view' ? { area: '' } : {}),
      ...(mode !== 'view' ? { type: '' } : {}),
      ...(mode !== 'view' ? { status: '' } : {}),
      ...(mode === 'view' ? { residents: '' } : {}),
  });

  useEffect(() => {
      console.log("userData in useEffect:", userData);
      if (mode === 'edit' || mode === 'view') {
          setFormData(userData);
      } else {
          setFormData({
              ...(mode !== 'view' ? { apartmentNumber: '' } : {}),
              ...(mode !== 'view' ? { roomNumber: '' } : {}),
              ...(mode !== 'view' ? { floor: '' } : {}),
              ...(mode !== 'view' ? { area: '' } : {}),
              ...(mode !== 'view' ? { type: '' } : {}),
              ...(mode !== 'view' ? { status: '' } : {}),
              ...(mode === 'view' ? { residents: '' } : {}),
          });
      }
  }, [mode, userData]);

  const handleChange = (e) => {
      const { name, value } = e.target;
      setFormData((prev) => ({ ...prev, [name]: value }));
  };

  return (
      <Modal isOpen={isOpen} onClose={onClose} size="5xl">
          <ModalOverlay />
          <ModalContent>
              <ModalHeader>
                  {mode === 'create'
                      ? 'Thêm căn hộ'
                      : mode === 'edit'
                      ? 'Sửa căn hộ'
                      : 'Chi tiết căn hộ'}
              </ModalHeader>
              <ModalCloseButton aria-label="Đóng" />
              <ModalBody>
                  <Flex direction="row" w="100%" gap="20px">
                      <Box flex="1">
                          <FormControl>
                              {mode !== 'view' && (
                                  <>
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
                                          type="text"
                                          name="apartmentNumber"
                                          isRequired={true}
                                          variant="auth"
                                          fontSize="sm"
                                          ms={{ base: '0px', md: '0px' }}
                                          mb="24px"
                                          fontWeight="500"
                                          size="lg"
                                          value={formData.apartmentNumber}
                                          onChange={handleChange}
                                          isReadOnly={mode === 'edit'}
                                      />
                                  </>
                              )}

                              {mode !== 'view' && (
                                  <>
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
                                          isRequired={true}
                                          variant="auth"
                                          fontSize="sm"
                                          ms={{ base: '0px', md: '0px' }}
                                          mb="24px"
                                          fontWeight="500"
                                          size="lg"
                                          value={formData.roomNumber}
                                          onChange={handleChange}
                                      />
                                  </>
                              )}

                              {mode !== 'view' ? (
                                  <>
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
                                      <Select
                                          name="type"
                                          isRequired={true}
                                          variant="auth"
                                          fontSize="sm"
                                          ms={{ base: '0px', md: '0px' }}
                                          mb="24px"
                                          fontWeight="500"
                                          size="lg"
                                          value={formData.type}
                                          onChange={handleChange}
                                          placeholder="Chọn loại căn hộ"
                                      >
                                          <option value="PENHOUSE">Căn hộ áp mái</option>
                                          <option value="STANDARD">Căn hộ tiêu chuẩn</option>
                                          <option value="KIOT">Ki-ốt</option>
                                      </Select>
                                  </>
                              ) : (
                                  <>
                                      <FormLabel
                                          display="flex"
                                          ms="4px"
                                          fontSize="sm"
                                          fontWeight="500"
                                          color={textColor}
                                          mb="8px"
                                      >
                                          Loại
                                      </FormLabel>
                                      <Input
                                          name="type"
                                          variant="auth"
                                          fontSize="sm"
                                          ms={{ base: '0px', md: '0px' }}
                                          mb="24px"
                                          fontWeight="500"
                                          size="lg"
                                          value={formData.type}
                                          isReadOnly={true}
                                      />
                                  </>
                              )}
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
                                  Tầng<Text color={brandStars}>*</Text>
                              </FormLabel>
                              <Input
                                  name="floor"
                                  isRequired={true}
                                  variant="auth"
                                  fontSize="sm"
                                  ms={{ base: '0px', md: '0px' }}
                                  mb="24px"
                                  fontWeight="500"
                                  size="lg"
                                  value={formData.floor}
                                  onChange={handleChange}
                                  isReadOnly={mode === 'view'}
                              />

                              <FormLabel
                                  display="flex"
                                  ms="4px"
                                  fontSize="sm"
                                  fontWeight="500"
                                  color={textColor}
                                  mb="8px"
                              >
                                  Diện tích (m²)<Text color={brandStars}>*</Text>
                              </FormLabel>
                              <Input
                                  name="area"
                                  isRequired={true}
                                  variant="auth"
                                  fontSize="sm"
                                  ms={{ base: '0px', md: '0px' }}
                                  mb="24px"
                                  fontWeight="500"
                                  size="lg"
                                  value={formData.area}
                                  onChange={handleChange}
                                  isReadOnly={mode === 'view'}
                              />

                              <FormLabel ms="4px" fontSize="sm" fontWeight="500" color={textColor} mb="8px">
                                  Chủ sở hữu (nếu cho thuê thì ghi chủ nhà)
                              </FormLabel>
                              <Input
                                  name="ownerName"
                                  variant="auth"
                                  fontSize="sm"
                                  mb="24px"
                                  fontWeight="500"
                                  size="lg"
                                  maxLength={100}
                                  value={formData.ownerName || ''}
                                  onChange={handleChange}
                                  isReadOnly={mode === 'view'}
                              />

                              <FormLabel ms="4px" fontSize="sm" fontWeight="500" color={textColor} mb="8px">
                                  SĐT chủ sở hữu
                              </FormLabel>
                              <Input
                                  name="ownerPhone"
                                  variant="auth"
                                  fontSize="sm"
                                  mb="24px"
                                  fontWeight="500"
                                  size="lg"
                                  maxLength={20}
                                  value={formData.ownerPhone || ''}
                                  onChange={handleChange}
                                  isReadOnly={mode === 'view'}
                              />

                              {mode !== 'view' ? (
                                  <>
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
                                      <Select
                                          name="status"
                                          isRequired={true}
                                          variant="auth"
                                          fontSize="sm"
                                          ms={{ base: '0px', md: '0px' }}
                                          mb="24px"
                                          fontWeight="500"
                                          size="lg"
                                          value={formData.status}
                                          onChange={handleChange}
                                          placeholder="Chọn trạng thái"
                                      >
                                          <option value="OCCUPIED">Đang có người ở</option>
                                          <option value="RENT">Đang cho thuê</option>
                                          <option value="VACANT">Đang trống</option>
                                      </Select>
                                  </>
                              ) : (
                                  <>
                                      <FormLabel
                                          display="flex"
                                          ms="4px"
                                          fontSize="sm"
                                          fontWeight="500"
                                          color={textColor}
                                          mb="8px"
                                      >
                                          Trạng thái
                                      </FormLabel>
                                      <Input
                                          name="status"
                                          variant="auth"
                                          fontSize="sm"
                                          ms={{ base: '0px', md: '0px' }}
                                          mb="24px"
                                          fontWeight="500"
                                          size="lg"
                                          value={formData.status}
                                          isReadOnly={true}
                                      />
                                  </>
                              )}

                              {error && (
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
                          </FormControl>
                      </Box>
                  </Flex>
              </ModalBody>

              <ModalFooter>
                  {mode !== 'view' && (
                      <Button
                          variant="darkBrand"
                          color="white"
                          fontSize="sm"
                          fontWeight="500"
                          borderRadius="10px"
                          px="15px"
                          py="5px"
                          onClick={() => onSubmit(formData)}
                      >
                          Lưu
                      </Button>
                  )}
                  <Button
                      variant="whiteBrand"
                      color="dark"
                      fontSize="sm"
                      fontWeight="500"
                      borderRadius="10px"
                      px="15px"
                      py="5px"
                      onClick={onClose}
                  >
                      Đóng
                  </Button>
              </ModalFooter>
          </ModalContent>
      </Modal>
  );
};

export default AppartmentModal;