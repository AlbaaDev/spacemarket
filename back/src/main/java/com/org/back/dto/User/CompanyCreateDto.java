package com.org.back.dto.user;

import java.util.List;
import java.util.Map;

public record CompanyCreateDto(
        String name,
        String country,
        String city,
        String address,
        String industry,
        List<ContactRefDto> contacts,
        Map<String, Object> customValues) {}
