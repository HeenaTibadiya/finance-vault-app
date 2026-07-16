import { Routes } from '@angular/router';
import { LoginComponent } from './features/auth/login/login.component';
import { SignupComponent } from './features/auth/signup/signup.component';
import { ForgotPasswordComponent } from './features/auth/forgot-password/forgot-password.component';
import { ResetPasswordComponent } from './features/auth/reset-password/reset-password.component';
import { DashboardComponent } from './features/dashboard/dashboard.component';
import { VaultComponent } from './features/vault/vault.component';
import { TransactionsComponent } from './features/finance/transactions/transactions.component';
import { CategoriesComponent } from './features/finance/categories/categories.component';
import { SecuritySettingsComponent } from './features/settings/security/security.component';
import { authGuard } from './core/guards/auth.guard';

export const routes: Routes = [
  { path: '', redirectTo: 'login', pathMatch: 'full' },
  { path: 'login', component: LoginComponent },
  { path: 'signup', component: SignupComponent },
  { path: 'forgot-password', component: ForgotPasswordComponent },
  { path: 'reset-password', component: ResetPasswordComponent },
  { path: 'dashboard', component: DashboardComponent, canActivate: [authGuard] },
  { path: 'vault', component: VaultComponent, canActivate: [authGuard] },
  { path: 'finance/transactions', component: TransactionsComponent, canActivate: [authGuard] },
  { path: 'finance/transactions/new', component: TransactionsComponent, canActivate: [authGuard] },
  { path: 'finance/categories', component: CategoriesComponent, canActivate: [authGuard] },
  { path: 'settings/security', component: SecuritySettingsComponent, canActivate: [authGuard] },
  { path: '**', redirectTo: 'login' },
];
