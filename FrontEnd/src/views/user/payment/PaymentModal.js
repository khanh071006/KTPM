import {
  Modal,
  ModalOverlay,
  ModalContent,
  ModalHeader,
  ModalBody,
  ModalFooter,
  ModalCloseButton,
  Button,
  Flex,
  Text,
  useColorModeValue,
} from '@chakra-ui/react';

const PaymentModal = ({ isOpen, onClose }) => {
  const textColor = useColorModeValue('secondaryGray.900', 'white');

  return (
    <Modal isOpen={isOpen} onClose={onClose} size="lg">
      <ModalOverlay />
      <ModalContent>
        <ModalHeader>
          <Text fontSize="lg" fontWeight="700" color={textColor}>
            Thanh toán
          </Text>
        </ModalHeader>
        <ModalCloseButton aria-label="Đóng" />
        <ModalBody>
          <Flex direction="column" justify="center" gap="12px" minH="150px">
            <Text fontSize="md" fontWeight="500" color={textColor}>
              BlueMoon chưa hỗ trợ thanh toán trực tuyến.
            </Text>
            <Text fontSize="md" color={textColor}>
              Hộ gia đình vui lòng nộp tiền tại văn phòng Ban quản trị. Hóa đơn sẽ chuyển sang
              "Đã thanh toán" ngay khi Ban quản trị ghi nhận khoản nộp.
            </Text>
          </Flex>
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
            onClick={onClose}
          >
            Đóng
          </Button>
        </ModalFooter>
      </ModalContent>
    </Modal>
  );
};

export default PaymentModal;
