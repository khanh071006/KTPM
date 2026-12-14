import {
  Alert,
  AlertIcon,
  Box,
  Button,
  FormControl,
  FormErrorMessage,
  FormHelperText,
  FormLabel,
  Input,
  SimpleGrid,
  Stack,
  Text,
} from '@chakra-ui/react';
import { useEffect, useState } from 'react';
import Card from 'components/card/Card';
import { getFeeConfig, updateFeeConfig } from '../../../services/feesApi';

const fields = [
  { name: 'serviceFeePerM2', label: 'Phí dịch vụ', min: 'serviceFeeMin', max: 'serviceFeeMax' },
  { name: 'managementFeePerM2', label: 'Phí quản lý', min: 'managementFeeMin' },
];
const money = new Intl.NumberFormat('vi-VN');

function parsePrice(value) {
  const text = value.trim();
  if (!/^(?:\d+|\d{1,3}(?:\.\d{3})+)$/.test(text)) return NaN;
  return Number(text.replaceAll('.', ''));
}

export default function FeeConfig() {
  const [config, setConfig] = useState(null);
  const [draft, setDraft] = useState({});
  const [fieldErrors, setFieldErrors] = useState({});
  const [loadError, setLoadError] = useState('');
  const [saveError, setSaveError] = useState('');
  const [saved, setSaved] = useState(false);
  const [isSaving, setIsSaving] = useState(false);
  const [loadAttempt, setLoadAttempt] = useState(0);

  useEffect(() => {
    let ignore = false;
    getFeeConfig()
      .then((data) => {
        if (!ignore) setConfig(data);
      })
      .catch((error) => {
        if (!ignore) {
          setLoadError(error.response?.data?.message || 'Không tải được cấu hình đơn giá. Vui lòng thử lại.');
        }
      });
    return () => { ignore = true; };
  }, [loadAttempt]);

  function updateField(name, value) {
    setDraft((previous) => ({ ...previous, [name]: value }));
    setFieldErrors((previous) => ({ ...previous, [name]: undefined }));
    setSaveError('');
    setSaved(false);
  }

  async function handleSave(event) {
    event.preventDefault();
    if (!config || isSaving) return;

    const values = {};
    const errors = {};
    for (const field of fields) {
      const raw = draft[field.name] ?? String(config[field.name] ?? '');
      const price = parsePrice(raw);
      const min = config[field.min];
      if (!raw.trim()) {
        errors[field.name] = 'Vui lòng nhập đơn giá.';
      } else if (!Number.isSafeInteger(price)) {
        errors[field.name] = 'Nhập số nguyên hợp lệ, ví dụ 2500 hoặc 2.500.';
      } else if (field.max && (price < min || price > config[field.max])) {
        errors[field.name] = `Đơn giá phải từ ${money.format(min)} đến ${money.format(config[field.max])} đồng/m²/tháng.`;
      } else if (price < min) {
        errors[field.name] = `Đơn giá phải từ ${money.format(min)} đồng/m² trở lên.`;
      } else {
        values[field.name] = price;
      }
    }

    setFieldErrors(errors);
    setSaveError('');
    setSaved(false);
    if (Object.keys(errors).length) return;

    setIsSaving(true);
    try {
      const latest = await updateFeeConfig(values);
      setConfig(latest);
      setDraft({});
      setSaved(true);
    } catch (error) {
      const data = error.response?.data;
      setFieldErrors(data?.errors ?? {});
      setSaveError(data?.message || 'Không lưu được đơn giá. Vui lòng thử lại.');
    } finally {
      setIsSaving(false);
    }
  }

  return (
    <Box as="section" className="bluemoon-workspace" pt={{ base: '130px', md: '80px' }}>
      <Card className="bluemoon-panel" maxW="860px" p={{ base: 4, md: 6 }} gap={4}>
        <Box as="h2" className="bluemoon-title">Mức phí dịch vụ và quản lý</Box>
        {loadError ? (
          <Stack align="start" spacing={4}>
            <Alert status="error" borderRadius="md"><AlertIcon />{loadError}</Alert>
            <Button onClick={() => {
              setLoadError('');
              setLoadAttempt((count) => count + 1);
            }}>
              Thử lại
            </Button>
          </Stack>
        ) : !config ? (
          <Text role="status">Đang tải cấu hình đơn giá…</Text>
        ) : (
          <Stack as="form" spacing={5} onSubmit={handleSave}>
            <SimpleGrid className="bluemoon-controls" columns={{ base: 1, md: 2 }} spacing={5}>
              {fields.map((field) => (
                <FormControl
                  key={field.name}
                  id={field.name}
                  isInvalid={Boolean(fieldErrors[field.name])}
                  isDisabled={isSaving}
                >
                  <FormLabel>{field.label}</FormLabel>
                  <Input
                    inputMode="numeric"
                    value={draft[field.name] ?? String(config[field.name] ?? '')}
                    onChange={(event) => updateField(field.name, event.target.value)}
                  />
                  <FormHelperText>
                    {field.max
                      ? `Từ ${money.format(config[field.min])} đến ${money.format(config[field.max])} đồng/m²/tháng`
                      : `Tối thiểu ${money.format(config[field.min])} đồng/m²`}
                  </FormHelperText>
                  <FormErrorMessage>{fieldErrors[field.name]}</FormErrorMessage>
                </FormControl>
              ))}
            </SimpleGrid>
            {saveError && <Alert status="error" borderRadius="md"><AlertIcon />{saveError}</Alert>}
            {saved && <Alert status="success" borderRadius="md"><AlertIcon />Đã lưu cấu hình đơn giá.</Alert>}
            <Button className="bluemoon-primary" type="submit" colorScheme="blue" alignSelf="flex-start" isLoading={isSaving} loadingText="Đang lưu">
              Lưu đơn giá
            </Button>
          </Stack>
        )}
      </Card>
    </Box>
  );
}
