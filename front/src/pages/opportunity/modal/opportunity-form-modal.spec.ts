import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { MatDialogRef } from '@angular/material/dialog';
import { provideAppDateAdapter } from '../../../utils/date-adapter';
import { OpportunityFormModal } from './opportunity-form-modal';

describe('OpportunityFormModal', () => {
  it('names the contact search field for screen readers', async () => {
    await TestBed.configureTestingModule({
      imports: [OpportunityFormModal],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideAppDateAdapter(), { provide: MatDialogRef, useValue: {} }]
    })
      .compileComponents();
    const fixture = TestBed.createComponent(OpportunityFormModal);
    fixture.detectChanges();

    const input: HTMLInputElement = fixture.nativeElement.querySelector('input[placeholder="Search contacts"]');
    expect(input.getAttribute('aria-label')).toBe('Search contacts (optional)');
  });
});
