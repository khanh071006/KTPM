import { useEffect, useRef, useState } from 'react';
import {
  Alert, AlertIcon, Button, FormControl, FormErrorMessage, FormLabel, Input,
  Modal, ModalBody, ModalCloseButton, ModalContent, ModalFooter, ModalHeader,
  ModalOverlay, Select, SimpleGrid, Stack, Text, Textarea,
} from '@chakra-ui/react';
import { createFee } from 'services/feesApi';
import { listPaymentApartments } from 'services/paymentsApi';
import { recordContribution } from 'services/contributionsApi';

export function contributionToday() {
  return new Date().toLocaleDateString('sv-SE');
}

function Field({ label, error, required = true, children }) {
  return (
    <FormControl isRequired={required} isInvalid={Boolean(error)}>
      <FormLabel>{label}</FormLabel>
      {children}
      <FormErrorMessage>{error}</FormErrorMessage>
    </FormControl>
  );
}

function ContributionDialog({ title, saveLabel, initialValues, validate, save, onClose, onSaved, disabled, children }) {
  const [values, setValues] = useState(initialValues);
  const [fieldErrors, setFieldErrors] = useState({});
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);
  const submitting = useRef(false);

  function change(event) {
    const { name, value } = event.target;
    setValues((current) => ({ ...current, [name]: value }));
    setFieldErrors((current) => ({ ...current, [name]: undefined }));
    setError('');
  }

  async function submit(event) {
    event.preventDefault();
    if (submitting.current || disabled) return;

    setError('');
    const errors = validate(values);
    setFieldErrors(errors);
    const firstError = Object.keys(errors)[0];
    if (firstError) {
      event.currentTarget.elements.namedItem(firstError)?.focus();
      return;
    }

    submitting.current = true;
    setSaving(true);
    try {
      const result = await save(values);
      onSaved(result);
    } catch (requestError) {
      const data = requestError.response?.data;
      const serverErrors = data?.errors ?? {};
      setFieldErrors(serverErrors);
      setError(data?.message || 'Không thể lưu. Vui lòng thử lại.');
    } finally {
      submitting.current = false;
      setSaving(false);
    }
  }

  return (
    <Modal
      isOpen
      onClose={onClose}
      size="xl"
      scrollBehavior="inside"
      closeOnEsc={!saving}
      closeOnOverlayClick={!saving}
    >
      <ModalOverlay />
      <ModalContent as="form" noValidate onSubmit={submit}>
        <ModalHeader>{title}</ModalHeader>
        <ModalCloseButton aria-label="Đóng" isDisabled={saving} />
        <ModalBody>
          <Stack as="fieldset" disabled={saving} spacing={4}>
            {error && <Alert status="error" borderRadius="md"><AlertIcon />{error}</Alert>}
            {children(values, fieldErrors, change)}
          </Stack>
        </ModalBody>
        <ModalFooter gap={3}>
          <Button variant="ghost" isDisabled={saving} onClick={onClose}>Hủy</Button>
          <Button type="submit" colorScheme="blue" isLoading={saving} isDisabled={disabled}>
            {saveLabel}
          </Button>
        </ModalFooter>
      </ModalContent>
    </Modal>
  );
}

function validateCampaign({ name, startDate, endDate, description }) {
  const errors = {};
  if (!name.trim()) errors.name = 'Vui lòng nhập tên quỹ.';
  else if (name.trim().length > 255) errors.name = 'Tên quỹ tối đa 255 ký tự.';
  if (!startDate) errors.startDate = 'Vui lòng chọn ngày bắt đầu.';
  if (!endDate) errors.endDate = 'Vui lòng chọn ngày kết thúc.';
  else if (startDate && endDate < startDate) errors.endDate = 'Ngày kết thúc phải từ ngày bắt đầu trở đi.';
  else if (endDate < contributionToday()) errors.endDate = 'Ngày kết thúc không được trước hôm nay.';
  if (description.length > 1000) errors.description = 'Mô tả tối đa 1.000 ký tự.';
  return errors;
}

function saveCampaign({ name, startDate, endDate, description }) {
  return createFee({
    name: name.trim(),
    startDate,
    endDate,
    description: description.trim() || null,
    feeType: 'VOLUNTARY',
    calculationMethod: 'FREE_AMOUNT',
    cycle: 'ONE_TIME',
  });
}

export function CreateCampaignDialog({ onClose, onSaved }) {
  const today = contributionToday();

  return (
    <ContributionDialog
      title="Tạo đợt đóng góp"
      saveLabel="Tạo đợt"
      initialValues={{ name: '', startDate: today, endDate: '', description: '' }}
      validate={validateCampaign}
      save={saveCampaign}
      onClose={onClose}
      onSaved={onSaved}
    >
      {(values, errors, change) => (
        <>
          <Field label="Tên quỹ" error={errors.name}>
            <Input name="name" value={values.name} maxLength={255} onChange={change} />
          </Field>
          <SimpleGrid columns={{ base: 1, sm: 2 }} spacing={3}>
            <Field label="Ngày bắt đầu" error={errors.startDate}>
              <Input type="date" name="startDate" value={values.startDate} onChange={change} />
            </Field>
            <Field label="Ngày kết thúc" error={errors.endDate}>
              <Input type="date" name="endDate" min={values.startDate > today ? values.startDate : today}
                value={values.endDate} onChange={change} />
            </Field>
          </SimpleGrid>
          <Field label="Mô tả" error={errors.description} required={false}>
            <Textarea name="description" value={values.description} maxLength={1000} onChange={change} />
          </Field>
        </>
      )}
    </ContributionDialog>
  );
}

