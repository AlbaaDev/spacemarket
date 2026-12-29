import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';
import { AuthService } from '../services/auth/auth-service';
import { sessionExpiredInterceptor } from './session-expired.interceptor';

describe('sessionExpiredInterceptor', () => {
  let http: HttpClient;
  let httpTesting: HttpTestingController;
  let router: Pick<Router, 'navigate'>;
  let authService: AuthService;

  beforeEach(() => {
    localStorage.setItem('user', JSON.stringify({ id: 1, email: 'john@work.com' }));
    router = { navigate: vi.fn().mockResolvedValue(true) };
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([sessionExpiredInterceptor])),
        provideHttpClientTesting(),
        { provide: Router, useValue: router },
      ],
    });
    http = TestBed.inject(HttpClient);
    httpTesting = TestBed.inject(HttpTestingController);
    authService = TestBed.inject(AuthService);
  });

  afterEach(() => {
    httpTesting.verify();
    localStorage.removeItem('user');
  });

  it('signs the user out and sends them to the login page when the session has expired', () => {
    http.get('/contacts/').subscribe({ error: () => {} });
    httpTesting.expectOne('/contacts/').flush(null, { status: 401, statusText: 'Unauthorized' });

    expect(authService.isAuthenticated()).toBe(false);
    expect(localStorage.getItem('user')).toBeNull();
    expect(router.navigate).toHaveBeenCalledWith(['/app-login']);
  });

  it('logs a failed redirect and still passes the 401 on', async () => {
    const failure = new Error('navigation failed');
    vi.mocked(router.navigate).mockRejectedValue(failure);
    const consoleError = vi.spyOn(console, 'error').mockImplementation(() => {});
    const onError = vi.fn();

    http.get('/contacts/').subscribe({ error: onError });
    httpTesting.expectOne('/contacts/').flush(null, { status: 401, statusText: 'Unauthorized' });

    await vi.waitFor(() => expect(consoleError).toHaveBeenCalledWith('Error navigating to the login page: ', failure));
    expect(onError).toHaveBeenCalledWith(expect.objectContaining({ status: 401 }));
    consoleError.mockRestore();
  });

  it('leaves a wrong password to the login form', () => {
    http.post('/auth/login', {}).subscribe({ error: () => {} });
    httpTesting.expectOne('/auth/login').flush(null, { status: 401, statusText: 'Unauthorized' });

    expect(authService.isAuthenticated()).toBe(true);
    expect(router.navigate).not.toHaveBeenCalled();
  });

  it('keeps the session on other errors', () => {
    http.get('/contacts/').subscribe({ error: () => {} });
    httpTesting.expectOne('/contacts/').flush(null, { status: 500, statusText: 'Server Error' });

    expect(authService.isAuthenticated()).toBe(true);
    expect(router.navigate).not.toHaveBeenCalled();
  });
});
