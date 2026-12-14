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

const ChangePassModal = ({ isOpen, onClose, mode, userData, onSubmit, error }) => {

  const textColor = useColorModeValue('secondaryGray.900', 'white');
  const [formData, setFormData] = useState({
    ...(mode === 'create' ? { oldPassword: '' } : {}), 
    ...(mode === 'create' ? { newPassword: '' } : {}), 
  });
  useEffect(() => {
    if (mode === 'edit' || mode === 'view') {
      setFormData(userData);
    } else {
      setFormData({
        ...(mode === 'create' ? { oldPassword: '' } : {}), 
        ...(mode === 'create' ? { newPassword: '' } : {}), 
      });
    }
  }, [mode, userData]);

  const handleChange = (e) => {
    const { name, value } = e.target;
    setFormData((prev) => ({ ...prev, [name]: value }));
  };
  const errorMessages = (
    Array.isArray(error)
      ? error
      : error
        ? [error]
        : []
  ).map((item) => {
    const message = typeof item === 'string'
      ? item
      : item?.error || item?.message;

    switch (message) {
      case 'error_wrong_old_password':
        return 'Mật khẩu cũ không chính xác!';
      case 'error_user_not_found':
        return 'Không tìm thấy tài khoản!';
      default:
        return typeof message === 'string'
          ? message
          : 'Không thể đổi mật khẩu. Vui lòng thử lại!';
    }
  });

  return (
    <Modal isOpen={isOpen} onClose={onClose} size="xl">
      <ModalOverlay />
      <ModalContent>
        <ModalHeader>
          {mode === 'create'
            ? 'Đổi mật khẩu'
            : mode === 'edit'
              ? 'Sửa tài khoản'
              : 'Chi tiết tài khoản'}
        </ModalHeader>
        <ModalCloseButton aria-label="Đóng" />
        <ModalBody>
          <Flex direction="row" w="100%" gap="20px">
            <Box flex="1">
                {mode === 'create' && (
                  <FormControl id="profile-current-password" isRequired>
                    <FormLabel
                      display="flex"
                      ms="4px"
                      fontSize="sm"
                      fontWeight="500"
                      color={textColor}
                      mb="8px"
                    >
                      Mật khẩu hiện tại
                    </FormLabel>
                    <Input
                      type="password"
                      name="oldPassword"
                      autoComplete="current-password"
                      variant="auth"
                      fontSize="sm"
                      ms={{ base: '0px', md: '0px' }}
                      mb="24px"
                      fontWeight="500"
                      size="lg"
                      value={formData.oldPassword}
                      onChange={handleChange}
                      isReadOnly={mode === 'view'}
                    />
                  </FormControl>
                )}

                {mode === 'create' && (
                  <FormControl id="profile-new-password" isRequired>
                    <FormLabel
                      display="flex"
                      ms="4px"
                      fontSize="sm"
                      fontWeight="500"
                      color={textColor}
                      mb="8px"
                    >
                      Mật khẩu mới
                    </FormLabel>
                    <Input
                      type="password"
                      name="newPassword"
                      autoComplete="new-password"
                      variant="auth"
                      fontSize="sm"
                      ms={{ base: '0px', md: '0px' }}
                      mb="24px"
                      fontWeight="500"
                      size="lg"
                      value={formData.newPassword}
                      onChange={handleChange}
                    />
                  </FormControl>
                )}
                              {errorMessages.length > 0 && (
                                <Box ms="4px" mb="8px">
                                    {errorMessages.map((errMsg, index) => (
                                    <Text
                                      key={index}
                                      fontSize="sm"
                                      fontWeight="bold"
                                      color="red.500"
                                      display="flex"
                                      alignItems="center"
                                    >
                                      <WarningIcon boxSize={4} color="red.500" mr={2} />{' '}
                                      {/* Icon cảnh báo */}
                                      {errMsg}
                                    </Text>
                                  ))}
                                </Box>
                              )}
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
              isDisabled={mode === 'create' && (!formData.oldPassword || !formData.newPassword)}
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

export default ChangePassModal;
