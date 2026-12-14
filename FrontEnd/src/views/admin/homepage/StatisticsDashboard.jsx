import { ArrowForwardIcon, DownloadIcon } from '@chakra-ui/icons';
import { Link as RouterLink } from 'react-router-dom';
import { useEffect, useRef, useState } from 'react';
import {
  Alert, AlertIcon, Box, Button, FormControl, FormLabel, Heading, HStack, Input,
  Select, SimpleGrid, Spinner, Stack, Stat, StatLabel, StatNumber, Tab, Table,
  TableContainer, TabList, TabPanel, TabPanels, Tabs, Tbody, Td, Text, Th,
  Thead, Tr, useColorMode,
} from '@chakra-ui/react';
import Card from 'components/card/Card';
import BarChart from 'components/charts/BarChart';
import { listFees } from 'services/feesApi';
import { exportStatistics, getStatistics } from 'services/statisticsApi';

const emptyFilters = { period: '', feeId: '' };
const currency = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' });
const compact = new Intl.NumberFormat('vi-VN', { notation: 'compact' });
const monthPattern = /^\d{4}-(0[1-9]|1[0-2])$/;

function periodLabel(period) {
  if (period === 'ONCE') return 'Thu một lần';
  return monthPattern.test(period) ? period.slice(5) + '/' + period.slice(0, 4) : period;
}

function apiFilters({ period, feeId }) {
  return { period: period || undefined, feeId: feeId || undefined };
}

function ErrorNotice({ children, onRetry }) {
  return (
    <Alert status="error" borderRadius="md" flexWrap="wrap" gap={2}>
      <AlertIcon />
      {children}
      {onRetry && <Button size="sm" variant="outline" onClick={onRetry}>Thử lại</Button>}
    </Alert>
  );
}

function Breakdown({ title, label, rows, labelFor }) {
  const { colorMode } = useColorMode();

  if (!rows.length) {
    return <Text color="inherit">Không có dữ liệu {title.toLowerCase()} cho bộ lọc này.</Text>;
  }

  const series = [
    { name: 'Đã thu', data: rows.map((row) => row.totalCollected) },
    { name: 'Còn nợ', data: rows.map((row) => row.totalUnpaid) },
  ];
  const options = {
    chart: {
      type: 'bar',
      parentHeightOffset: 0,
      toolbar: { show: false },
      animations: { enabled: false },
    },
    theme: { mode: colorMode },
    colors: colorMode === 'dark' ? ['#5eead4', '#93c5fd'] : ['#0f766e', '#2563a9'],
    dataLabels: { enabled: false },
    plotOptions: { bar: { columnWidth: '55%', borderRadius: 3 } },
    legend: { position: 'top', horizontalAlign: 'left' },
    xaxis: { categories: rows.map(labelFor), labels: { hideOverlappingLabels: true, trim: true } },
    yaxis: { min: 0, labels: { formatter: (value) => compact.format(value) } },
    tooltip: {
      shared: true,
      intersect: false,
      fixed: { enabled: true, position: 'topRight', offsetY: 28 },
      y: { formatter: (value) => currency.format(value) },
    },
  };

  return (
    <Stack spacing={4}>
      {rows.some((row) => row.totalCollected || row.totalUnpaid) && (
        <Box
          overflowX="auto"
          overflowY="hidden"
          pb={3}
          role="region"
          tabIndex={0}
          aria-label={'Biểu đồ ' + title.toLowerCase()}
          sx={{
            '.apexcharts-tooltip': {
              left: 'auto !important',
              right: '12px',
              maxWidth: 'calc(100% - 24px)',
              transition: 'none',
            },
          }}
        >
          <Box h="290px" minW={Math.max(300, rows.length * 78) + 'px'}>
            <BarChart key={colorMode} chartData={series} chartOptions={options} />
          </Box>
        </Box>
      )}
      <TableContainer className="bluemoon-table">
        <Table size="sm" aria-label={'Chi tiết ' + title.toLowerCase()}>
          <Thead>
            <Tr>
              <Th scope="col">{label}</Th>
              <Th scope="col" isNumeric>Đã thu</Th>
              <Th scope="col" isNumeric>Còn nợ</Th>
            </Tr>
          </Thead>
          <Tbody>
            {rows.map((row) => (
              <Tr key={row.month ?? row.feeId}>
                <Td whiteSpace="normal" minW="120px">{labelFor(row)}</Td>
                <Td isNumeric>{currency.format(row.totalCollected)}</Td>
                <Td isNumeric>{currency.format(row.totalUnpaid)}</Td>
              </Tr>
            ))}
          </Tbody>
        </Table>
      </TableContainer>
    </Stack>
  );
}

