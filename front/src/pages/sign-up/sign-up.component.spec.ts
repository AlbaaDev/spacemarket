import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';

import { SignUpComponent } from './sign-up.component';

describe('SignUpComponent', () => {
  let component: SignUpComponent;
  let fixture: ComponentFixture<SignUpComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [SignUpComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])]
    })
    .compileComponents();

    fixture = TestBed.createComponent(SignUpComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('logs a failed redirect to the login page after signing up', async () => {
    const failure = new Error('navigation failed');
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockRejectedValue(failure);
    const consoleError = vi.spyOn(console, 'error').mockImplementation(() => {});

    component.signUpForm.setValue({ email: 'john@work.com', password: '12345678', firstName: 'John', lastName: 'Doe' });
    component.onSubmit();
    TestBed.inject(HttpTestingController).expectOne(request => request.url.endsWith('/auth/register')).flush(null);

    await vi.waitFor(() => expect(consoleError).toHaveBeenCalledWith('Error navigating to the login page: ', failure));
    expect(navigate).toHaveBeenCalledWith(['/app-login']);
    consoleError.mockRestore();
  });
});
