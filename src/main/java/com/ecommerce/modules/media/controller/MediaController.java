package com.ecommerce.modules.media.controller;

import com.ecommerce.common.response.ApiResponse;
import com.ecommerce.modules.media.dto.MediaUploadResponseDto;
import com.ecommerce.modules.media.service.FileStorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.concurrent.TimeUnit;

@RestController
@RequiredArgsConstructor
@Tag(name = "Media & Image Uploads", description = "Endpoints for uploading and serving product & category images")
public class MediaController {

    private final FileStorageService fileStorageService;

    @PostMapping(value = "/api/v1/admin/uploads/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @Operation(summary = "Upload Image (Admin)", description = "Uploads a category or product image (JPG, PNG, WEBP, GIF up to 5MB) and returns its public URL")
    public ResponseEntity<ApiResponse<MediaUploadResponseDto>> uploadImage(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "folder", defaultValue = "general") String folder
    ) {
        MediaUploadResponseDto result = fileStorageService.storeImage(file, folder);
        return ResponseEntity.ok(ApiResponse.success("Image uploaded successfully", result));
    }

    @GetMapping({"/api/v1/uploads/{folder}/{fileName:.+}", "/uploads/{folder}/{fileName:.+}"})
    @Operation(summary = "Serve Uploaded Image", description = "Serves a previously uploaded product or category image")
    public ResponseEntity<Resource> serveUploadedImage(
            @PathVariable String folder,
            @PathVariable String fileName
    ) {
        Resource resource = fileStorageService.loadImageAsResource(folder, fileName);
        MediaType mediaType = MediaTypeFactory.getMediaType(resource)
                .orElse(MediaType.APPLICATION_OCTET_STREAM);

        return ResponseEntity.ok()
                .contentType(mediaType)
                .cacheControl(CacheControl.maxAge(30, TimeUnit.DAYS).cachePublic())
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + resource.getFilename() + "\"")
                .body(resource);
    }
}
