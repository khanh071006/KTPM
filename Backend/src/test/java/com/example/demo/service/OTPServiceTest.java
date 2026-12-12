package com.example.demo.service;

import com.example.demo.entity.Resident;
import com.example.demo.entity.User;
import com.example.demo.exception.BusinessException;
import com.example.demo.repository.ResidentRepository;
import com.example.demo.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** OTP quên mật khẩu: gắn với đúng tài khoản, dùng một lần, giới hạn số lần nhập sai và số lần gửi. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OTPServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private ResidentRepository residentRepository;
    @Mock
    private MailService mailService;

    @InjectMocks
    private OTPService otpService;

    @Test
    void otpOfOneAccountCannotResetAnotherAccount() {
        User p1 = account(1L, "p1", 11L, "p1@example.com");
        User p2 = account(2L, "p2", 12L, "p2@example.com");

        String otpOfP1 = requestOtp("p1", "p1@example.com");

        assertFalse(otpService.verifyOTPAndChangePassword("p2", otpOfP1, "Hack@2026x"));
        verify(userRepository, never()).save(p2);
        assertTrue(otpService.verifyOTPAndChangePassword("p1", otpOfP1, "Moi@2026x"));
        verify(userRepository).save(p1);
    }

    @Test
    void otpCanOnlyBeUsedOnce() {
        account(1L, "p1", 11L, "p1@example.com");
        String otp = requestOtp("p1", "p1@example.com");

        assertTrue(otpService.verifyOTPAndChangePassword("p1", otp, "Moi@2026x"));
        assertFalse(otpService.verifyOTPAndChangePassword("p1", otp, "Khac@2026y"));
        verify(userRepository, times(1)).save(any());
    }

    @Test
    void otpIsCancelledAfterTooManyWrongTries() {
        account(1L, "p1", 11L, "p1@example.com");
        String otp = requestOtp("p1", "p1@example.com");
        String wrong = otp.equals("000000") ? "111111" : "000000";

        for (int i = 0; i < OTPService.MAX_WRONG_OTP; i++) {
            assertFalse(otpService.verifyOTPAndChangePassword("p1", wrong, "Moi@2026x"));
        }

        assertFalse(otpService.verifyOTPAndChangePassword("p1", otp, "Moi@2026x"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void newOtpResetsWrongTryCounter() {
        account(1L, "p1", 11L, "p1@example.com");
        requestOtp("p1", "p1@example.com");
        for (int i = 0; i < OTPService.MAX_WRONG_OTP - 1; i++) {
            otpService.verifyOTPAndChangePassword("p1", "abcdef", "Moi@2026x");
        }

        String fresh = requestOtp("p1", "p1@example.com");
        otpService.verifyOTPAndChangePassword("p1", "abcdef", "Moi@2026x");

        assertTrue(otpService.verifyOTPAndChangePassword("p1", fresh, "Moi@2026x"));
    }

    @Test
    void sendingIsLimitedPerAccount() {
        account(1L, "p1", 11L, "p1@example.com");
        for (int i = 0; i < OTPService.MAX_SEND_OTP; i++) {
            assertTrue(otpService.sendResetPasswordOTP("p1"));
        }

        BusinessException ex = assertThrows(BusinessException.class, () -> otpService.sendResetPasswordOTP("p1"));
        assertEquals("Bạn đã yêu cầu quá nhiều lần. Vui lòng thử lại sau 15 phút.", ex.getMessage());
        verify(mailService, times(OTPService.MAX_SEND_OTP)).sendOTP(eq("p1@example.com"), any());
    }

    @Test
    void usernameVariantsShareTheSameSendLimit() {
        User p1 = account(1L, "p1", 11L, "p1@example.com");
        when(userRepository.findByName("P1")).thenReturn(p1);
        when(userRepository.findByName("p1 ")).thenReturn(p1);

        assertTrue(otpService.sendResetPasswordOTP("p1"));
        assertTrue(otpService.sendResetPasswordOTP("P1"));
        assertTrue(otpService.sendResetPasswordOTP("p1 "));

        assertThrows(BusinessException.class, () -> otpService.sendResetPasswordOTP("P1"));
        verify(mailService, times(OTPService.MAX_SEND_OTP)).sendOTP(eq("p1@example.com"), any());
    }

    @Test
    void unknownAccountSendsNothing() {
        assertFalse(otpService.sendResetPasswordOTP("khong-ton-tai"));
        assertFalse(otpService.sendResetPasswordOTP(null));
        verifyNoInteractions(mailService);
    }

    @Test
    void parallelSendRequestsRespectTheLimit() throws Exception {
        account(1L, "p1", 11L, "p1@example.com");
        int threads = 12;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            results.add(pool.submit(() -> {
                start.await();
                try {
                    return otpService.sendResetPasswordOTP("p1");
                } catch (BusinessException e) {
                    return false;
                }
            }));
        }
        start.countDown();
        int sent = 0;
        for (Future<Boolean> r : results) {
            if (r.get(30, TimeUnit.SECONDS)) sent++;
        }
        pool.shutdown();

        assertEquals(OTPService.MAX_SEND_OTP, sent);
        verify(mailService, times(OTPService.MAX_SEND_OTP)).sendOTP(eq("p1@example.com"), any());
    }

    @Test
    void parallelRequestsWithSameOtpSucceedOnlyOnce() throws Exception {
        account(1L, "p1", 11L, "p1@example.com");
        String otp = requestOtp("p1", "p1@example.com");
        int threads = 10;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            results.add(pool.submit(() -> {
                start.await();
                return otpService.verifyOTPAndChangePassword("p1", otp, "Moi@2026x");
            }));
        }
        start.countDown();
        int success = 0;
        for (Future<Boolean> r : results) {
            if (r.get(30, TimeUnit.SECONDS)) success++;
        }
        pool.shutdown();

        assertEquals(1, success);
        verify(userRepository, times(1)).save(any());
    }

    @Test
    void emptyOtpIsRejected() {
        account(1L, "p1", 11L, "p1@example.com");
        requestOtp("p1", "p1@example.com");

        assertFalse(otpService.verifyOTPAndChangePassword("p1", "", "Moi@2026x"));
        assertFalse(otpService.verifyOTPAndChangePassword("p1", null, "Moi@2026x"));
        assertFalse(otpService.verifyOTPAndChangePassword(null, "123456", "Moi@2026x"));
    }

    @Test
    void registrationSendingIsLimitedPerEmail() {
        for (int i = 0; i < OTPService.MAX_SEND_OTP; i++) {
            assertTrue(otpService.sendGmailAuthentication("new@example.com"));
        }
        assertThrows(BusinessException.class, () -> otpService.sendGmailAuthentication("new@example.com"));
    }

    @Test
    void registrationOtpIsSingleUse() {
        otpService.sendGmailAuthentication("new@example.com");
        ArgumentCaptor<String> otp = ArgumentCaptor.forClass(String.class);
        verify(mailService).sendOTP(eq("new@example.com"), otp.capture());

        assertFalse(otpService.verifyOTPByEmail("other@example.com", otp.getValue()));
        assertTrue(otpService.verifyOTPByEmail("new@example.com", otp.getValue()));
        assertFalse(otpService.verifyOTPByEmail("new@example.com", otp.getValue()));
    }

    @Test
    void otpHasSixDigits() {
        account(1L, "p1", 11L, "p1@example.com");
        assertTrue(requestOtp("p1", "p1@example.com").matches("\\d{6}"));
    }

    private String requestOtp(String username, String email) {
        clearInvocations(mailService);
        assertTrue(otpService.sendResetPasswordOTP(username));
        ArgumentCaptor<String> otp = ArgumentCaptor.forClass(String.class);
        verify(mailService).sendOTP(eq(email), otp.capture());
        return otp.getValue();
    }

    private User account(Long id, String name, Long residentId, String email) {
        User user = new User();
        user.setId(id);
        user.setName(name);
        user.setResidentId(residentId);
        Resident resident = new Resident();
        resident.setId(residentId);
        resident.setEmail(email);
        when(userRepository.findByName(name)).thenReturn(user);
        when(residentRepository.findById(residentId)).thenReturn(Optional.of(resident));
        return user;
    }
}
