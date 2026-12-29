import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { environment } from '../../../../environments/environment';
import { Contact } from '../../../../interfaces/Contact';
import { ContactService } from '../../../../services/contact/contact.service';
import { EditContactModal } from './edit-contact-modal';

const acme = { id: 7, name: 'Acme', contacts: [], city: '', address: '', country: '', industry: '' };
const globex = { ...acme, id: 8, name: 'Globex' };

describe('EditContactModal', () => {
  const dialogRef = { close: vi.fn() };
  let fixture: ComponentFixture<EditContactModal>;
  let http: HttpTestingController;

  async function open(company: Contact['company']) {
    const contact: Contact = {
      id: 1, firstName: 'Jean', lastName: 'Dupont', city: '', address: '', country: '', company,
      emails: [{ email: 'jean@dupont.fr', type: 'WORK', primary: false }],
      phones: [{ phone: '0102030405', type: 'WORK', primary: false }],
    } as Contact;
    dialogRef.close.mockClear();
    await TestBed.configureTestingModule({
      imports: [EditContactModal],
      providers: [provideHttpClient(), provideHttpClientTesting(),
        { provide: MatDialogRef, useValue: dialogRef }, { provide: MAT_DIALOG_DATA, useValue: contact }],
    }).compileComponents();
    fixture = TestBed.createComponent(EditContactModal);
    http = TestBed.inject(HttpTestingController);
    http.expectOne(environment.baseUrl + '/contacts/').flush({ data: [contact] });
    http.expectOne(environment.baseUrl + '/companies/').flush({ data: [acme, globex] });
    fixture.detectChanges();
    await fixture.whenStable();
  }

  const element = () => fixture.nativeElement as HTMLElement;

  async function typeCompany(text: string) {
    const input = element().querySelector<HTMLInputElement>('input[formControlName=company]')!;
    input.dispatchEvent(new Event('focusin'));
    input.value = text;
    input.dispatchEvent(new Event('input'));
    fixture.detectChanges();
    await fixture.whenStable();
  }

  async function confirm() {
    [...element().querySelectorAll('button')].find(button => button.textContent?.trim() === 'Confirm')!.click();
    fixture.detectChanges();
    await fixture.whenStable();
  }

  const patchRequests = () => http.match(request => request.method === 'PATCH');

  it('saves a Contact that has no Company with a null Company', async () => {
    await open(null);
    await confirm();

    const [request] = patchRequests();
    expect(request.request.body.company).toBeNull();
    expect(dialogRef.close).toHaveBeenCalled();
  });

  it('unlinks the Company when its field is emptied, on screen too', async () => {
    await open({ id: 7, name: 'Acme' });
    await typeCompany('');
    await confirm();

    const [request] = patchRequests();
    expect(request.request.body.company).toBeNull();
    request.flush(null);
    expect(TestBed.inject(ContactService).contacts()[0].company).toBeNull();
  });

  it('keeps the Company when its field is left alone', async () => {
    await open({ id: 7, name: 'Acme' });
    await confirm();

    expect(patchRequests()[0].request.body.company).toEqual({ id: 7, name: 'Acme' });
  });

  it('sends the Company picked in the list', async () => {
    await open({ id: 7, name: 'Acme' });
    await typeCompany('glo');
    document.querySelector<HTMLElement>('mat-option')!.click();
    await confirm();

    expect(patchRequests()[0].request.body.company).toEqual({ id: 8, name: 'Globex' });
  });

  it('refuses a Company typed but not picked: it says so, stays open and sends nothing', async () => {
    await open({ id: 7, name: 'Acme' });
    await typeCompany('Globex');
    await confirm();

    expect(element().querySelector('mat-error')?.textContent).toContain('Pick a company from the list');
    expect(patchRequests()).toEqual([]);
    expect(dialogRef.close).not.toHaveBeenCalled();
  });
});
