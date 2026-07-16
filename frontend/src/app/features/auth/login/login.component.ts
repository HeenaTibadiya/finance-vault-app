import { Component, computed, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../../core/services/auth.service';
import { ThemeService } from '../../../core/services/theme.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  templateUrl: './login.component.html',
  styleUrl: './login.component.scss',
})
export class LoginComponent {
  showPassword = signal(false);
  isSubmitting = signal(false);
  errorMessage = signal<string | null>(null);

  // Set once the server says this account needs a 2FA code to finish logging in.
  awaitingTwoFactor = signal(false);
  private preAuthToken: string | null = null;

  form = this.fb.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(8)]],
    rememberMe: [false],
  });

  twoFactorForm = this.fb.group({
    code: ['', [Validators.required, Validators.pattern(/^\d{6}$/)]],
  });

  isDark = computed(() => this.themeService.theme() === 'dark');

  constructor(
    private fb: FormBuilder,
    private authService: AuthService,
    private themeService: ThemeService,
    private router: Router
  ) {}

  toggleTheme(): void {
    this.themeService.toggle();
  }

  togglePasswordVisibility(): void {
    this.showPassword.update((value) => !value);
  }

  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.isSubmitting.set(true);
    this.errorMessage.set(null);

    const { email, password, rememberMe } = this.form.getRawValue();

    this.authService
      .login({ email: email!, password: password!, rememberMe: !!rememberMe })
      .subscribe({
        next: (response) => {
          this.isSubmitting.set(false);
          if (response.requiresTwoFactor) {
            this.preAuthToken = response.preAuthToken!;
            this.awaitingTwoFactor.set(true);
            return;
          }
          this.router.navigateByUrl('/dashboard');
        },
        error: (err) => {
          this.isSubmitting.set(false);
          this.errorMessage.set(this.extractErrorMessage(err, 'Incorrect email or password. Try again.'));
        },
      });
  }

  onSubmitTwoFactor(): void {
    if (this.twoFactorForm.invalid || !this.preAuthToken) {
      this.twoFactorForm.markAllAsTouched();
      return;
    }

    this.isSubmitting.set(true);
    this.errorMessage.set(null);

    this.authService.completeTwoFactorChallenge(this.preAuthToken, this.twoFactorForm.value.code!).subscribe({
      next: () => {
        this.isSubmitting.set(false);
        this.router.navigateByUrl('/dashboard');
      },
      error: (err) => {
        this.isSubmitting.set(false);
        this.errorMessage.set(this.extractErrorMessage(err, 'Invalid verification code.'));
      },
    });
  }

  backToPassword(): void {
    this.awaitingTwoFactor.set(false);
    this.preAuthToken = null;
    this.twoFactorForm.reset();
    this.errorMessage.set(null);
  }

  continueWithGoogle(): void {
    // Placeholder: wire up to Google Identity Services SDK, then call
    // authService.loginWithGoogle(idToken) once we have a real ID token.
  }

  private extractErrorMessage(err: unknown, fallback: string): string {
    const message = (err as { error?: { message?: string } })?.error?.message;
    return message || fallback;
  }
}
