package com.org.back.Company;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.AdditionalAnswers;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.org.back.dto.user.CompanyDto;
import com.org.back.dto.user.ContactDto;
import com.org.back.enums.EmailType;
import com.org.back.enums.PhoneType;
import com.org.back.exceptions.EntityNotFoundException;
import com.org.back.exceptions.InvalidCustomFieldException;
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

import jakarta.persistence.EntityManager;

// The test has no transaction of its own: each service call commits, or not, as it does in production.
@PostgresJpaTest
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@Import({ ContactServiceImpl.class, CompanyServiceImpl.class, ContactMapperImpl.class, CompanyMapperImpl.class,
        ContactEmailMapperImpl.class, ContactPhoneMapperImpl.class })
class CompanyContactsTest {

    @Autowired
    EntityManager entityManager;
    @Autowired
    TransactionTemplate transaction;
    @Autowired
    CompanyServiceImpl companyService;
    @Autowired
    ContactServiceImpl contactService;
    @MockitoBean
    CustomFieldService customFieldService;

    private final List<Long> userIds = new ArrayList<>();
    private Long ownerId;
    private Long acmeId;
    private Long jeanId;
    private Long lucieId;
    private Long foreignContactId;

    @BeforeEach
    void setUp() {
        Mockito.when(customFieldService.validateValues(ArgumentMatchers.any(), ArgumentMatchers.any(),
                ArgumentMatchers.any())).then(AdditionalAnswers.returnsArgAt(2));
        transaction.executeWithoutResult(status -> {
            User owner = user("company-contacts-owner@test.com");
            User other = user("company-contacts-other@test.com");
            Company acme = new Company();
            acme.setName("Acme");
            acme.setUser(owner);
            entityManager.persist(acme);
            ownerId = owner.getId();
            acmeId = acme.getId();
            jeanId = contact(owner, "Jean", "0102030405", acme);
            lucieId = contact(owner, "Lucie", "0102030406", null);
            foreignContactId = contact(other, "Paul", "0102030407", null);
        });
    }

    @AfterEach
    void removeCommittedRows() {
        transaction.executeWithoutResult(status -> {
            for (String entity : List.of("Contact", "Company")) {
                entityManager.createQuery("SELECT e FROM " + entity + " e WHERE e.user.id IN :ids", Object.class)
                        .setParameter("ids", userIds).getResultList().forEach(entityManager::remove);
                entityManager.flush();
            }
            userIds.forEach(id -> entityManager.remove(entityManager.find(User.class, id)));
        });
    }

    @Test
    @DisplayName("A new Company is linked to the Contacts sent with it, and answers with them")
    void newCompanyTakesItsContacts() throws Exception {
        CompanyDto created = companyService.addCompany(company(null, "Globex", jeanId, lucieId), ownerId);

        assertEquals(List.of(jeanId, lucieId), created.contacts().stream().map(ContactDto::id).toList());
        assertEquals(created.id(), companyIdOf(jeanId));
        assertEquals(created.id(), companyIdOf(lucieId));
        assertContactKeptItsData(lucieId, "Lucie", "0102030406");
    }

    @Test
    @DisplayName("A new Company with another user's Contact is refused and leaves nothing behind")
    void newCompanyWithForeignContactIsRefused() {
        Company request = company(null, "Globex", lucieId, foreignContactId);

        assertThrows(EntityNotFoundException.class, () -> companyService.addCompany(request, ownerId));

        assertEquals(0L, inTransaction(() -> entityManager
                .createQuery("SELECT COUNT(c) FROM Company c WHERE c.name = 'Globex'", Long.class).getSingleResult()));
        assertNull(companyIdOf(lucieId));
        assertNull(companyIdOf(foreignContactId));
    }

    @Test
    @DisplayName("The Contacts sent with an edited Company replace the ones it had, which stay without a Company")
    void editedCompanyReplacesItsContacts() {
        companyService.updateCompany(ownerId, company(acmeId, "Acme", lucieId));

        assertNull(companyIdOf(jeanId));
        assertEquals(acmeId, companyIdOf(lucieId));
        assertContactKeptItsData(jeanId, "Jean", "0102030405");
        assertContactKeptItsData(lucieId, "Lucie", "0102030406");
    }

    @Test
    @DisplayName("A Contact sent again, even twice, keeps its Company")
    void editedCompanyKeepsAContact() {
        companyService.updateCompany(ownerId, company(acmeId, "Acme", jeanId, jeanId, lucieId));

        assertEquals(acmeId, companyIdOf(jeanId));
        assertEquals(acmeId, companyIdOf(lucieId));
        assertContactKeptItsData(jeanId, "Jean", "0102030405");
    }

    @Test
    @DisplayName("An empty list of Contacts unlinks them all without deleting them")
    void emptyListUnlinksEveryContact() {
        companyService.updateCompany(ownerId, company(acmeId, "Acme"));

        assertNull(companyIdOf(jeanId));
        assertContactKeptItsData(jeanId, "Jean", "0102030405");
    }

