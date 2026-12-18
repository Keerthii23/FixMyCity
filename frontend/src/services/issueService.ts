import axios from "axios";

export interface IssueCategory { id: number; name: string; slug: string; description: string; }
export interface SimilarIssueSuggestion { id: number; title: string; status: string; createdAt: string; }
export interface IssueLocationPayload { latitude: number; longitude: number; address: string; landmark?: string; }
export interface CreateIssuePayload { title: string; description: string; categoryId: number; location?: IssueLocationPayload; }
export interface IssuePage<T> { items: T[]; page: number; size: number; totalElements: number; totalPages: number; first: boolean; last: boolean; }
export interface CreatedIssue {
  id: number; title: string; description: string; categoryId: number; categoryName: string;
  reporterId: number; assignedEmployeeId?: number | null; assignedEmployeeName?: string | null;
  assignedDepartmentId?: number | null; assignedDepartmentName?: string | null;
  status: string; priority: string; createdAt: string; updatedAt: string;
  slaDueAt?: string | null; slaBreached?: boolean;
  location?: IssueLocationPayload;
}
const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080",
  timeout: 10000
});
export async function getIssueCategories(): Promise<IssueCategory[]> {
  const response = await apiClient.get<IssueCategory[]>("/api/v1/categories");
  return response.data;
}
export async function findSimilarIssues(token: string, categoryId: number, query: string): Promise<SimilarIssueSuggestion[]> {
  const response = await apiClient.get<SimilarIssueSuggestion[]>("/api/v1/issues/similar", {
    headers: { Authorization: `Bearer ${token}` }, params: { categoryId, query }
  });
  return response.data;
}

export async function createIssue(token: string, payload: CreateIssuePayload): Promise<CreatedIssue> {
  const response = await apiClient.post<CreatedIssue>("/api/v1/issues", payload, {
    headers: { Authorization: `Bearer ${token}` }
  });
  return response.data;
}
export async function getMyIssues(token: string): Promise<CreatedIssue[]> {
  const response = await apiClient.get<CreatedIssue[]>("/api/v1/issues/mine", {
    headers: { Authorization: `Bearer ${token}` }
  });
  return response.data;
}

export async function getEmployeeIssues(token: string, page = 0, size = 10, status?: string, priority?: string, query?: string, categoryId?: number, oldestFirst?: boolean): Promise<IssuePage<CreatedIssue>> {
  const response = await apiClient.get<IssuePage<CreatedIssue>>(
    "/api/v1/employee/issues/mine",
    { headers: { Authorization: `Bearer ${token}` }, params: { page, size, ...(status ? { status } : {}), ...(priority ? { priority } : {}), ...(query ? { query } : {}), ...(categoryId !== undefined ? { categoryId } : {}), ...(oldestFirst ? { oldestFirst: true } : {}) } }
  );
  return response.data;
}

export async function getDepartmentIssues(token: string, page = 0, size = 10, status?: string, priority?: string, query?: string, categoryId?: number, oldestFirst?: boolean): Promise<IssuePage<CreatedIssue>> {
  const response = await apiClient.get<IssuePage<CreatedIssue>>(
    "/api/v1/department/issues/mine",
    { headers: { Authorization: `Bearer ${token}` }, params: { page, size, ...(status ? { status } : {}), ...(priority ? { priority } : {}), ...(query ? { query } : {}), ...(categoryId !== undefined ? { categoryId } : {}), ...(oldestFirst ? { oldestFirst: true } : {}) } }
  );
  return response.data;
}

export async function updateIssueStatus(
  token: string,
  issueId: number,
  status: string,
  comment: string
): Promise<CreatedIssue> {
  const response = await apiClient.patch<CreatedIssue>(`/api/v1/issues/${issueId}/status`, { status, comment }, {
    headers: { Authorization: `Bearer ${token}` }
  });
  return response.data;
}

export interface IssueAttachment {
  id: number;
  issueId: number;
  uploadedById: number;
  originalFileName: string;
  contentType: string;
  fileSize: number;
  createdAt: string;
}

export async function getIssueAttachments(token: string, issueId: number): Promise<IssueAttachment[]> {
  const response = await apiClient.get<IssueAttachment[]>(`/api/v1/issues/${issueId}/attachments`, {
    headers: { Authorization: `Bearer ${token}` }
  });
  return response.data;
}

