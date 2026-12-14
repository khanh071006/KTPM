/* eslint-disable */
/*!
  _   _  ___  ____  ___ ________  _   _   _   _ ___   
 | | | |/ _ \|  _ \|_ _|__  / _ \| \ | | | | | |_ _| 
 | |_| | | | | |_) || |  / / | | |  \| | | | | || | 
 |  _  | |_| |  _ < | | / /| |_| | |\  | | |_| || |
 |_| |_|\___/|_| \_\___/____\___/|_| \_|  \___/|___|
                                                                                                                                                                                                                                                                                                                                       
=========================================================
* Horizon UI - v1.1.0
=========================================================

* Product Page: http://www.horizon-ui.com/
* Copyright 2023 Horizon UI (http://www.horizon-ui.com/)

* Designed and Coded by Simmmple

=========================================================

* The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.

*/

import React, { useState, useEffect } from 'react';
import { useToast } from '@chakra-ui/react';
import { NavLink } from 'react-router-dom';
import { useNavigate } from 'react-router-dom'; // Thêm import này
import { jwtDecode } from 'jwt-decode';
import { WarningIcon } from "@chakra-ui/icons"; // Nhúng icon từ Chakra UI
// Chakra imports
import {
  Box,
  Button,
  Checkbox,
  Flex,
  FormControl,
  FormLabel,
  Heading,
  Icon,
  Input,
  InputGroup,
  InputRightElement,
  Text,
  useColorModeValue,
  Select,
} from '@chakra-ui/react';
// Custom components
import { HSeparator } from 'components/separator/Separator';
import DefaultAuth from 'layouts/auth/Default';
// Assets
import { FcGoogle } from 'react-icons/fc';
import { MdOutlineRemoveRedEye } from 'react-icons/md';
import { RiEyeCloseLine } from 'react-icons/ri';

const API_BASE_URL = process.env.REACT_APP_API_BASE_URL;

const registrationErrors = {
  'Name is required': 'Vui lòng nhập tên đăng nhập.',
  'Name already exists': 'Tên đăng nhập đã được sử dụng.',
  'Password must be at least 8 characters': 'Mật khẩu phải có ít nhất 8 ký tự.',
  'Full name is required': 'Vui lòng nhập họ và tên.',
  'Age must be at least 1': 'Tuổi phải từ 1 trở lên.',
  'Age must be less than or equal to 120': 'Tuổi không được lớn hơn 120.',
  'Phone is required': 'Vui lòng nhập số điện thoại.',
  'Phone must be 10 digits': 'Số điện thoại phải gồm 10 chữ số.',
  'Email is required': 'Vui lòng nhập địa chỉ email.',
  'Email should be valid': 'Địa chỉ email không hợp lệ.',
  'Email already exists': 'Địa chỉ email đã được sử dụng.',
};

function registrationError(field, message) {
  if (Object.hasOwn(registrationErrors, message)) return registrationErrors[message];
  if (field === 'password') {
    return 'Mật khẩu cần có 8–16 ký tự, gồm chữ hoa, chữ thường, chữ số và ký tự đặc biệt. Tránh khoảng trắng và chuỗi 5 chữ cái hoặc chữ số liên tiếp.';
  }
  return 'Thông tin đăng ký chưa hợp lệ. Vui lòng kiểm tra lại.';
}