    @Test
    @DisplayName("Editing a Company without a list of Contacts leaves the links alone")
    void missingListChangesNoLink() {
        Company request = company(acmeId, "Acme Corp");
        request.setContacts(null);

        companyService.updateCompany(ownerId, request);

        assertEquals("Acme Corp", nameOfAcme());
        assertEquals(acmeId, companyIdOf(jeanId));
        assertNull(companyIdOf(lucieId));
    }

    @Test
    @DisplayName("Editing a Company with another user's Contact is refused and changes nothing")
    void editedCompanyWithForeignContactIsRefused() {
        Company request = company(acmeId, "Renamed", lucieId, foreignContactId);

        assertThrows(EntityNotFoundException.class, () -> companyService.updateCompany(ownerId, request));

        assertEquals("Acme", nameOfAcme());
        assertEquals(acmeId, companyIdOf(jeanId));
        assertNull(companyIdOf(lucieId));
        assertNull(companyIdOf(foreignContactId));
    }

    @Test
    @DisplayName("An invalid Custom field value changes neither the Company nor its Contacts")
    void invalidCustomValueChangesNothing() {
        Mockito.when(customFieldService.validateValues(ArgumentMatchers.any(), ArgumentMatchers.any(),
                ArgumentMatchers.any())).thenThrow(new InvalidCustomFieldException("invalid"));
        Company request = company(acmeId, "Renamed", lucieId);

        assertThrows(InvalidCustomFieldException.class, () -> companyService.updateCompany(ownerId, request));

        assertEquals("Acme", nameOfAcme());
        assertEquals(acmeId, companyIdOf(jeanId));
        assertNull(companyIdOf(lucieId));
    }

    @Test
    @DisplayName("Editing a Contact without a Company saves it, and unlinks the one it had")
    void contactIsSavedWithoutCompany() throws Exception {
        Contact request = new Contact();
        request.setId(jeanId);
        request.setFirstName("Jeanne");
        request.setLastName("Dupont");

        contactService.updateContact(ownerId, request);

        assertNull(companyIdOf(jeanId));
        assertEquals("Jeanne", inTransaction(() -> entityManager.find(Contact.class, jeanId).getFirstName()));
    }

    /** What the controller passes on: Contacts that carry an id and nothing else. */
    private Company company(Long id, String name, Long... contactIds) {
        Company company = new Company();
        company.setId(id);
        company.setName(name);
        company.setContacts(Arrays.stream(contactIds).map(contactId -> {
            Contact contact = new Contact();
            contact.setId(contactId);
            return contact;
        }).toList());
        return company;
    }

    private Long companyIdOf(Long contactId) {
        return inTransaction(() -> {
            Company company = entityManager.find(Contact.class, contactId).getCompany();
            return company == null ? null : company.getId();
        });
    }

    private String nameOfAcme() {
        return inTransaction(() -> entityManager.find(Company.class, acmeId).getName());
    }

    private void assertContactKeptItsData(Long contactId, String firstName, String phone) {
        transaction.executeWithoutResult(status -> {
            Contact contact = entityManager.find(Contact.class, contactId);
            assertEquals(firstName, contact.getFirstName());
            assertEquals("Dupont", contact.getLastName());
            assertEquals(List.of(firstName + "@company-contacts.com"),
                    contact.getEmails().stream().map(ContactEmail::getEmail).toList());
            assertEquals(List.of(phone), contact.getPhones().stream().map(ContactPhone::getPhone).toList());
            assertEquals(Map.of("3", "Gold"), contact.getCustomValues());
        });
    }

    private <T> T inTransaction(Supplier<T> read) {
        return transaction.execute(status -> read.get());
    }

    private Long contact(User user, String firstName, String phone, Company company) {
        Contact contact = new Contact();
        contact.setFirstName(firstName);
        contact.setLastName("Dupont");
        contact.setUser(user);
        contact.setCompany(company);
        contact.setCustomValues(Map.of("3", "Gold"));
        ContactEmail email = new ContactEmail();
        email.setEmail(firstName + "@company-contacts.com");
        email.setType(EmailType.WORK);
        email.setContact(contact);
        contact.getEmails().add(email);
        ContactPhone contactPhone = new ContactPhone();
        contactPhone.setPhone(phone);
        contactPhone.setType(PhoneType.WORK);
        contactPhone.setContact(contact);
        contact.getPhones().add(contactPhone);
        entityManager.persist(contact);
        return contact.getId();
    }

    private User user(String email) {
        User user = new User();
        user.setFirstName("Test");
        user.setLastName("User");
        user.setEmail(email);
        user.setPassword("password");
        entityManager.persist(user);
        userIds.add(user.getId());
        return user;
    }
}
