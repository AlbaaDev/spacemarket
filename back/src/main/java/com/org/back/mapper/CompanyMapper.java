package com.org.back.mapper;

import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

import com.org.back.dto.user.CompanyCreateDto;
import com.org.back.dto.user.CompanyDto;
import com.org.back.dto.user.CompanyRefDto;
import com.org.back.dto.user.CompanyUpdateDto;
import com.org.back.dto.user.ContactDto;
import com.org.back.dto.user.ContactRefDto;
import com.org.back.models.Company;
import com.org.back.models.Contact;

@Mapper(componentModel = "spring")
public interface CompanyMapper {
    
    @Mapping(source = "contacts", target = "contacts", qualifiedByName = "ignoreCompany")
    CompanyDto toCompanyDTO(Company company);
    
    @Named("ignoreCompany")
    @Mapping(target = "company", ignore = true)
    ContactDto toContactDTOIgnoreCompany(Contact contact);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", ignore = true)
    Company toEntity(CompanyCreateDto companyCreateDto);

    @Mapping(target = "user", ignore = true)
    Company toEntity(CompanyUpdateDto companyUpdateDto);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    Company toEntity(CompanyRefDto companyRefDto);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "id", source = "id")
    Contact toEntity(ContactRefDto contactRefDto);
}
