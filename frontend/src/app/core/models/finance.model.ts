export type TransactionType = 'INCOME' | 'EXPENSE';

export interface Category {
  id: string;
  name: string;
  type: TransactionType;
  icon: string;
  monthlyBudget: number | null;
}

export interface CategoryRequest {
  name: string;
  type: TransactionType;
  icon?: string;
  monthlyBudget?: number | null;
}

export interface CategoryUpdateRequest {
  name: string;
  icon?: string;
  monthlyBudget?: number | null;
}

export interface Transaction {
  id: string;
  categoryId: string;
  categoryName: string;
  categoryIcon: string;
  type: TransactionType;
  amount: number;
  description: string;
  occurredAt: string;
}

export interface TransactionRequest {
  categoryId: string;
  type: TransactionType;
  amount: number;
  description: string;
  occurredAt: string;
}

export interface CategorySpend {
  name: string;
  amount: number;
  percent: number;
}

export interface DashboardSummary {
  totalBalance: number;
  spentThisMonth: number;
  budgetLeft: number;
  vaultItemCount: number;
  categorySpend: CategorySpend[];
  recentTransactions: Transaction[];
}

export interface TrendPoint {
  month: string;
  income: number;
  expense: number;
}