export default function StatisticsDashboard() {
  const [filters, setFilters] = useState(emptyFilters);
  const [periodKind, setPeriodKind] = useState('all');
  const [month, setMonth] = useState('');
  const [feeId, setFeeId] = useState('');
  const [fees, setFees] = useState(null);
  const [feesFailed, setFeesFailed] = useState(false);
  const [feesAttempt, setFeesAttempt] = useState(0);
  const [overview, setOverview] = useState(null);
  const [overviewFailed, setOverviewFailed] = useState(false);
  const [overviewAttempt, setOverviewAttempt] = useState(0);
  const [filterError, setFilterError] = useState('');
  const [exportError, setExportError] = useState(false);
  const [exporting, setExporting] = useState(false);
  const exportLock = useRef(false);

  const period = periodKind === 'month' ? month : periodKind === 'once' ? 'ONCE' : '';
  const unapplied = period !== filters.period || feeId !== filters.feeId || (periodKind === 'month' && !month);
  const missingPeriodRows = overview && (
    Math.abs(overview.totalCollected - overview.byMonth.reduce((sum, row) => sum + row.totalCollected, 0)) >= 0.01 ||
    Math.abs(overview.totalUnpaid - overview.byMonth.reduce((sum, row) => sum + row.totalUnpaid, 0)) >= 0.01
  );

  useEffect(() => {
    let active = true;
    listFees()
      .then((items) => { if (active) setFees(items); })
      .catch(() => { if (active) setFeesFailed(true); });
    return () => { active = false; };
  }, [feesAttempt]);

  useEffect(() => {
    const controller = new AbortController();
    getStatistics(apiFilters(filters), controller.signal)
      .then((result) => { if (!controller.signal.aborted) setOverview(result); })
      .catch(() => { if (!controller.signal.aborted) setOverviewFailed(true); });
    return () => controller.abort();
  }, [filters, overviewAttempt]);

  function load(nextFilters) {
    setOverview(null);
    setOverviewFailed(false);
    setExportError(false);
    setFilters(nextFilters);
  }

  function applyFilters(event) {
    event.preventDefault();
    if (periodKind === 'month' && !monthPattern.test(month)) {
      setFilterError('Chọn tháng hợp lệ để xem thống kê.');
      return;
    }
    setFilterError('');
    load({ period, feeId });
  }

  function resetFilters() {
    setPeriodKind('all');
    setMonth('');
    setFeeId('');
    setFilterError('');
    load({ ...emptyFilters });
  }

  async function download() {
    if (!overview || unapplied || exportLock.current) return;
    exportLock.current = true;
    setExporting(true);
    setExportError(false);
    try {
      const blob = await exportStatistics(apiFilters(filters));
      const url = window.URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = url;
      link.download = 'thong-ke-thu-phi.xlsx';
      document.body.appendChild(link);
      try {
        link.click();
      } finally {
        link.remove();
        window.setTimeout(() => window.URL.revokeObjectURL(url), 1000);
      }
    } catch {
      setExportError(true);
    } finally {
      exportLock.current = false;
      setExporting(false);
    }
  }

  return (
    <Stack as="section" aria-labelledby="fee-statistics-title" spacing={5} minW={0}>
      <Box className="bluemoon-overview-hero">
        <Stack className="bluemoon-overview-intro" align="start" spacing={5}>
          <Heading id="fee-statistics-title" as="h2">Thống kê thu phí</Heading>
          <HStack wrap="wrap" spacing={3}>
            <Button as={RouterLink} to="/admin/payments" className="bluemoon-overview-link" rightIcon={<ArrowForwardIcon />}>
              Thu phí
            </Button>
            <Button as={RouterLink} to="/admin/fees" className="bluemoon-overview-link-secondary">
              Quản lý khoản thu
            </Button>
          </HStack>
        </Stack>
        <SimpleGrid className="bluemoon-overview-totals" columns={{ base: 1, sm: 2 }} spacing={3}>
          <Stat className="bluemoon-overview-metric bluemoon-overview-collected">
            <StatLabel>Tổng đã thu</StatLabel>
            <StatNumber>{overview ? currency.format(overview.totalCollected) : '—'}</StatNumber>
          </Stat>
          <Stat className="bluemoon-overview-metric">
            <StatLabel>Tổng còn nợ</StatLabel>
            <StatNumber>{overview ? currency.format(overview.totalUnpaid) : '—'}</StatNumber>
          </Stat>
        </SimpleGrid>
      </Box>

      <Card className="bluemoon-panel" p={{ base: 4, lg: 6 }} gap={5}>
        <HStack justify="space-between" gap={3} wrap="wrap">
          <Heading className="bluemoon-title" as="h3" size="md">Chi tiết thu phí</Heading>
          <Button variant="outline" colorScheme="blue" leftIcon={<DownloadIcon />}
            onClick={download} isLoading={exporting} isDisabled={!overview || unapplied}>Tải Excel</Button>
        </HStack>
        <Stack as="form" className="bluemoon-controls" spacing={3} noValidate onSubmit={applyFilters}>
          <SimpleGrid columns={{ base: 1, md: periodKind === 'month' ? 3 : 2 }} spacing={3}>
            <FormControl>
              <FormLabel>Kỳ thu</FormLabel>
              <Select value={periodKind} onChange={(event) => {
                setPeriodKind(event.target.value);
                setFilterError('');
              }}>
                <option value="all">Tất cả kỳ thu</option>
                <option value="month">Theo tháng</option>
                <option value="once">Thu một lần</option>
              </Select>
            </FormControl>
            {periodKind === 'month' && (
              <FormControl isInvalid={Boolean(filterError)}>
                <FormLabel>Tháng</FormLabel>
                <Input type="month" value={month} onChange={(event) => {
                  setMonth(event.target.value);
                  setFilterError('');
                }} />
              </FormControl>
            )}
            <FormControl>
              <FormLabel>Khoản thu</FormLabel>
              <Select value={feeId} onChange={(event) => setFeeId(event.target.value)} isDisabled={!fees}>
                <option value="">{fees || feesFailed ? 'Tất cả khoản thu' : 'Đang tải khoản thu…'}</option>
                {fees?.map((fee) => <option key={fee.id} value={fee.id}>{fee.name}</option>)}
              </Select>
            </FormControl>
          </SimpleGrid>
          {filterError && <Text role="alert" color="red.500">{filterError}</Text>}
          {feesFailed && (
            <ErrorNotice onRetry={() => {
              setFeesFailed(false);
              setFeesAttempt((current) => current + 1);
            }}>Không tải được danh sách khoản thu.</ErrorNotice>
          )}
          <HStack wrap="wrap">
            <Button className="bluemoon-primary" type="submit" size="sm" colorScheme="blue" isDisabled={exporting}>Áp dụng</Button>
            <Button type="button" size="sm" variant="ghost" onClick={resetFilters} isDisabled={exporting}>Xóa bộ lọc</Button>
          </HStack>
        </Stack>
        {exportError && <ErrorNotice>Không tải được Excel. Vui lòng thử lại.</ErrorNotice>}
        {overviewFailed && (
          <ErrorNotice onRetry={() => {
            setOverviewFailed(false);
            setOverviewAttempt((current) => current + 1);
          }}>Không tải được thống kê thu phí.</ErrorNotice>
        )}
        {!overview && !overviewFailed && (
          <HStack role="status"><Spinner size="sm" /><Text>Đang tải thống kê…</Text></HStack>
        )}
        {overview && (
          <Tabs isLazy colorScheme="blue">
            <TabList>
              <Tab>Theo tháng</Tab>
              <Tab>Theo khoản thu</Tab>
            </TabList>
            <TabPanels>
              <TabPanel px={0}>
                {missingPeriodRows && (
                  <Text fontSize="sm" mb={4}>Tổng chung gồm cả khoản chưa có dòng trong thống kê theo tháng. Xem đủ số tiền ở tab Theo khoản thu.</Text>
                )}
                <Breakdown title="Theo tháng" label="Tháng" rows={overview.byMonth} labelFor={(row) => periodLabel(row.month)} />
              </TabPanel>
              <TabPanel px={0}>
                <Breakdown title="Theo khoản thu" label="Khoản thu" rows={overview.byFee} labelFor={(row) => row.feeName} />
              </TabPanel>
            </TabPanels>
          </Tabs>
        )}
      </Card>
    </Stack>
  );
}
