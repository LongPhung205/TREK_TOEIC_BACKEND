package com.phungvanlong.trektoeic.common.storage;

import lombok.*;
import lombok.RequiredArgsConstructor;
import com.phungvanlong.trektoeic.common.exception.AppException;
import com.phungvanlong.trektoeic.common.exception.ErrorCode;
import io.minio.MinioClient;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.Http;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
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

    @Value("${app.minio.private-bucket-name:trek-toeic-private}")
    private String privateBucketName;

    @Value("${app.minio.public-url:http://localhost:9000/trek-toeic}")
    private String publicUrl;

    private static final List<String> ALLOWED_IMAGE_EXTENSIONS = List.of(".jpg", ".jpeg", ".png", ".webp", ".gif");
    private static final List<String> ALLOWED_AUDIO_EXTENSIONS = List.of(".mp3", ".wav", ".m4a", ".aac", ".ogg");
    private static final List<String> ALLOWED_VIDEO_EXTENSIONS = List.of(".mp4", ".webm");
    private static final List<String> ALLOWED_DOCUMENT_EXTENSIONS = List.of(".pdf", ".doc", ".docx", ".ppt", ".pptx", ".xls", ".xlsx", ".txt", ".csv");
    private static final long MAX_IMAGE_SIZE = 10 * 1024 * 1024; // 10MB
    private static final long MAX_AUDIO_SIZE = 30 * 1024 * 1024; // 30MB
    private static final long MAX_VIDEO_SIZE = 100 * 1024 * 1024; // 100MB
    private static final long MAX_DOCUMENT_SIZE = 50 * 1024 * 1024; // 50MB

    @Override
    public String uploadFile(String folder, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new AppException(ErrorCode.INVALID_KEY, "File tải lên không được để trống");
        }

        String originalFilename = file.getOriginalFilename();
        String extension = getFileExtension(originalFilename).toLowerCase();

        if (ALLOWED_IMAGE_EXTENSIONS.contains(extension)) {
            if (file.getSize() > MAX_IMAGE_SIZE) {
                throw new AppException(ErrorCode.FILE_TOO_LARGE);
            }
        } else if (ALLOWED_AUDIO_EXTENSIONS.contains(extension)) {
            if (file.getSize() > MAX_AUDIO_SIZE) {
                throw new AppException(ErrorCode.AUDIO_FILE_TOO_LARGE);
            }
        } else if (ALLOWED_VIDEO_EXTENSIONS.contains(extension)) {
            if (file.getSize() > MAX_VIDEO_SIZE) {
                throw new AppException(ErrorCode.FILE_TOO_LARGE);
            }
        } else if (ALLOWED_DOCUMENT_EXTENSIONS.contains(extension)) {
            if (file.getSize() > MAX_DOCUMENT_SIZE) {
                throw new AppException(ErrorCode.FILE_TOO_LARGE);
            }
        } else {
            throw new AppException(ErrorCode.FILE_INVALID_FORMAT);
        }

        return doUpload(folder, file, extension);
    }

    @Override
    public String uploadPrivateFile(String folder, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new AppException(ErrorCode.INVALID_KEY, "Homework file cannot be empty");
        }
        String extension = getFileExtension(file.getOriginalFilename()).toLowerCase();
        if (!ALLOWED_DOCUMENT_EXTENSIONS.contains(extension)) {
            throw new AppException(ErrorCode.FILE_INVALID_FORMAT);
        }
        if (file.getSize() > MAX_DOCUMENT_SIZE) {
            throw new AppException(ErrorCode.FILE_TOO_LARGE);
        }

        String uniqueFileName = UUID.randomUUID() + extension;
        String objectName = folder != null && !folder.isBlank()
            ? folder.replaceAll("^/|/$", "") + "/" + uniqueFileName
            : uniqueFileName;
        try (InputStream inputStream = file.getInputStream()) {
            minioClient.putObject(PutObjectArgs.builder()
                .bucket(privateBucketName)
                .object(objectName)
                .stream(inputStream, file.getSize(), -1L)
                .contentType(file.getContentType() != null ? file.getContentType() : "application/octet-stream")
                .build());
            return "private://" + objectName;
        } catch (Exception e) {
            log.error("Failed to upload private homework file: {}", e.getMessage(), e);
            throw new AppException(ErrorCode.FILE_STORAGE_FAILED, "Could not store private homework file");
        }
    }

    @Override
    public String createPrivateDownloadUrl(String objectName) {
        String key = objectName != null && objectName.startsWith("private://")
            ? objectName.substring("private://".length()) : objectName;
        if (key == null || key.isBlank()) {
            throw new AppException(ErrorCode.INVALID_KEY);
        }
        try {
            return minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                .method(Http.Method.GET)
                .bucket(privateBucketName)
                .object(key)
                .expiry(600)
                .build());
        } catch (Exception e) {
            log.error("Failed to create private homework download URL: {}", e.getMessage(), e);
            throw new AppException(ErrorCode.FILE_STORAGE_FAILED, "Could not create a secure homework download link");
        }
    }

    @Override
    public String uploadMedia(String folder, MultipartFile file, String mediaType) {
        if (file == null || file.isEmpty()) {
            throw new AppException(ErrorCode.INVALID_KEY, "File tải lên không được để trống");
        }

        if (mediaType == null || mediaType.isBlank()) {
            throw new AppException(ErrorCode.MEDIA_TYPE_NOT_SUPPORTED);
        }

        String originalFilename = file.getOriginalFilename();
        String extension = getFileExtension(originalFilename).toLowerCase();

        if ("image".equalsIgnoreCase(mediaType)) {
            if (!ALLOWED_IMAGE_EXTENSIONS.contains(extension)) {
                throw new AppException(ErrorCode.FILE_INVALID_FORMAT);
            }
            if (file.getSize() > MAX_IMAGE_SIZE) {
                throw new AppException(ErrorCode.FILE_TOO_LARGE);
            }
        } else if ("audio".equalsIgnoreCase(mediaType)) {
            if (!ALLOWED_AUDIO_EXTENSIONS.contains(extension)) {
                throw new AppException(ErrorCode.AUDIO_FILE_INVALID_FORMAT);
            }
            if (file.getSize() > MAX_AUDIO_SIZE) {
                throw new AppException(ErrorCode.AUDIO_FILE_TOO_LARGE);
            }
        } else {
            throw new AppException(ErrorCode.MEDIA_TYPE_NOT_SUPPORTED);
        }

        return doUpload(folder, file, extension);
    }

    private String doUpload(String folder, MultipartFile file, String extension) {
        String uniqueFileName = UUID.randomUUID() + extension;
        String objectName = folder != null && !folder.isBlank()
            ? folder.replaceAll("^/|/$", "") + "/" + uniqueFileName
            : uniqueFileName;

        try (InputStream inputStream = file.getInputStream()) {
            minioClient.putObject(
                PutObjectArgs.builder()
                    .bucket(bucketName)
                    .object(objectName)
                    .stream(inputStream, file.getSize(), -1L)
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