export async function downloadIssueAttachment(token: string, issueId: number, attachmentId: number): Promise<Blob> {
  const response = await apiClient.get<Blob>(`/api/v1/issues/${issueId}/attachments/${attachmentId}/content`, {
    headers: { Authorization: `Bearer ${token}` }, responseType: "blob"
  });
  return response.data;
}

export async function uploadIssueAttachment(
  token: string,
  issueId: number,
  file: File
): Promise<IssueAttachment> {
  const formData = new FormData();
  formData.append("file", file);
  const response = await apiClient.post<IssueAttachment>(
    `/api/v1/issues/${issueId}/attachments`,
    formData,
    { headers: { Authorization: `Bearer ${token}` } }
  );
  return response.data;
}

export interface IssueFeedback { id: number; issueId: number; rating: number; comment: string | null; createdAt: string; }
export interface IssueFeedbackStatus { submitted: boolean; feedback: IssueFeedback | null; }

export async function getIssueFeedbackStatus(token: string, issueId: number): Promise<IssueFeedbackStatus> {
  const response = await apiClient.get<IssueFeedbackStatus>(`/api/v1/issues/${issueId}/feedback`, {
    headers: { Authorization: `Bearer ${token}` }
  });
  return response.data;
}

export async function submitIssueFeedback(token: string, issueId: number, rating: number, comment?: string): Promise<IssueFeedback> {
  const response = await apiClient.post<IssueFeedback>(`/api/v1/issues/${issueId}/feedback`, { rating, ...(comment ? { comment } : {}) }, {
    headers: { Authorization: `Bearer ${token}` }
  });
  return response.data;
}

export async function updateIssueFeedback(token: string, issueId: number, rating: number, comment?: string): Promise<IssueFeedback> {
  const response = await apiClient.put<IssueFeedback>(`/api/v1/issues/${issueId}/feedback`, { rating, ...(comment ? { comment } : {}) }, {
    headers: { Authorization: `Bearer ${token}` }
  });
  return response.data;
}

export interface IssueStatusHistoryEntry { id: number; previousStatus: string | null; newStatus: string; comment: string; changedByName: string; changedAt: string; }

export async function getAssignedIssueStatusHistory(token: string, issueId: number): Promise<IssueStatusHistoryEntry[]> {
  const response = await apiClient.get<IssueStatusHistoryEntry[]>(`/api/v1/employee/issues/${issueId}/history`, {
    headers: { Authorization: `Bearer ${token}` }
  });
  return response.data;
}

export async function addIssueComment(token: string, issueId: number, comment: string): Promise<IssueStatusHistoryEntry> {
  const response = await apiClient.post<IssueStatusHistoryEntry>(`/api/v1/issues/${issueId}/comments`, { comment }, {
    headers: { Authorization: `Bearer ${token}` }
  });
  return response.data;
}

export async function getMyIssueStatusHistory(token: string, issueId: number): Promise<IssueStatusHistoryEntry[]> {
  const response = await apiClient.get<IssueStatusHistoryEntry[]>("/api/v1/issues/" + issueId + "/history", { headers: { Authorization: "Bearer " + token } });
  return response.data;
}

export interface CitizenIssueFilters {
  status?: string;
  priority?: string;
  categoryId?: number;
  createdFrom?: string;
  createdTo?: string;
  query?: string;
  page?: number;
  size?: number;
}

export async function searchMyIssues(
  token: string,
  filters: CitizenIssueFilters = {}
): Promise<IssuePage<CreatedIssue>> {
  const response = await apiClient.get<IssuePage<CreatedIssue>>("/api/v1/issues/mine/search", {
    headers: { Authorization: `Bearer ${token}` },
    params: {
      page: filters.page ?? 0,
      size: filters.size ?? 10,
      ...(filters.status ? { status: filters.status } : {}),
      ...(filters.priority ? { priority: filters.priority } : {}),
      ...(filters.categoryId !== undefined ? { categoryId: filters.categoryId } : {}),
      ...(filters.createdFrom ? { createdFrom: filters.createdFrom } : {}),
      ...(filters.createdTo ? { createdTo: filters.createdTo } : {}),
      ...(filters.query ? { query: filters.query } : {})
    }
  });
  return response.data;
}
