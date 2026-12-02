package com.phungvanlong.trektoeic.webauthn.service;

import com.phungvanlong.trektoeic.webauthn.dto.request.UpdateWebAuthnCredentialRequest;
import com.phungvanlong.trektoeic.webauthn.dto.response.WebAuthnAssertionResult;
import com.phungvanlong.trektoeic.webauthn.dto.response.WebAuthnCredentialResponse;

import java.util.List;

public interface WebAuthnService {

    /**
     * Khởi tạo quá trình đăng ký Passkey mới qua Yubico WebAuthn Server.
     * Trả về chuỗi JSON options theo chuẩn navigator.credentials.create().
     */
    String startRegistration(Long userId, String credentialNickname);

    /**
     * Xác thực attestation phản hồi từ trình duyệt và lưu trữ khóa công khai COSE vào database.
     */
    WebAuthnCredentialResponse finishRegistration(Long userId, String credentialNickname, String credentialJson);

    /**
     * Khởi tạo quá trình xác thực Passkey cho ca dạy.
     * Trả về chuỗi JSON options theo chuẩn navigator.credentials.get().
     */
    String startAssertion(Long userId, Long shiftId);

    /**
     * Xác thực assertion chữ ký số phản hồi từ trình duyệt qua Yubico RelyingParty.finishAssertion().
     * Kiểm tra counter chống Replay/Clone attack và cập nhật last_used_at.
     */
    WebAuthnAssertionResult finishAssertion(Long userId, String credentialJson);

    /**
     * Lấy danh sách Passkey cá nhân của giảng viên (CC02).
     */
    List<WebAuthnCredentialResponse> getOwnCredentials(Long userId);

    /**
     * Giảng viên tự hủy liên kết Passkey (CC02).
     */
    void revokeOwnCredential(Long userId, Long credentialId);

    /**
     * Admin tra cứu toàn bộ Passkey của giảng viên toàn trung tâm (CC06).
     */
    List<WebAuthnCredentialResponse> getAllCredentialsForAdmin();

    /**
     * Admin khóa tạm thời Passkey nghi vấn (CC06).
     */
    void lockCredentialByAdmin(Long credentialId);

    /**
     * Admin chỉnh sửa thông tin hoặc trạng thái kích hoạt của Passkey (CC06).
     */
    WebAuthnCredentialResponse updateCredentialByAdmin(Long credentialId, UpdateWebAuthnCredentialRequest request);

    /**
     * Admin thu hồi vĩnh viễn Passkey khi giáo viên mất thiết bị (CC06).
     */
    void revokeCredentialByAdmin(Long credentialId);
}
