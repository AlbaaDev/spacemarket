package com.org.back.Contact;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.org.back.dto.user.CompanyDto;
import com.org.back.dto.user.ContactDto;
import com.org.back.enums.EmailType;
import com.org.back.enums.PhoneType;
import com.org.back.exceptions.EntityNotFoundException;
import com.org.back.mapper.CompanyMapperImpl;
import com.org.back.mapper.ContactEmailMapperImpl;
import com.org.back.mapper.ContactMapperImpl;
import com.org.back.mapper.ContactPhoneMapperImpl;
import com.org.back.models.Company;
import com.org.back.models.Contact;
import com.org.back.models.ContactEmail;
import com.org.back.models.ContactPhone;
import com.org.back.models.User;
import com.org.back.services.CompanyServiceImpl;
import com.org.back.services.ContactServiceImpl;
import com.org.back.services.CustomFieldService;
import com.org.back.support.PostgresJpaTest;

// An id sent by a user never reaches a row of another user.
@PostgresJpaTest
@Import({ ContactServiceImpl.class, CompanyServiceImpl.class, ContactMapperImpl.class, CompanyMapperImpl.class,
        ContactEmailMapperImpl.class, ContactPhoneMapperImpl.class })
class ForeignIdTest {

    @Autowired
    TestEntityManager entityManager;
    @Autowired
    ContactServiceImpl contactService;
    @Autowired
    CompanyServiceImpl companyService;
    @MockitoBean
    CustomFieldService customFieldService;

    private User owner;
    private User intruder;
    private Company company;
    private Contact contact;

    @BeforeEach
    void setUp() {
        owner = user("owner@test.com");
        intruder = user("intruder@test.com");
        company = new Company();
        company.setName("Google");
        company.setUser(owner);
        entityManager.persist(company);
        contact = entityManager.persist(contact(owner, "Jean", "jean@dupont.fr", "0102030405"));
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    @DisplayName("Creating a Company with another user's Company id leaves that Company alone")
    void createdCompanyDoesNotReplaceForeignOne() throws Exception {
        Company request = new Company();
        request.setId(company.getId());
        request.setName("Stolen");

        CompanyDto created = companyService.addCompany(request, intruder.getId());
        flushAndClear();

        assertNotEquals(company.getId(), created.id());
        Company untouched = entityManager.find(Company.class, company.getId());
        assertEquals("Google", untouched.getName());
        assertEquals(owner.getId(), untouched.getUser().getId());
    }

    @Test
    @DisplayName("Creating a Contact with another user's ids leaves that Contact, its email and its phone alone")
    void createdContactDoesNotReplaceForeignOne() throws Exception {
        Contact request = contact(null, "Stolen", "stolen@test.com", "0600000000");
        request.setId(contact.getId());
        request.getEmails().getFirst().setId(contact.getEmails().getFirst().getId());
        request.getPhones().getFirst().setId(contact.getPhones().getFirst().getId());

        ContactDto created = contactService.addContact(intruder.getId(), request);
        flushAndClear();

        assertNotEquals(contact.getId(), created.id());
        assertContactUntouched();
    }

    @Test
    @DisplayName("Updating one's own Contact with another Contact's email id is refused")
    void foreignEmailIsNotMoved() {
        Contact request = ownContactOfIntruder();
        request.getEmails().getFirst().setId(contact.getEmails().getFirst().getId());

        assertThrows(EntityNotFoundException.class, () -> contactService.updateContact(intruder.getId(), request));
        flushAndClear();
        assertContactUntouched();
    }

    @Test
    @DisplayName("Updating one's own Contact with another Contact's phone id is refused")
    void foreignPhoneIsNotMoved() {
        Contact request = ownContactOfIntruder();
        request.getPhones().getFirst().setId(contact.getPhones().getFirst().getId());

        assertThrows(EntityNotFoundException.class, () -> contactService.updateContact(intruder.getId(), request));
        flushAndClear();
        assertContactUntouched();
    }

    @Test
    @DisplayName("Updating one's own Contact edits its email, adds another and removes its phone")
    void ownContactIsUpdated() throws Exception {
        Contact request = contact(null, "Jean", "new@dupont.fr", "0102030405");
        request.setId(contact.getId());
        request.getEmails().getFirst().setId(contact.getEmails().getFirst().getId());
        request.getEmails().add(email(request, "second@dupont.fr"));
        request.getPhones().clear();

        contactService.updateContact(owner.getId(), request);
        flushAndClear();

        Contact updated = entityManager.find(Contact.class, contact.getId());
        assertEquals(List.of("new@dupont.fr", "second@dupont.fr"),
                updated.getEmails().stream().map(ContactEmail::getEmail).sorted().toList());
        assertEquals(0, updated.getPhones().size());
        assertEquals("new@dupont.fr",
                entityManager.find(ContactEmail.class, contact.getEmails().getFirst().getId()).getEmail());
    }

    private void assertContactUntouched() {
        Contact untouched = entityManager.find(Contact.class, contact.getId());
        assertEquals("Jean", untouched.getFirstName());
        assertEquals(owner.getId(), untouched.getUser().getId());
        assertEquals(List.of("jean@dupont.fr"), untouched.getEmails().stream().map(ContactEmail::getEmail).toList());
        assertEquals(List.of("0102030405"), untouched.getPhones().stream().map(ContactPhone::getPhone).toList());
    }

    /** What the intruder would send to update a Contact of their own. */
    private Contact ownContactOfIntruder() {
        Contact own = entityManager.persist(contact(intruder, "Own", "own@test.com", "0700000000"));
        flushAndClear();
        Contact request = contact(null, "Own", "stolen@test.com", "0600000000");
        request.setId(own.getId());
        return request;
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }

    private Contact contact(User user, String firstName, String email, String phone) {
        Contact contact = new Contact();
        contact.setFirstName(firstName);
        contact.setLastName("Dupont");
        contact.setUser(user);
        contact.setEmails(new ArrayList<>(List.of(email(contact, email))));
        ContactPhone contactPhone = new ContactPhone();
        contactPhone.setPhone(phone);
        contactPhone.setType(PhoneType.WORK);
        contactPhone.setContact(contact);
        contact.setPhones(new ArrayList<>(List.of(contactPhone)));
        return contact;
    }

    private ContactEmail email(Contact contact, String address) {
        ContactEmail email = new ContactEmail();
        email.setEmail(address);
        email.setType(EmailType.WORK);
        email.setContact(contact);
        return email;
    }

    private User user(String email) {
        User user = new User();
        user.setFirstName("Test");
        user.setLastName("User");
        user.setEmail(email);
        user.setPassword("password");
        return entityManager.persist(user);
    }
}
