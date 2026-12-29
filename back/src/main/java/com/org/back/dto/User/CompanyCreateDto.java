package com.org.back.dto.user;

import java.util.Map;

/** Contacts are not read here: a Contact names its Company, not the other way round. */
public record CompanyCreateDto(
        String name,
        String country,
        String city,
        String address,
        String industry,
        Map<String, Object> customValues) {}
