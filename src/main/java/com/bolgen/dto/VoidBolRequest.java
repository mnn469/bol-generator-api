package com.bolgen.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class VoidBolRequest {

    @NotBlank(message = "Void reason is required")
    private String reason;
}
