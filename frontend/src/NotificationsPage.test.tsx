import { cleanup, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import NotificationsPage from "./pages/NotificationsPage";

const mocks = vi.hoisted(() => ({
  getNotifications: vi.fn(),
  markNotificationRead: vi.fn(),
  markAllNotificationsRead: vi.fn()
}));

vi.mock("./context/AuthContext", () => ({
  useAuth: () => ({
    accessToken: "test-token",
    user: { id: 7, fullName: "Test Citizen", email: "citizen@example.test", role: "CITIZEN" },
    updateUser: vi.fn(),
    signOut: vi.fn(),
    authenticate: vi.fn()
  })
}));

vi.mock("./services/authService", () => ({
  getApiErrorMessage: () => "Unable to load notifications."
}));

vi.mock("./services/notificationService", () => ({
  getNotifications: mocks.getNotifications,
  markNotificationRead: mocks.markNotificationRead,
  markAllNotificationsRead: mocks.markAllNotificationsRead
}));

const unread = {
  id: 101,
  type: "ISSUE_STATUS_CHANGED",
  title: "Issue update",
  message: "Your issue has moved to IN_PROGRESS.",
  issueId: 42,
  createdAt: "2026-12-18T08:00:00Z",
  readAt: null,
  read: false
};

describe("notifications page", () => {
  beforeEach(() => vi.clearAllMocks());
  afterEach(() => cleanup());

  it("loads notifications and marks an individual item as read", async () => {
    mocks.getNotifications.mockResolvedValue([unread]);
    mocks.markNotificationRead.mockResolvedValue({ ...unread, read: true, readAt: "2026-12-18T08:05:00Z" });
    const user = userEvent.setup();
    render(<MemoryRouter><NotificationsPage /></MemoryRouter>);

    expect(await screen.findByText("Issue update")).toBeInTheDocument();
    expect(screen.getByText("1 unread notification.")).toBeInTheDocument();
    await user.click(screen.getByRole("button", { name: /mark as read/i }));

    await waitFor(() => expect(mocks.markNotificationRead).toHaveBeenCalledWith("test-token", 101));
    expect(await screen.findByText("Read")).toBeInTheDocument();
    expect(screen.getByText("0 unread notifications.")).toBeInTheDocument();
  });

  it("marks all notifications as read in one request", async () => {
    mocks.getNotifications.mockResolvedValue([unread, { ...unread, id: 102, title: "Another update" }]);
    mocks.markAllNotificationsRead.mockResolvedValue({ updatedCount: 2 });
    const user = userEvent.setup();
    render(<MemoryRouter><NotificationsPage /></MemoryRouter>);

    await screen.findByText("Another update");
    await user.click(screen.getByRole("button", { name: /mark all as read/i }));

    await waitFor(() => expect(mocks.markAllNotificationsRead).toHaveBeenCalledWith("test-token"));
    expect(screen.getByText("0 unread notifications.")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /mark as read/i })).not.toBeInTheDocument();
  });
});
