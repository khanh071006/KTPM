import { Box, Grid } from '@chakra-ui/react';
import Banner from 'views/admin/profile/components/Banner';
import General from 'views/user/profile/components/General';
import ApartmentList from './components/ApartmentList';
import banner from 'assets/img/auth/banner.png';
import avatar from 'assets/img/avatars/avatarSimmmple.png';

export default function Overview() {
  return (
    <Box className="bluemoon-workspace" pt={{ base: '130px', md: '80px' }}>
      <Grid
        className="bluemoon-profile-grid"
        templateColumns={{ base: 'minmax(0, 1fr)', xl: 'minmax(0, 3fr) minmax(0, 5fr)' }}
        gap={5}
        alignItems="start"
      >
        <Banner banner={banner} avatar={avatar} name="Hồ sơ BlueMoon" job="Quản trị viên" />
        <General className="bluemoon-panel" />
        <Box gridColumn="1 / -1" minW={0}>
          <ApartmentList />
        </Box>
      </Grid>
    </Box>
  );
}
