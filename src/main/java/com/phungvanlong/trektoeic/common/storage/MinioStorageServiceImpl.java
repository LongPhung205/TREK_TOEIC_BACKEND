package com.phungvanlong.trektoeic.common.storage;

import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class MinioStorageServiceImpl implements FileStorageService {

    private final MinioClient minioClient;

    @Value("${app.minio.bucket-name:trek-toeic}")
    private String bucketName;

    @Value("${app.minio.public-url:http://localhost:9000/trek-toeic}")
    private String publicUrl;

    private static final List<String> ALLOWED_IMAGE_EXTENSIONS = List.of(".jpg", ".jpeg", ".png", ".webp");
    private static final long MAX_IMAGE_SIZE = 10 * 1024 * 1024; // 10MB

    @Override
    public String uploadFile(String folder, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new AppException(ErrorCode.INVALID_KEY, "File tải lên không được để trống");
        }

        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw new AppException(ErrorCode.FILE_TOO_LARGE);
        }

        String originalFilename = file.getOriginalFilename();
        String extension = getFileExtension(originalFilename);

        if (!ALLOWED_IMAGE_EXTENSIONS.contains(extension.toLowerCase())) {
            throw new AppException(ErrorCode.FILE_INVALID_FORMAT);
        }

        String uniqueFileName = UUID.randomUUID() + extension;
        String objectName = folder != null && !folder.isBlank()
                ? folder.replaceAll("^/|/$", "") + "/" + uniqueFileName
                : uniqueFileName;

        try (InputStream inputStream = file.getInputStream()) {
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucketName)
                            .object(objectName)
                            .stream(inputStream, file.getSize(), -1)
                            .contentType(file.getContentType() != null ? file.getContentType() : "application/octet-stream")
                            .build()
            );

            log.info("Successfully uploaded file to MinIO: bucket={}, object={}", bucketName, objectName);
            return publicUrl.replaceAll("/$", "") + "/" + objectName;
        } catch (AppException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to upload file to MinIO: {}", e.getMessage(), e);
            throw new AppException(ErrorCode.FILE_STORAGE_FAILED, "Lỗi trong quá trình tải tệp lên hệ thống lưu trữ");
        }
    }

    @Override
    public void deleteFile(String fileUrl) {
        if (fileUrl == null || fileUrl.isBlank()) {
            return;
        }

        try {
            String objectName = extractObjectNameFromUrl(fileUrl);
            if (objectName != null && !objectName.isBlank()) {
                minioClient.removeObject(
                        RemoveObjectArgs.builder()
                                .bucket(bucketName)
                                .object(objectName)
                                .build()
                );
                log.info("Successfully deleted object from MinIO: {}", objectName);
            }
        } catch (Exception e) {
            log.warn("Could not delete file from MinIO (url={}): {}", fileUrl, e.getMessage());
        }
    }

    private String getFileExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf("."));
    }

    private String extractObjectNameFromUrl(String fileUrl) {
        String cleanPublicUrl = publicUrl.replaceAll("/$", "");
        if (fileUrl.startsWith(cleanPublicUrl)) {
            String relative = fileUrl.substring(cleanPublicUrl.length());
            return relative.replaceAll("^/", "");
        }
        return fileUrl;
    }
}

