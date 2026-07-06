package com.bolgen.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

// Sent back to client after successful login or register
@Getter
@Builder
@AllArgsConstructor
public class AuthResponse {

    private String token;
    private Long userId;
    private String name;
    private String email;
}
