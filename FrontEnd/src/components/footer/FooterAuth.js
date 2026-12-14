/*eslint-disable*/
import React from "react";
import { Flex, Text, useColorModeValue } from "@chakra-ui/react";

export default function Footer() {
  let textColor = useColorModeValue("gray.400", "white");
  return (
    <Flex
      zIndex='3'
      justifyContent={{ base: "center", xl: "start" }}
      px={{ base: "30px", md: "0px" }}
      pb='30px'>
      <Text
        color={textColor}
        textAlign={{
          base: "center",
          xl: "start",
        }}>
        &copy; {new Date().getFullYear()}
        <Text as='span' fontWeight='500' ms='4px'>
          BlueMoon - Hệ thống quản lý thu phí chung cư.
        </Text>
      </Text>
    </Flex>
  );
}
