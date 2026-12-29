import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { MatDialogRef } from '@angular/material/dialog';
import { provideRouter, Router } from '@angular/router';
import { AddContactModal } from './add-contact-modal-component';

describe('AddContactModal', () => {
  const dialogRef = { close: vi.fn() };
  let component: AddContactModal;

  beforeEach(async () => {
    dialogRef.close.mockClear();
    await TestBed.configureTestingModule({
      imports: [AddContactModal],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([]), { provide: MatDialogRef, useValue: dialogRef }]
    })
      .compileComponents();

    component = TestBed.createComponent(AddContactModal).componentInstance;
  });

  it('closes and logs a failed navigation to the companies', async () => {
    const failure = new Error('navigation failed');
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockRejectedValue(failure);
    const consoleError = vi.spyOn(console, 'error').mockImplementation(() => {});

    component.goToPageCompanies();
    expect(dialogRef.close).toHaveBeenCalled();

    await vi.waitFor(() => expect(consoleError).toHaveBeenCalledWith('Error navigating to the companies: ', failure));
    expect(navigate).toHaveBeenCalledWith(['/companies']);
    consoleError.mockRestore();
  });
});
