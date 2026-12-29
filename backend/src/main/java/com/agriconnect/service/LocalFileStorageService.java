package com.agriconnect.service;

import com.agriconnect.exception.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class LocalFileStorageService implements FileStorageService {
    private static final Logger log = LoggerFactory.getLogger(LocalFileStorageService.class);
    public static final long MAX_FILE_SIZE_BYTES = 5L * 1024L * 1024L;
    private static final String PUBLIC_PREFIX = "/uploads/";

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg", "image/jpg", "image/png", "image/webp"
    );
    private static final Map<String, String> CONTENT_TYPE_TO_EXT = Map.of(
            "image/jpeg", "jpg",
            "image/jpg", "jpg",
            "image/png", "png",
            "image/webp", "webp"
    );

    private final Path rootLocation;

    public LocalFileStorageService(@Value("${app.upload.dir:./uploads}") String uploadDir) {
        this.rootLocation = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.rootLocation);
        } catch (IOException e) {
            throw new IllegalStateException("Could not initialize upload directory: " + this.rootLocation, e);
        }
    }

    @Override
    public String store(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("Please select a photo file. / कृपया एक फोटो चुनें।");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw ApiException.badRequest("File is too large. Maximum size is 5 MB. / फ़ाइल बहुत बड़ी है। अधिकतम आकार 5 MB है।");
        }

        String ext = validateAndResolveExtension(file);
        String safeFolder = sanitizeFolder(folder);
        String filename = UUID.randomUUID() + "." + ext;

        try {
            Path targetDir = rootLocation.resolve(safeFolder).normalize();
            if (!targetDir.startsWith(rootLocation)) {
                throw ApiException.badRequest("Invalid upload path. / अमान्य अपलोड पथ।");
            }
            Files.createDirectories(targetDir);

            Path targetFile = targetDir.resolve(filename).normalize();
            if (!targetFile.startsWith(targetDir)) {
                throw ApiException.badRequest("Invalid upload filename. / अमान्य फ़ाइल नाम।");
            }

            try (InputStream in = file.getInputStream()) {
                byte[] header = in.readNBytes(16);
                if (!matchesImageSignature(header, ext)) {
                    throw ApiException.badRequest(
                            "Invalid image file content. Only JPG, PNG, and WebP are allowed. / अमान्य फ़ोटो फ़ाइल। केवल JPG, PNG और WebP की अनुमति है।"
                    );
                }
            }

            try (InputStream in = file.getInputStream()) {
                Files.copy(in, targetFile, StandardCopyOption.REPLACE_EXISTING);
            }
            return PUBLIC_PREFIX + safeFolder + "/" + filename;
        } catch (ApiException e) {
            throw e;
        } catch (IOException e) {
            log.error("Failed to store uploaded photo in {}", safeFolder, e);
            throw ApiException.badRequest("Could not save photo. Please try again. / फ़ोटो सेव नहीं हो सकी। कृपया फिर कोशिश करें।");
        }
    }

    @Override
    public void delete(String photoUrl) {
        if (photoUrl == null || !photoUrl.startsWith(PUBLIC_PREFIX)) {
            return; // External URL-photo records only remove DB entry
        }
        String relative = photoUrl.substring(PUBLIC_PREFIX.length());
        if (relative.isBlank() || relative.contains("..")) {
            return;
        }
        Path target = rootLocation.resolve(relative).normalize();
        if (!target.startsWith(rootLocation)) {
            return;
        }
        try {
            Files.deleteIfExists(target);
        } catch (IOException e) {
            log.warn("Could not delete stored photo file: {}", target, e);
        }
    }

    @Override
    public Path getRootLocation() {
        return rootLocation;
    }

    private String validateAndResolveExtension(MultipartFile file) {
        String contentType = file.getContentType() == null
                ? ""
                : file.getContentType().toLowerCase(Locale.ROOT).trim();
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().trim();
        String extFromName = extractExtension(original);

        boolean contentTypeAllowed = ALLOWED_CONTENT_TYPES.contains(contentType);
        boolean extAllowed = ALLOWED_EXTENSIONS.contains(extFromName);

        if (!contentTypeAllowed && !extAllowed) {
            throw ApiException.badRequest(
                    "Only JPG, PNG, and WebP photos are allowed. / केवल JPG, PNG और WebP फ़ोटो की अनुमति है।"
            );
        }
        if (!extFromName.isEmpty() && !extAllowed) {
            throw ApiException.badRequest(
                    "Only JPG, PNG, and WebP photos are allowed. / केवल JPG, PNG और WebP फ़ोटो की अनुमति है।"
            );
        }
        if (!contentType.isEmpty() && !contentTypeAllowed && !contentType.equals("application/octet-stream")) {
            throw ApiException.badRequest(
                    "Only JPG, PNG, and WebP photos are allowed. / केवल JPG, PNG और WebP फ़ोटो की अनुमति है।"
            );
        }

        if (contentTypeAllowed) {
            return CONTENT_TYPE_TO_EXT.get(contentType);
        }
        return extFromName.equals("jpeg") ? "jpg" : extFromName;
    }

    private String extractExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return "";
        }
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private String sanitizeFolder(String folder) {
        String cleaned = folder == null ? "" : folder.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]", "");
        if (cleaned.isEmpty()) {
            throw ApiException.badRequest("Invalid upload folder.");
        }
        return cleaned;
    }

    private boolean matchesImageSignature(byte[] b, String ext) {
        if (b == null || b.length < 4) return false;
        return switch (ext) {
            case "jpg" -> (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF;
            case "png" -> b.length >= 8
                    && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G'
                    && (b[4] & 0xFF) == 0x0D && (b[5] & 0xFF) == 0x0A && (b[6] & 0xFF) == 0x1A && (b[7] & 0xFF) == 0x0A;
            case "webp" -> b.length >= 12
                    && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                    && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P';
            default -> false;
        };
    }
}
