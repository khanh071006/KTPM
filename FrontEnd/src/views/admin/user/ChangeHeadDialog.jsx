import { useEffect, useRef, useState } from 'react';
import {
  Alert, AlertIcon, Button, FormControl, FormErrorMessage, FormLabel, Modal,
  ModalBody, ModalCloseButton, ModalContent, ModalFooter, ModalHeader,
  ModalOverlay, Select, Stack, Text,
} from '@chakra-ui/react';
import { changeHouseholdHead, getHousehold } from 'services/householdsApi';
import { listPaymentApartments } from 'services/paymentsApi';

const relationships = ['Vợ', 'Chồng', 'Con', 'Bố', 'Mẹ', 'Khác'];

export default function ChangeHeadDialog({ onClose, onSaved }) {
  const [apartments, setApartments] = useState(null);
  const [apartmentsFailed, setApartmentsFailed] = useState(false);
  const [apartmentAttempt, setApartmentAttempt] = useState(0);
  const [number, setNumber] = useState('');
  const [household, setHousehold] = useState(null);
  const [householdError, setHouseholdError] = useState('');
  const [householdAttempt, setHouseholdAttempt] = useState(0);
  const [newHeadId, setNewHeadId] = useState('');
  const [relation, setRelation] = useState('');
  const [error, setError] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});
  const [saving, setSaving] = useState(false);
  const saveLock = useRef(false);

  useEffect(() => {
    let active = true;
    listPaymentApartments()
      .then((data) => { if (active) setApartments(data); })
      .catch(() => { if (active) setApartmentsFailed(true); });
    return () => { active = false; };
  }, [apartmentAttempt]);

  useEffect(() => {
    if (!number) return;
    const controller = new AbortController();
    getHousehold(number, controller.signal)
      .then((data) => { if (!controller.signal.aborted) setHousehold(data); })
      .catch((error) => {
        if (!controller.signal.aborted) {
          setHouseholdError(error.response?.data?.message || 'Không tải được thành viên căn hộ.');
        }
      });
    return () => controller.abort();
  }, [number, householdAttempt]);

  const members = household?.members ?? [];
  const oldHeadNames = members.filter((member) => member.householdHead || member.id === household?.headId)
    .map((member) => member.fullName);
  const candidates = members.filter((member) => !member.householdHead && member.id !== household?.headId);
  const selected = candidates.find((member) => String(member.id) === newHeadId);
  const needsRelationship = oldHeadNames.length > 0;

  function clearErrors() {
    setError('');
    setFieldErrors({});
  }

  function chooseApartment(event) {
    setNumber(event.target.value);
    setHousehold(null);
    setHouseholdError('');
    setNewHeadId('');
    setRelation('');
    clearErrors();
  }

  async function submit(event) {
    event.preventDefault();
    if (saveLock.current || !selected || (needsRelationship && !relation)) return;
    saveLock.current = true;
    setSaving(true);
    clearErrors();
    try {
      const updated = await changeHouseholdHead(household.apartmentNumber, {
        newHeadId: selected.id,
        oldHeadRelationship: needsRelationship ? relation : null,
      });
      onSaved(updated);
    } catch (error) {
      setError(error.response?.data?.message || 'Không đổi được chủ hộ. Vui lòng thử lại.');
      setFieldErrors(error.response?.data?.errors || {});
    } finally {
      saveLock.current = false;
      setSaving(false);
    }
  }

  return (
    <Modal isOpen onClose={onClose} size="lg" scrollBehavior="inside"
      closeOnEsc={!saving} closeOnOverlayClick={!saving}>
      <ModalOverlay />
      <ModalContent as="form" onSubmit={submit}>
        <ModalHeader>Đổi chủ hộ</ModalHeader>
        <ModalCloseButton aria-label="Đóng" isDisabled={saving} />
        <ModalBody>
          <Stack spacing={4} as="fieldset" disabled={saving}>
            {error && <Alert status="error" borderRadius="md"><AlertIcon />{error}</Alert>}
            {apartmentsFailed && (
              <Alert status="error" gap={2} flexWrap="wrap">
                <AlertIcon />Không tải được danh sách căn hộ.
                <Button type="button" size="sm" onClick={() => {
                  setApartmentsFailed(false);
                  setApartmentAttempt((value) => value + 1);
                }}>Thử lại</Button>
              </Alert>
            )}
            <FormControl isRequired isDisabled={!apartments?.length}>
              <FormLabel>Căn hộ</FormLabel>
              <Select value={number} onChange={chooseApartment}
                placeholder={apartmentsFailed ? 'Chưa tải được căn hộ' : !apartments ? 'Đang tải căn hộ…'
                  : !apartments.length ? 'Chưa có căn hộ' : 'Chọn căn hộ'}>
                {apartments?.map(({ apartmentNumber }) => (
                  <option key={apartmentNumber} value={apartmentNumber}>{apartmentNumber}</option>
                ))}
              </Select>
            </FormControl>
            {number && !household && !householdError && <Text role="status">Đang tải thành viên…</Text>}
            {householdError && (
              <Alert status="error" gap={2} flexWrap="wrap">
                <AlertIcon />{householdError}
                <Button type="button" size="sm" onClick={() => {
                  setHouseholdError('');
                  setHouseholdAttempt((value) => value + 1);
                }}>Tải lại thành viên</Button>
              </Alert>
            )}
            {household && (
              <>
                <Text fontSize="sm"><strong>Chủ hộ hiện tại</strong> {oldHeadNames.join(', ') || 'Chưa có chủ hộ'}</Text>
                {candidates.length ? (
                  <FormControl isRequired isInvalid={Boolean(fieldErrors.newHeadId)}>
                    <FormLabel>Chủ hộ mới</FormLabel>
                    <Select value={newHeadId} placeholder="Chọn thành viên" onChange={(event) => {
                      setNewHeadId(event.target.value);
                      clearErrors();
                    }}>
                      {candidates.map((member) => (
                        <option key={member.id} value={member.id}>
                          {member.fullName}{member.dateOfBirth ? ' · ' + member.dateOfBirth.split('-').reverse().join('/') : ''}
                        </option>
                      ))}
                    </Select>
                    <FormErrorMessage>{fieldErrors.newHeadId}</FormErrorMessage>
                  </FormControl>
                ) : <Text fontSize="sm">Căn hộ này không có thành viên phù hợp để chọn.</Text>}
                {needsRelationship && candidates.length > 0 && (
                  <FormControl isRequired isInvalid={Boolean(fieldErrors.oldHeadRelationship)}>
                    <FormLabel>Quan hệ của chủ hộ cũ với chủ hộ mới</FormLabel>
                    <Select value={relation} placeholder="Chọn quan hệ" onChange={(event) => {
                      setRelation(event.target.value);
                      clearErrors();
                    }}>
                      {relationships.map((item) => <option key={item} value={item}>{item}</option>)}
                    </Select>
                    <FormErrorMessage>{fieldErrors.oldHeadRelationship}</FormErrorMessage>
                  </FormControl>
                )}
                {selected && (!needsRelationship || relation) && (
                  <Alert status="info" borderRadius="md">
                    <AlertIcon />
                    <Text fontSize="sm">
                      {selected.fullName} sẽ là chủ hộ mới.
                      {needsRelationship && ' Quan hệ mới của ' + oldHeadNames.join(', ') + ' là ' + relation + '.'}
                    </Text>
                  </Alert>
                )}
              </>
            )}
          </Stack>
        </ModalBody>
        <ModalFooter gap={3}>
          <Button type="button" variant="ghost" isDisabled={saving} onClick={onClose}>Hủy</Button>
          <Button type="submit" colorScheme="blue" isLoading={saving}
            isDisabled={!selected || (needsRelationship && !relation)}>Xác nhận đổi chủ hộ</Button>
        </ModalFooter>
      </ModalContent>
    </Modal>
  );
}
