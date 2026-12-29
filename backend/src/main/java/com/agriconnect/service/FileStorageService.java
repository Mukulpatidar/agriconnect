package com.agriconnect.service;

import org.springframework.web.multipart.MultipartFile;
import java.nio.file.Path;

/**
 * Storage boundary for uploaded listing/requirement photos.
 * Local disk is used today; S3/Cloudinary can replace it later without changing controllers.
 */
public interface FileStorageService {
    String store(MultipartFile file, String folder);
    void delete(String photoUrl);
    Path getRootLocation();
}
