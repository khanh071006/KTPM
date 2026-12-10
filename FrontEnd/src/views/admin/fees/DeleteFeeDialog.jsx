import { useRef, useState } from 'react';
import {
  Alert,
  AlertDialog,
  AlertDialogBody,
  AlertDialogContent,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogOverlay,
  AlertIcon,
  Button,
} from '@chakra-ui/react';
import { deleteFee } from '../../../services/feesApi';

export default function DeleteFeeDialog({ fee, onClose, onDeleted }) {
  const cancelRef = useRef(null);
  const [isDeleting, setDeleting] = useState(false);
  const [error, setError] = useState('');

  async function handleDelete() {
    if (isDeleting) return;

    setError('');
    setDeleting(true);
    try {
      await deleteFee(fee.id);
      onDeleted(fee.id);
    } catch (requestError) {
      const message = requestError.response?.data?.message;
      setError(message || 'Không xóa được khoản thu. Vui lòng thử lại.');
    } finally {
      setDeleting(false);
    }
  }

  return (
    <AlertDialog
      isOpen
      onClose={onClose}
      leastDestructiveRef={cancelRef}
      closeOnEsc={!isDeleting}
      closeOnOverlayClick={!isDeleting}
      isCentered
    >
      <AlertDialogOverlay>
        <AlertDialogContent>
          <AlertDialogHeader>Xóa khoản thu</AlertDialogHeader>
          <AlertDialogBody>
            Bạn có muốn xóa khoản thu <strong>{fee.name}</strong>? Thao tác này không thể hoàn tác.
            {error && (
              <Alert status="error" mt={3}>
                <AlertIcon />
                {error}
              </Alert>
            )}
          </AlertDialogBody>
          <AlertDialogFooter gap={3}>
            <Button ref={cancelRef} onClick={onClose} isDisabled={isDeleting}>Hủy</Button>
            <Button colorScheme="red" onClick={handleDelete} isLoading={isDeleting}>Xóa khoản thu</Button>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialogOverlay>
    </AlertDialog>
  );
}
