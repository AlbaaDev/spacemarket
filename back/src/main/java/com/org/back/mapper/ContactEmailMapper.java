package com.org.back.mapper;

import java.util.List;

import org.mapstruct.IterableMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.NullValueMappingStrategy;

import com.org.back.dto.user.ContactEmailCreateDto;
import com.org.back.dto.user.ContactEmailDto;
import com.org.back.dto.user.ContactEmailUpdateDto;
import com.org.back.models.ContactEmail;

@Mapper(componentModel = "spring")
public interface ContactEmailMapper {
    ContactEmailDto toContactEmailDTO(ContactEmail contactEmail);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "contact", ignore = true)
    @Mapping(target = "primary", source = "isPrimary")
    ContactEmail toEntity(ContactEmailCreateDto contactEmailCreateDto);

    @Mapping(target = "contact", ignore = true)
    @Mapping(target = "primary", source = "isPrimary")
    ContactEmail toEntity(ContactEmailUpdateDto contactEmailUpdateDto);

    // A Contact sent without emails has an empty list of them, not null.
    @IterableMapping(nullValueMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
    List<ContactEmail> toCreatedEntities(List<ContactEmailCreateDto> contactEmailCreateDtos);

    @IterableMapping(nullValueMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
    List<ContactEmail> toUpdatedEntities(List<ContactEmailUpdateDto> contactEmailUpdateDtos);
}
