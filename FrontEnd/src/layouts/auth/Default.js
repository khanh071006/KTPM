import { Flex, Grid, Text } from "@chakra-ui/react";
import PropTypes from "prop-types";
import React from "react";
import BlueMoonBrand from "components/BlueMoonBrand";
import Footer from "components/footer/FooterAuth";
import FixedPlugin from "components/fixedPlugin/FixedPlugin";

function AuthIllustration({ children }) {
  return (
    <Grid minH='100vh' templateColumns={{ base: 'minmax(0, 1fr)', lg: 'minmax(0, 3fr) minmax(0, 2fr)' }}>
      <Flex
        direction='column'
        minW={0}
        px={{ base: 4, md: 10 }}
        pt={{ base: 6, lg: 0 }}
        align='center'
        sx={{ '> :not(footer)': { mx: 'auto' } }}
      >
        <BlueMoonBrand display={{ base: 'flex', lg: 'none' }} />
        {children}
        <Footer />
      </Flex>
      <Flex
        display={{ base: 'none', lg: 'flex' }}
        direction='column'
        align='center'
        justify='center'
        gap={5}
        px={8}
        color='white'
        bgGradient='radial(at 72% 30%, brand.600 0%, brand.900 72%)'
        borderBottomLeftRadius='72px'
      >
        <BlueMoonBrand size={20} fontSize='5xl' />
        <Text color='brand.100' fontSize='lg' textAlign='center'>Hệ thống quản lý chung cư</Text>
      </Flex>
      <FixedPlugin />
    </Grid>
  );
}
// PROPS

AuthIllustration.propTypes = {
  children: PropTypes.node,
};

export default AuthIllustration;
