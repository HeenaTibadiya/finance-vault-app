import { Component, OnInit, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import * as QRCode from 'qrcode';
import { AuthService } from '../../../core/services/auth.service';
import { ToastService } from '../../../core/services/toast.service';

@Component({
  selector: 'app-security-settings',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './security.component.html',
  styleUrl: './security.component.scss',
})
export class SecuritySettingsComponent implements OnInit {
  isLoading = signal(true);
  isEnabled = signal(false);
  isSettingUp = signal(false);
  isSubmitting = signal(false);
  errorMessage = signal<string | null>(null);
  qrCodeDataUrl = signal<string | null>(null);
  secret = signal<string | null>(null);

  verifyForm = this.fb.group({
    code: ['', [Validators.required, Validators.pattern(/^\d{6}$/)]],
  });

  disableForm = this.fb.group({
    code: ['', [Validators.required, Validators.pattern(/^\d{6}$/)]],
  });

  constructor(
    private fb: FormBuilder,
    private authService: AuthService,
    private toastService: ToastService
  ) {}

  ngOnInit(): void {
    this.authService.getTwoFactorStatus().subscribe({
      next: (status) => {
        this.isEnabled.set(status.enabled);
        this.isLoading.set(false);
      },
      error: () => this.isLoading.set(false),
    });
  }

  startSetup(): void {
    this.errorMessage.set(null);
    this.authService.setupTwoFactor().subscribe({
      next: async (response) => {
        this.secret.set(response.secret);
        this.qrCodeDataUrl.set(await QRCode.toDataURL(response.otpAuthUri));
        this.isSettingUp.set(true);
      },
      error: () => this.errorMessage.set('Could not start 2FA setup. Try again.'),
    });
  }

  confirmSetup(): void {
    if (this.verifyForm.invalid) {
      this.verifyForm.markAllAsTouched();
      return;
    }

    this.isSubmitting.set(true);
    this.errorMessage.set(null);

    this.authService.verifyTwoFactorSetup(this.verifyForm.value.code!).subscribe({
      next: () => {
        this.isSubmitting.set(false);
        this.isSettingUp.set(false);
        this.isEnabled.set(true);
        this.qrCodeDataUrl.set(null);
        this.secret.set(null);
        this.verifyForm.reset();
        this.toastService.success('Two-factor authentication enabled');
      },
      error: (err) => {
        this.isSubmitting.set(false);
        this.errorMessage.set(this.extractErrorMessage(err, 'Invalid code. Try again.'));
      },
    });
  }

  cancelSetup(): void {
    this.isSettingUp.set(false);
    this.qrCodeDataUrl.set(null);
    this.secret.set(null);
    this.verifyForm.reset();
    this.errorMessage.set(null);
  }

  disable(): void {
    if (this.disableForm.invalid) {
      this.disableForm.markAllAsTouched();
      return;
    }

    this.isSubmitting.set(true);
    this.errorMessage.set(null);

    this.authService.disableTwoFactor(this.disableForm.value.code!).subscribe({
      next: () => {
        this.isSubmitting.set(false);
        this.isEnabled.set(false);
        this.disableForm.reset();
        this.toastService.success('Two-factor authentication disabled');
      },
      error: (err) => {
        this.isSubmitting.set(false);
        this.errorMessage.set(this.extractErrorMessage(err, 'Invalid code. Try again.'));
      },
    });
  }

  private extractErrorMessage(err: unknown, fallback: string): string {
    const message = (err as { error?: { message?: string } })?.error?.message;
    return message || fallback;
  }
}
