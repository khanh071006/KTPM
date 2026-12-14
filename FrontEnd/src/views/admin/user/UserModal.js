import roleApi from 'services/apiConfig';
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
    Spinner,
  } from '@chakra-ui/react';
  import { useState, useEffect } from 'react';
  import * as React from 'react';
  import { WarningIcon } from '@chakra-ui/icons';
  import { MdCheckCircle } from 'react-icons/md';
  
  // Trẻ dưới 14 tuổi chưa được cấp CCCD nên được để trống; từ 14 tuổi phải nhập 9 hoặc 12 chữ số
  const CITIZEN_ID_AGE = 14;
  const ageOn = (dateOfBirth) => {
    const dob = new Date(dateOfBirth);
    const today = new Date();
    let age = today.getFullYear() - dob.getFullYear();
    if (today.getMonth() < dob.getMonth() || (today.getMonth() === dob.getMonth() && today.getDate() < dob.getDate())) age--;
    return age;
  };
  const isCitizenIdValid = (citizenId, dateOfBirth) => {
    const value = (citizenId || '').trim();
    if (value === '') return dateOfBirth !== '' && ageOn(dateOfBirth) < CITIZEN_ID_AGE;
    return /^(\d{9}|\d{12})$/.test(value);
  };
  const isDateOfBirthValid = (dateOfBirth) => dateOfBirth !== '' && dateOfBirth >= '1900-01-01';

  const UserModal = ({ isOpen, onClose, mode, userData, onSubmit, error }) => {
    const brandStars = useColorModeValue('brand.500', 'brand.400');
    const textColor = useColorModeValue('secondaryGray.900', 'white');
    const [formData, setFormData] = React.useState({
      ...(mode === 'create'
        ? { name: '', email: '', password: '', status: 'THUONGTRU', phone: '' }
        : {}),
      ...(mode === 'edit' ? { status: 'THUONGTRU' } : {}),
      phone: '',
      ...(mode !== 'view' ? { role: 'USER' } : { status: 'THUONGTRU' }),
      fullName: '',
      age: '',
      apartmentNumbers: '',
    });
    const [isSubmitting, setIsSubmitting] = React.useState(false);
    const [submitSuccess, setSubmitSuccess] = React.useState(false);
    const [isFormValid, setIsFormValid] = React.useState(false);
    // Vai trò được phép gán: quản trị hệ thống thấy đủ 5 vai trò, Ban quản lý chỉ tạo được tài khoản cư dân.
    const [roleOptions, setRoleOptions] = React.useState([{ value: 'USER', label: 'Cư dân' }]);
    React.useEffect(() => {
      roleApi.get('/admin/users/roles')
        .then(({ data }) => { if (Array.isArray(data) && data.length) setRoleOptions(data); })
        .catch(() => {});
    }, []);
  
    React.useEffect(() => {
      if (mode === 'edit' || mode === 'view') {
        setFormData({
          fullName: userData.fullName || '',
          age: userData.age || '',
          gender: userData.gender || 'Nam',
          dateOfBirth: userData.dateOfBirth || '',
          citizenId: userData.citizenId || '',
          relationshipToHead: userData.relationshipToHead || (userData.householdHead ? 'Chủ hộ' : ''),
          householdHead: Boolean(userData.householdHead),
          phone: userData.phone || '',
          role: userData.role || 'USER',
          status: userData.status || 'THUONGTRU',
          apartmentNumbers: Array.isArray(userData.apartmentNumbers)
            ? userData.apartmentNumbers.join(',')
            : userData.apartmentNumbers || '',
          ...(mode === 'view' ? { email: userData.email || '' } : {}),
        });
      } else {
        setFormData({
          name: '',
          email: '',
          password: '',
          phone: '',
          role: 'USER',
          fullName: '',
          age: '',
          gender: 'Nam',
          dateOfBirth: '',
          citizenId: '',
          relationshipToHead: '',
          householdHead: false,
          status: 'THUONGTRU',
          apartmentNumbers: '',
        });
      }
      setIsSubmitting(false);
      setSubmitSuccess(false);
    }, [mode, userData, isOpen]);
  
    React.useEffect(() => {
      const validateForm = () => {
        if (mode === 'create') {
          return (
            formData.name.trim() !== '' &&
            formData.email.trim() !== '' &&
            formData.password.trim() !== '' &&
            formData.phone.trim() !== '' &&
            formData.fullName.trim() !== '' &&
            isDateOfBirthValid(formData.dateOfBirth) &&
            isCitizenIdValid(formData.citizenId, formData.dateOfBirth) &&
            (formData.relationshipToHead || '').trim() !== '' &&
            formData.apartmentNumbers.trim() !== '' &&
            formData.status !== ''
          );
        } else if (mode === 'edit') {
          return (
            formData.fullName.trim() !== '' &&
            isDateOfBirthValid(formData.dateOfBirth) &&
            isCitizenIdValid(formData.citizenId, formData.dateOfBirth) &&
            (formData.relationshipToHead || '').trim() !== '' &&
            formData.phone.trim() !== '' &&
            formData.apartmentNumbers.trim() !== '' &&
            formData.status !== '' &&
            formData.role !== ''
          );
        }
        return true;
      };
      setIsFormValid(validateForm());
    }, [formData, mode]);
  
    const handleChange = (e) => {
      const { name, value } = e.target;
      setFormData((prev) => ({
         ...prev,
         [name]: value,
         ...(name === 'relationshipToHead'
           ? { householdHead: value === 'Chủ hộ' }
           : {}),
      }));
    };
  
    const handleSubmit = async (e) => {
      e.preventDefault();
      if (!isFormValid) return;
      setIsSubmitting(true);
      const success = await onSubmit(formData);
      if (success) {
        setSubmitSuccess(true);
        setTimeout(() => {
          setIsSubmitting(false);
          setSubmitSuccess(false);
          onClose();
        }, 1000);
      } else {
        setIsSubmitting(false);
      }
    };
  
    return (
      <Modal isOpen={isOpen} onClose={onClose} size="5xl">
        <ModalOverlay />
        <ModalContent>
          <ModalHeader>
            {mode === 'create'
              ? 'Thêm tài khoản'
              : mode === 'edit'
                ? 'Sửa tài khoản'
                : 'Chi tiết tài khoản'}
          </ModalHeader>
          <ModalCloseButton aria-label="Đóng" />
          <ModalBody>
            <form onSubmit={handleSubmit}>
              <Flex direction="row" w="100%" gap="20px">
                <Box flex="1">
                  <FormControl>
                    {mode === 'create' && (
                      <>
                        <FormLabel
                          display="flex"
                          ms="4px"
                          fontSize="sm"
                          fontWeight="500"
                          color={textColor}
                          mb="8px"
                        >
                          Tên đăng nhập<Text color={brandStars}>*</Text>
                        </FormLabel>
                        <Input
                          type="text"
                          name="name"
                          isRequired={true}
                          variant="auth"
                          fontSize="sm"
                          ms={{ base: '0px', md: '0px' }}
                          mb="24px"
                          fontWeight="500"
                          size="lg"
                          value={formData.name}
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
                          Mật khẩu<Text color={brandStars}>*</Text>
                        </FormLabel>
                        <Input
                          type="password"
                          name="password"
                          isRequired={true}
                          variant="auth"
                          fontSize="sm"
                          ms={{ base: '0px', md: '0px' }}
                          mb="24px"
                          fontWeight="500"
                          size="lg"
                          value={formData.password}
                          onChange={handleChange}
                        />
                        <FormLabel
                          display="flex"
                          ms="4px"
                          fontSize="sm"
                          fontWeight="500"
                          color={textColor}
                          mb="8px"
                        >
                          Email<Text color={brandStars}>*</Text>
                        </FormLabel>
                        <Input
                          type="email"
                          name="email"
                          isRequired={true}
                          variant="auth"
                          fontSize="sm"
                          ms={{ base: '0px', md: '0px' }}
                          mb="24px"
                          fontWeight="500"
                          size="lg"
                          value={formData.email}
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
                          Số điện thoại<Text color={brandStars}>*</Text>
                        </FormLabel>
                        <Input
                          type="tel"
                          name="phone"
                          isRequired={true}
                          variant="auth"
                          fontSize="sm"
                          ms={{ base: '0px', md: '0px' }}
                          mb="24px"
                          fontWeight="500"
                          size="lg"
                          value={formData.phone}
                          onChange={handleChange}
                          isReadOnly={mode === 'view'}
                        />
                      </>
                    )}
                    {(mode === 'edit' || mode === 'view') && (
                      <>
                        <FormLabel
                          display="flex"
                          ms="4px"
                          fontSize="sm"
                          fontWeight="500"
                          color={textColor}
                          mb="8px"
                        >
                          Số điện thoại<Text color={brandStars}>*</Text>
                        </FormLabel>
                        <Input
                          type="tel"
                          name="phone"
                          isRequired={true}
                          variant="auth"
                          fontSize="sm"
                          ms={{ base: '0px', md: '0px' }}
                          mb="24px"
                          fontWeight="500"
                          size="lg"
                          value={formData.phone}
                          onChange={handleChange}
                          isReadOnly={mode === 'view'}
                        />
                      </>
                    )}
                    {(mode === 'create' || mode === 'edit') && (
                      <>
                        <FormLabel
                          display="flex"
                          ms="4px"
                          fontSize="sm"
                          fontWeight="500"
                          color={textColor}
                          mb="8px"
                        >
                          Vai trò<Text color={brandStars}>*</Text>
                        </FormLabel>
                        <Select
                          name="role"
                          isRequired={true}
                          variant="auth"
                          fontSize="sm"
                          ms={{ base: '0px', md: '0px' }}
                          mb="24px"
                          fontWeight="500"
                          size="lg"
                          value={formData.role}
                          onChange={handleChange}
                          isDisabled={mode === 'view'}
                        >
                          {roleOptions.map((r) => (
                            <option key={r.value} value={r.value}>{r.label}</option>
                          ))}
                        </Select>
                      </>
                    )}
                    {mode === 'view' && userData.email && (
                      <>
                        <FormLabel
                          display="flex"
                          ms="4px"
                          fontSize="sm"
                          fontWeight="500"
                          color={textColor}
                          mb="8px"
                        >
                          Email<Text color={brandStars}>*</Text>
                        </FormLabel>
                        <Input
                          type="email"
                          name="email"
                          isRequired={true}
                          variant="auth"
                          fontSize="sm"
                          ms={{ base: '0px', md: '0px' }}
                          mb="24px"
                          fontWeight="500"
                          size="lg"
                          value={formData.email}
                          onChange={handleChange}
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
                      Họ và tên<Text color={brandStars}>*</Text>
                    </FormLabel>
                    <Input
                      name="fullName"
                      isRequired={true}
                      variant="auth"
                      fontSize="sm"
                      ms={{ base: '0px', md: '0px' }}
                      mb="24px"
                      fontWeight="500"
                      size="lg"
                      value={formData.fullName}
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
                      Giới tính<Text color={brandStars}>*</Text>
                    </FormLabel>
                    <Select
                      name="gender"
                      isRequired={true}
                      variant="auth"
                      fontSize="sm"
                      mb="24px"
                      fontWeight="500"
                      size="lg"
                      value={formData.gender}
                      onChange={handleChange}
                      isDisabled={mode === 'view'}
                    >
                      <option value="Nam">Nam</option>
                      <option value="Nữ">Nữ</option>
                      <option value="Khác">Khác</option>
                    </Select>

                    <FormLabel
                      display="flex"
                      ms="4px"
                      fontSize="sm"
                      fontWeight="500"
                      color={textColor}
                      mb="8px"
                    >
                      Ngày sinh<Text color={brandStars}>*</Text>
                    </FormLabel>
                    <Input
                      type="date"
                      name="dateOfBirth"
                      min="1900-01-01"
                      isRequired={true}
                      variant="auth"
                      fontSize="sm"
                      mb="24px"
                      fontWeight="500"
                      size="lg"
                      value={formData.dateOfBirth}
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
                      Số CCCD (9 hoặc 12 số, trẻ dưới 14 tuổi để trống)
                    </FormLabel>
                    <Input
                      type="text"
                      name="citizenId"
                      variant="auth"
                      fontSize="sm"
                      mb="24px"
                      fontWeight="500"
                      size="lg"
                      placeholder="Nhập 9 hoặc 12 chữ số"
                      value={formData.citizenId}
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
                      Quan hệ với chủ hộ<Text color={brandStars}>*</Text>
                    </FormLabel>
                    <Select
                      name="relationshipToHead"
                      isRequired={true}
                      variant="auth"
                      fontSize="sm"
                      mb="24px"
                      fontWeight="500"
                      size="lg"
                      placeholder="Chọn quan hệ"
                      value={formData.relationshipToHead}
                      onChange={handleChange}
                      isDisabled={mode === 'view'}
                    >
                      <option value="Chủ hộ">Chủ hộ</option>
                      <option value="Vợ">Vợ</option>
                      <option value="Chồng">Chồng</option>
                      <option value="Con">Con</option>
                      <option value="Bố">Bố</option>
                      <option value="Mẹ">Mẹ</option>
                      <option value="Khác">Khác</option>
                    </Select>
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
                      isDisabled={mode === 'view'}
                    >
                      <option value="THUONGTRU">Thường trú</option>
                      <option value="TAMTRU">Tạm trú</option>
                      <option value="TAMVANG">Tạm vắng</option>
                    </Select>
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
                      name="apartmentNumbers"
                      isRequired={true}
                      variant="auth"
                      fontSize="sm"
                      ms={{ base: '0px', md: '0px' }}
                      mb="24px"
                      fontWeight="500"
                      size="lg"
                      value={formData.apartmentNumbers}
                      onChange={handleChange}
                      isReadOnly={mode === 'view'}
                    />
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
            </form>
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
                onClick={handleSubmit}
                isDisabled={isSubmitting || !isFormValid}
                leftIcon={
                  isSubmitting ? (
                    <Spinner size="sm" />
                  ) : submitSuccess ? (
                    <MdCheckCircle />
                  ) : null
                }
              >
                {isSubmitting ? 'Đang lưu…' : submitSuccess ? 'Thành công' : 'Lưu'}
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
              ml={3}
            >
              Đóng
            </Button>
          </ModalFooter>
        </ModalContent>
      </Modal>
    );
  };
  
  export default UserModal;