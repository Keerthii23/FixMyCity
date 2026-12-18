import axios from "axios";

export interface CategoryIssueCount { categoryName: string; issueCount: number; }
export interface AdminFeedbackSummary { totalResponses: number; averageRating: number; ratingCounts: Record<string, number>; }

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

function csvCell(value: string | number): string {
  return `"${String(value).replaceAll('"', '""')}"`;
}

export function buildAdminDashboardCsv(overview: AdminDashboardOverview, categories: CategoryIssueCount[]): string {
  const rows: Array<Array<string | number>> = [
    ["FixMyCity dashboard report"],
    ["Scope", overview.scope],
    ["Department", overview.departmentName ?? ""],
    ["Generated at", overview.generatedAt],
    [],
    ["Summary", "Count"],
    ["Total issues", overview.totalIssues],
    ["Total accounts", overview.totalAccounts],
    [],
    ["Issues by status", "Count"],
    ...Object.entries(overview.issuesByStatus),
    [],
    ["Issues by category", "Count"],
    ...categories.map((category) => [category.categoryName, category.issueCount])
  ];
  return rows.map((row) => row.map(csvCell).join(",")).join("\r\n");
}

export async function getAdminCategoryBreakdown(token: string): Promise<CategoryIssueCount[]> {
  const response = await apiClient.get<CategoryIssueCount[]>("/api/v1/admin/dashboard/category-breakdown", {
    headers: { Authorization: `Bearer ${token}` }
  });
  return response.data;
}

export async function getAdminFeedbackSummary(token: string): Promise<AdminFeedbackSummary> {
  const response = await apiClient.get<AdminFeedbackSummary>("/api/v1/admin/dashboard/feedback-summary", {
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
