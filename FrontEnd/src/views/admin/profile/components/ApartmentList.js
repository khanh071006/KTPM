import { Box, Text, VStack, HStack, IconButton, useColorModeValue } from "@chakra-ui/react";
import { MdPeople, MdInfo, MdReceipt } from "react-icons/md";
import Card from "components/card/Card.js";
import { useEffect, useState } from "react";
import UserListModal from './UserListModal';
import BillListModal from './BillListModal';
import AppartmentModal from "./ApartmentDetailModal";
const API_BASE_URL = process.env.REACT_APP_API_BASE_URL;
const ApartmentList = () => {
  const [apartmentNumbers, setApartmentNumbers] = useState(null);
  const [apartmentsError, setApartmentsError] = useState(false);
  const [residents, setResidents] = useState([]);
  const [isUserListOpen, setUserListOpen] = useState(false);

  const [bills, setBills] = useState([]);
  const [isBillsListOpen, setBillsListOpen] = useState(false);

  const [details, setDetails] = useState({
           apartmentNumber: '', 
           roomNumber: '', 
           floor: '' , 
           area: '', 
           dateCreated: '',
        });
  const [isApartmentOpen, setApartmentOpen] = useState(false);

  useEffect(() => {
    const fetchUserData = async () => {
      try {

        const token = localStorage.getItem("token");
        const response = await fetch(`${API_BASE_URL}/api/user/home`, {
          method: "GET",
          headers: {
            "Authorization": `Bearer ${token}`,
            "Content-Type": "application/json"
          }
        });
        if (!response.ok) throw new Error('Không tải được căn hộ');
        const { resident } = await response.json();
        if (!resident) throw new Error('Thiếu dữ liệu hồ sơ');
        setApartmentNumbers(resident.apartmentNumbers ?? []);
      } catch {
        setApartmentsError(true);
      }
    };

    fetchUserData();
  }, []);

  const handleViewResidents = async (apartmentNumber) => {
    try {
      const token = localStorage.getItem("token");
      const response = await fetch(`${API_BASE_URL}/api/user/apartment-detail?apartmentNumber=${apartmentNumber}`, {
        method: "GET",
        headers: {
          "Authorization": `Bearer ${token}`,
          "Content-Type": "application/json"
        }
      });
      const data = await response.json();
      setResidents(data.residents);
      setUserListOpen(true)
      console.log(`Residents for ${apartmentNumber}:`, data.residents);
    } catch (error) {
      console.error("Error fetching residents:", error);
    }
  };

  const handleViewApartment = async (apartmentNumber) => {
    try {
      console.log("newnew")
      const token = localStorage.getItem("token");
      const response = await fetch(`${API_BASE_URL}/api/user/apartment-detail?apartmentNumber=${apartmentNumber}`, {
        method: "GET",
        headers: {
          "Authorization": `Bearer ${token}`,
          "Content-Type": "application/json"
        }
      });
      const data = await response.json();
      console.log('this' , data.apartment)
      setDetails(data.apartment);
      setApartmentOpen(true)
      console.log(`Residents for ${apartmentNumber}:`, data.apartment);
    } catch (error) {
      console.error("Error fetching residents:", error);
    }
  };

  const handleViewBill = async (apartmentNumber) => {
    try {
      const token = localStorage.getItem("token");
      const response = await fetch(`${API_BASE_URL}/api/user/apartment-detail?apartmentNumber=${apartmentNumber}`, {
        method: "GET",
        headers: {
          "Authorization": `Bearer ${token}`,
          "Content-Type": "application/json"
        }
      });
      const data = await response.json();
      setBills(data.bills);
      setBillsListOpen(true)
      console.log(`Residents for ${apartmentNumber}:`, data.bills);
    } catch (error) {
      console.error("Error fetching residents:", error);
    }
  };

  const textColorPrimary = useColorModeValue("secondaryGray.900", "white");
  const textColorSecondary = "gray.400";
  const bgColor = useColorModeValue("gray.100", "gray.700");

  return (
    <Card mb={{ base: "0px", "2xl": "20px" }}>
      <Text
        color={textColorPrimary}
        fontWeight="bold"
        fontSize="2xl"
        mt="10px"
        mb="4px"
      >
        Căn hộ của bạn
      </Text>
      <VStack align="start" spacing={3} width="full">
        {apartmentsError && <Text role="alert">Không tải được danh sách căn hộ.</Text>}
        {!apartmentNumbers && !apartmentsError && <Text role="status">Đang tải căn hộ…</Text>}
        {apartmentNumbers?.length === 0 && <Text>Hồ sơ này chưa có căn hộ được liên kết.</Text>}
        {apartmentNumbers?.map((number) => (
          <Box
            key={number}
            display="flex"
            alignItems="center"
            justifyContent="space-between"
            width="full"
            p={3}
            borderRadius="md"
            bg={bgColor}
          >
            <Text color={textColorPrimary} fontSize="md" fontWeight="medium">
              Căn hộ {number}
            </Text>
            <HStack spacing={2}>
              <IconButton
                aria-label="Xem cư dân"
                icon={<MdPeople />}
                size="sm"
                colorScheme="blue"
                onClick={() => handleViewResidents(number)}
              />
              <IconButton
                aria-label="Xem chi tiết"
                icon={<MdInfo />}
                size="sm"
                colorScheme="green"
                onClick={() => handleViewApartment(number)}
              />
              <IconButton
                aria-label="Xem hóa đơn"
                icon={<MdReceipt />}
                size="sm"
                colorScheme="red"
                onClick={() => handleViewBill(number)}
              />
            </HStack>
          </Box>
        ))}
      </VStack>
            <UserListModal
              isOpen={isUserListOpen}
              onClose={() => setUserListOpen(false)}
              users={residents}
            />
            <BillListModal
              isOpen={isBillsListOpen}
              onClose={() => setBillsListOpen(false)}
              users={bills}
            />
            <AppartmentModal
              isOpen={isApartmentOpen}
              onClose={() => setApartmentOpen(false)}
              userData={details?.apartmentNumber ? details : { apartmentNumber: '', roomNumber: '', floor: '', area: '', dateCreated: '' }}
            />
    </Card>
  );
};

export default ApartmentList;
