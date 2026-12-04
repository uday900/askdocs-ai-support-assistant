package com.darla.askdocs.dto.common;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class UpdateAllowedOriginsRequest {

    @NotNull
    private List<@NotBlank String> allowedOrigins;
}
