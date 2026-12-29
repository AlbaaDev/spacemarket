package com.org.back.dto.user;

import java.util.List;
import java.util.Map;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

public record ContactCreateDto(
        @NotBlank(message = "First name cannot be blank") String firstName,
        @NotBlank(message = "Last name cannot be blank") String lastName,
        List<@Valid ContactPhoneCreateDto> phones,
        List<@Valid ContactEmailCreateDto> emails,
        CompanyRefDto company,
        String city,
        String address,
        String country,
        Map<String, Object> customValues) {}
