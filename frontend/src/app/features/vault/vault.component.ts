import { Component, OnInit, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { VaultService } from '../../core/services/vault.service';
import { ToastService } from '../../core/services/toast.service';
import { VaultEntry } from '../../core/models/vault.model';

@Component({
  selector: 'app-vault',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './vault.component.html',
  styleUrl: './vault.component.scss',
})
export class VaultComponent implements OnInit {
  entries = signal<VaultEntry[]>([]);
  isLoading = signal(true);
  isFormOpen = signal(false);
  editingId = signal<string | null>(null);
  isSubmitting = signal(false);
  errorMessage = signal<string | null>(null);
  revealedId = signal<string | null>(null);
  copiedField = signal<string | null>(null);
  searchTerm = signal('');

  filteredEntries = signal<VaultEntry[]>([]);

  form = this.fb.group({
    siteName: ['', [Validators.required]],
    siteUrl: [''],
    username: ['', [Validators.required]],
    password: ['', [Validators.required]],
    notes: [''],
  });

  constructor(
    private fb: FormBuilder,
    private vaultService: VaultService,
    private toastService: ToastService
  ) {}

  ngOnInit(): void {
    this.loadEntries();
  }

  loadEntries(): void {
    this.isLoading.set(true);
    this.vaultService.list().subscribe({
      next: (entries) => {
        this.entries.set(entries);
        this.applyFilter();
        this.isLoading.set(false);
      },
      error: () => this.isLoading.set(false),
    });
  }

  onSearchChange(term: string): void {
    this.searchTerm.set(term);
    this.applyFilter();
  }

  private applyFilter(): void {
    const term = this.searchTerm().trim().toLowerCase();
    const entries = this.entries();
    this.filteredEntries.set(
      term ? entries.filter((entry) => entry.siteName.toLowerCase().includes(term)) : entries
    );
  }

  openCreateForm(): void {
    this.editingId.set(null);
    this.form.reset();
    this.errorMessage.set(null);
    this.isFormOpen.set(true);
  }

  openEditForm(entry: VaultEntry): void {
    this.editingId.set(entry.id);
    this.errorMessage.set(null);
    this.form.setValue({
      siteName: entry.siteName,
      siteUrl: entry.siteUrl ?? '',
      username: entry.username,
      password: entry.password,
      notes: entry.notes ?? '',
    });
    this.isFormOpen.set(true);
  }

  closeForm(): void {
    this.isFormOpen.set(false);
    this.editingId.set(null);
  }

  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.isSubmitting.set(true);
    this.errorMessage.set(null);

    const { siteName, siteUrl, username, password, notes } = this.form.getRawValue();
    const request = {
      siteName: siteName!,
      siteUrl: siteUrl || undefined,
      username: username!,
      password: password!,
      notes: notes || undefined,
    };

    const editingId = this.editingId();
    const save$ = editingId ? this.vaultService.update(editingId, request) : this.vaultService.create(request);

    save$.subscribe({
      next: () => {
        this.isSubmitting.set(false);
        this.isFormOpen.set(false);
        this.editingId.set(null);
        this.toastService.success(editingId ? 'Vault entry updated' : 'Vault entry added');
        this.loadEntries();
      },
      error: () => {
        this.isSubmitting.set(false);
        this.errorMessage.set('Could not save this entry. Try again.');
      },
    });
  }

  deleteEntry(entry: VaultEntry): void {
    this.vaultService.delete(entry.id).subscribe({
      next: () => {
        this.toastService.success(`Deleted "${entry.siteName}"`);
        this.loadEntries();
      },
      error: () => this.toastService.error('Could not delete this entry.'),
    });
  }

  toggleReveal(entry: VaultEntry): void {
    this.revealedId.set(this.revealedId() === entry.id ? null : entry.id);
  }

  copyToClipboard(field: string, value: string): void {
    navigator.clipboard?.writeText(value).then(() => {
      this.copiedField.set(field);
      setTimeout(() => this.copiedField.set(null), 1500);
    });
  }
}
