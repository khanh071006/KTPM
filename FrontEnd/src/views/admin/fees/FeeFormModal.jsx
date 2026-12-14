import { useState } from 'react';
import {
  Alert,
  AlertIcon,
  Button,
  FormControl,
  FormErrorMessage,
  FormHelperText,
  FormLabel,
  Input,
  Modal,
  ModalBody,
  ModalCloseButton,
  ModalContent,
  ModalFooter,
  ModalHeader,
  ModalOverlay,
  Select,
  SimpleGrid,
  Stack,
  Textarea,
} from '@chakra-ui/react';
import { createFee, updateFee } from '../../../services/feesApi';

const initialValues = {
  name: '',
  feeType: '',
  calculationMethod: '',
  unitPrice: '',
  cycle: '',
  dueDayOfMonth: '',
  startDate: '',
  endDate: '',
  description: '',
};

// Khoản thu hệ thống tính tiền ở màn riêng: backend chỉ cho sửa tên, mô tả, hạn nộp, ngày áp dụng,
// còn loại, cách tính, kỳ thu giữ nguyên và đơn giá phải để trống.
const ownScreenFeeNotes = {
  PARKING: 'Số tiền tính theo số xe của từng căn ở màn Quản lý phương tiện.',
  ELECTRICITY: 'Số tiền nhập theo từng căn ở màn Thu hộ điện, nước, internet.',
  WATER: 'Số tiền nhập theo từng căn ở màn Thu hộ điện, nước, internet.',
  INTERNET: 'Số tiền nhập theo từng căn ở màn Thu hộ điện, nước, internet.',
};

const validationMessages = {
  name: 'Tên khoản thu không được để trống.',
  feeType: 'Vui lòng chọn loại khoản thu.',
  calculationMethod: 'Vui lòng chọn cách tính.',
  unitPrice: 'Nhập đơn giá là số nguyên lớn hơn 0.',
  cycle: 'Vui lòng chọn kỳ thu.',
  dueDayOfMonth: 'Nhập ngày hạn nộp từ 1 đến 28.',
  startDate: 'Ngày bắt đầu không hợp lệ.',
  endDate: 'Hạn nộp / ngày kết thúc không hợp lệ.',
  description: 'Mô tả tối đa 1.000 ký tự.',
};

