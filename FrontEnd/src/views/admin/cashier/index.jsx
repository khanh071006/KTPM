import { Box, Heading, Stack, Tab, TabList, TabPanel, TabPanels, Tabs, Text } from '@chakra-ui/react';
import DailyReport from './DailyReport';
import QuickCollect from './QuickCollect';
import TransferQueue from './TransferQueue';

/** Màn làm việc của thu ngân: xác nhận chuyển khoản, thu tại quầy theo căn, báo cáo cuối ngày. */
export default function CashierDesk() {
  return (
    <Stack spacing={4} pt={{ base: '130px', md: '80px' }}>
      <Box>
        <Heading size="md">Quầy thu ngân</Heading>
        <Text color="gray.500" fontSize="sm">Mọi khoản thu ở đây đều ghi phiếu thu, nên thống kê luôn khớp với tiền thực thu.</Text>
      </Box>
      <Tabs variant="soft-rounded" colorScheme="blue" isLazy>
        <TabList flexWrap="wrap" gap={2}>
          <Tab>Chờ xác nhận chuyển khoản</Tab>
          <Tab>Thu tại quầy</Tab>
          <Tab>Báo cáo trong ngày</Tab>
        </TabList>
        <TabPanels>
          <TabPanel px={0}><TransferQueue /></TabPanel>
          <TabPanel px={0}><QuickCollect /></TabPanel>
          <TabPanel px={0}><DailyReport /></TabPanel>
        </TabPanels>
      </Tabs>
    </Stack>
  );
}
