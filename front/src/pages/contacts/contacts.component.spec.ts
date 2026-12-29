import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideRouter, Router } from '@angular/router';

import { Contact } from '../../interfaces/Contact';
import { ContactsComponent } from './contacts.component';

describe('ContactsComponent', () => {
  let component: ContactsComponent;
  let fixture: ComponentFixture<ContactsComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ContactsComponent],
      providers: [provideHttpClient(), provideRouter([])]
    })
    .compileComponents();

    fixture = TestBed.createComponent(ContactsComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('logs a failed navigation to the contact details', async () => {
    const failure = new Error('navigation failed');
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockRejectedValue(failure);
    const consoleError = vi.spyOn(console, 'error').mockImplementation(() => {});

    const contact = { id: 3, firstName: 'Sarah', lastName: 'Connor' } as Contact;
    component.goToDetailsPage(contact);

    await vi.waitFor(() => expect(consoleError).toHaveBeenCalledWith('Error navigating to the contact: ', failure));
    expect(navigate).toHaveBeenCalledWith(['/contact', 3], { state: { contact } });
    consoleError.mockRestore();
  });
});
