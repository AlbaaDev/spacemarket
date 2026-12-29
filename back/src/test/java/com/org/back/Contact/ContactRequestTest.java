package com.org.back.Contact;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.org.back.controllers.ContactController;
import com.org.back.enums.EmailType;
import com.org.back.enums.PhoneType;
import com.org.back.mapper.CompanyMapperImpl;
import com.org.back.mapper.ContactEmailMapperImpl;
import com.org.back.mapper.ContactMapperImpl;
import com.org.back.mapper.ContactPhoneMapperImpl;
import com.org.back.models.Contact;
import com.org.back.models.User;
import com.org.back.security.jwt.JwtService;
import com.org.back.services.ContactServiceImpl;

// What reaches the service from the bodies the front's add and edit forms send.
@WebMvcTest(ContactController.class)
@Import({ ContactMapperImpl.class, CompanyMapperImpl.class, ContactEmailMapperImpl.class, ContactPhoneMapperImpl.class })
class ContactRequestTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ContactServiceImpl contactService;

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
    @DisplayName("Adding a Contact passes on every field of the front's form")
    void addContact_passes_the_form_on() throws Exception {
        send(post("/contacts/"), """
                {"firstName": "Jean", "lastName": "Dupont", "city": "Genève", "address": "1 rue du Lac", "country": "Suisse",
                 "company": {"id": 20, "name": "Acme", "contacts": [], "customValues": {}},
                 "emails": [{"email": "jean@dupont.fr", "type": "WORK", "isPrimary": false}],
                 "phones": [{"phone": "0102030405", "type": "HOME", "isPrimary": false}],
                 "customValues": {"3": "Gold"}}
                """).andExpect(status().isCreated());

        Contact sent = added();
        assertNull(sent.getId());
        assertForm(sent);
    }

    @Test
    @DisplayName("Editing a Contact passes on its ids and every field of the front's form")
    void updateContact_passes_the_form_on() throws Exception {
        send(patch("/contacts/"), """
                {"id": 10, "firstName": "Jean", "lastName": "Dupont", "city": "Genève", "address": "1 rue du Lac", "country": "Suisse",
                 "company": {"id": 20, "name": "Acme", "contacts": null, "customValues": {}},
                 "emails": [{"id": 30, "email": "jean@dupont.fr", "type": "WORK", "isPrimary": true}],
                 "phones": [{"id": 40, "phone": "0102030405", "type": "HOME", "isPrimary": true}],
                 "customValues": {"3": "Gold"}}
                """).andExpect(status().isNoContent());

        Contact sent = updated();
        assertEquals(10L, sent.getId());
        assertEquals(30L, sent.getEmails().getFirst().getId());
        assertEquals(40L, sent.getPhones().getFirst().getId());
        assertTrue(sent.getEmails().getFirst().isPrimary());
        assertTrue(sent.getPhones().getFirst().isPrimary());
        assertForm(sent);
    }

    @Test
    @DisplayName("The owner and the Opportunities sent with a Contact are ignored")
    void owner_is_ignored() throws Exception {
        String body = """
                {"id": 10, "firstName": "Jean", "lastName": "Dupont", "user": {"id": 2}, "opportunities": [{"id": 50}]}
                """;
        send(post("/contacts/"), body).andExpect(status().isCreated());
        send(patch("/contacts/"), body).andExpect(status().isNoContent());

        for (Contact sent : List.of(added(), updated())) {
            assertNull(sent.getUser());
            assertEquals(List.of(), sent.getOpportunities());
        }
    }

    @Test
    @DisplayName("The ids sent with a new Contact, its emails and its phones are ignored")
    void addContact_ignores_ids() throws Exception {
        send(post("/contacts/"), """
                {"id": 10, "firstName": "Jean", "lastName": "Dupont",
                 "emails": [{"id": 30, "email": "jean@dupont.fr"}], "phones": [{"id": 40, "phone": "0102030405"}]}
                """).andExpect(status().isCreated());

        Contact sent = added();
        assertNull(sent.getId());
        assertNull(sent.getEmails().getFirst().getId());
        assertNull(sent.getPhones().getFirst().getId());
    }

    @Test
    @DisplayName("A Contact sent without Company, emails, phones nor custom values has none")
    void missing_fields_are_empty() throws Exception {
        String body = """
                {"id": 10, "firstName": "Jean", "lastName": "Dupont", "company": null}
                """;
        send(post("/contacts/"), body).andExpect(status().isCreated());
        send(patch("/contacts/"), body).andExpect(status().isNoContent());

        for (Contact sent : List.of(added(), updated())) {
            assertNull(sent.getCompany());
            assertEquals(List.of(), sent.getEmails());
            assertEquals(List.of(), sent.getPhones());
            assertEquals(Map.of(), sent.getCustomValues());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"id\": 10, \"firstName\": \" \", \"lastName\": \"Dupont\"}",
            "{\"id\": 10, \"firstName\": \"Jean\"}",
            "{\"id\": 10, \"firstName\": \"Jean\", \"lastName\": \"Dupont\", \"emails\": [{\"email\": \" \"}]}",
            "{\"id\": 10, \"firstName\": \"Jean\", \"lastName\": \"Dupont\", \"emails\": [{\"email\": \"jean\"}]}",
            "{\"id\": 10, \"firstName\": \"Jean\", \"lastName\": \"Dupont\", \"phones\": [{\"phone\": \"0102\"}]}",
    })
    @DisplayName("A Contact without a first name, a last name, or with an invalid email or phone is refused")
    void invalid_contact_is_refused(String body) throws Exception {
        send(post("/contacts/"), body).andExpect(status().isBadRequest());
        send(patch("/contacts/"), body).andExpect(status().isBadRequest());

        verify(contactService, never()).addContact(any(), any());
        verify(contactService, never()).updateContact(any(), any());
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mockMvc.perform(request.with(csrf()).with(user(mockUser))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private Contact added() throws Exception {
        ArgumentCaptor<Contact> sent = ArgumentCaptor.forClass(Contact.class);
        verify(contactService).addContact(eq(1L), sent.capture());
        return sent.getValue();
    }

    private Contact updated() throws Exception {
        ArgumentCaptor<Contact> sent = ArgumentCaptor.forClass(Contact.class);
        verify(contactService).updateContact(eq(1L), sent.capture());
        return sent.getValue();
    }

    private void assertForm(Contact contact) {
        assertEquals("Jean", contact.getFirstName());
        assertEquals("Dupont", contact.getLastName());
        assertEquals("Genève", contact.getCity());
        assertEquals("1 rue du Lac", contact.getAddress());
        assertEquals("Suisse", contact.getCountry());
        assertEquals(20L, contact.getCompany().getId());
        assertEquals(Map.of("3", "Gold"), contact.getCustomValues());
        assertEquals("jean@dupont.fr", contact.getEmails().getFirst().getEmail());
        assertEquals(EmailType.WORK, contact.getEmails().getFirst().getType());
        assertEquals("0102030405", contact.getPhones().getFirst().getPhone());
        assertEquals(PhoneType.HOME, contact.getPhones().getFirst().getType());
    }
}
