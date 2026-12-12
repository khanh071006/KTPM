package com.example.demo.entity;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Mã băm mật khẩu không bao giờ xuất hiện trong JSON trả về, nhưng vẫn đọc được khi đăng nhập. */
class UserJsonTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void passwordHashIsNotSerialized() throws Exception {
        User user = new User();
        user.setName("admin");
        user.setPassword("$2a$10$hash");

        String json = mapper.writeValueAsString(user);

        assertFalse(json.contains("password"));
        assertFalse(json.contains("$2a$"));
        assertTrue(json.contains("\"name\":\"admin\""));
    }

    @Test
    void passwordIsStillReadFromLoginRequest() throws Exception {
        User login = mapper.readValue("{\"name\":\"admin\",\"password\":\"1234567890\"}", User.class);

        assertEquals("1234567890", login.getPassword());
    }
}
