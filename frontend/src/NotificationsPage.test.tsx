import { cleanup, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import NotificationsPage from "./pages/NotificationsPage";

const mocks = vi.hoisted(() => ({
  getNotifications: vi.fn(),
  getUnreadNotificationCount: vi.fn(),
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
  getUnreadNotificationCount: mocks.getUnreadNotificationCount,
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

function notificationPage(content: Array<Omit<typeof unread, "issueId"> & { issueId: number | null }>, number = 0, totalPages = 1) {
  return {
    content,
    totalElements: totalPages * 10,
    totalPages,
    number,
    size: 10,
    first: number === 0,
    last: number === totalPages - 1
  };
}

describe("notifications page", () => {
  beforeEach(() => { vi.clearAllMocks(); mocks.getUnreadNotificationCount.mockResolvedValue(1); });
  afterEach(() => cleanup());

  it("loads notifications and marks an individual item as read", async () => {
    mocks.getNotifications.mockResolvedValue(notificationPage([unread]));
    mocks.markNotificationRead.mockResolvedValue({ ...unread, read: true, readAt: "2026-12-18T08:05:00Z" });
    const user = userEvent.setup();
    render(<MemoryRouter><NotificationsPage /></MemoryRouter>);

    expect(await screen.findByText("Issue update")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "View report #42" })).toHaveAttribute("href", "/issues/mine");
    expect(screen.getByText("1 unread notification · 10 notifications in this view.")).toBeInTheDocument();
    await user.click(screen.getByRole("button", { name: /mark as read/i }));

    await waitFor(() => expect(mocks.markNotificationRead).toHaveBeenCalledWith("test-token", 101));
    expect(await screen.findByText("Read")).toBeInTheDocument();
    expect(screen.getByText("0 unread notifications · 10 notifications in this view.")).toBeInTheDocument();
    expect(mocks.getNotifications).toHaveBeenCalledWith("test-token", 0, 10, false, undefined);
    expect(mocks.getUnreadNotificationCount).toHaveBeenCalledWith("test-token");
  });

  it("does not render a report link for notifications without an issue", async () => {
    mocks.getNotifications.mockResolvedValue(notificationPage([{ ...unread, issueId: null }]));
    render(<MemoryRouter><NotificationsPage /></MemoryRouter>);
    await screen.findByText("Issue update");
    expect(screen.queryByRole("link", { name: /view report/i })).not.toBeInTheDocument();
  });

  it("marks all notifications on the current page as read in one request", async () => {
    mocks.getNotifications.mockResolvedValue(notificationPage([unread, { ...unread, id: 102, title: "Another update" }]));
    mocks.markAllNotificationsRead.mockResolvedValue({ updatedCount: 2 });
    const user = userEvent.setup();
    render(<MemoryRouter><NotificationsPage /></MemoryRouter>);

    await screen.findByText("Another update");
    await user.click(screen.getByRole("button", { name: /mark all as read/i }));

    await waitFor(() => expect(mocks.markAllNotificationsRead).toHaveBeenCalledWith("test-token"));
    expect(screen.getByText("0 unread notifications · 10 notifications in this view.")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /mark as read/i })).not.toBeInTheDocument();
  });

  it("filters to unread notifications and can restore the full inbox", async () => {
    mocks.getNotifications.mockResolvedValue(notificationPage([unread]));
    const user = userEvent.setup();
    render(<MemoryRouter><NotificationsPage /></MemoryRouter>);
    await screen.findByText("Issue update");
    await user.click(screen.getByRole("button", { name: "Show unread only" }));
    await waitFor(() => expect(mocks.getNotifications).toHaveBeenLastCalledWith("test-token", 0, 10, true, undefined));
    await user.click(screen.getByRole("button", { name: "Show all notifications" }));
    await waitFor(() => expect(mocks.getNotifications).toHaveBeenLastCalledWith("test-token", 0, 10, false, undefined));
  });

  it("filters notifications by type", async () => {
    mocks.getNotifications.mockResolvedValue(notificationPage([unread]));
    const user = userEvent.setup();
    render(<MemoryRouter><NotificationsPage /></MemoryRouter>);
    await screen.findByText("Issue update");
    await user.selectOptions(screen.getByRole("combobox", { name: "Filter notifications by type" }), "ISSUE_STATUS_CHANGED");
    await waitFor(() => expect(mocks.getNotifications).toHaveBeenLastCalledWith("test-token", 0, 10, false, "ISSUE_STATUS_CHANGED"));
  });

  it("loads the next page and disables navigation at the last page", async () => {
    mocks.getNotifications
      .mockResolvedValueOnce(notificationPage([unread], 0, 2))
      .mockResolvedValueOnce(notificationPage([{ ...unread, id: 202, title: "Second page update" }], 1, 2));
    const user = userEvent.setup();
    render(<MemoryRouter><NotificationsPage /></MemoryRouter>);

    expect(await screen.findByText("Issue update")).toBeInTheDocument();
    await user.click(screen.getByRole("button", { name: "Next" }));

    expect(await screen.findByText("Second page update")).toBeInTheDocument();
    await waitFor(() => expect(mocks.getNotifications).toHaveBeenLastCalledWith("test-token", 1, 10, false, undefined));
    expect(screen.getByText("Page 2 of 2")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Next" })).toBeDisabled();
  });
});
