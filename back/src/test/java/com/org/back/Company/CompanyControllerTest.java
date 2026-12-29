package com.org.back.Company;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.org.back.controllers.CompanyController;
import com.org.back.dto.user.CompanyDto;
import com.org.back.mapper.CompanyMapperImpl;
import com.org.back.models.Company;
import com.org.back.models.User;
import com.org.back.security.jwt.JwtService;
import com.org.back.services.CompanyServiceImpl;

// The bodies are those the front's add and edit forms send.
@WebMvcTest(CompanyController.class)
@Import(CompanyMapperImpl.class)
class CompanyControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CompanyServiceImpl companyService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private AuthenticationProvider authenticationProvider;

    private User mockUser;

    @BeforeEach
    void setUp() {
        mockUser = new User();
        mockUser.setId(1L);
    }

    @Test
    @DisplayName("Adding a Company passes on every field of the front's form")
    void addCompany_passes_the_form_on() throws Exception {
        when(companyService.addCompany(any(Company.class), eq(1L))).thenReturn(
                new CompanyDto(7L, "Acme", "Suisse", "Genève", "1 rue du Lac", "Tech", null, Map.of("3", "Gold")));

        mockMvc.perform(post("/companies/").with(csrf()).with(user(mockUser))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"name": "Acme", "city": "Genève", "address": "1 rue du Lac", "country": "Suisse",
                         "contacts": [{"id": 5, "firstName": "Jean", "lastName": "Dupont"}],
                         "companies": [{"company": ""}],
                         "industry": "Tech", "customValues": {"3": "Gold"}}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(7))
                .andExpect(jsonPath("$.data.name").value("Acme"));

        ArgumentCaptor<Company> sent = ArgumentCaptor.forClass(Company.class);
        verify(companyService).addCompany(sent.capture(), eq(1L));
        assertForm(sent.getValue());
        assertNull(sent.getValue().getId());
    }

    @Test
    @DisplayName("Editing a Company passes on its id and every field of the front's form")
    void editCompany_passes_the_form_on() throws Exception {
        mockMvc.perform(patch("/companies/").with(csrf()).with(user(mockUser))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"id": 7, "name": "Acme", "city": "Genève", "address": "1 rue du Lac", "country": "Suisse",
                         "contacts": [{"id": 5, "firstName": "Jean", "lastName": "Dupont", "company": null}],
                         "industry": "Tech", "customValues": {"3": "Gold"}}
                        """))
                .andExpect(status().isNoContent());

        ArgumentCaptor<Company> sent = ArgumentCaptor.forClass(Company.class);
        verify(companyService).updateCompany(eq(1L), sent.capture());
        assertForm(sent.getValue());
        assertEquals(7L, sent.getValue().getId());
    }

    @Test
    @DisplayName("The id and the owner sent with a new Company are ignored")
    void addCompany_ignores_id_and_owner() throws Exception {
        mockMvc.perform(post("/companies/").with(csrf()).with(user(mockUser))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"id": 7, "name": "Acme", "user": {"id": 2}}
                        """))
                .andExpect(status().isCreated());

        ArgumentCaptor<Company> sent = ArgumentCaptor.forClass(Company.class);
        verify(companyService).addCompany(sent.capture(), eq(1L));
        assertNull(sent.getValue().getId());
        assertNull(sent.getValue().getUser());
        assertEquals(Map.of(), sent.getValue().getCustomValues());
    }

    @Test
    @DisplayName("The owner sent with an edited Company is ignored")
    void editCompany_ignores_owner() throws Exception {
        mockMvc.perform(patch("/companies/").with(csrf()).with(user(mockUser))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"id": 7, "name": "Acme", "user": {"id": 2}}
                        """))
                .andExpect(status().isNoContent());

        ArgumentCaptor<Company> sent = ArgumentCaptor.forClass(Company.class);
        verify(companyService).updateCompany(eq(1L), sent.capture());
        assertNull(sent.getValue().getUser());
        // Without contacts, the service must be able to tell "unchanged" from "none".
        assertNull(sent.getValue().getContacts());
    }

    @Test
    @DisplayName("An empty list of Contacts is passed on as empty")
    void editCompany_passes_an_empty_list_on() throws Exception {
        mockMvc.perform(patch("/companies/").with(csrf()).with(user(mockUser))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"id\": 7, \"name\": \"Acme\", \"contacts\": []}"))
                .andExpect(status().isNoContent());

        ArgumentCaptor<Company> sent = ArgumentCaptor.forClass(Company.class);
        verify(companyService).updateCompany(eq(1L), sent.capture());
        assertEquals(List.of(), sent.getValue().getContacts());
    }

    private void assertForm(Company company) {
        assertEquals("Acme", company.getName());
        assertEquals("Genève", company.getCity());
        assertEquals("1 rue du Lac", company.getAddress());
        assertEquals("Suisse", company.getCountry());
        assertEquals("Tech", company.getIndustry());
        assertEquals(Map.of("3", "Gold"), company.getCustomValues());
        // Only the id of a Contact is read.
        assertEquals(1, company.getContacts().size());
        assertEquals(5L, company.getContacts().getFirst().getId());
        assertNull(company.getContacts().getFirst().getFirstName());
    }
}
