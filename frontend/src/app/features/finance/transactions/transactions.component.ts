import { Component, OnInit, computed, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { FinanceService } from '../../../core/services/finance.service';
import { ToastService } from '../../../core/services/toast.service';
import { Category, Transaction, TransactionType } from '../../../core/models/finance.model';
import { categoryColor } from '../../../shared/category-colors';

@Component({
  selector: 'app-transactions',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './transactions.component.html',
  styleUrl: './transactions.component.scss',
})
export class TransactionsComponent implements OnInit {
  transactions = signal<Transaction[]>([]);
  categories = signal<Category[]>([]);
  isLoading = signal(true);
  isFormOpen = signal(false);
  isSubmitting = signal(false);
  errorMessage = signal<string | null>(null);
  searchTerm = signal('');
  categoryFilter = signal('ALL');

  filteredTransactions = computed(() => {
    const term = this.searchTerm().trim().toLowerCase();
    const categoryId = this.categoryFilter();

    return this.transactions().filter((txn) => {
      const matchesTerm = !term || txn.description.toLowerCase().includes(term);
      const matchesCategory = categoryId === 'ALL' || txn.categoryId === categoryId;
      return matchesTerm && matchesCategory;
    });
  });

  form = this.fb.group({
    categoryId: ['', [Validators.required]],
    type: ['EXPENSE' as TransactionType, [Validators.required]],
    amount: [null as number | null, [Validators.required, Validators.min(0.01)]],
    description: ['', [Validators.required]],
    occurredAt: [new Date().toISOString().slice(0, 10), [Validators.required]],
  });

  constructor(
    private fb: FormBuilder,
    private financeService: FinanceService,
    private toastService: ToastService,
    private route: ActivatedRoute
  ) {}

  ngOnInit(): void {
    this.loadData();

    if (this.route.snapshot.url.at(-1)?.path === 'new') {
      this.isFormOpen.set(true);
    }
  }

  loadData(): void {
    this.isLoading.set(true);
    this.financeService.getCategories().subscribe((categories) => this.categories.set(categories));
    this.financeService.getTransactions().subscribe({
      next: (transactions) => {
        this.transactions.set(transactions);
        this.isLoading.set(false);
      },
      error: () => this.isLoading.set(false),
    });
  }

  onSearchChange(term: string): void {
    this.searchTerm.set(term);
  }

  onCategoryFilterChange(categoryId: string): void {
    this.categoryFilter.set(categoryId);
  }

  openForm(): void {
    this.form.reset({
      categoryId: '',
      type: 'EXPENSE',
      amount: null,
      description: '',
      occurredAt: new Date().toISOString().slice(0, 10),
    });
    this.errorMessage.set(null);
    this.isFormOpen.set(true);
  }

  closeForm(): void {
    this.isFormOpen.set(false);
  }

  onSubmit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.isSubmitting.set(true);
    this.errorMessage.set(null);

    const { categoryId, type, amount, description, occurredAt } = this.form.getRawValue();

    this.financeService
      .createTransaction({
        categoryId: categoryId!,
        type: type!,
        amount: amount!,
        description: description!,
        occurredAt: occurredAt!,
      })
      .subscribe({
        next: () => {
          this.isSubmitting.set(false);
          this.isFormOpen.set(false);
          this.toastService.success('Transaction added');
          this.loadData();
        },
        error: () => {
          this.isSubmitting.set(false);
          this.errorMessage.set('Could not save this transaction. Try again.');
        },
      });
  }

  deleteTransaction(transaction: Transaction): void {
    this.financeService.deleteTransaction(transaction.id).subscribe({
      next: () => {
        this.toastService.success('Transaction deleted');
        this.loadData();
      },
      error: () => this.toastService.error('Could not delete this transaction.'),
    });
  }

  categoryColor(name: string) {
    return categoryColor(name);
  }
}
