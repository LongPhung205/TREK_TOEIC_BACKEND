package com.phungvanlong.trektoeic.webauthn.controller;

import lombok.*;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.phungvanlong.trektoeic.common.dto.ApiResponse;
import com.phungvanlong.trektoeic.webauthn.dto.request.UpdateWebAuthnCredentialRequest;
import com.phungvanlong.trektoeic.webauthn.dto.response.WebAuthnCredentialResponse;
import com.phungvanlong.trektoeic.webauthn.service.WebAuthnService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/admin/webauthn", "/admin/webauthn"})
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'ACADEMIC')")
@Tag(name = "Admin WebAuthn Passkey Management", description = "Quản lý và giám sát khóa bảo mật Passkey FIDO2 toàn trung tâm (CC06)")
public class AdminWebAuthnController {

    private final WebAuthnService webAuthnService;

    @GetMapping("/credentials")
    @Operation(summary = "Danh sách toàn bộ Passkey giảng viên (CC06)", description = "Hiển thị danh sách thiết bị, Signature Counter và tình trạng an toàn")
    public ResponseEntity<ApiResponse<List<WebAuthnCredentialResponse>>> getAllCredentials() {
        List<WebAuthnCredentialResponse> credentials = webAuthnService.getAllCredentialsForAdmin();
        return ResponseEntity.ok(ApiResponse.success(credentials));
    }

    @PutMapping("/credentials/{id}")
    @Operation(summary = "Chỉnh sửa thông tin và trạng thái khóa Passkey (CC06)", description = "Cập nhật tên thiết bị và trạng thái kích hoạt của Passkey")
    public ResponseEntity<ApiResponse<WebAuthnCredentialResponse>> updateCredential(
            @PathVariable Long id,
            @Valid @RequestBody UpdateWebAuthnCredentialRequest request
    ) {
        WebAuthnCredentialResponse response = webAuthnService.updateCredentialByAdmin(id, request);
        return ResponseEntity.ok(ApiResponse.success("Cập nhật thông tin thiết bị Passkey thành công", response));
    }

    @PutMapping("/credentials/{id}/lock")
    @Operation(summary = "Khóa tạm thời hoặc Mở khóa Passkey (CC06)", description = "Chuyển đổi trạng thái is_active của thiết bị nghi vấn")
    public ResponseEntity<ApiResponse<Void>> toggleLockCredential(@PathVariable Long id) {
        webAuthnService.lockCredentialByAdmin(id);
        return ResponseEntity.ok(ApiResponse.success("Cập nhật trạng thái khóa của thiết bị Passkey thành công", null));
    }

    @DeleteMapping("/credentials/{id}/revoke")
    @Operation(summary = "Thu hồi vĩnh viễn Passkey (CC06)", description = "Xóa vĩnh viễn khóa công khai khỏi hệ thống khi giáo viên báo mất máy")
    public ResponseEntity<ApiResponse<Void>> revokeCredential(@PathVariable Long id) {
        webAuthnService.revokeCredentialByAdmin(id);
        return ResponseEntity.ok(ApiResponse.success("Đã thu hồi vĩnh viễn thiết bị Passkey thành công", null));
    }
}
