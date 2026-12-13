import React from 'react';
import { Icon } from '@chakra-ui/react';
import {
  MdBarChart,
  MdPerson,
  MdLock,
  MdOutlineShoppingCart,
  MdFeedback,
  MdHome,
  MdPayment,
  MdLocalParking,
  MdAttachMoney,
  MdReceiptLong,
  MdWaterDrop,
  MdElectricalServices,
  MdLibraryBooks,
  MdSell,
  MdPeople,
  MdNotifications,
  MdExplore,
  MdLocationCity,
  MdTune,
  MdDirectionsCar,
  MdVolunteerActivism,
} from 'react-icons/md';

// Admin, user Imports
import Profile from 'views/admin/profile';
import UserProfile from 'views/user/profile';
import Bill from "views/admin/bill";
import UserPay from 'views/user/payment';
// Auth Imports
import SignInCentered from 'views/auth/signIn';
import SignUpCentered from 'views/auth/signUp';
import VerifySignUpCentered from 'views/auth/verify';
import ForgotSignUpCentered from 'views/auth/forgotPassword';
import VerifyForgotSignUpCentered from 'views/auth/verifyForgot';
import AdminApartment from 'views/admin/apartment';
import FeeList from 'views/admin/fees';
import UnpaidHouseholds from 'views/admin/unpaid';
import RecordPayment from 'views/admin/payments';
import FeeConfig from 'views/admin/feeConfig';
import VehiclesPage from 'views/admin/vehicles';
import UtilityBillEntry from 'views/admin/utilities/UtilityBillEntry';
import ContributionCampaigns from 'views/admin/contributions';
import UserTable from 'views/admin/user';
import ResidentChanges from 'views/admin/residentChanges';
import UserHomePage from 'views/user/homepage';
import AdminHomePage from 'views/admin/homepage';
// Admin routes
export const adminRoutes = [
  {
    name: 'Tổng quan',
    layout: '/admin',
    path: '/data-tables',
    icon: (
      <Icon
        as={MdLocationCity}
        width="20px"
        height="20px"
        color="inherit"
      />
    ),
    component: <AdminHomePage />,
    secondary: true,
  },
  {
    name: 'Hồ sơ cá nhân',
    layout: '/admin',
    path: '/profile',
    icon: <Icon as={MdPerson} width="20px" height="20px" color="inherit" />,
    component: <Profile />,
  },
  {
    name: 'Quản lý căn hộ',
    layout: '/admin',
    path: '/apartment',
    icon: <Icon as={MdHome} width="20px" height="20px" color="inherit" />,
    component: <AdminApartment />,
  },
  {
    name: 'Quản lý cư dân',
    layout: '/admin',
    path: '/resident',
    icon: <Icon as={MdPeople} width="20px" height="20px" color="inherit" />,
    component: <UserTable />,
  },
  {
    name: 'Quản lý khoản thu',
    layout: '/admin',
    path: '/fees',
    icon: <Icon as={MdAttachMoney} width="20px" height="20px" color="inherit" />,
    component: <FeeList />,
  },
  {
    name: 'Thu phí',
    layout: '/admin',
    path: '/payments',
    icon: <Icon as={MdPayment} width="20px" height="20px" color="inherit" />,
    component: <RecordPayment />,
  },
  {
    name: 'Đợt đóng góp tự nguyện',
    layout: '/admin',
    path: '/contributions',
    icon: <Icon as={MdVolunteerActivism} width="20px" height="20px" color="inherit" />,
    component: <ContributionCampaigns />,
  },
  {
    name: 'Quản lý phương tiện',
    layout: '/admin',
    path: '/vehicles',
    icon: <Icon as={MdDirectionsCar} width="20px" height="20px" color="inherit" />,
    component: <VehiclesPage />,
  },
  {
    name: 'Thu hộ điện, nước, internet',
    layout: '/admin',
    path: '/utility-bills',
    icon: <Icon as={MdWaterDrop} width="20px" height="20px" color="inherit" />,
    component: <UtilityBillEntry />,
  },
  {
    name: 'Cấu hình đơn giá',
    layout: '/admin',
    path: '/fee-config',
    icon: <Icon as={MdTune} width="20px" height="20px" color="inherit" />,
    component: <FeeConfig />,
  },
  {
    name: 'Quản lý hóa đơn',
    layout: '/admin',
    path: '/bill',
    icon: <Icon as={MdReceiptLong} width="20px" height="20px" color="inherit" />,
    component: <Bill />,
  },
{
    name: 'Biến đổi nhân khẩu',
    layout: '/admin',
    path: '/changes',
    icon: <Icon as={MdPeople} width="20px" height="20px" color="inherit" />,
    component: <ResidentChanges />,
  },
  {
    name: 'Hộ chưa nộp',
    layout: '/admin',
    path: '/unpaid-households',
    icon: <Icon as={MdNotifications} width="20px" height="20px" color="inherit" />,
    component: <UnpaidHouseholds />,
  },
];
// User routes
export const userRoutes = [
    {
    name: 'Hồ sơ cá nhân',
    layout: '/user',
    path: '/profile-user',
    icon: <Icon as={MdPerson} width="20px" height="20px" color="inherit" />,
    component: <UserProfile />,
  },
  {
    name: 'Trang chủ',
    layout: '/user',
    path: '/profile',
    icon: <Icon as={MdPerson} width="20px" height="20px" color="inherit" />,
    component: <UserHomePage />,
  },
  {
    name: 'Thanh toán hóa đơn',
    layout: '/user',
    path: '/payment',
    icon: <Icon as={MdPayment} width="20px" height="20px" color="inherit" />,
    component: <UserPay />,
  },
];

// Auth routes
export const authRoutes = [
  {
    name: 'Đăng nhập',
    layout: '/auth',
    path: '/sign-in',
    icon: <Icon as={MdLock} width="20px" height="20px" color="inherit" />,
    component: <SignInCentered />,
  },
  {
    layout: '/auth',
    path: '/sign-up',
    component: <SignUpCentered />,
  },
  {
    layout: '/auth',
    path: '/verify',
    component: <VerifySignUpCentered />,
  },
  {
    layout: '/auth',
    path: '/forgot-password',
    component: <ForgotSignUpCentered />,
  },
  {
    layout: '/auth',
    path: '/verify-forgot-password',
    component: <VerifyForgotSignUpCentered />,
  },
];

// Combine all routes
const routes = [...adminRoutes, ...userRoutes, ...authRoutes];

export default routes;
