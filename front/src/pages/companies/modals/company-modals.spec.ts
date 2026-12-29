import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Type } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { environment } from '../../../environments/environment';
import { Contact } from '../../../interfaces/Contact';
import { AddCompanyModal } from './Add/add-company-modal';
import { EditCompanyModal } from './Edit/edit-company-modal';

const contact = (id: number, firstName: string): Contact =>
  ({ id, firstName, lastName: 'Dupont', emails: [], phones: [], city: '', address: '', country: '', company: null });
const jean = contact(1, 'Jean');
const lucie = contact(2, 'Lucie');
const acme = { id: 7, name: 'Acme', contacts: [jean], city: '', address: '', country: '', industry: '' };

describe('Company forms', () => {
  const dialogRef = { close: vi.fn() };
  let fixture: ComponentFixture<unknown>;
  let http: HttpTestingController;

  async function open(modal: Type<unknown>) {
    dialogRef.close.mockClear();
    await TestBed.configureTestingModule({
      imports: [modal],
      providers: [provideHttpClient(), provideHttpClientTesting(),
        { provide: MatDialogRef, useValue: dialogRef }, { provide: MAT_DIALOG_DATA, useValue: acme }],
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(modal);
    http.expectOne(environment.baseUrl + '/contacts/').flush({ data: [jean, lucie] });
    http.expectOne(environment.baseUrl + '/companies/').flush({ data: [acme] });
    await settle();
  }

  async function settle() {
    fixture.detectChanges();
    await fixture.whenStable();
  }

  const element = () => fixture.nativeElement as HTMLElement;
  const button = (label: string) =>
    [...element().querySelectorAll('button')].find(candidate => candidate.textContent?.trim() === label)!;

  async function type(control: string, text: string, index = 0) {
    const input = element().querySelectorAll<HTMLInputElement>(`input[formControlName=${control}]`)[index];
    input.dispatchEvent(new Event('focusin'));
    input.value = text;
    input.dispatchEvent(new Event('input'));
    input.dispatchEvent(new Event('blur'));
    await settle();
  }

  const sent = (method: string) => http.match(request => request.method === method);

  describe('edit', () => {
    beforeEach(() => open(EditCompanyModal));

    it('sends the whole list of Contacts, the added one included', async () => {
      button('add').click();
      await settle();
      await type('contact', 'Luc', 1);
      document.querySelector<HTMLElement>('mat-option')!.click();
      button('Confirm').click();

      const [request] = sent('PATCH');
      expect(request.request.body.contacts.map((c: Contact) => c.id)).toEqual([1, 2]);
      expect(dialogRef.close).toHaveBeenCalled();
    });

    it('sends an empty list when the only Contact is cleared', async () => {
      await type('contact', '');
      button('Confirm').click();

      expect(sent('PATCH')[0].request.body.contacts).toEqual([]);
    });

    it('refuses a Contact typed but not picked: it says so, stays open and sends nothing', async () => {
      await type('contact', 'Lucie');
      button('Confirm').click();
      await settle();

      expect(element().querySelector('mat-error')?.textContent).toContain('Pick a contact from the list');
      expect(sent('PATCH')).toEqual([]);
      expect(dialogRef.close).not.toHaveBeenCalled();
    });
  });

  describe('add', () => {
    // The list of Contacts is read when the form opens, so it has to be loaded before.
    it('refuses a Contact typed but not picked', async () => {
      await open(AddCompanyModal);
      await type('name', 'Globex');
      expect(button('Confirm').disabled).toBe(false);
      await type('contact', 'Lucie');

      expect(element().querySelector('mat-error')?.textContent).toContain('Pick a contact from the list');
      expect(button('Confirm').disabled).toBe(true);
    });

    it('sends the Contacts picked', async () => {
      await open(AddCompanyModal);
      fixture = TestBed.createComponent(AddCompanyModal);
      await settle();
      await type('name', 'Globex');
      await type('contact', 'Luc');
      document.querySelector<HTMLElement>('mat-option')!.click();
      await settle();
      button('Confirm').click();

      expect(sent('POST')[0].request.body.contacts.map((c: Contact) => c.id)).toEqual([2]);
    });
  });
});
