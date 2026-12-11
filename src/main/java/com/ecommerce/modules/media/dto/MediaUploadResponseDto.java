package com.ecommerce.modules.media.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MediaUploadResponseDto {
    private String fileName;
    private String folder;
    private String imageUrl;
    private String contentType;
    private long size;
}
