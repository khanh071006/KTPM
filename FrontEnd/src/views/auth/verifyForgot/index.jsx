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
import { WarningIcon } from '@chakra-ui/icons'; // Nhúng icon từ Chakra UI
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
} from '@chakra-ui/react';
// Custom components
import { HSeparator } from 'components/separator/Separator';
import DefaultAuth from 'layouts/auth/Default';
// Assets
import { FcGoogle } from 'react-icons/fc';
import { MdOutlineRemoveRedEye } from 'react-icons/md';
import { RiEyeCloseLine } from 'react-icons/ri';
const API_BASE_URL = process.env.REACT_APP_API_BASE_URL;
// 🔹 Hàm kiểm tra token hết hạn
const isTokenExpired = (token) => {
  try {
    const payload = JSON.parse(atob(token.split('.')[1])); // Giải mã payload từ JWT
    return payload.exp * 1000 < Date.now(); // So sánh thời gian hết hạn với thời gian hiện tại
  } catch (e) {
    return true; // Token không hợp lệ => coi như hết hạn
  }
};

function SignIn() {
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

  const [name, setName] = useState('');
  const [OTP, setOTP] = useState('');
  const [email, setEmail] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [error, setError] = useState('');

  const [otpTimer, setOtpTimer] = useState(240); // 300 giây = 5 phút

  useEffect(() => {
    if (otpTimer <= 0) return; // Dừng khi hết thời gian
    const interval = setInterval(() => {
      setOtpTimer((prev) => prev - 1);
    }, 1000);
    return () => clearInterval(interval);
  }, [otpTimer]);

  // Hàm để format thời gian thành phút:giây
  const formatTime = (seconds) => {
    const minutes = Math.floor(seconds / 60);
    const secs = seconds % 60;
    return `${minutes}:${secs < 10 ? '0' : ''}${secs}`;
  };

  const handleSend = async () => {
    const username = localStorage.getItem('username');
    if (!username) {
      toast({
        title: 'Bạn cần yêu cầu mã OTP trước',
        description: 'Quay lại màn quên mật khẩu để yêu cầu mã mới.',
        status: 'error',
        isClosable: true,
      });
      navigate('/auth/forgot-password');
      return;
    }

    try {
      const response = await fetch(`${API_BASE_URL}/api/auth/reset-password`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        credentials: 'include',
        body: JSON.stringify({ username, email, newPassword, otp: OTP }),
      });
      const data = await response.json();

      if (!response.ok || !data.success) {
        toast({
          title: 'Không đặt lại được mật khẩu',
          description: data.message === 'Invalid OTP!'
            ? 'Mã OTP không đúng hoặc đã hết hạn. Vui lòng kiểm tra và thử lại.'
            : data.message || 'Vui lòng kiểm tra thông tin và thử lại.',
          status: 'error',
          isClosable: true,
        });
        return;
      }

      toast({ title: 'Đã đặt lại mật khẩu', status: 'success', duration: 2000, isClosable: true });
      localStorage.clear();
      setTimeout(() => navigate('/auth/sign-in'), 2000);
    } catch (error) {
      console.error('Password reset error:', error);
      toast({ title: 'Không thể kết nối đến máy chủ', description: 'Vui lòng thử lại.', status: 'error', isClosable: true });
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
        mt={{ base: '40px', md: '14vh' }}
        flexDirection="column"
      >
        <Box me="auto">
          <Heading color={textColor} fontSize="36px" mb="10px">
            Đặt lại mật khẩu
          </Heading>
          <Text
            mb="36px"
            ms="4px"
            color={textColorSecondary}
            fontWeight="400"
            fontSize="md"
          >
            Nhập email đã đăng ký, mật khẩu mới và mã OTP đã nhận.
          </Text>
        </Box>
        <Flex
          zIndex="2"
          direction="column"
          w={{ base: '100%', md: '420px' }}
          maxW="100%"
          background="transparent"
          borderRadius="15px"
          mx={{ base: 'auto', lg: 'unset' }}
          me="auto"
          mb={{ base: '20px', md: 'auto' }}
        >
          <FormControl>
            <FormLabel htmlFor="verifyForgot-email"
                              display="flex"
                              ms="4px"
                              fontSize="sm"
                              fontWeight="500"
                              color={textColor}
                              mb="8px"
                            >
                              Địa chỉ email<Text color={brandStars}>*</Text>
                            </FormLabel>
                            <Input id="verifyForgot-email"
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
            
            <FormLabel htmlFor="verifyForgot-password"
              ms="4px"
              fontSize="sm"
              fontWeight="500"
              color={textColor}
              display="flex"
            >
              Mật khẩu mới<Text color={brandStars}>*</Text>
            </FormLabel>
            <InputGroup size="md">
              <Input id="verifyForgot-password"
                isRequired={true}
                fontSize="sm"
                placeholder="Nhập mật khẩu mới"
                mb="24px"
                size="lg"
                type={show ? 'text' : 'password'}
                variant="auth"
                value={newPassword} // Thêm dòng này để liên kết state với input
                onChange={(e) => setNewPassword(e.target.value)}
              />
              <InputRightElement display="flex" alignItems="center" mt="4px">
                <Icon
                  color={textColorSecondary}
                  _hover={{ cursor: 'pointer' }}
                  as={show ? RiEyeCloseLine : MdOutlineRemoveRedEye}
                  onClick={handleClick}
                />
              </InputRightElement>
            </InputGroup>

            <FormLabel htmlFor="verifyForgot-otp"
              ms="4px"
              fontSize="sm"
              fontWeight="500"
              color={textColor}
              display="flex"
            >
              Mã OTP<Text color={brandStars}>*</Text>
            </FormLabel>
            <InputGroup size="md">
              <Input id="verifyForgot-otp"
                isRequired={true}
                fontSize="sm"
                placeholder="Nhập mã gồm 6 chữ số"
                mb="24px"
                size="lg"
                type={show ? 'text' : 'password'}
                variant="auth"
                value={OTP} // Thêm dòng này để liên kết state với input
                onChange={(e) => setOTP(e.target.value)}
              />
              <InputRightElement display="flex" alignItems="center" mt="4px">
                <Icon
                  color={textColorSecondary}
                  _hover={{ cursor: 'pointer' }}
                  as={show ? RiEyeCloseLine : MdOutlineRemoveRedEye}
                  onClick={handleClick}
                />
              </InputRightElement>
            </InputGroup>
            <Flex justifyContent="space-between" align="center" mb="24px">
              <FormControl display="flex" alignItems="center">
                <Text color="red.500" fontSize="sm" fontWeight="500">
                  Thời gian còn lại {formatTime(otpTimer)}
                </Text>
              </FormControl>
            </Flex>
            <Button
              fontSize="sm"
              variant="brand"
              fontWeight="500"
              w="100%"
              h="50"
              mb="24px"
              onClick={handleSend}
            >
              Đặt lại mật khẩu
            </Button>
          </FormControl>
          <Flex
            flexDirection="column"
            justifyContent="center"
            alignItems="start"
            maxW="100%"
            mt="0px"
          >
            <Text color={textColorDetails} fontWeight="400" fontSize="14px">
              Chưa có tài khoản?
              <NavLink to="/auth/sign-up">
                <Text
                  color={textColorBrand}
                  as="span"
                  ms="5px"
                  fontWeight="500"
                >
                  Tạo tài khoản
                </Text>
              </NavLink>
            </Text>
          </Flex>
          {error && (
            <Text color="red.500" mt="10px" fontSize="md" fontWeight="bold">
              <WarningIcon boxSize={4} color="red.500" mr={2} />{' '}
              {/* Icon cảnh báo */}
              {error}
            </Text>
          )}
        </Flex>
      </Flex>
    </DefaultAuth>
  );
}

export default SignIn;
