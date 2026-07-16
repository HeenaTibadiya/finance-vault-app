import { Component, OnInit, computed, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Router } from '@angular/router';
import { FinanceService } from '../../core/services/finance.service';
import { AuthService } from '../../core/services/auth.service';
import { DashboardSummary, TrendPoint } from '../../core/models/finance.model';
import { categoryColor } from '../../shared/category-colors';
import { animateCount } from '../../shared/animate-count';
import { AnimateWidthDirective } from '../../shared/animate-width.directive';

interface SummaryCard {
  label: string;
  value: string;
}

interface CategorySpendView {
  name: string;
  amount: string;
  percent: number;
  background: string;
  foreground: string;
}

interface TransactionView {
  icon: string;
  label: string;
  amount: string;
  type: 'in' | 'out';
  background: string;
  foreground: string;
}

interface TrendBar {
  label: string;
  incomePercent: number;
  expensePercent: number;
  incomeValue: string;
  expenseValue: string;
}

interface AnimatedSummary {
  totalBalance: number;
  spentThisMonth: number;
  budgetLeft: number;
  vaultItemCount: number;
}

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, AnimateWidthDirective],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.scss',
})
export class DashboardComponent implements OnInit {
  isLoading = signal(true);
  summary = signal<DashboardSummary | null>(null);
  trend = signal<TrendPoint[]>([]);
  animated = signal<AnimatedSummary>({ totalBalance: 0, spentThisMonth: 0, budgetLeft: 0, vaultItemCount: 0 });

  summaryCards = computed<SummaryCard[]>(() => {
    if (!this.summary()) return [];
    const a = this.animated();
    return [
      { label: 'Total balance', value: this.formatCurrency(a.totalBalance) },
      { label: 'Spent this month', value: this.formatCurrency(a.spentThisMonth) },
      { label: 'Budget left', value: this.formatCurrency(a.budgetLeft) },
      { label: 'Vault items', value: String(Math.round(a.vaultItemCount)) },
    ];
  });

  categorySpend = computed<CategorySpendView[]>(() => {
    const s = this.summary();
    if (!s) return [];
    return s.categorySpend.map((c) => {
      const color = categoryColor(c.name);
      return {
        name: c.name,
        amount: this.formatCurrency(c.amount),
        percent: c.percent,
        background: color.background,
        foreground: color.foreground,
      };
    });
  });

  recentTransactions = computed<TransactionView[]>(() => {
    const s = this.summary();
    if (!s) return [];
    return s.recentTransactions.map((t) => {
      const color = categoryColor(t.categoryName);
      return {
        icon: t.categoryIcon,
        label: t.description,
        amount: `${t.type === 'INCOME' ? '+' : '-'}${this.formatCurrency(t.amount)}`,
        type: t.type === 'INCOME' ? 'in' : 'out',
        background: color.background,
        foreground: color.foreground,
      };
    });
  });

  trendBars = computed<TrendBar[]>(() => {
    const points = this.trend();
    if (points.length === 0) return [];

    const maxValue = Math.max(1, ...points.map((p) => Math.max(p.income, p.expense)));

    return points.map((p) => ({
      label: this.formatMonthLabel(p.month),
      incomePercent: (p.income / maxValue) * 100,
      expensePercent: (p.expense / maxValue) * 100,
      incomeValue: this.formatCurrency(p.income),
      expenseValue: this.formatCurrency(p.expense),
    }));
  });

  greeting = computed(() => {
    const firstName = this.authService.currentUser()?.displayName?.split(' ')[0];
    const hour = new Date().getHours();
    const timeOfDay = hour < 12 ? 'Good morning' : hour < 18 ? 'Good afternoon' : 'Good evening';
    return firstName ? `${timeOfDay}, ${firstName}` : timeOfDay;
  });

  currentMonthLabel = computed(() => new Date().toLocaleDateString('en-US', { month: 'long' }));

  constructor(
    private financeService: FinanceService,
    private authService: AuthService,
    private router: Router
  ) {}

  ngOnInit(): void {
    if (!this.authService.currentUser()) {
      this.authService.loadCurrentUser().subscribe();
    }

    this.financeService.getDashboardSummary().subscribe({
      next: (summary) => {
        this.summary.set(summary);
        this.isLoading.set(false);
        this.animateSummaryIn(summary);
      },
      error: () => this.isLoading.set(false),
    });

    this.financeService.getSpendingTrend(6).subscribe({
      next: (trend) => this.trend.set(trend),
      error: () => this.trend.set([]),
    });
  }

  addTransaction(): void {
    this.router.navigateByUrl('/finance/transactions/new');
  }

  openVault(): void {
    this.router.navigateByUrl('/vault');
  }

  manageCategories(): void {
    this.router.navigateByUrl('/finance/categories');
  }

  private animateSummaryIn(summary: DashboardSummary): void {
    const targets: AnimatedSummary = {
      totalBalance: summary.totalBalance,
      spentThisMonth: summary.spentThisMonth,
      budgetLeft: summary.budgetLeft,
      vaultItemCount: summary.vaultItemCount,
    };

    (Object.keys(targets) as (keyof AnimatedSummary)[]).forEach((key) => {
      animateCount(targets[key], 800, (value) => {
        this.animated.update((current) => ({ ...current, [key]: value }));
      });
    });
  }

  private formatMonthLabel(isoMonth: string): string {
    const [year, month] = isoMonth.split('-').map(Number);
    return new Date(year, month - 1, 1).toLocaleDateString('en-US', { month: 'short' });
  }

  private formatCurrency(value: number): string {
    return new Intl.NumberFormat('en-US', {
      style: 'currency',
      currency: 'USD',
      maximumFractionDigits: 0,
    }).format(value);
  }
}
