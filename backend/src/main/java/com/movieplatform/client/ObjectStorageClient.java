package com.movieplatform.client;

import org.springframework.web.multipart.MultipartFile;

public interface ObjectStorageClient {
    String uploadFile(String bucketFolder, MultipartFile file);
    void deleteFile(String fileUrl);
}
