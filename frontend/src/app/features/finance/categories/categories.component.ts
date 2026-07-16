import { Component, OnInit, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { FinanceService } from '../../../core/services/finance.service';
import { ToastService } from '../../../core/services/toast.service';
import { Category, TransactionType } from '../../../core/models/finance.model';
import { categoryColor } from '../../../shared/category-colors';

@Component({
  selector: 'app-categories',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './categories.component.html',
  styleUrl: './categories.component.scss',
})
export class CategoriesComponent implements OnInit {
  categories = signal<Category[]>([]);
  isLoading = signal(true);
  editingId = signal<string | null>(null);
  isAddFormOpen = signal(false);
  isSubmitting = signal(false);
  errorMessage = signal<string | null>(null);

  editForm = this.fb.group({
    name: ['', [Validators.required]],
    icon: [''],
    monthlyBudget: [null as number | null],
  });

  addForm = this.fb.group({
    name: ['', [Validators.required]],
    type: ['EXPENSE' as TransactionType, [Validators.required]],
    icon: [''],
    monthlyBudget: [null as number | null],
  });

  constructor(
    private fb: FormBuilder,
    private financeService: FinanceService,
    private toastService: ToastService
  ) {}

  ngOnInit(): void {
    this.loadCategories();
  }

  loadCategories(): void {
    this.isLoading.set(true);
    this.financeService.getCategories().subscribe({
      next: (categories) => {
        this.categories.set(categories);
        this.isLoading.set(false);
      },
      error: () => this.isLoading.set(false),
    });
  }

  startEdit(category: Category): void {
    this.editingId.set(category.id);
    this.errorMessage.set(null);
    this.editForm.setValue({
      name: category.name,
      icon: category.icon,
      monthlyBudget: category.monthlyBudget,
    });
  }

  cancelEdit(): void {
    this.editingId.set(null);
  }

  saveEdit(category: Category): void {
    if (this.editForm.invalid) {
      this.editForm.markAllAsTouched();
      return;
    }

    this.isSubmitting.set(true);
    this.errorMessage.set(null);
    const { name, icon, monthlyBudget } = this.editForm.getRawValue();

    this.financeService
      .updateCategory(category.id, { name: name!, icon: icon || undefined, monthlyBudget })
      .subscribe({
        next: () => {
          this.isSubmitting.set(false);
          this.editingId.set(null);
          this.toastService.success('Category updated');
          this.loadCategories();
        },
        error: (err) => {
          this.isSubmitting.set(false);
          this.errorMessage.set(this.extractErrorMessage(err, 'Could not save changes.'));
        },
      });
  }

  openAddForm(): void {
    this.addForm.reset({ name: '', type: 'EXPENSE', icon: '', monthlyBudget: null });
    this.errorMessage.set(null);
    this.isAddFormOpen.set(true);
  }

  closeAddForm(): void {
    this.isAddFormOpen.set(false);
  }

  submitAddForm(): void {
    if (this.addForm.invalid) {
      this.addForm.markAllAsTouched();
      return;
    }

    this.isSubmitting.set(true);
    this.errorMessage.set(null);
    const { name, type, icon, monthlyBudget } = this.addForm.getRawValue();

    this.financeService
      .createCategory({ name: name!, type: type!, icon: icon || undefined, monthlyBudget })
      .subscribe({
        next: () => {
          this.isSubmitting.set(false);
          this.isAddFormOpen.set(false);
          this.toastService.success('Category created');
          this.loadCategories();
        },
        error: (err) => {
          this.isSubmitting.set(false);
          this.errorMessage.set(this.extractErrorMessage(err, 'Could not create category.'));
        },
      });
  }

  categoryColor(name: string) {
    return categoryColor(name);
  }

  private extractErrorMessage(err: unknown, fallback: string): string {
    const message = (err as { error?: { message?: string } })?.error?.message;
    return message || fallback;
  }
}
