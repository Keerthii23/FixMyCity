import axios from "axios";

export interface AuthUser {
  id: number;
  fullName: string;
  email: string;
  role: "CITIZEN" | "EMPLOYEE" | "DEPARTMENT_ADMIN" | "SYSTEM_ADMIN";
}

export interface CurrentUserProfile extends AuthUser { createdAt: string; }

export interface AuthResponse {
  accessToken: string;
  tokenType: "Bearer";
  expiresInSeconds: number;
  user: AuthUser;
}

export interface RegisterPayload {
  fullName: string;
  email: string;
  password: string;
}

export interface LoginPayload {
  email: string;
  password: string;
}

const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080",
  headers: { "Content-Type": "application/json" },
  timeout: 10000
});

export async function register(payload: RegisterPayload): Promise<AuthResponse> {
  const response = await apiClient.post<AuthResponse>("/api/v1/auth/register", payload);
  return response.data;
}

export async function login(payload: LoginPayload): Promise<AuthResponse> {
  const response = await apiClient.post<AuthResponse>("/api/v1/auth/login", payload);
  return response.data;
}

export async function changePassword(token: string, currentPassword: string, newPassword: string): Promise<void> {
  await apiClient.patch("/api/v1/users/me/password", { currentPassword, newPassword }, {
    headers: { Authorization: `Bearer ${token}` }
  });
}

export async function updateProfile(token: string, fullName: string): Promise<AuthUser> {
  const response = await apiClient.patch<AuthUser>("/api/v1/users/me", { fullName }, {
    headers: { Authorization: `Bearer ${token}` }
  });
  return response.data;
}

export function getApiErrorMessage(error: unknown): string {
  if (axios.isAxiosError<{ message?: string }>(error)) {
    return error.response?.data?.message ?? "Unable to reach FixMyCity. Please try again.";
  }
  return "Something went wrong. Please try again.";
}
