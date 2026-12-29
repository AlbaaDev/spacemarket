package com.org.back.dto.user;

import java.util.List;
import java.util.Map;

/** contacts is the whole list: a Contact left out loses its Company. Without it, the links do not change. */
public record CompanyUpdateDto(
        Long id,
        String name,
        String country,
        String city,
        String address,
        String industry,
        List<ContactRefDto> contacts,
        Map<String, Object> customValues) {}