export default function FeeFormModal({ fee, onClose, onSaved }) {
  const isEditing = fee != null;
  const [values, setValues] = useState(() =>
    Object.fromEntries(Object.keys(initialValues).map((field) => [field, fee?.[field] ?? initialValues[field]])),
  );
  const [error, setError] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});
  const [isSubmitting, setSubmitting] = useState(false);
  const mandatory = values.feeType === 'MANDATORY';
  const monthly = values.cycle === 'MONTHLY';
  const ownScreenNote = ownScreenFeeNotes[fee?.systemFee];
  const requiresPrice = !ownScreenNote && values.calculationMethod && values.calculationMethod !== 'FREE_AMOUNT';

  function updateField(event) {
    const { name, value } = event.target;
    setError('');
    setFieldErrors((previous) => ({ ...previous, [name]: undefined }));
    setValues((previous) => ({
      ...previous,
      [name]: value,
      ...(name === 'feeType' && value === 'MANDATORY' && previous.calculationMethod === 'FREE_AMOUNT'
        ? { calculationMethod: '' }
        : {}),
    }));
  }

  async function handleSubmit(event) {
    event.preventDefault();
    if (isSubmitting) return;

    setError('');
    setFieldErrors({});
    const form = event.currentTarget;
    const name = values.name.trim();
    const invalid = !name
      ? form.elements.namedItem('name')
      : form.querySelector('input:invalid, select:invalid, textarea:invalid');
    if (invalid) {
      let message = validationMessages[invalid.name];
      if (invalid.name === 'endDate') {
        if (invalid.validity.rangeUnderflow) {
          message = 'Hạn nộp / ngày kết thúc phải sau hoặc trùng ngày bắt đầu.';
        } else if (invalid.validity.valueMissing && !invalid.validity.badInput) {
          message = 'Vui lòng nhập hạn nộp.';
        }
      }
      setFieldErrors({ [invalid.name]: message });
      invalid.focus();
      return;
    }

    setSubmitting(true);
    try {
      const payload = {
        name,
        feeType: values.feeType,
        calculationMethod: values.calculationMethod,
        unitPrice: requiresPrice ? Number(values.unitPrice) : null,
        cycle: values.cycle,
        dueDayOfMonth: monthly && values.dueDayOfMonth ? Number(values.dueDayOfMonth) : null,
        startDate: values.startDate || null,
        endDate: values.endDate || null,
        description: values.description.trim() || null,
      };
      const savedFee = isEditing ? await updateFee(fee.id, payload) : await createFee(payload);
      onSaved(savedFee);
    } catch (requestError) {
      const data = requestError.response?.data;
      const errors = data?.errors ?? {};
      setFieldErrors(errors);
      if (Object.keys(errors).length === 0) {
        setError(data?.message || 'Không lưu được khoản thu. Vui lòng thử lại.');
      }
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <Modal
      isOpen
      onClose={onClose}
      closeOnEsc={!isSubmitting}
      closeOnOverlayClick={!isSubmitting}
      scrollBehavior="inside"
      size="xl"
    >
      <ModalOverlay />
      <ModalContent as="form" noValidate onSubmit={handleSubmit}>
        <ModalHeader>{isEditing ? 'Sửa khoản thu' : 'Thêm khoản thu'}</ModalHeader>
        <ModalCloseButton aria-label="Đóng form" isDisabled={isSubmitting} />
        <ModalBody>
          <Stack spacing={4} as="fieldset" disabled={isSubmitting}>
            {error && (
              <Alert status="error">
                <AlertIcon />
                {error}
              </Alert>
            )}
            {ownScreenNote && (
              <Alert status="info">
                <AlertIcon />
                {ownScreenNote} Ở đây chỉ sửa được tên, mô tả, hạn nộp và ngày áp dụng.
              </Alert>
            )}
            <FormControl isRequired isInvalid={Boolean(fieldErrors.name)}>
              <FormLabel>Tên khoản thu</FormLabel>
              <Input name="name" value={values.name} onChange={updateField} maxLength={255} />
              <FormErrorMessage role="alert">{fieldErrors.name}</FormErrorMessage>
            </FormControl>
            <SimpleGrid columns={{ base: 1, sm: 2 }} spacing={4}>
              <FormControl isRequired isInvalid={Boolean(fieldErrors.feeType)}>
                <FormLabel>Loại khoản thu</FormLabel>
                <Select name="feeType" value={values.feeType} onChange={updateField} placeholder="Chọn loại" isDisabled={Boolean(ownScreenNote)}>
                  <option value="MANDATORY">Bắt buộc</option>
                  <option value="VOLUNTARY" disabled={Boolean(fee?.systemFee)}>Tự nguyện</option>
                </Select>
                <FormErrorMessage role="alert">{fieldErrors.feeType}</FormErrorMessage>
              </FormControl>
              <FormControl isRequired isInvalid={Boolean(fieldErrors.calculationMethod)}>
                <FormLabel>Cách tính</FormLabel>
                <Select name="calculationMethod" value={values.calculationMethod} onChange={updateField} placeholder="Chọn cách tính" isDisabled={Boolean(ownScreenNote)}>
                  <option value="PER_M2">Theo diện tích (m²)</option>
                  <option value="FIXED">Cố định mỗi hộ</option>
                  <option value="FREE_AMOUNT" disabled={mandatory}>Hộ tự nhập số tiền</option>
                </Select>
                <FormErrorMessage role="alert">{fieldErrors.calculationMethod}</FormErrorMessage>
              </FormControl>
              {requiresPrice && (
                <FormControl isRequired isInvalid={Boolean(fieldErrors.unitPrice)}>
                  <FormLabel>Đơn giá ({values.calculationMethod === 'PER_M2' ? 'đ/m²' : 'đ'})</FormLabel>
                  <Input name="unitPrice" type="number" min={1} max={Number.MAX_SAFE_INTEGER} step={1} value={values.unitPrice} onChange={updateField} />
                  <FormErrorMessage role="alert">{fieldErrors.unitPrice}</FormErrorMessage>
                </FormControl>
              )}
              <FormControl isRequired isInvalid={Boolean(fieldErrors.cycle)}>
                <FormLabel>Kỳ thu</FormLabel>
                <Select name="cycle" value={values.cycle} onChange={updateField} placeholder="Chọn kỳ thu" isDisabled={Boolean(ownScreenNote)}>
                  <option value="MONTHLY">Hằng tháng</option>
                  <option value="ONE_TIME">Một lần</option>
                </Select>
                <FormErrorMessage role="alert">{fieldErrors.cycle}</FormErrorMessage>
              </FormControl>
              {monthly && (
                <FormControl isRequired={mandatory} isInvalid={Boolean(fieldErrors.dueDayOfMonth)}>
                  <FormLabel>Ngày hạn nộp hằng tháng</FormLabel>
                  <Input name="dueDayOfMonth" type="number" min={1} max={28} step={1} value={values.dueDayOfMonth} onChange={updateField} />
                  <FormHelperText>Nhập ngày từ 1 đến 28.</FormHelperText>
                  <FormErrorMessage role="alert">{fieldErrors.dueDayOfMonth}</FormErrorMessage>
                </FormControl>
              )}
              <FormControl isInvalid={Boolean(fieldErrors.startDate)}>
                <FormLabel>Ngày bắt đầu</FormLabel>
                <Input name="startDate" type="date" value={values.startDate} onChange={updateField} />
                <FormErrorMessage role="alert">{fieldErrors.startDate}</FormErrorMessage>
              </FormControl>
              <FormControl isRequired={mandatory && values.cycle === 'ONE_TIME'} isInvalid={Boolean(fieldErrors.endDate)}>
                <FormLabel>{values.cycle === 'ONE_TIME' ? 'Hạn nộp' : 'Ngày kết thúc'}</FormLabel>
                <Input name="endDate" type="date" min={values.startDate || undefined} value={values.endDate} onChange={updateField} />
                <FormErrorMessage role="alert">{fieldErrors.endDate}</FormErrorMessage>
              </FormControl>
            </SimpleGrid>
            <FormControl isInvalid={Boolean(fieldErrors.description)}>
              <FormLabel>Mô tả</FormLabel>
              <Textarea name="description" value={values.description} onChange={updateField} maxLength={1000} />
              <FormErrorMessage role="alert">{fieldErrors.description}</FormErrorMessage>
            </FormControl>
          </Stack>
        </ModalBody>
        <ModalFooter gap={3}>
          <Button type="button" variant="ghost" onClick={onClose} isDisabled={isSubmitting}>Hủy</Button>
          <Button type="submit" colorScheme="blue" isLoading={isSubmitting}>Lưu khoản thu</Button>
        </ModalFooter>
      </ModalContent>
    </Modal>
  );
}
