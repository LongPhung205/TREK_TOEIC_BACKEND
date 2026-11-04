package com.phungvanlong.trektoeic.common.storage;

import org.springframework.web.multipart.MultipartFile;

public interface FileStorageService {

    /**
     * Tải file lên storage theo thư mục chỉ định (ví dụ "avatars", "exams", "audio")
     *
     * @param folder thư mục con trong bucket
     * @param file   tệp dữ liệu multipart từ client
     * @return đường dẫn URL công khai để truy cập file
     */
    String uploadFile(String folder, MultipartFile file);

    /**
     * Xóa file khỏi storage bằng URL hoặc object name
     *
     * @param fileUrl URL hoặc key của object
     */
    void deleteFile(String fileUrl);
}

