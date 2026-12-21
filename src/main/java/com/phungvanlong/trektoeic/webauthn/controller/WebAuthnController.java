package com.phungvanlong.trektoeic.webauthn.controller;

import lombok.*;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import com.phungvanlong.trektoeic.common.util.SecurityUtils;
import com.phungvanlong.trektoeic.webauthn.dto.request.FinishAssertionRequest;
import com.phungvanlong.trektoeic.webauthn.dto.request.FinishRegistrationRequest;
import com.phungvanlong.trektoeic.webauthn.dto.request.StartAssertionRequest;
import com.phungvanlong.trektoeic.webauthn.dto.request.StartRegistrationRequest;
import com.phungvanlong.trektoeic.webauthn.dto.response.WebAuthnAssertionResult;
import com.phungvanlong.trektoeic.webauthn.dto.response.WebAuthnCredentialResponse;
import com.phungvanlong.trektoeic.webauthn.service.WebAuthnService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/webauthn", "/webauthn"})
@RequiredArgsConstructor
@Tag(name = "WebAuthn Passkey API", description = "Quản lý và xác thực Passkey FIDO2 (Yubico WebAuthn Server)")
public class WebAuthnController {

    private final WebAuthnService webAuthnService;

    @PostMapping("/registration/start")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @Operation(summary = "Khởi tạo đăng ký Passkey mới", description = "Tạo challenge và PublicKeyCredentialCreationOptions từ Yubico Server")
    public ResponseEntity<ApiResponse<String>> startRegistration(
            @Valid @RequestBody StartRegistrationRequest request
    ) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (userId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        String creationOptionsJson = webAuthnService.startRegistration(userId, request.getCredentialNickname());
        return ResponseEntity.ok(ApiResponse.success("Tạo challenge đăng ký Passkey thành công", creationOptionsJson));
    }

    @PostMapping("/registration/finish")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @Operation(summary = "Hoàn tất đăng ký Passkey", description = "Xác thực attestation từ trình duyệt và lưu khóa công khai COSE")
    public ResponseEntity<ApiResponse<WebAuthnCredentialResponse>> finishRegistration(
            @Valid @RequestBody FinishRegistrationRequest request
    ) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (userId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        WebAuthnCredentialResponse response = webAuthnService.finishRegistration(
                userId,
                request.getCredentialNickname(),
                request.getCredentialJson()
        );
        return ResponseEntity.ok(ApiResponse.success("Đăng ký thiết bị Passkey thành công", response));
    }

    @PostMapping("/assertion/start")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @Operation(summary = "Khởi tạo xác thực Passkey (Check-in/out)", description = "Tạo assertion challenge từ Yubico Server cho ca dạy")
    public ResponseEntity<ApiResponse<String>> startAssertion(
            @RequestBody(required = false) StartAssertionRequest request
    ) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (userId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        Long shiftId = (request != null) ? request.getShiftId() : null;
        String assertionOptionsJson = webAuthnService.startAssertion(userId, shiftId);
        return ResponseEntity.ok(ApiResponse.success("Tạo challenge xác thực Passkey thành công", assertionOptionsJson));
    }

    @PostMapping("/assertion/finish")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @Operation(summary = "Hoàn tất xác thực Passkey", description = "Thẩm định chữ ký số assertion từ trình duyệt qua Yubico Server")
    public ResponseEntity<ApiResponse<WebAuthnAssertionResult>> finishAssertion(
            @Valid @RequestBody FinishAssertionRequest request
    ) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (userId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        WebAuthnAssertionResult result = webAuthnService.finishAssertion(userId, request.getCredentialJson());
        return ResponseEntity.ok(ApiResponse.success("Xác thực Passkey thành công", result));
    }

    @GetMapping("/credentials")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @Operation(summary = "Danh sách Passkey cá nhân", description = "Lấy danh sách các thiết bị Passkey đang liên kết của giáo viên (CC02)")
    public ResponseEntity<ApiResponse<List<WebAuthnCredentialResponse>>> getOwnCredentials() {
        Long userId = SecurityUtils.getCurrentUserId();
        if (userId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        List<WebAuthnCredentialResponse> credentials = webAuthnService.getOwnCredentials(userId);
        return ResponseEntity.ok(ApiResponse.success(credentials));
    }

    @DeleteMapping("/credentials/{id}")
    @PreAuthorize("hasAnyRole('TEACHER', 'ADMIN')")
    @Operation(summary = "Hủy liên kết Passkey", description = "Giáo viên tự hủy một thiết bị Passkey khỏi tài khoản")
    public ResponseEntity<ApiResponse<Void>> revokeOwnCredential(@PathVariable Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        if (userId == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED);
        }
        webAuthnService.revokeOwnCredential(userId, id);
        return ResponseEntity.ok(ApiResponse.success("Hủy liên kết thiết bị Passkey thành công", null));
    }
}
