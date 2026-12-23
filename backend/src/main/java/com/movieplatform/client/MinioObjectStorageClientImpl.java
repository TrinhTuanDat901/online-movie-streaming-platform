package com.movieplatform.client;

import com.movieplatform.exception.AppException;
import com.movieplatform.exception.ErrorCode;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@Slf4j
@Component
@ConditionalOnProperty(name = "app.storage.mode", havingValue = "minio")
public class MinioObjectStorageClientImpl implements ObjectStorageClient {

    @Value("${app.storage.endpoint}")
    private String endpoint;

    @Value("${app.storage.access-key}")
    private String accessKey;

    @Value("${app.storage.secret-key}")
    private String secretKey;

    @Value("${app.storage.bucket}")
    private String bucket;

    @Value("${app.storage.public-base-url}")
    private String publicBaseUrl;

    private MinioClient minioClient;

    @PostConstruct
    void init() {
        this.minioClient = MinioClient.builder()
                .endpoint(endpoint)
                .credentials(accessKey, secretKey)
                .build();
        try {
            boolean exists = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
            if (!exists) {
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            }
        } catch (Exception e) {
            log.warn("MinIO bucket check warning: {}", e.getMessage());
        }
    }

    @Override
    public String uploadFile(String bucketFolder, MultipartFile file) {
        try {
            String original = file.getOriginalFilename() != null ? file.getOriginalFilename() : "file";
            String ext = original.contains(".") ? original.substring(original.lastIndexOf('.')).toLowerCase() : "";
            String objectKey = bucketFolder.replaceAll("^/+|/+$", "") + "/" + UUID.randomUUID() + ext;

            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectKey)
                    .stream(file.getInputStream(), file.getSize(), -1)
                    .contentType(file.getContentType() != null ? file.getContentType() : "application/octet-stream")
                    .build());

            return publicBaseUrl.replaceAll("/+$", "") + "/" + objectKey;
        } catch (Exception e) {
            throw new AppException(ErrorCode.UPLOAD_FAILED, "MinIO upload failed: " + e.getMessage());
        }
    }

    @Override
    public void deleteFile(String fileUrl) {
        if (fileUrl == null || !fileUrl.startsWith(publicBaseUrl)) return;
        try {
            String objectKey = fileUrl.substring(publicBaseUrl.length()).replaceAll("^/+", "");
            minioClient.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(objectKey).build());
        } catch (Exception e) {
            log.warn("MinIO delete failed: {}", e.getMessage());
        }
    }
}
