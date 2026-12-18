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

export interface NotificationPage {
  content: NotificationItem[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
  first: boolean;
  last: boolean;
}

const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080",
  timeout: 10000
});

export async function getUnreadNotificationCount(token: string): Promise<number> {
  const response = await apiClient.get<{ unreadCount: number }>("/api/v1/notifications/unread-count", {
    headers: { Authorization: `Bearer ${token}` }
  });
  return response.data.unreadCount;
}

export async function getNotifications(token: string, page = 0, size = 10, unreadOnly = false, type?: string): Promise<NotificationPage> {
  const response = await apiClient.get<NotificationPage>("/api/v1/notifications/mine/page", {
    headers: { Authorization: `Bearer ${token}` },
    params: { page, size, unreadOnly, ...(type ? { type } : {}) }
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
