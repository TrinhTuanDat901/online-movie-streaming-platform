package com.movieplatform.client;

import com.movieplatform.exception.AppException;
import com.movieplatform.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "app.storage.mode", havingValue = "local", matchIfMissing = true)
public class LocalObjectStorageClientImpl implements ObjectStorageClient {

    @Value("${app.storage.local-dir:./uploads}")
    private String localDir;

    @Value("${app.storage.public-base-url:http://localhost:8080/uploads}")
    private String publicBaseUrl;

    @Override
    public String uploadFile(String bucketFolder, MultipartFile file) {
        try {
            String original = file.getOriginalFilename() != null ? file.getOriginalFilename() : "file";
            String safeExt = "";
            int dot = original.lastIndexOf('.');
            if (dot >= 0 && dot < original.length() - 1) {
                safeExt = original.substring(dot).replaceAll("[^a-zA-Z0-9.]", "").toLowerCase();
            }
            String filename = UUID.randomUUID() + safeExt;
            String cleanFolder = bucketFolder.replaceAll("^/+|/+$", "");
            Path targetDir = Paths.get(localDir, cleanFolder).toAbsolutePath().normalize();
            Files.createDirectories(targetDir);
            Path targetFile = targetDir.resolve(filename);
            Files.copy(file.getInputStream(), targetFile, StandardCopyOption.REPLACE_EXISTING);
            return publicBaseUrl.replaceAll("/+$", "") + "/" + cleanFolder + "/" + filename;
        } catch (IOException e) {
            throw new AppException(ErrorCode.UPLOAD_FAILED, "Không thể lưu tệp cục bộ: " + e.getMessage());
        }
    }

    @Override
    public void deleteFile(String fileUrl) {
        if (fileUrl == null || !fileUrl.startsWith(publicBaseUrl)) return;
        try {
            String relative = fileUrl.substring(publicBaseUrl.length()).replaceAll("^/+", "");
            Path target = Paths.get(localDir, relative).toAbsolutePath().normalize();
            Files.deleteIfExists(target);
        } catch (IOException ignored) {
        }
    }
}
