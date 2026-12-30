import type { User } from "./User";
import type { OutputType as CounterData } from "../endpoints/counter_GET.schema";

const USER_KEY = "deniz.offline.user.v1";
const COUNTER_KEY = "deniz.offline.counter.v1";
const SALES_KEY = "deniz.offline.sales.v1";
const EXPENSES_KEY = "deniz.offline.expenses.v1";

export type PendingSale = {
  localId: string;
  serviceId: string;
  serviceName: string;
  quantity: number;
  total: number;
  employeeName: string;
  paymentMethod: "cash" | "card";
  createdAt: string;
};

function readJson<T>(key: string, fallback: T): T {
  if (typeof window === "undefined") return fallback;
  try {
    const raw = window.localStorage.getItem(key);
    return raw ? (JSON.parse(raw) as T) : fallback;
  } catch {
    return fallback;
  }
}

export function getOfflineUser(): User | null { return readJson<User | null>(USER_KEY, null); }
export function saveOfflineUser(user: User): void { if (typeof window !== "undefined") window.localStorage.setItem(USER_KEY, JSON.stringify(user)); }
export function clearOfflineUser(): void { if (typeof window !== "undefined") window.localStorage.removeItem(USER_KEY); }
export function getCachedCounter(): CounterData | null { return readJson<CounterData | null>(COUNTER_KEY, null); }
export function saveCachedCounter(data: CounterData): void { if (typeof window !== "undefined") window.localStorage.setItem(COUNTER_KEY, JSON.stringify(data)); }
export function getPendingSales(): PendingSale[] { return readJson<PendingSale[]>(SALES_KEY, []); }
function savePendingSales(sales: PendingSale[]): void { if (typeof window !== "undefined") window.localStorage.setItem(SALES_KEY, JSON.stringify(sales)); }
export function addPendingSale(sale: Omit<PendingSale, "localId" | "createdAt">): PendingSale {
  const item: PendingSale = { ...sale, localId: `${Date.now()}-${Math.random().toString(36).slice(2)}`, createdAt: new Date().toISOString() };
  savePendingSales([...getPendingSales(), item]);
  return item;
}
export function removePendingSale(localId: string): void { savePendingSales(getPendingSales().filter(sale => sale.localId !== localId)); }

export type PendingExpense = { localId: string; title: string; amount: number; createdAt: string };
export function getPendingExpenses(): PendingExpense[] { return readJson<PendingExpense[]>(EXPENSES_KEY, []); }
function savePendingExpenses(items: PendingExpense[]): void { if (typeof window !== "undefined") window.localStorage.setItem(EXPENSES_KEY, JSON.stringify(items)); }
export function addPendingExpense(item: { title: string; amount: number }): PendingExpense {
  const expense = { ...item, localId: `expense-${Date.now()}-${Math.random().toString(36).slice(2)}`, createdAt: new Date().toISOString() };
  savePendingExpenses([...getPendingExpenses(), expense]);
  return expense;
}
export function removePendingExpense(localId: string): void { savePendingExpenses(getPendingExpenses().filter(item => item.localId !== localId)); }