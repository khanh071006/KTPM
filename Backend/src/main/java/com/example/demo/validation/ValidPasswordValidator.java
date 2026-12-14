package com.example.demo.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.SneakyThrows;
import org.passay.*;
import org.springframework.stereotype.Component;

import java.io.*;
import java.util.*;

/**
 * Quy tắc mật khẩu mạnh dùng chung cho đăng ký, tạo tài khoản, đổi mật khẩu và quên mật khẩu.
 */
@Component
public class ValidPasswordValidator implements ConstraintValidator<ValidPassword, String> {
    /** Thông báo khi mật khẩu mới không đạt quy tắc, dùng ở màn đổi mật khẩu và quên mật khẩu. */
    public static final String WEAK_PASSWORD_MESSAGE =
            "Mật khẩu mới chưa đủ mạnh: dài 8–16 ký tự, có chữ hoa, chữ thường, chữ số và ký tự đặc biệt, "
                    + "không có khoảng trắng và không chứa dãy 5 ký tự liên tiếp như abcde hoặc 12345.";

    /** Kiểm tra mật khẩu theo cùng quy tắc với {@link ValidPassword}; null hoặc rỗng là không đạt. */
    public static boolean isStrong(String password) {
        if (password == null || password.isEmpty()) {
            return false;
        }
        return new PasswordValidator(rules()).validate(new PasswordData(password)).isValid();
    }

    private static List<Rule> rules() {
        return Arrays.asList(
                // length between 8 and 16 characters
                new LengthRule(8, 16),
                // at least one upper-case character
                new CharacterRule(EnglishCharacterData.UpperCase, 1),
                // at least one lower-case character
                new CharacterRule(EnglishCharacterData.LowerCase, 1),
                // at least one digit character
                new CharacterRule(EnglishCharacterData.Digit, 1),
                // at least one symbol (special character)
                new CharacterRule(EnglishCharacterData.Special, 1),
                // no whitespace
                new WhitespaceRule(),
                // rejects passwords that contain a sequence of >= 5 characters alphabetical  (e.g. abcdef)
                new IllegalSequenceRule(EnglishSequenceData.Alphabetical, 5, false),
                // rejects passwords that contain a sequence of >= 5 characters numerical   (e.g. 12345)
                new IllegalSequenceRule(EnglishSequenceData.Numerical, 5, false));
    }

    @Override
    public void initialize(final ValidPassword arg0) {
    }

    @SneakyThrows
    @Override
    public boolean isValid(String password, ConstraintValidatorContext context) {
        //customizing validation messages
        Properties props = new Properties();
        InputStream inputStream = getClass()
                .getClassLoader().getResourceAsStream("passay.properties");
        props.load(inputStream);
        MessageResolver resolver = new PropertiesMessageResolver(props);
        PasswordValidator validator = new PasswordValidator(resolver, rules());
        RuleResult result = validator.validate(new PasswordData(password));
        if (result.isValid()) {
            return true;
        }
        List<String> messages = validator.getMessages(result);
        String messageTemplate = String.join("\n", messages);
        context.buildConstraintViolationWithTemplate(messageTemplate)
                .addConstraintViolation()
                .disableDefaultConstraintViolation();
        return false;
    }

}
