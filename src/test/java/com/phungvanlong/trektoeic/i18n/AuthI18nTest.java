package com.phungvanlong.trektoeic.i18n;

import com.phungvanlong.trektoeic.common.util.MessageUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("dev")
class AuthI18nTest {

    @Test
    @DisplayName("Verify Auth success messages resolve properly in Vietnamese and English")
    void shouldResolveAuthSuccessMessages() {
        String viLogin = MessageUtils.getMessage("auth.login_success", Locale.forLanguageTag("vi-VN"));
        String enLogin = MessageUtils.getMessage("auth.login_success", Locale.ENGLISH);

        assertThat(viLogin).isEqualTo("Đăng nhập thành công");
        assertThat(enLogin).isEqualTo("Login successful");

        String viRegister = MessageUtils.getMessage("auth.register_success", Locale.forLanguageTag("vi-VN"));
        String enRegister = MessageUtils.getMessage("auth.register_success", Locale.ENGLISH);

        assertThat(viRegister).contains("Đăng ký thành công");
        assertThat(enRegister).contains("Registration successful");
    }

    @Test
    @DisplayName("Verify dynamic parameter substitution for locked attempts and invalid credentials")
    void shouldSubstituteDynamicParameters() {
        String viLocked = MessageUtils.getMessage("auth.account_locked_attempts", Locale.forLanguageTag("vi-VN"), 5, 15);
        String enLocked = MessageUtils.getMessage("auth.account_locked_attempts", Locale.ENGLISH, 5, 15);

        assertThat(viLocked).contains("5 lần liên tiếp").contains("15 phút");
        assertThat(enLocked).contains("5 consecutive failed attempts").contains("15 minutes");

        String viRemaining = MessageUtils.getMessage("auth.invalid_credentials_remaining", Locale.forLanguageTag("vi-VN"), 3);
        String enRemaining = MessageUtils.getMessage("auth.invalid_credentials_remaining", Locale.ENGLISH, 3);

        assertThat(viRemaining).contains("3 lần thử");
        assertThat(enRemaining).contains("3 attempts remaining");
    }

    @Test
    @DisplayName("Verify email subjects resolve accurately in Vietnamese and English")
    void shouldResolveEmailSubjects() {
        String viOtpSubject = MessageUtils.getMessage("email.otp.subject", Locale.forLanguageTag("vi-VN"));
        String enOtpSubject = MessageUtils.getMessage("email.otp.subject", Locale.ENGLISH);

        assertThat(viOtpSubject).isEqualTo("[TREK TOEIC] Mã xác thực tài khoản của bạn");
        assertThat(enOtpSubject).isEqualTo("[TREK TOEIC] Your Account Verification Code");
    }
}
