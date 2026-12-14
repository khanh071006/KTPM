import { Avatar, Box, Heading, Text, useColorModeValue } from '@chakra-ui/react';
import Card from 'components/card/Card';

export default function Banner({ banner, avatar, name, job }) {
  const avatarBorder = useColorModeValue('white', 'navy.800');

  return (
    <Card className="bluemoon-panel" align="center" minW={0} textAlign="center" pb={6}>
      <Box
        bgImage={'url("' + banner + '")'}
        bgColor="navy.700"
        bgSize="cover"
        bgPosition="center"
        borderRadius="12px"
        h={{ base: '96px', md: '128px' }}
        w="100%"
      />
      <Avatar
        src={avatar}
        size="xl"
        mt={-10}
        borderWidth={4}
        borderColor={avatarBorder}
      />
      <Heading as="h2" size="md" mt={3}>{name}</Heading>
      <Text fontSize="sm" mt={1}>{job}</Text>
    </Card>
  );
}
