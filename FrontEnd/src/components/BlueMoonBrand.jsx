import { HStack, Image, Text } from '@chakra-ui/react';

export default function BlueMoonBrand({ size = 9, fontSize = 'xl', ...props }) {
  return (
    <HStack spacing={3} {...props}>
      <Image src={`${process.env.PUBLIC_URL}/bluemoon.png`} alt="" boxSize={size} />
      <Text fontSize={fontSize} fontWeight="bold" lineHeight={1} letterSpacing="-0.03em">
        BlueMoon
      </Text>
    </HStack>
  );
}
