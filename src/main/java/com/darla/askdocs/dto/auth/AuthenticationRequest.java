package com.darla.askdocs.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AuthenticationRequest {

    @NotBlank(message = "Username is required")
    @Schema(example = "uday@darla.com")
    private String username;

    @Schema(example = "Test@1234")
    @NotBlank(message = "Password is required")
    private String password;
}
