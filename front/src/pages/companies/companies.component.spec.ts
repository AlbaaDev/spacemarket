import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideRouter, Router } from '@angular/router';

import { Company } from '../../interfaces/Company';
import { CompaniesComponent } from './companies.component';

describe('CompaniesComponent', () => {
  let component: CompaniesComponent;
  let fixture: ComponentFixture<CompaniesComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [CompaniesComponent],
      providers: [provideHttpClient(), provideRouter([])]
    })
    .compileComponents();

    fixture = TestBed.createComponent(CompaniesComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('logs a failed navigation to the company details', async () => {
    const failure = new Error('navigation failed');
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockRejectedValue(failure);
    const consoleError = vi.spyOn(console, 'error').mockImplementation(() => {});

    const company = { id: 2, name: 'Microsoft' } as Company;
    component.goToDetailsPage(company);

    await vi.waitFor(() => expect(consoleError).toHaveBeenCalledWith('Error navigating to the company: ', failure));
    expect(navigate).toHaveBeenCalledWith(['/company', 2], { state: { company } });
    consoleError.mockRestore();
  });
});
