import { useCallback, useEffect, useState } from 'react';
import {
  Alert, AlertIcon, Badge, Button, Heading, HStack, Spinner, Stack,
  Table, TableContainer, Tbody, Td, Text, Th, Thead, Tr,
} from '@chakra-ui/react';
import Card from 'components/card/Card';
import { listContributionCampaigns, listContributions } from 'services/contributionsApi';
import { contributionToday, CreateCampaignDialog, RecordContributionDialog } from './ContributionDialogs';

const money = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND', maximumFractionDigits: 2 });
const statusColors = { ONGOING: 'green', UPCOMING: 'blue', ENDED: 'gray', STOPPED: 'red' };
const campaignColumns = [
  'Tên quỹ', 'Thời gian', 'Trạng thái', 'Tổng đã góp', 'Số hộ đã góp', 'Số lượt', 'Thao tác',
];
const contributionColumns = ['Căn hộ', 'Người góp', 'Ngày góp', 'Số tiền', 'Ghi chú'];

function dateLabel(date) {
  return date ? date.split('-').reverse().join('/') : '—';
}

function useList(load, revision) {
  const [result, setResult] = useState({});
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    const { signal } = controller;
    load(signal)
      .then((data) => {
        if (!signal.aborted) setResult({ data, revision, attempt });
      })
      .catch(() => {
        if (!signal.aborted) setResult({ failed: true, revision, attempt });
      });
    return () => controller.abort();
  }, [load, revision, attempt]);

  const current = result.revision === revision && result.attempt === attempt ? result : {};
  return { ...current, retry: () => setAttempt((previous) => previous + 1) };
}

function ListContents({ result, label, emptyMessage, children }) {
  if (result.failed) {
    return (
      <Alert status="error" borderRadius="md" flexWrap="wrap" gap={2}>
        <AlertIcon />
        Không tải được {label}.
        <Button size="sm" variant="outline" onClick={result.retry}>Thử lại</Button>
      </Alert>
    );
  }

  if (!result.data) {
    return (
      <HStack role="status" py={3}>
        <Spinner size="sm" />
        <Text>Đang tải {label}…</Text>
      </HStack>
    );
  }

  if (!result.data.length) return <Text py={3}>{emptyMessage}</Text>;
  return children(result.data);
}

function ContributionTable({ label, columns, children }) {
  return (
    <TableContainer className="bluemoon-table">
      <Table size="sm" aria-label={label}>
        <Thead>
          <Tr>{columns.map((column) => <Th key={column} scope="col">{column}</Th>)}</Tr>
        </Thead>
        <Tbody>{children}</Tbody>
      </Table>
    </TableContainer>
  );
}

function CampaignContributions({ campaign, revision, onClose }) {
  const load = useCallback((signal) => listContributions(campaign.feeId, signal), [campaign.feeId]);
  const result = useList(load, revision);

  return (
    <Card className="bluemoon-panel" p={{ base: 4, md: 6 }} minW={0} gap={4}>
      <HStack justify="space-between" flexWrap="wrap">
        <Heading className="bluemoon-title" as="h2" size="md">Các lượt góp · {campaign.name}</Heading>
        <Button variant="ghost" size="sm" onClick={onClose}>Ẩn lượt góp</Button>
      </HStack>
      <ListContents result={result} label="danh sách lượt góp" emptyMessage="Quỹ này chưa có lượt góp nào.">
        {(items) => (
          <ContributionTable label="Các lượt góp" columns={contributionColumns}>
            {items.map((item) => (
              <Tr key={item.id}>
                <Td>{item.apartmentNumber}</Td>
                <Td>{item.payerName}</Td>
                <Td>{dateLabel(item.paidDate)}</Td>
                <Td isNumeric>{money.format(item.amount)}</Td>
                <Td whiteSpace="normal" overflowWrap="anywhere" minW="140px">{item.note || '—'}</Td>
              </Tr>
            ))}
          </ContributionTable>
        )}
      </ListContents>
    </Card>
  );
}

export default function ContributionCampaigns() {
  const [revision, setRevision] = useState(0);
  const result = useList(listContributionCampaigns, revision);
  const [creating, setCreating] = useState(false);
  const [recording, setRecording] = useState(null);
  const [selected, setSelected] = useState(null);
  const [notice, setNotice] = useState('');
  const today = contributionToday();

  function refresh() {
    setRevision((current) => current + 1);
  }

  function campaignSaved(campaign) {
    setCreating(false);
    setNotice('Đã tạo đợt đóng góp ' + campaign.name + '.');
    refresh();
  }

  function contributionSaved(contribution) {
    setSelected(recording);
    setRecording(null);
    setNotice('Đã ghi nhận ' + money.format(contribution.amount) + ' cho căn hộ ' + contribution.apartmentNumber + '.');
    refresh();
  }

  return (
    <Stack as="section" className="bluemoon-workspace" pt={{ base: '130px', md: '80px' }} spacing={4}>
      {notice && <Alert status="success" role="status" borderRadius="md"><AlertIcon />{notice}</Alert>}
      <Card className="bluemoon-panel" p={{ base: 4, md: 6 }} minW={0} gap={4}>
        <HStack justify="space-between" flexWrap="wrap">
          <Heading className="bluemoon-title" as="h2" size="md">Danh sách đợt đóng góp</Heading>
          <Button className="bluemoon-primary" colorScheme="blue" onClick={() => setCreating(true)}>Tạo đợt đóng góp</Button>
        </HStack>
        <ListContents
          result={result}
          label="danh sách đợt đóng góp"
          emptyMessage="Chưa có đợt đóng góp tự nguyện."
        >
          {(campaigns) => (
            <ContributionTable label="Danh sách đợt đóng góp" columns={campaignColumns}>
              {campaigns.map((campaign) => {
                const canRecord = campaign.active && (!campaign.startDate || campaign.startDate <= today);
                return (
                  <Tr key={campaign.feeId}>
                    <Td whiteSpace="normal" overflowWrap="anywhere" minW="160px">
                      <Text fontWeight="semibold">{campaign.name}</Text>
                      {campaign.description && <Text fontSize="sm" opacity={0.8}>{campaign.description}</Text>}
                    </Td>
                    <Td>{dateLabel(campaign.startDate)} – {dateLabel(campaign.endDate)}</Td>
                    <Td><Badge colorScheme={statusColors[campaign.status]}>{campaign.statusLabel}</Badge></Td>
                    <Td isNumeric fontWeight="semibold">{money.format(campaign.totalAmount)}</Td>
                    <Td isNumeric>{campaign.householdCount}</Td>
                    <Td isNumeric>{campaign.contributionCount}</Td>
                    <Td>
                      <HStack>
                        <Button size="sm" variant="outline" onClick={() => setSelected(campaign)}>Xem lượt góp</Button>
                        {canRecord && (
                          <Button size="sm" colorScheme="blue" onClick={() => setRecording(campaign)}>Ghi nhận đóng góp</Button>
                        )}
                      </HStack>
                    </Td>
                  </Tr>
                );
              })}
            </ContributionTable>
          )}
        </ListContents>
      </Card>
      {selected && (
        <CampaignContributions key={selected.feeId} campaign={selected} revision={revision}
          onClose={() => setSelected(null)} />
      )}
      {creating && <CreateCampaignDialog onClose={() => setCreating(false)} onSaved={campaignSaved} />}
      {recording && (
        <RecordContributionDialog campaign={recording} onClose={() => setRecording(null)}
          onSaved={contributionSaved} />
      )}
    </Stack>
  );
}
