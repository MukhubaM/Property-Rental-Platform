package propertyrental.platform.identity.api.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
        @NotBlank(message = "fullName must not be blank")
        @Size(max = 150, message = "fullName must be at most 150 characters")
        String fullName,

        @NotBlank(message = "email must not be blank")
        @Email(message = "email must be a valid email address")
        @Size(max = 255, message = "email must be at most 255 characters")
        String email,

        // BCrypt only uses the first 72 bytes, longer passwords are rejected
        @NotBlank(message = "password must not be blank")
        @Size(min = 8, max = 72, message = "password must be between 8 and 72 characters")
        String password,

        @Size(max = 20, message = "phoneNumber must be at most 20 characters")
        String phoneNumber
) {

    // Records print every field by default. Keep the password out of any log line.
    @Override
    public String toString() {

        return "CreateUserRequest[fullName=" + fullName + ", email=" + email
                + ", password=***, phoneNumber=" + phoneNumber + "]";
    }
}
