package com.org.back.services;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.org.back.dto.user.ContactDto;
import com.org.back.exceptions.ContactAlreadyExistException;
import com.org.back.exceptions.EntityNotFoundException;
import com.org.back.interfaces.ContactService;
import com.org.back.enums.CustomFieldTarget;
import com.org.back.mapper.ContactMapper;
import com.org.back.models.Company;
import com.org.back.models.Contact;
import com.org.back.models.ContactEmail;
import com.org.back.models.ContactPhone;
import com.org.back.models.User;
import com.org.back.repositories.CompanyRepository;
import com.org.back.repositories.ContactEmailRepository;
import com.org.back.repositories.ContactPhoneRepository;
import com.org.back.repositories.ContactRepository;
import com.org.back.repositories.InteractionRepository;
import com.org.back.repositories.UserRepository;


@Service
public class ContactServiceImpl implements ContactService {

    private final ContactRepository contactRepository;
    private final ContactEmailRepository contactEmailRepository;
    private final ContactPhoneRepository contactPhoneRepository;
    private final CompanyRepository companyRepository;

    private final UserRepository userRepository;
    private final InteractionRepository interactionRepository;
    private final CustomFieldService customFieldService;
    private final ContactMapper contactMapper;

    public ContactServiceImpl(ContactRepository contactRepository, ContactMapper contactMapper,
            ContactEmailRepository contactEmailRepository, ContactPhoneRepository contactPhoneRepository,
            CompanyRepository companyRepository,
            UserRepository userRepository, InteractionRepository interactionRepository,
            CustomFieldService customFieldService) {
        this.contactRepository = contactRepository;
        this.contactMapper = contactMapper;
        this.contactEmailRepository = contactEmailRepository;
        this.contactPhoneRepository = contactPhoneRepository;
        this.companyRepository = companyRepository;
        this.userRepository = userRepository;
        this.interactionRepository = interactionRepository;
        this.customFieldService = customFieldService;
    }

    @Transactional(readOnly = true)
    @Override
    public List<ContactDto> getUserContacts(Long userId) {
        return contactRepository.findAllByUser_Id(userId).stream()
                .map(contactMapper::toContactDTO).toList();
    }

    @Override
    @Transactional
    public ContactDto addContact(Long userId, Contact contact)
            throws ContactAlreadyExistException, EntityNotFoundException {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found"));
        if (contact.getCompany() != null && contact.getCompany().getId() != null) {
            contact.setCompany(findOwnedCompany(userId, contact.getCompany().getId()));
        } 
        // An id sent by the client would make save() overwrite that row, whoever owns it.
        contact.setId(null);
        contact.getEmails().forEach(email -> email.setId(null));
        contact.getPhones().forEach(phone -> phone.setId(null));
        contact.setUser(user);
        contact.setCustomValues(customFieldService.validateValues(userId, CustomFieldTarget.CONTACT, contact.getCustomValues()));
        // Duplicates are looked for among this user's Contacts only, as updateContact does.
        if (contactRepository.existsByUser_IdAndFirstNameAndLastName(userId, contact.getFirstName(),
                contact.getLastName())) {
            throw new ContactAlreadyExistException("Contact with firstName : " +
                    contact.getFirstName() + " and lastName : " + contact.getLastName()
                    + " already used by another contact.");
        }
        if (!(contact.getEmails().isEmpty())) {
            for (ContactEmail email : contact.getEmails()) {
                if (contactEmailRepository.existsByContact_User_IdAndEmail(userId, email.getEmail())) {
                    throw new ContactAlreadyExistException(
                            "Email " + email.getEmail() + " already used by another contact.");
                }
                email.setContact(contact);
            }
        }
        if (!(contact.getPhones().isEmpty())) {
            for (ContactPhone phone : contact.getPhones()) {
                if (contactPhoneRepository.existsByContact_User_IdAndPhone(userId, phone.getPhone())) {
                    throw new ContactAlreadyExistException(
                            "Phone " + phone.getPhone() + " already used by another contact.");
                }
                phone.setContact(contact);
            }
        }
        Contact savedContact = contactRepository.save(contact);
        return contactMapper.toContactDTO(savedContact);
    }

