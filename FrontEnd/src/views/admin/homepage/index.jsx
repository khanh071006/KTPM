import { Box, Heading, ListItem, Stack, Text, UnorderedList } from '@chakra-ui/react';
import BuildingOverview from './BuildingOverview';
import StatisticsDashboard from './StatisticsDashboard';
import './overview.css';

export default function HomePage() {
  return (
    <Stack className="bluemoon-workspace bluemoon-overview" spacing={5} maxW="1440px" mx="auto">
      <BuildingOverview />
      <StatisticsDashboard />
      <Box as="details" className="bluemoon-panel bluemoon-overview-about">
        <Box as="summary" px={{ base: 4, md: 6 }} py={4}>
          <Heading as="h2" size="sm" display="inline">Giới thiệu về BlueMoon</Heading>
        </Box>
        <Stack px={{ base: 4, md: 6 }} pb={5} spacing={3} lineHeight="relaxed">
          <Text>
            Chung cư <strong>BlueMoon</strong> là một khu dân cư hiện đại tọa lạc tại trung tâm thành phố, được thiết kế để mang lại cuộc sống tiện nghi và đẳng cấp cho cư dân. Được thành lập vào năm 2015, BlueMoon đã trở thành biểu tượng của sự sang trọng và thân thiện với môi trường.
          </Text>
          <Heading as="h3" size="sm">Tính năng nổi bật</Heading>
          <UnorderedList spacing={1} ps={5}>
            <ListItem>Hệ thống an ninh 24/7 với camera giám sát và đội ngũ bảo vệ chuyên nghiệp.</ListItem>
            <ListItem>Khu vui chơi trẻ em, phòng gym, hồ bơi và công viên xanh ngay trong khuôn viên.</ListItem>
            <ListItem>Hệ thống quản lý tòa nhà thông minh, hỗ trợ cư dân qua ứng dụng di động.</ListItem>
            <ListItem>Gần các tiện ích công cộng như trường học, bệnh viện và trung tâm thương mại.</ListItem>
          </UnorderedList>
          <Text>
            <strong>Lịch sử:</strong> BlueMoon được phát triển bởi tập đoàn bất động sản hàng đầu, với mục tiêu tạo ra một cộng đồng dân cư bền vững và gắn kết. Qua nhiều năm, chúng tôi đã tổ chức hàng loạt sự kiện cộng đồng để tăng cường sự kết nối giữa các cư dân.
          </Text>
          <Text><strong>Địa chỉ:</strong> Số 1, đường Đại Cồ Việt, Hai Bà Trưng, Hà Nội, Việt Nam.</Text>
        </Stack>
      </Box>
    </Stack>
  );
}
