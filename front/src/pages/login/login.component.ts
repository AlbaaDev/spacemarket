import { Component, inject, ChangeDetectionStrategy } from '@angular/core';
import { FormBuilder, FormGroup, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../services/auth/auth-service';
import { environment } from '../../environments/environment';
import { MatCard, MatCardContent, MatCardTitle } from '@angular/material/card';

@Component({
    selector: 'app-login',
    imports: [MatCardTitle, MatCard, RouterLink, ReactiveFormsModule, FormsModule, MatFormFieldModule, MatInputModule, MatButtonModule, MatCardContent],
    templateUrl: './login.component.html',
    changeDetection: ChangeDetectionStrategy.Eager,
    styleUrl: './login.component.scss'
})
export class LoginComponent {
    private readonly formBuilder = inject(FormBuilder);
    private readonly authService = inject(AuthService);
    private readonly router = inject(Router);
    protected readonly registrationOpen = environment.registrationOpen;

    errorMessage: string | null = null;
    loginForm: FormGroup;

    constructor() {
        this.loginForm = this.formBuilder.group({
            email: ['', [Validators.required, Validators.email]],
            password: ['', [Validators.required, Validators.minLength(8)]],
        });
    }

    get email() {
        return this.loginForm.get('email');
    }

    get password() {
        return this.loginForm.get('password');
    }

    onSubmit() {
        this.errorMessage = null;
        this.authService.login(this.loginForm).subscribe({
            next: () => {
                this.router.navigate(['/app-dashboard'])
                    .catch((error) => console.error('Error navigating to the dashboard: ', error));
            },
            error: (responseError) => {
                if (responseError.status === 0) {
                    this.errorMessage = 'Impossible de contacter le serveur. Vérifiez que le backend est démarré sur ' + environment.baseUrl;
                } else if (responseError.status === 401 || responseError.status === 403) {
                    this.errorMessage = responseError.error?.message || 'Identifiants incorrects';
                } else if (responseError.error && typeof responseError.error === 'object' && responseError.error.message) {
                    this.errorMessage = responseError.error.message;
                } else if (responseError.error && typeof responseError.error === 'string') {
                    this.errorMessage = responseError.error;
                } else if (responseError.message) {
                    this.errorMessage = responseError.message;
                } else {
                    this.errorMessage = 'Une erreur inattendue est survenue lors de la connexion';
                }
            }
        });
    }
}
