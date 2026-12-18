import axios from "axios";

export interface CategoryIssueCount { categoryName: string; issueCount: number; }

export interface AdminDashboardOverview {
  totalIssues: number;
  totalAccounts: number;
  issuesByStatus: Record<string, number>;
  scope: "SYSTEM_WIDE" | "DEPARTMENT" | "DEPARTMENT_UNASSIGNED";
  departmentId: number | null;
  departmentName: string | null;
  generatedAt: string;
}

const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080",
  timeout: 10000
});

export async function getAdminCategoryBreakdown(token: string): Promise<CategoryIssueCount[]> {
  const response = await apiClient.get<CategoryIssueCount[]>("/api/v1/admin/dashboard/category-breakdown", {
    headers: { Authorization: `Bearer ${token}` }
  });
  return response.data;
}

export async function getAdminDashboard(token: string): Promise<AdminDashboardOverview> {
  const response = await apiClient.get<AdminDashboardOverview>("/api/v1/admin/dashboard/overview", {
    headers: { Authorization: `Bearer ${token}` }
  });
  return response.data;
}
