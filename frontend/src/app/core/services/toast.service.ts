import { Injectable, signal } from '@angular/core';

export type ToastType = 'success' | 'error' | 'info';

export interface Toast {
  id: number;
  message: string;
  type: ToastType;
  leaving: boolean;
}

const DEFAULT_DURATION_MS = 3000;
const EXIT_ANIMATION_MS = 200;

@Injectable({ providedIn: 'root' })
export class ToastService {
  toasts = signal<Toast[]>([]);
  private nextId = 0;

  success(message: string, durationMs = DEFAULT_DURATION_MS): void {
    this.show(message, 'success', durationMs);
  }

  error(message: string, durationMs = DEFAULT_DURATION_MS): void {
    this.show(message, 'error', durationMs);
  }

  info(message: string, durationMs = DEFAULT_DURATION_MS): void {
    this.show(message, 'info', durationMs);
  }

  /** Plays the exit transition, then removes the toast once it finishes. */
  dismiss(id: number): void {
    this.toasts.update((toasts) => toasts.map((t) => (t.id === id ? { ...t, leaving: true } : t)));
    setTimeout(() => {
      this.toasts.update((toasts) => toasts.filter((t) => t.id !== id));
    }, EXIT_ANIMATION_MS);
  }

  private show(message: string, type: ToastType, durationMs: number): void {
    const id = this.nextId++;
    this.toasts.update((toasts) => [...toasts, { id, message, type, leaving: false }]);
    setTimeout(() => this.dismiss(id), Math.max(0, durationMs - EXIT_ANIMATION_MS));
  }
}