function SignUp() {
  // Chakra color mode
  const navigate = useNavigate(); // 🔹 Phải khai báo useNavigate() ở đây
  const toast = useToast(); // 🔹 Hook để hiển thị thông báo
  const textColor = useColorModeValue('navy.700', 'white');
  const textColorSecondary = 'gray.400';
  const textColorDetails = useColorModeValue('navy.700', 'secondaryGray.600');
  const textColorBrand = useColorModeValue('brand.500', 'white');
  const brandStars = useColorModeValue('brand.500', 'brand.400');
  const googleBg = useColorModeValue('secondaryGray.300', 'whiteAlpha.200');
  const googleText = useColorModeValue('navy.700', 'white');
  const googleHover = useColorModeValue(
    { bg: 'gray.200' },
    { bg: 'whiteAlpha.300' },
  );
  const googleActive = useColorModeValue(
    { bg: 'secondaryGray.300' },
    { bg: 'whiteAlpha.200' },
  );
  const [show, setShow] = React.useState(false);
  const handleClick = () => setShow(!show);

  const [fullName, setFullName] = useState('');
  const [age, setAge] = useState('');
  const [phone, setPhone] = useState('');
  const [email, setEmail] = useState('');
  const [apartmentNumbers, setApartmentNumbers] = useState(null);
  const [name, setName] = useState('');
  const [gender, setGender] = useState(''); // Thêm dòng này
  const [password, setPassword] = useState('');
  const [error, setError] = useState([]);

  const handleSignUp = async () => {
    // Reset lỗi ban đầu, đặt error là mảng rỗng
    setError([]);
  
    // Kiểm tra name và password có giá trị không
    if (!name.trim() || !password.trim()) {
      setError(['Vui lòng nhập tên đăng nhập và mật khẩu.']);
      return;
    }
  
    const requestBody = {
      fullName,
      email,
      phone,
      age,
      gender,
      name,
      password,
    };

  
  
    try {
      const formattedData = {
        ...requestBody,
        apartmentNumbers: null // Nếu không hợp lệ, gán null
    };
      const response = await fetch(`${API_BASE_URL}/api/auth/register`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(formattedData),
        credentials: 'include', // 🔥 QUAN TRỌNG: Đảm bảo gửi session cookie
      });
    
      const rawData = await response.json(); // Parse JSON từ backend

      // Nếu đăng ký thành công, chuyển hướng
      if (response.ok && rawData.message === 'User saved to session successfully!') {

      const resendResponse = await fetch(`${API_BASE_URL}/api/auth/resend-otp`, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          credentials: 'include', // Đảm bảo session được gửi đi
      });
      toast({
        title: resendResponse.ok ? 'Đã gửi mã OTP' : 'Chưa gửi được mã OTP',
        description: resendResponse.ok ? 'Kiểm tra email để xác minh tài khoản.' : 'Bạn có thể yêu cầu gửi lại ở màn xác minh.',
        status: resendResponse.ok ? 'success' : 'warning',
        duration: 4000,
        isClosable: true,
    });

  
        localStorage.clear();
        setTimeout(() => {
          navigate('/auth/verify');
        }, 2000);
    
        return;
      }else{
        const errorMessages =
        rawData && typeof rawData === 'object' && rawData.errors
          ? Object.entries(rawData.errors).map(([field, message]) => registrationError(field, message))
          : ['Không thể đăng ký. Vui lòng thử lại.'];
          setError(errorMessages); // Store errors as an array for UI mapping
          return; // Exit without throwing to avoid duplicate error logs
      }
  
    } catch (err) {
      console.error('Fetch Error:', err);
    
      setError(['Không thể hoàn tất đăng ký. Vui lòng thử lại.']);
    }
  };
  
  return (
    <DefaultAuth>
      <Flex
        maxW={{ base: '100%', md: 'max-content' }}
        w="100%"
        mx={{ base: 'auto', lg: '0px' }}
        me="auto"
        h="100%"
        alignItems="start"
        justifyContent="center"
        mb={{ base: '30px', md: '60px' }}
        px={{ base: '25px', md: '0px' }}
        mt={{ base: '20px', md: '4vh' }}
        flexDirection="column"
      >
        <Box me="auto">
          <Heading color={textColor} fontSize="36px" mb="10px">
            Đăng ký
          </Heading>
          <Text
            mb="36px"
            ms="4px"
            color={textColorSecondary}
            fontWeight="400"
            fontSize="md"
          >
            Nhập thông tin để tạo tài khoản BlueMoon.
          </Text>
        </Box>
        <Flex
          zIndex="2"
          direction="column"
          w={{ base: '100%', md: '670px' }}
          maxW="100%"
          background="transparent"
          borderRadius="15px"
          mx={{ base: 'auto', lg: 'unset' }}
          me="auto"
          mb={{ base: '20px', md: 'auto' }}
        >
          <Flex direction={{ base: "column", md: "row" }} w="100%" gap={{ base: 0, md: 5 }}>
            <Box flex="1">
              <FormControl>
                <FormLabel htmlFor="signUp-name"
                  display="flex"
                  ms="4px"
                  fontSize="sm"
                  fontWeight="500"
                  color={textColor}
                  mb="8px"
                >
                  Tên đăng nhập<Text color={brandStars}>*</Text>
                </FormLabel>
                <Input id="signUp-name"
                  isRequired={true}
                  variant="auth"
                  fontSize="sm"
                  ms={{ base: '0px', md: '0px' }}
                  type="text"
                  placeholder="Nhập tên đăng nhập"
                  mb="24px"
                  fontWeight="500"
                  size="lg"
                  value={name} // Thêm dòng này để liên kết state với input
                  onChange={(e) => setName(e.target.value)}
                />
                <FormLabel htmlFor="signUp-password"
                  ms="4px"
                  fontSize="sm"
                  fontWeight="500"
                  color={textColor}
                  display="flex"
                >
                  Mật khẩu<Text color={brandStars}>*</Text>
                </FormLabel>
                <InputGroup size="md">
                  <Input id="signUp-password"
                    isRequired={true}
                    fontSize="sm"
                    placeholder="Ít nhất 8 ký tự"
                    mb="24px"
                    size="lg"
                    type={show ? 'text' : 'password'}
                    variant="auth"
                    value={password} // Thêm dòng này để liên kết state với input
                    onChange={(e) => setPassword(e.target.value)}
                  />
                  <InputRightElement
                    display="flex"
                    alignItems="center"
                    mt="4px"
                  >
                    <Icon
                      color={textColorSecondary}
                      _hover={{ cursor: 'pointer' }}
                      as={show ? RiEyeCloseLine : MdOutlineRemoveRedEye}
                      onClick={handleClick}
                    />
                  </InputRightElement>
                </InputGroup>
                <FormLabel htmlFor="signUp-email"
                  display="flex"
                  ms="4px"
                  fontSize="sm"
                  fontWeight="500"
                  color={textColor}
                  mb="8px"
                >
                  Địa chỉ email<Text color={brandStars}>*</Text>
                </FormLabel>
                <Input id="signUp-email"
                  isRequired={true}
                  variant="auth"
                  fontSize="sm"
                  ms={{ base: '0px', md: '0px' }}
                  type="email"
                  placeholder="nguyenvana@gmail.com"
                  mb="24px"
                  fontWeight="500"
                  size="lg"
                  value={email} // Thêm dòng này để liên kết state với input
                  onChange={(e) => setEmail(e.target.value)}
                />
                <FormLabel htmlFor="signUp-phone"
                  display="flex"
                  ms="4px"
                  fontSize="sm"
                  fontWeight="500"
                  color={textColor}
                  mb="8px"
                >
                  Số điện thoại<Text color={brandStars}>*</Text>
                </FormLabel>
                <Input id="signUp-phone"
                  isRequired={true}
                  variant="auth"
                  fontSize="sm"
                  ms={{ base: '0px', md: '0px' }}
                  type="phone"
                  mb="24px"
                  fontWeight="500"
                  size="lg"
                  value={phone} // Thêm dòng này để liên kết state với input
                  onChange={(e) => setPhone(e.target.value)}
                />
                <Flex justifyContent="space-between" align="center" mb="24px">
                  <FormControl display="flex" alignItems="center">
                    <Checkbox
                      id="remember-login"
                      colorScheme="brandScheme"
                      me="10px"
                    />
                    <Text fontSize="sm" color={textColor}>
                      Tôi đồng ý với{' '}
                      <Text
                        as="span"
                        fontWeight="bold"
                        color={textColorBrand}
                        cursor="pointer"
                        _hover={{ textDecoration: 'underline' }}
                        onClick={() =>
                          console.log('Clicked Terms and Conditions')
                        }
                      >
                        điều khoản sử dụng
                      </Text>
                    </Text>
                  </FormControl>
                </Flex>

              </FormControl>
            </Box>
            {/* Cột 2 */}
            <Box flex="1">
              <FormControl>
              <FormLabel htmlFor="signUp-full-name"
                  display="flex"
                  ms="4px"
                  fontSize="sm"
                  fontWeight="500"
                  color={textColor}
                  mb="8px"
                >
                  Họ và tên<Text color={brandStars}>*</Text>
                </FormLabel>
                <Input id="signUp-full-name"
                  isRequired={true}
                  variant="auth"
                  fontSize="sm"
                  ms={{ base: '0px', md: '0px' }}
                  type="fullName"
                  placeholder="Nguyễn Văn A"
                  mb="24px"
                  fontWeight="500"
                  size="lg"
                  value={fullName} // Thêm dòng này để liên kết state với input
                  onChange={(e) => setFullName(e.target.value)}
                />

                <FormLabel htmlFor="signUp-age"
                  display="flex"
                  ms="4px"
                  fontSize="sm"
                  fontWeight="500"
                  color={textColor}
                  mb="8px"
                >
                  Tuổi<Text color={brandStars}>*</Text>
                </FormLabel>
                <Input id="signUp-age"
                  isRequired={true}
                  variant="auth"
                  fontSize="sm"
                  ms={{ base: '0px', md: '0px' }}
                  type="phone"
                  mb="24px"
                  fontWeight="500"
                  size="lg"
                  value={age} // Thêm dòng này để liên kết state với input
                  onChange={(e) => setAge(e.target.value)}
                />

                <FormLabel htmlFor="signUp-gender"
                  display="flex"
                  ms="4px"
                  fontSize="sm"
                  fontWeight="500"
                  color={textColor}
                  mb="8px"
                >
                  Giới tính<Text color={brandStars}>*</Text>
                </FormLabel>
                <Select id="signUp-gender"
                  isRequired={true}
                  variant="auth"
                  fontSize="sm"
                  ms={{ base: '0px', md: '0px' }}
                  placeholder="Chọn giới tính"
                  mb="24px"
                  fontWeight="500"
                  size="lg"
                  value={gender} // Thêm dòng này để liên kết state với input
                  onChange={(e) => setGender(e.target.value)}
                >
                  <option value="male">Nam</option>
                  <option value="female">Nữ</option>
                </Select>
{error.length > 0 && (
  <Box role="alert" ms="4px" mb="8px">
    {error.map((errMsg, index) => (
      <Text key={index} fontSize="sm" fontWeight="bold" color="red.500" display="flex" alignItems="center">
        <WarningIcon boxSize={4} color="red.500" mr={2} /> {/* Icon cảnh báo */}
        {errMsg}
      </Text>
    ))}
  </Box>
)}
              </FormControl>
            </Box>
          </Flex>
          <Button
            fontSize="sm"
            variant="brand"
            fontWeight="500"
            w="100%"
            h="50"
            mb="24px"
            onClick={handleSignUp}
          >
            Đăng ký
          </Button>
        </Flex>
      </Flex>
    </DefaultAuth>
  );
}

export default SignUp;
