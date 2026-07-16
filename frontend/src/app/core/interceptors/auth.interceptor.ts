import { HttpErrorResponse, HttpEvent, HttpHandlerFn, HttpInterceptorFn, HttpRequest } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { BehaviorSubject, Observable, catchError, filter, switchMap, take, throwError } from 'rxjs';
import { AuthService } from '../services/auth.service';
import { ToastService } from '../services/toast.service';

// Module-level so concurrent requests share a single in-flight refresh call.
let isRefreshing = false;
const refreshedToken$ = new BehaviorSubject<string | null>(null);

const PUBLIC_AUTH_PATHS = ['/api/auth/login', '/api/auth/register', '/api/auth/refresh', '/api/auth/2fa/challenge'];

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService);
  const toastService = inject(ToastService);
  const router = inject(Router);
  const token = authService.getToken();

  const cloned = addToken(req, token);

  return next(cloned).pipe(
    catchError((error: HttpErrorResponse) => {
      const isPublicAuthPath = PUBLIC_AUTH_PATHS.some((path) => req.url.includes(path));

      if (error.status === 401 && !isPublicAuthPath && authService.getRefreshToken()) {
        return handleUnauthorized(req, next, authService, toastService, router);
      }

      if (error.status === 401 && !isPublicAuthPath) {
        authService.logout();
        toastService.info('Your session has expired. Please sign in again.');
        router.navigateByUrl('/login');
      }

      return throwError(() => error);
    })
  );
};

function handleUnauthorized(
  req: HttpRequest<unknown>,
  next: HttpHandlerFn,
  authService: AuthService,
  toastService: ToastService,
  router: Router
): Observable<HttpEvent<unknown>> {
  if (!isRefreshing) {
    isRefreshing = true;
    refreshedToken$.next(null);

    return authService.refreshAccessToken().pipe(
      switchMap((response) => {
        isRefreshing = false;
        refreshedToken$.next(response.token);
        return next(addToken(req, response.token));
      }),
      catchError((refreshError) => {
        isRefreshing = false;
        authService.logout();
        toastService.info('Your session has expired. Please sign in again.');
        router.navigateByUrl('/login');
        return throwError(() => refreshError);
      })
    );
  }

  return refreshedToken$.pipe(
    filter((token): token is string => token !== null),
    take(1),
    switchMap((token) => next(addToken(req, token)))
  );
}

function addToken(req: HttpRequest<unknown>, token: string | null): HttpRequest<unknown> {
  return token ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : req;
}