export function RecordContributionDialog({ campaign, onClose, onSaved }) {
  const [apartments, setApartments] = useState(null);
  const [apartmentsError, setApartmentsError] = useState(false);
  const [revision, setRevision] = useState(0);
  const today = contributionToday();
  const lastDate = campaign.endDate && campaign.endDate < today ? campaign.endDate : today;

  useEffect(() => {
    let cancelled = false;
    listPaymentApartments()
      .then((data) => {
        if (!cancelled) setApartments(data.filter((apartment) => apartment.status !== 'VACANT'));
      })
      .catch(() => {
        if (!cancelled) setApartmentsError(true);
      });
    return () => { cancelled = true; };
  }, [revision]);

  function validate({ apartmentNumber, payerName, amount, paidDate, note }) {
    const errors = {};
    if (!apartments.some((apartment) => apartment.apartmentNumber === apartmentNumber)) {
      errors.apartmentNumber = 'Vui lòng chọn căn hộ.';
    }
    if (!payerName.trim()) errors.payerName = 'Vui lòng nhập tên người góp.';
    else if (payerName.trim().length > 255) errors.payerName = 'Tên người góp tối đa 255 ký tự.';
    if (!Number.isFinite(Number(amount)) || Number(amount) <= 0) errors.amount = 'Số tiền phải lớn hơn 0.';
    if (!paidDate) errors.paidDate = 'Vui lòng chọn ngày góp.';
    else if (paidDate > contributionToday()) errors.paidDate = 'Ngày góp không được sau hôm nay.';
    else if ((campaign.startDate && paidDate < campaign.startDate) || (campaign.endDate && paidDate > campaign.endDate)) {
      errors.paidDate = 'Ngày góp phải nằm trong thời gian của đợt.';
    }
    if (note.length > 500) errors.note = 'Ghi chú tối đa 500 ký tự.';
    return errors;
  }

  function save({ apartmentNumber, payerName, amount, paidDate, note }) {
    return recordContribution({
      feeId: campaign.feeId,
      apartmentNumber,
      payerName: payerName.trim(),
      amount: Number(amount),
      paidDate,
      note: note.trim() || null,
    });
  }

  return (
    <ContributionDialog
      title="Ghi nhận đóng góp"
      saveLabel="Ghi nhận"
      initialValues={{ apartmentNumber: '', payerName: '', amount: '', paidDate: lastDate, note: '' }}
      validate={validate}
      save={save}
      onClose={onClose}
      onSaved={onSaved}
      disabled={!apartments?.length}
    >
      {(values, errors, change) => (
        <>
          <Text fontWeight="semibold">{campaign.name}</Text>
          {apartmentsError && (
            <Alert status="error" borderRadius="md" gap={2} flexWrap="wrap">
              <AlertIcon />Không tải được danh sách căn hộ.
              <Button size="sm" variant="outline" onClick={() => {
                setApartmentsError(false);
                setRevision((current) => current + 1);
              }}>Thử lại</Button>
            </Alert>
          )}
          <Field label="Căn hộ" error={errors.apartmentNumber}>
            <Select name="apartmentNumber" value={values.apartmentNumber} onChange={change}
              isDisabled={!apartments?.length}
              placeholder={apartments ? (apartments.length ? 'Chọn căn hộ' : 'Không có căn hộ phù hợp')
                : apartmentsError ? 'Chưa tải được căn hộ' : 'Đang tải căn hộ…'}>
              {apartments?.map(({ apartmentNumber }) => (
                <option key={apartmentNumber} value={apartmentNumber}>{apartmentNumber}</option>
              ))}
            </Select>
          </Field>
          <Field label="Người góp" error={errors.payerName}>
            <Input name="payerName" value={values.payerName} maxLength={255} onChange={change} />
          </Field>
          <SimpleGrid columns={{ base: 1, sm: 2 }} spacing={3}>
            <Field label="Số tiền (₫)" error={errors.amount}>
              <Input type="number" step="any" name="amount" value={values.amount} onChange={change} />
            </Field>
            <Field label="Ngày góp" error={errors.paidDate}>
              <Input type="date" name="paidDate" min={campaign.startDate ?? undefined} max={lastDate}
                value={values.paidDate} onChange={change} />
            </Field>
          </SimpleGrid>
          <Field label="Ghi chú" error={errors.note} required={false}>
            <Textarea name="note" value={values.note} maxLength={500} onChange={change} />
          </Field>
        </>
      )}
    </ContributionDialog>
  );
}
