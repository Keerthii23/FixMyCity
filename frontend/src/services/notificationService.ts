import axios from "axios";

export interface NotificationItem {
  id: number;
  type: string;
  title: string;
  message: string;
  issueId: number | null;
  createdAt: string;
  readAt: string | null;
  read: boolean;
}

const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080",
  timeout: 10000
});

export async function getNotifications(token: string): Promise<NotificationItem[]> {
  const response = await apiClient.get<NotificationItem[]>("/api/v1/notifications/mine", {
    headers: { Authorization: `Bearer ${token}` }
  });
  return response.data;
}

export async function markNotificationRead(token: string, notificationId: number): Promise<NotificationItem> {
  const response = await apiClient.patch<NotificationItem>(`/api/v1/notifications/${notificationId}/read`, {}, {
    headers: { Authorization: `Bearer ${token}` }
  });
  return response.data;
}

export async function markAllNotificationsRead(token: string): Promise<{ updatedCount: number }> {
  const response = await apiClient.post<{ updatedCount: number }>("/api/v1/notifications/read-all", {}, {
    headers: { Authorization: `Bearer ${token}` }
  });
  return response.data;
}
