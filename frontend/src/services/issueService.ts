import axios from "axios";

export interface IssueCategory { id: number; name: string; slug: string; description: string; }
export interface IssueLocationPayload { latitude: number; longitude: number; address: string; landmark?: string; }
export interface CreateIssuePayload { title: string; description: string; categoryId: number; location?: IssueLocationPayload; }
export interface CreatedIssue {
  id: number; title: string; description: string; categoryId: number; categoryName: string;
  reporterId: number; status: string; priority: string; createdAt: string; updatedAt: string;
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