    @Override
    public ContactDto getContactById(Long userId, Long id) throws EntityNotFoundException {
        return contactMapper.toContactDTO(findOwnedContact(userId, id));
    }

    @Override
    @Transactional
    public ContactDto updateContact(Long userId, Contact contactForm) throws ContactAlreadyExistException, EntityNotFoundException {

        Contact existingContact = findOwnedContact(userId, contactForm.getId());
        Long contactId = contactForm.getId();
        if (contactForm.getCompany() != null && contactForm.getCompany().getId() != null) {
            contactForm.setCompany(findOwnedCompany(userId, contactForm.getCompany().getId()));
        }

        if (contactForm.getEmails() != null && !contactForm.getEmails().isEmpty()) {
            requireOwnIds(contactForm.getEmails().stream().map(ContactEmail::getId),
                    existingContact.getEmails().stream().map(ContactEmail::getId), "Email");
            for (ContactEmail emailForm : contactForm.getEmails()) {
                if (contactEmailRepository.existsByUserIdAndEmailExcludingContact(
                        userId, emailForm.getEmail(), contactId)) {
                    throw new ContactAlreadyExistException(
                            "Email " + emailForm.getEmail() + " is already used by another contact");
                }
                emailForm.setContact(contactForm);
            }
        }

        if (contactForm.getPhones() != null && !contactForm.getPhones().isEmpty()) {
            requireOwnIds(contactForm.getPhones().stream().map(ContactPhone::getId),
                    existingContact.getPhones().stream().map(ContactPhone::getId), "Phone");
            for (ContactPhone phoneForm : contactForm.getPhones()) {
                if (contactPhoneRepository.existsByUserIdAndPhoneExcludingContact(
                        userId, phoneForm.getPhone(), contactId)) {
                    throw new ContactAlreadyExistException(
                            "Phone " + phoneForm.getPhone() + " is already used by another contact");
                }
                phoneForm.setContact(contactForm);
            }
        }
        contactForm.setUser(existingContact.getUser());
        contactForm.setCustomValues(customFieldService.validateValues(userId, CustomFieldTarget.CONTACT, contactForm.getCustomValues()));
        Contact savedContact = contactRepository.save(contactForm);
        return contactMapper.toContactDTO(savedContact);
    }

    @Override
    @Transactional
    public void deleteContactById(Long userId, Long id) throws EntityNotFoundException {
        Contact contact = findOwnedContact(userId, id);
        interactionRepository.deleteAllByContactId(id);
        contactRepository.delete(contact);
    }

    // Another user's Contact or Company is reported as not found, so its existence does not leak.
    private Contact findOwnedContact(Long userId, Long contactId) throws EntityNotFoundException {
        return contactRepository.findByIdAndUser_Id(contactId, userId)
                .orElseThrow(() -> new EntityNotFoundException("Contact not found with id: " + contactId));
    }

    // Saving an email or phone id of another Contact would move that row to this one.
    private void requireOwnIds(Stream<Long> sentIds, Stream<Long> ownIds, String name) throws EntityNotFoundException {
        List<Long> own = ownIds.toList();
        List<Long> foreign = sentIds.filter(Objects::nonNull).filter(id -> !own.contains(id)).toList();
        if (!foreign.isEmpty()) {
            throw new EntityNotFoundException(name + " not found with id: " + foreign.getFirst());
        }
    }

    private Company findOwnedCompany(Long userId, Long companyId) throws EntityNotFoundException {
        return companyRepository.findByIdAndUser_Id(companyId, userId)
                .orElseThrow(() -> new EntityNotFoundException("Company not found with id: " + companyId));
    }

    @Override
    public void addCompanyToContact(Long contactId, Long companyId) throws EntityNotFoundException {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'addCompanyToContact'");
    }
}
