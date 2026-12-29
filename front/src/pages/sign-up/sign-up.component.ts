import { Component, inject, ChangeDetectionStrategy } from '@angular/core';
import { FormBuilder, FormControl, FormGroup, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { Router } from '@angular/router';
import { AuthService } from '../../services/auth/auth-service';
import { MatCard, MatCardContent, MatCardTitle } from '@angular/material/card';

@Component({
  selector: 'app-sign-up',
  imports: [MatCardContent, MatCard, MatCardTitle, ReactiveFormsModule, FormsModule, MatFormFieldModule, MatInputModule, MatButtonModule],
  templateUrl: './sign-up.component.html',
  changeDetection: ChangeDetectionStrategy.Eager,
  styleUrl: './sign-up.component.scss'
})
export class SignUpComponent {
    private readonly formBuilder = inject(FormBuilder);
    private readonly authService = inject(AuthService);
    private readonly router = inject(Router);
    signUpForm : FormGroup;

    errorMessage: string | null = null;

    constructor() {
      this.signUpForm = this.formBuilder.group({
          email: ['', [Validators.required, Validators.email]],
          password: ['', [Validators.required, Validators.minLength(8)]],
          firstName: ['', [Validators.required]],
          lastName: ['', [Validators.required]],
      });
    }

    get email() {
      return this.signUpForm.get('email') as FormControl | null;
    }
 
    get password() {
      return this.signUpForm.get('password') as FormControl | null;
    }

    get firstName() {
      return this.signUpForm.get('firstName') as FormControl | null;
    }

    get lastName() {
      return this.signUpForm.get('lastName') as FormControl | null;
    }

    onSubmit() {
      this.authService.signUp(this.signUpForm).subscribe({
        next: () => {
          this.router.navigate(['/app-login'])
            .catch((error) => console.error('Error navigating to the login page: ', error));
        },
        error: (reponseError) => {
          this.errorMessage = reponseError.error.message;
        }  
      });
    }
}
