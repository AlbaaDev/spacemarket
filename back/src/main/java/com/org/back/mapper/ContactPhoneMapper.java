package com.org.back.mapper;

import java.util.List;

import com.org.back.dto.user.ContactPhoneCreateDto;
import com.org.back.dto.user.ContactPhoneDto;
import com.org.back.dto.user.ContactPhoneUpdateDto;
import com.org.back.models.ContactPhone;
import org.mapstruct.IterableMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.NullValueMappingStrategy;

@Mapper(componentModel = "spring")
public interface ContactPhoneMapper {
    ContactPhoneDto toContactPhoneDTO(ContactPhone contactPhone);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "contact", ignore = true)
    @Mapping(target = "primary", source = "isPrimary")
    ContactPhone toEntity(ContactPhoneCreateDto contactPhoneCreateDto);

    @Mapping(target = "contact", ignore = true)
    @Mapping(target = "primary", source = "isPrimary")
    ContactPhone toEntity(ContactPhoneUpdateDto contactPhoneUpdateDto);

    // A Contact sent without phones has an empty list of them, not null.
    @IterableMapping(nullValueMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
    List<ContactPhone> toCreatedEntities(List<ContactPhoneCreateDto> contactPhoneCreateDtos);

    @IterableMapping(nullValueMappingStrategy = NullValueMappingStrategy.RETURN_DEFAULT)
    List<ContactPhone> toUpdatedEntities(List<ContactPhoneUpdateDto> contactPhoneUpdateDtos);
}
