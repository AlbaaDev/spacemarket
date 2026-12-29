import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { FormGroup } from '@angular/forms';

import { environment } from '../../environments/environment';
import { Company } from '../../interfaces/Company';
import { Contact } from '../../interfaces/Contact';
import { ContactService } from '../contact/contact.service';
import { CompanyService } from './company.service';

describe('CompanyService', () => {
  let service: CompanyService;
  let contactService: ContactService;
  let http: HttpTestingController;

  const contact = (id: number, company: Contact['company']): Contact => ({
    id, firstName: 'First', lastName: `Last${id}`, emails: [], phones: [], city: '', address: '', country: '', company,
  });

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(CompanyService);
    contactService = TestBed.inject(ContactService);
    http = TestBed.inject(HttpTestingController);
    http.expectOne(environment.baseUrl + '/companies/').flush({ data: [] });
    http.expectOne(environment.baseUrl + '/contacts/').flush({
      data: [contact(1, { id: 7, name: 'Acme' }), contact(2, { id: 8, name: 'Globex' }), contact(3, null)],
    });
  });

  afterEach(() => http.verify());

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  it('leaves the Contacts of a deleted Company without a Company', () => {
    service.deleteCompanyById(7).subscribe();
    http.expectOne(environment.baseUrl + '/companies/7').flush(null);

    expect(contactService.contacts().map(c => c.company?.name ?? null)).toEqual([null, 'Globex', null]);
  });

  const company = (id: number, name: string, contacts: Contact[]): Company =>
    ({ id, name, contacts, city: '', address: '', country: '', industry: '' });
  const links = () => contactService.contacts().map(c => c.company?.name ?? null);
  const contactIds = (id: number) => service.companies().find(c => c.id === id)?.contacts.map(c => c.id);
  const add = (added: Company) => {
    service.addCompany({} as FormGroup).subscribe();
    http.expectOne(environment.baseUrl + '/companies/').flush({ data: added });
  };

  it('links the Contacts of a new Company to it', () => {
    add(company(9, 'Initech', [contact(2, null), contact(3, null)]));

    expect(links()).toEqual(['Acme', 'Initech', 'Initech']);
    expect(contactIds(9)).toEqual([2, 3]);
  });

  it('accepts a new Company answered without Contacts', () => {
    add({ ...company(9, 'Initech', []), contacts: null } as unknown as Company);

    expect(links()).toEqual(['Acme', 'Globex', null]);
    expect(contactIds(9)).toEqual([]);
  });

  it('moves the Contacts of an edited Company, on both sides', () => {
    add(company(7, 'Acme', [contact(1, null)]));
    add(company(8, 'Globex', [contact(2, null)]));

    // Contact 1 is removed, Contact 2 comes from Globex, Contact 3 had no Company.
    service.editCompany(company(7, 'Acme Corp', [contact(2, null), contact(3, null)])).subscribe();
    http.expectOne(environment.baseUrl + '/companies/').flush(null);

    expect(links()).toEqual([null, 'Acme Corp', 'Acme Corp']);
    expect(contactIds(7)).toEqual([2, 3]);
    expect(contactIds(8)).toEqual([]);
  });

  it('follows the Company of an edited Contact', () => {
    add(company(7, 'Acme', [contact(1, null)]));

    contactService.editContact(contact(1, null)).subscribe();
    http.expectOne(environment.baseUrl + '/contacts/').flush(null);

    expect(contactIds(7)).toEqual([]);
  });
});

describe('CompanyService before the Contacts arrive', () => {
  it('shows the Contacts the backend sent with each Company', () => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    const service = TestBed.inject(CompanyService);
    TestBed.inject(HttpTestingController).expectOne(environment.baseUrl + '/companies/')
      .flush({ data: [{ id: 7, name: 'Acme', contacts: [{ id: 1 }] }] });

    expect(service.companies()[0].contacts.map(c => c.id)).toEqual([1]);
  });
});
