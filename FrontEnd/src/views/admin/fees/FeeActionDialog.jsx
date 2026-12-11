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
import { deactivateFee, deleteFee } from '../../../services/feesApi';

const actions = {
  delete: {
    title: 'Xóa khoản thu',
    verb: 'xóa',
    buttonLabel: 'Xóa khoản thu',
    color: 'red',
    detail: 'Thao tác này không thể hoàn tác.',
    run: deleteFee,
  },
  deactivate: {
    title: 'Ngừng áp dụng khoản thu',
    verb: 'ngừng áp dụng',
    buttonLabel: 'Ngừng áp dụng',
    color: 'orange',
    detail: 'Các hóa đơn và phiếu thu đã có vẫn được giữ.',
    run: deactivateFee,
  },
};

export default function FeeActionDialog({ fee, type, onClose, onCompleted }) {
  const action = actions[type];
  const cancelRef = useRef(null);
  const [isSaving, setSaving] = useState(false);
  const [error, setError] = useState('');

  async function handleConfirm() {
    if (isSaving) return;

    setError('');
    setSaving(true);
    try {
      await action.run(fee.id);
      onCompleted();
    } catch (requestError) {
      const data = requestError.response?.data;
      const messages = Object.values(data?.errors ?? {});
      setError(messages.join(' · ') || data?.message || 'Không thể ' + action.verb + ' khoản thu. Vui lòng thử lại.');
    } finally {
      setSaving(false);
    }
  }

  return (
    <AlertDialog
      isOpen
      onClose={onClose}
      leastDestructiveRef={cancelRef}
      closeOnEsc={!isSaving}
      closeOnOverlayClick={!isSaving}
      isCentered
    >
      <AlertDialogOverlay>
        <AlertDialogContent>
          <AlertDialogHeader>{action.title}</AlertDialogHeader>
          <AlertDialogBody>
            Bạn có muốn {action.verb} khoản thu <strong>{fee.name}</strong>? {action.detail}
            {error && (
              <Alert status="error" mt={3}>
                <AlertIcon />
                {error}
              </Alert>
            )}
          </AlertDialogBody>
          <AlertDialogFooter gap={3}>
            <Button ref={cancelRef} onClick={onClose} isDisabled={isSaving}>Hủy</Button>
            <Button colorScheme={action.color} onClick={handleConfirm} isLoading={isSaving}>{action.buttonLabel}</Button>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialogOverlay>
    </AlertDialog>
  );
}
