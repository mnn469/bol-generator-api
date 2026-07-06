package com.bolgen.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateCompanyRequest {

    @NotBlank(message = "Company name is required")
    private String name;

    @NotBlank(message = "Company code is required")
    @Size(max = 10, message = "Code must be 10 characters or less")
    private String code;

    private Integer startingNumber = 1;
    private Integer padding = 6;
}
