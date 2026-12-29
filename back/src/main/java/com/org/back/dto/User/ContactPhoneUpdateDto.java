package com.org.back.dto.user;

import com.org.back.enums.PhoneType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ContactPhoneUpdateDto(
        Long id,
        @NotBlank(message = "Phone cannot be blank")
        @Size(min = 10, max = 12, message = "Phone number should be between 10 and 12") String phone,
        PhoneType type,
        boolean isPrimary) {}
