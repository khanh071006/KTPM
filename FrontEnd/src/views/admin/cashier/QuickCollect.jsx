import { useEffect, useMemo, useState } from 'react';
import {
  Alert, AlertIcon, Box, Button, Checkbox, Divider, FormControl, FormLabel, Heading, HStack, Input,
  Select, SimpleGrid, Spinner, Stack, Table, TableContainer, Tbody, Td, Text, Th, Thead, Tr, useToast,
} from '@chakra-ui/react';
import Card from 'components/card/Card';
import api from 'services/apiConfig';
import { listPaymentApartments } from 'services/paymentsApi';
import { date, money } from 'variables/labels';

// Escape mọi giá trị trước khi ghi vào cửa sổ in (tên người nộp, tên khoản thu do người dùng nhập)
const esc = (v) => String(v ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

/** In phiếu thu vừa thu: mở cửa sổ in chỉ với nội dung phiếu. */
function printReceipt(receipt) {
  const rows = receipt.receipts.map((r) =>
    `<tr><td>${esc(r.id)}</td><td>${esc(r.feeName)}${r.billingPeriod ? ' (' + esc(r.billingPeriod) + ')' : ''}</td>`
    + `<td style="text-align:right">${esc(money(r.amount))}</td></tr>`).join('');
  const w = window.open('', '_blank', 'width=640,height=720');
  if (!w) return;
  w.document.write(`<html><head><title>Phiếu thu</title><style>
    body{font-family:Arial,sans-serif;padding:24px} table{width:100%;border-collapse:collapse}
    td,th{border:1px solid #999;padding:6px} h2{text-align:center;margin:0 0 4px}</style></head><body>
    <h2>PHIẾU THU</h2><p style="text-align:center;margin-top:0">Chung cư BlueMoon · ${new Date().toLocaleString('vi-VN')}</p>
    <p>Căn hộ: <b>${esc(receipt.apartmentNumber)}</b><br/>Người nộp: <b>${esc(receipt.payerName)}</b><br/>Thu ngân: ${esc(receipt.collectedBy)}</p>
    <table><thead><tr><th>Số phiếu</th><th>Khoản thu</th><th>Số tiền</th></tr></thead><tbody>${rows}</tbody>
    <tfoot><tr><th colspan="2" style="text-align:right">Tổng cộng</th><th style="text-align:right">${money(receipt.total)}</th></tr></tfoot></table>
    <p style="margin-top:40px;display:flex;justify-content:space-between"><span>Người nộp</span><span>Thu ngân</span></p>
    </body></html>`);
  w.document.close();
  w.focus();
  w.print();
}

/** Thu tại quầy theo căn: chọn căn, tick các hóa đơn, thu một lần và in phiếu. */
export default function QuickCollect() {
  const toast = useToast();
  const [apartments, setApartments] = useState([]);
  const [apartment, setApartment] = useState('');
  const [bills, setBills] = useState(null);
  const [selected, setSelected] = useState([]);
  const [payer, setPayer] = useState('');
  const [note, setNote] = useState('');
  const [saving, setSaving] = useState(false);
  const [receipt, setReceipt] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    listPaymentApartments().then((list) => setApartments(list.filter((a) => a.status !== 'VACANT')))
      .catch(() => setError('Không tải được danh sách căn hộ.'));
  }, []);

  const loadBills = (number) => {
    setBills(null);
    setSelected([]);
    if (!number) return;
    api.get('/admin/payments/unpaid-bills', { params: { apartmentNumber: number } })
      .then(({ data }) => setBills(data))
      .catch(() => setError('Không tải được hóa đơn của căn này.'));
  };

  const choose = (number) => {
    setApartment(number);
    setReceipt(null);
    setError('');
    loadBills(number);
  };

  const total = useMemo(() => (bills || []).filter((b) => selected.includes(b.billId))
    .reduce((s, b) => s + (b.amount || 0), 0), [bills, selected]);

  const toggle = (id) => setSelected((cur) => (cur.includes(id) ? cur.filter((x) => x !== id) : [...cur, id]));
  const collectible = (bills || []).filter((b) => !b.transferPending);
  const allSelected = collectible.length > 0 && selected.length === collectible.length;

  const collect = async () => {
    setSaving(true);
    setError('');
    try {
      const { data } = await api.post('/admin/cashier/collect', {
        apartmentNumber: apartment, billIds: selected, payerName: payer.trim(), note: note.trim() || null,
      });
      setReceipt(data);
      toast({ title: `Đã thu ${money(data.total)} của căn ${data.apartmentNumber}`, status: 'success', duration: 3000, isClosable: true });
      setNote('');
      loadBills(apartment);
    } catch (e) {
      setError(e.response?.data?.message || 'Không thu được. Vui lòng thử lại.');
    } finally {
      setSaving(false);
    }
  };

  return (
    <Stack spacing={5}>
      {error && <Alert status="error" borderRadius="md"><AlertIcon />{error}</Alert>}
      {receipt && (
        <Alert status="success" borderRadius="md" justifyContent="space-between" flexWrap="wrap" gap={2}>
          <HStack><AlertIcon /><Text>Đã ghi {receipt.receipts.length} phiếu thu, tổng {money(receipt.total)} (căn {receipt.apartmentNumber}).</Text></HStack>
          <Button size="sm" onClick={() => printReceipt(receipt)}>In phiếu thu</Button>
        </Alert>
      )}
      <Card p={5}>
        <SimpleGrid columns={{ base: 1, md: 3 }} spacing={4}>
          <FormControl isRequired>
            <FormLabel>Căn hộ</FormLabel>
            <Select placeholder="Chọn căn hộ" value={apartment} onChange={(e) => choose(e.target.value)}>
              {apartments.map((a) => <option key={a.apartmentNumber} value={a.apartmentNumber}>{a.apartmentNumber}</option>)}
            </Select>
          </FormControl>
          <FormControl isRequired>
            <FormLabel>Người nộp</FormLabel>
            <Input value={payer} maxLength={255} onChange={(e) => setPayer(e.target.value)} placeholder="Họ tên người nộp" />
          </FormControl>
          <FormControl>
            <FormLabel>Ghi chú</FormLabel>
            <Input value={note} maxLength={500} onChange={(e) => setNote(e.target.value)} />
          </FormControl>
        </SimpleGrid>
      </Card>

      {apartment && (
        <Card p={5}>
          <Heading size="sm" mb={3}>Hóa đơn chưa nộp của căn {apartment}</Heading>
          {!bills ? <Box textAlign="center" py={6}><Spinner /></Box> : bills.length === 0 ? (
            <Text color="green.500">Căn này đã nộp đủ các khoản.</Text>
          ) : (
            <>
              <TableContainer>
                <Table size="sm">
                  <Thead>
                    <Tr>
                      <Th><Checkbox isDisabled={!collectible.length} isChecked={allSelected} onChange={() => setSelected(allSelected ? [] : collectible.map((b) => b.billId))} /></Th>
                      <Th>Khoản thu</Th><Th>Kỳ</Th><Th>Hạn nộp</Th><Th isNumeric>Số tiền</Th>
                    </Tr>
                  </Thead>
                  <Tbody>
                    {bills.map((b) => (
                      <Tr key={b.billId} cursor={b.transferPending ? 'default' : 'pointer'} onClick={b.transferPending ? undefined : () => toggle(b.billId)}>
                        <Td><Checkbox isDisabled={b.transferPending} isChecked={selected.includes(b.billId)} onChange={() => toggle(b.billId)} onClick={(e) => e.stopPropagation()} /></Td>
                        <Td>{b.feeName}{b.transferPending && <Text fontSize="sm">Chờ xác nhận chuyển khoản</Text>}</Td>
                        <Td>{b.billingPeriod || '—'}</Td>
                        <Td color={b.dueDate && new Date(b.dueDate) < new Date() ? 'red.500' : undefined}>{date(b.dueDate)}</Td>
                        <Td isNumeric>{money(b.amount)}</Td>
                      </Tr>
                    ))}
                  </Tbody>
                </Table>
              </TableContainer>
              <Divider my={4} />
              <HStack justify="space-between" flexWrap="wrap">
                <Text>Đã chọn <b>{selected.length}</b> hóa đơn · Tổng <b>{money(total)}</b></Text>
                <Button colorScheme="green" isLoading={saving} onClick={collect}
                  isDisabled={!selected.length || !payer.trim()}>Thu tiền</Button>
              </HStack>
            </>
          )}
        </Card>
      )}
    </Stack>
  );
}
