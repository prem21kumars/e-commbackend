package com.ecommerce.modules.product.dto;

import com.ecommerce.modules.product.entity.ShareChannel;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ShareProductRequest {

    private ShareChannel channel;

    @Size(max = 250, message = "Client origin URL cannot exceed 250 characters")
    private String clientOrigin;
}
