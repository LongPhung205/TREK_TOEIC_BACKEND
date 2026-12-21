package com.phungvanlong.trektoeic.i18n;

import static org.junit.jupiter.api.Assertions.*;
import com.phungvanlong.trektoeic.common.util.MessageUtils;
import com.phungvanlong.trektoeic.config.LocaleConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
class MessageUtilsTest {

    @Test
    @DisplayName("Test validation template and dynamic field interpolation in Vietnamese")
    void testVietnameseInterpolation() {
        String msg = MessageUtils.getMessage("validation.not_blank", LocaleConfig.LOCALE_VI, "Họ và tên");
        assertEquals("Họ và tên không được để trống", msg);

        String sizeMsg = MessageUtils.getMessage("validation.size_between", LocaleConfig.LOCALE_VI, "Mật khẩu", 6, 20);
        assertEquals("Mật khẩu phải có độ dài từ 6 đến 20 ký tự", sizeMsg);
    }

    @Test
    @DisplayName("Test validation template and dynamic field interpolation in English")
    void testEnglishInterpolation() {
        String msg = MessageUtils.getMessage("validation.not_blank", LocaleConfig.LOCALE_EN, "Full name");
        assertEquals("Full name must not be blank", msg);

        String sizeMsg = MessageUtils.getMessage("validation.size_between", LocaleConfig.LOCALE_EN, "Password", 6, 20);
        assertEquals("Password length must be between 6 and 20 characters", sizeMsg);
    }

    @Test
    @DisplayName("Test ErrorCode localization in Vietnamese and English")
    void testErrorCodeLocalization() {
        String viError = MessageUtils.getMessage("error.1006", LocaleConfig.LOCALE_VI);
        assertEquals("Tài khoản hoặc mật khẩu không chính xác", viError);

        String enError = MessageUtils.getMessage("error.1006", LocaleConfig.LOCALE_EN);
        assertEquals("Incorrect email or password", enError);
    }
}

