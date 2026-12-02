package com.phungvanlong.trektoeic.payment.enums;

public enum ReconciliationType {
    AUTO,           // Tự động đối soát thành công qua Ngân hàng / SePay
    PENDING_MANUAL, // Chờ đối soát tiền mặt tại quầy
    MANUAL,         // Đã đối soát tay bởi Admin
    NEEDS_REVIEW,   // Chuyển khoản lỗi / thiếu tiền cần xử lý
    NONE
}
