package com.phungvanlong.trektoeic.common.storage;

import lombok.*;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.SetBucketPolicyArgs;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@Slf4j
public class MinioConfig {

    @Value("${app.minio.endpoint:http://localhost:9000}")
    private String endpoint;

    @Value("${app.minio.access-key:minioadmin}")
    private String accessKey;

    @Value("${app.minio.secret-key:minioadmin}")
    private String secretKey;

    @Value("${app.minio.bucket-name:trek-toeic}")
    private String bucketName;

    @Value("${app.minio.private-bucket-name:trek-toeic-private}")
    private String privateBucketName;

    @Bean
    public MinioClient minioClient() {
        log.info("Initializing MinIO Client connected to endpoint: {}", endpoint);
        MinioClient client = MinioClient.builder()
            .endpoint(endpoint)
            .credentials(accessKey, secretKey)
            .build();

        // Tự động kiểm tra và cấu hình bucket + chính sách public read
        try {
            boolean bucketExists = client.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build());
            if (!bucketExists) {
                client.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
                log.info("Successfully created default MinIO bucket: {}", bucketName);
            }

            // Thiết lập chính sách public read (s3:GetObject) cho toàn bộ tài nguyên công khai trong bucket (courses, avatars, v.v.)
            String policy = """
                {
                    "Version": "2012-10-17",
                    "Statement": [
                        {
                            "Effect": "Allow",
                            "Principal": {"AWS": ["*"]},
                            "Action": ["s3:GetObject"],
                            "Resource": ["arn:aws:s3:::%s/*"]
                        }
                    ]
                }
                """.formatted(bucketName);
            client.setBucketPolicy(SetBucketPolicyArgs.builder().bucket(bucketName).config(policy).build());
            log.info("Configured public read policy for all assets in bucket: {}", bucketName);

            boolean privateBucketExists = client.bucketExists(BucketExistsArgs.builder().bucket(privateBucketName).build());
            if (!privateBucketExists) {
                client.makeBucket(MakeBucketArgs.builder().bucket(privateBucketName).build());
            }
            log.info("Initialized private MinIO bucket for restricted files: {}", privateBucketName);
        } catch (Exception e) {
            log.warn("MinIO bucket initialization notice: {}. Continuing application startup.", e.getMessage());
        }

        return client;
    }
}
