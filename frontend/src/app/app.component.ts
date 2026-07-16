import { Component, signal } from '@angular/core';
import { NavigationEnd, Router, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs';
import { ToastComponent } from './shared/toast/toast.component';
import { AppHeaderComponent } from './shared/app-header/app-header.component';

const PUBLIC_ROUTE_PREFIXES = ['/login', '/signup', '/forgot-password', '/reset-password'];

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, ToastComponent, AppHeaderComponent],
  templateUrl: './app.component.html',
  styleUrl: './app.component.scss'
})
export class AppComponent {
  title = 'finance-vault-app';
  showHeader = signal(false);

  constructor(private router: Router) {
    this.updateHeaderVisibility(this.router.url);

    this.router.events.pipe(filter((event) => event instanceof NavigationEnd)).subscribe((event) => {
      this.updateHeaderVisibility((event as NavigationEnd).urlAfterRedirects);
    });
  }

  private updateHeaderVisibility(url: string): void {
    this.showHeader.set(!PUBLIC_ROUTE_PREFIXES.some((prefix) => url.startsWith(prefix)));
  }
}
