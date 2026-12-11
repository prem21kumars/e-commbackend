package com.ecommerce.modules.media.service;

import com.ecommerce.common.exception.BadRequestException;
import com.ecommerce.common.exception.ResourceNotFoundException;
import com.ecommerce.modules.media.dto.MediaUploadResponseDto;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
public class FileStorageService {

    private static final Set<String> ALLOWED_FOLDERS = Set.of("categories", "products", "general");
    private static final Map<String, String> CONTENT_TYPE_TO_EXT = Map.of(
            "image/jpeg", ".jpg",
            "image/jpg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp",
            "image/gif", ".gif"
    );
    private static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024; // 5 MB

    private Path uploadRootPath;

    public FileStorageService(@Value("${app.upload.dir:uploads}") String uploadDir) {
        this.uploadRootPath = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @PostConstruct
    public void init() {
        try {
            createRequiredFolders(uploadRootPath);
        } catch (IOException ex) {
            Path fallbackPath = Paths.get(System.getProperty("java.io.tmpdir"), "ecomm-uploads")
                    .toAbsolutePath()
                    .normalize();
            log.warn("Could not initialize upload directories at {} ({}). Falling back to {}",
                    uploadRootPath, ex.getMessage(), fallbackPath);
            this.uploadRootPath = fallbackPath;
            try {
                createRequiredFolders(this.uploadRootPath);
            } catch (IOException fallbackEx) {
                throw new IllegalStateException("Could not initialize upload directories", fallbackEx);
            }
        }
    }

    private void createRequiredFolders(Path rootPath) throws IOException {
        for (String folder : ALLOWED_FOLDERS) {
            Files.createDirectories(rootPath.resolve(folder));
        }
    }

    /**
     * Validates and stores an uploaded image into the sanitized folder and returns its public API URL.
     */
    public MediaUploadResponseDto storeImage(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please select an image file to upload.");
        }

        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new BadRequestException("Image file size exceeds the 5 MB limit.");
        }

        String sanitizedFolder = sanitizeFolder(folder);
        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase() : "";
        String extension = resolveExtension(file.getOriginalFilename(), contentType);

        String generatedFileName = UUID.randomUUID() + extension;
        Path targetFolder = uploadRootPath.resolve(sanitizedFolder).normalize();
        Path targetPath = targetFolder.resolve(generatedFileName).normalize();

        if (!targetPath.startsWith(uploadRootPath)) {
            throw new BadRequestException("Invalid upload file path.");
        }

        try {
            Files.createDirectories(targetFolder);
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            log.error("Failed to store uploaded image {}", generatedFileName, ex);
            throw new BadRequestException("Could not store uploaded image: " + ex.getMessage());
        }

        String imageUrl = "/api/v1/uploads/" + sanitizedFolder + "/" + generatedFileName;
        log.info("Stored uploaded image {} ({} bytes) at {}", generatedFileName, file.getSize(), imageUrl);

        return MediaUploadResponseDto.builder()
                .fileName(generatedFileName)
                .folder(sanitizedFolder)
                .imageUrl(imageUrl)
                .contentType(contentType)
                .size(file.getSize())
                .build();
    }

    /**
     * Loads a previously stored image resource safely.
     */
    public Resource loadImageAsResource(String folder, String fileName) {
        String sanitizedFolder = sanitizeFolder(folder);
        if (!StringUtils.hasText(fileName) || fileName.contains("..") || fileName.contains("/") || fileName.contains("\\")) {
            throw new BadRequestException("Invalid file name.");
        }

        Path filePath = uploadRootPath.resolve(sanitizedFolder).resolve(fileName).normalize();
        if (!filePath.startsWith(uploadRootPath)) {
            throw new BadRequestException("Invalid file path.");
        }

        try {
            Resource resource = new UrlResource(filePath.toUri());
            if (resource.exists() && resource.isReadable()) {
                return resource;
            }
        } catch (MalformedURLException ex) {
            log.warn("Malformed file URI for {}/{}", sanitizedFolder, fileName, ex);
        }
        throw new ResourceNotFoundException("Uploaded image", "fileName", fileName);
    }

    private String sanitizeFolder(String folder) {
        if (!StringUtils.hasText(folder)) {
            return "general";
        }
        String normalized = folder.trim().toLowerCase();
        return ALLOWED_FOLDERS.contains(normalized) ? normalized : "general";
    }

    private String resolveExtension(String originalFilename, String contentType) {
        if (CONTENT_TYPE_TO_EXT.containsKey(contentType)) {
            return CONTENT_TYPE_TO_EXT.get(contentType);
        }

        if (StringUtils.hasText(originalFilename)) {
            String lower = originalFilename.toLowerCase();
            for (String ext : Set.of(".jpg", ".jpeg", ".png", ".webp", ".gif")) {
                if (lower.endsWith(ext)) {
                    return ext.equals(".jpeg") ? ".jpg" : ext;
                }
            }
        }

        throw new BadRequestException("Unsupported image format. Allowed formats: JPG, PNG, WEBP, GIF.");
    }
}
