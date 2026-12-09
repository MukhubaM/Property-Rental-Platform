package propertyrental.platform.inquiry.api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateInquiryRequest(

        // Until authentication exists the sender comes from the body, we will move it to the signed-in user later
        @NotNull(message = "senderId must not be null")
        UUID senderId,

        @NotBlank(message = "message must not be blank")
        @Size(max = 2000, message = "message must be at most 2000 characters")
        String message
) {}