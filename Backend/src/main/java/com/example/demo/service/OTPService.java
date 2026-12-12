package com.example.demo.service;

import com.example.demo.entity.Resident;
import com.example.demo.entity.User;
import com.example.demo.exception.BusinessException;
import com.example.demo.repository.ResidentRepository;
import com.example.demo.repository.UserRepository;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import java.security.SecureRandom;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * Gửi và kiểm tra mã OTP cho đăng ký và quên mật khẩu.
 * Mã OTP quên mật khẩu gắn với tài khoản đã yêu cầu (theo id, không theo chuỗi username gõ vào),
 * chỉ dùng được một lần và bị hủy sau 5 lần nhập sai.
 */
@Service
public class OTPService {
    /** Số lần nhập sai tối đa trước khi mã OTP bị hủy. */
    static final int MAX_WRONG_OTP = 5;
    /** Số lần yêu cầu gửi OTP tối đa trong 15 phút cho cùng một tài khoản hoặc email. */
    static final int MAX_SEND_OTP = 3;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ResidentRepository residentRepository;

    @Autowired
    private MailService mailService;

    @Autowired
    private StringRedisTemplate redisTemplate;

    private BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private final SecureRandom random = new SecureRandom();

    private String generateOtp() {
        return String.format("%06d", random.nextInt(1_000_000));
    }

    private final Cache<String, String> otpCache = Caffeine.newBuilder()
            .expireAfterWrite(5, TimeUnit.MINUTES)
            .maximumSize(1000)
            .build();
    private final Cache<String, Integer> attemptOtpCache = Caffeine.newBuilder()
            .expireAfterWrite(15, TimeUnit.MINUTES)
            .maximumSize(1000)
            .build();
    private final Cache<String, Integer> wrongOtpCache = Caffeine.newBuilder()
            .expireAfterWrite(5, TimeUnit.MINUTES)
            .maximumSize(1000)
            .build();

    /** Gửi OTP xác thực email khi đăng ký tài khoản. */
    public boolean sendGmailAuthentication(String email) {
        countSendAttempt("ATTEMPT_" + email);

        String otp = generateOtp();
        storeOtp(email, otp);

        mailService.sendOTP(email, otp);
        return true;
    }

    /** Gửi OTP quên mật khẩu tới email trong hồ sơ cư dân của tài khoản. */
    public boolean sendResetPasswordOTP(String username) {
        Optional<User> userOpt = Optional.ofNullable(username == null ? null : userRepository.findByName(username));
        if (userOpt.isEmpty()) return false;

        User user = userOpt.get();
        // Đếm theo id tài khoản: gõ "P1" hay "p1 " vẫn là cùng một tài khoản nên không vượt được giới hạn
        countSendAttempt("ATTEMPT_RESET_" + user.getId());
        Resident resident = residentRepository.findById(user.getResidentId()).orElse(null);
        if (resident == null) {
            return false;
        }
        String email = resident.getEmail();
        // Mã OTP gắn với tài khoản đã yêu cầu, không gắn với email người gửi lên khi đặt lại mật khẩu
        String otp = generateOtp();
        storeOtp(resetKey(user), otp);

        mailService.sendOTP(email, otp);

        return true;
    }

    /**
     * Xác thực OTP quên mật khẩu rồi đổi mật khẩu.
     * Mã chỉ hợp lệ với đúng tài khoản đã yêu cầu và bị hủy ngay sau khi đổi thành công.
     */
    public boolean verifyOTPAndChangePassword(String username, String otp, String newPassword) {
        User user = username == null ? null : userRepository.findByName(username);
        if (user == null || !consumeOtp(resetKey(user), otp)) {
            return false; // OTP không hợp lệ
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        return true;
    }

    /** Xác thực OTP đăng ký theo email; mã bị hủy sau khi dùng đúng một lần. */
    public boolean verifyOTPByEmail(String email, String otp) {
        return email != null && consumeOtp(email, otp);
    }

    private static String resetKey(User user) {
        return "RESET_" + user.getId();
    }

    /** Chặn khi đã yêu cầu gửi OTP quá số lần cho phép (trả 400 qua BusinessException, không phải 500). */
    private void countSendAttempt(String attemptKey) {
        Integer current = attemptOtpCache.getIfPresent(attemptKey);
        if (current != null && current >= MAX_SEND_OTP) {
            throw tooManyRequests();
        }
        // Tăng bộ đếm nguyên tử: nhiều yêu cầu gửi cùng lúc thì chỉ MAX_SEND_OTP yêu cầu đầu được gửi mã
        int attempts = attemptOtpCache.asMap().merge(attemptKey, 1, Integer::sum);
        if (attempts > MAX_SEND_OTP) {
            throw tooManyRequests();
        }
    }

    private static BusinessException tooManyRequests() {
        return new BusinessException("Bạn đã yêu cầu quá nhiều lần. Vui lòng thử lại sau 15 phút.");
    }

    /** Lưu mã băm của OTP mới và xóa số lần nhập sai của mã cũ. */
    private void storeOtp(String key, String otp) {
        otpCache.put(key, passwordEncoder.encode(otp));
        wrongOtpCache.invalidate(key);
    }

    /**
     * Kiểm tra OTP: đúng thì hủy mã để không dùng lại được;
     * sai quá {@value #MAX_WRONG_OTP} lần thì hủy mã, người dùng phải yêu cầu mã mới.
     */
    private boolean consumeOtp(String key, String otp) {
        String storedOtp = otpCache.getIfPresent(key);
        if (storedOtp == null || otp == null || otp.isEmpty()) {
            return false;
        }
        if (!passwordEncoder.matches(otp, storedOtp)) {
            int wrong = wrongOtpCache.asMap().merge(key, 1, Integer::sum);
            if (wrong >= MAX_WRONG_OTP) {
                otpCache.invalidate(key);
                wrongOtpCache.invalidate(key);
            }
            return false;
        }
        // Xóa có điều kiện để nhiều yêu cầu cùng lúc với một mã chỉ có một yêu cầu thành công
        boolean removed = otpCache.asMap().remove(key, storedOtp);
        wrongOtpCache.invalidate(key);
        return removed;
    }
}
