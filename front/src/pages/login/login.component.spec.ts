import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter, Router } from '@angular/router';

import { LoginComponent } from './login.component';

describe('LoginComponent', () => {
  let component: LoginComponent;
  let fixture: ComponentFixture<LoginComponent>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [LoginComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])]
    })
    .compileComponents();

    fixture = TestBed.createComponent(LoginComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach(() => localStorage.removeItem('user'));

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('logs a failed redirect to the dashboard after signing in', async () => {
    const failure = new Error('navigation failed');
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockRejectedValue(failure);
    const consoleError = vi.spyOn(console, 'error').mockImplementation(() => {});

    component.loginForm.setValue({ email: 'john@work.com', password: '12345678' });
    component.onSubmit();
    TestBed.inject(HttpTestingController).expectOne(request => request.url.endsWith('/auth/login')).flush({ data: { id: 1, email: 'john@work.com' } });

    await vi.waitFor(() => expect(consoleError).toHaveBeenCalledWith('Error navigating to the dashboard: ', failure));
    expect(navigate).toHaveBeenCalledWith(['/app-dashboard']);
    consoleError.mockRestore();
  });
});
