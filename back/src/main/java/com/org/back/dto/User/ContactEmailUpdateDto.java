package com.org.back.dto.user;

import com.org.back.enums.EmailType;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record ContactEmailUpdateDto(
        Long id,
        @NotBlank(message = "Email cannot be blank") @Email(message = "Invalid email format") String email,
        EmailType type,
        boolean isPrimary) {}
