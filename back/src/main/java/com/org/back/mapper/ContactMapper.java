package com.org.back.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import com.org.back.dto.user.ContactCreateDto;
import com.org.back.dto.user.ContactDto;
import com.org.back.dto.user.ContactUpdateDto;
import com.org.back.models.Contact;

@Mapper(componentModel = "spring", uses = {CompanyMapper.class, ContactEmailMapper.class, ContactPhoneMapper.class})
public interface ContactMapper {

    ContactDto toContactDTO(Contact contact);

    Contact toEntity(ContactDto contactDTO, @MappingTarget Contact contact);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "opportunities", ignore = true)
    @Mapping(target = "user", ignore = true)
    Contact toEntity(ContactCreateDto contactCreateDto);

    @Mapping(target = "opportunities", ignore = true)
    @Mapping(target = "user", ignore = true)
    Contact toEntity(ContactUpdateDto contactUpdateDto);
}
