import { cleanup, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import IssueQueuePage from "./pages/IssueQueuePage";
import type { CreatedIssue, IssuePage } from "./services/issueService";

const mocks = vi.hoisted(() => ({ updateIssueStatus: vi.fn(), getAssignedIssueStatusHistory: vi.fn(), getIssueAttachments: vi.fn(), uploadIssueAttachment: vi.fn(), getIssueCategories: vi.fn() }));
vi.mock("./context/AuthContext", () => ({
  useAuth: () => ({
    accessToken: "staff-token",
    user: { id: 19, fullName: "Staff Member", email: "staff@example.test", role: "EMPLOYEE" },
    updateUser: vi.fn(),
    signOut: vi.fn(),
    authenticate: vi.fn()
  })
}));
vi.mock("./services/issueService", () => ({ updateIssueStatus: mocks.updateIssueStatus, getAssignedIssueStatusHistory: mocks.getAssignedIssueStatusHistory, getIssueAttachments: mocks.getIssueAttachments, uploadIssueAttachment: mocks.uploadIssueAttachment, getIssueCategories: mocks.getIssueCategories }));
vi.mock("./services/authService", () => ({ getApiErrorMessage: () => "Unable to update issue status." }));

const assignedIssue: CreatedIssue = {
  id: 77, title: "Broken street light", description: "Street light is not working.",
  categoryId: 2, categoryName: "Street Lighting", reporterId: 8,
  assignedEmployeeId: 19, assignedEmployeeName: "Staff Member",
  assignedDepartmentId: 5, assignedDepartmentName: "Electrical",
  status: "ASSIGNED", priority: "HIGH",
  createdAt: "2026-12-18T00:00:00Z", updatedAt: "2026-12-18T00:00:00Z"
};

function pageWith(issue: CreatedIssue) {
  const loadPage = vi.fn<(...args: [string, number, number]) => Promise<IssuePage<CreatedIssue>>>()
    .mockResolvedValue({ items: [issue], page: 0, size: 10, totalElements: 1, totalPages: 1, first: true, last: true });
  return <MemoryRouter><IssueQueuePage role="EMPLOYEE" title="My assigned issues"
    emptyTitle="No assigned issues" emptyDescription="No issues yet." loadPage={loadPage} /></MemoryRouter>;
}

describe("issue queue status actions", () => {
  beforeEach(() => { vi.clearAllMocks(); mocks.getIssueCategories.mockResolvedValue([]); });
  afterEach(() => cleanup());

  it("loads an assigned issue timeline on demand and reuses the cached result", async () => {
    mocks.getAssignedIssueStatusHistory.mockResolvedValue([
      { id: 1, previousStatus: "ASSIGNED", newStatus: "IN_PROGRESS", comment: "Work started.", changedByName: "Staff Member", changedAt: "2026-12-18T09:00:00Z" }
    ]);
    const user = userEvent.setup();
    render(pageWith(assignedIssue));
    await user.click(await screen.findByRole("button", { name: "View status history" }));
    expect(await screen.findByText("ASSIGNED → IN PROGRESS")).toBeInTheDocument();
    expect(mocks.getAssignedIssueStatusHistory).toHaveBeenCalledWith("staff-token", 77);
    await user.click(screen.getByRole("button", { name: "Hide status history" }));
    await user.click(screen.getByRole("button", { name: "View status history" }));
    expect(mocks.getAssignedIssueStatusHistory).toHaveBeenCalledTimes(1);
  });

  it("lets an assigned employee upload evidence to an issue", async () => {
    mocks.getIssueAttachments.mockResolvedValue([]);
    mocks.uploadIssueAttachment.mockResolvedValue({ id: 88, issueId: 77, uploadedById: 19, originalFileName: "resolution-photo.png", contentType: "image/png", fileSize: 1024, createdAt: "2026-12-18T12:00:00Z" });
    const user = userEvent.setup();
    render(pageWith(assignedIssue));
    await user.click(await screen.findByRole("button", { name: "View evidence" }));
    expect(await screen.findByText("No evidence files have been uploaded for this issue.")).toBeInTheDocument();
    const file = new File(["valid image bytes"], "resolution-photo.png", { type: "image/png" });
    await user.upload(screen.getByLabelText("Upload evidence for Broken street light (PNG, JPEG, or WebP; max 5 MB)"), file);
    await waitFor(() => expect(mocks.uploadIssueAttachment).toHaveBeenCalledWith("staff-token", 77, file));
    expect(await screen.findByText("resolution-photo.png")).toBeInTheDocument();
  });

  it("starts work on an assigned issue and refreshes its status", async () => {
    mocks.updateIssueStatus.mockResolvedValue({ ...assignedIssue, status: "IN_PROGRESS" });
    const user = userEvent.setup();
    render(pageWith(assignedIssue));

    await user.click(await screen.findByRole("button", { name: /start work/i }));
    await waitFor(() => expect(mocks.updateIssueStatus).toHaveBeenCalledWith(
      "staff-token", 77, "IN_PROGRESS", "Work started by assigned staff."
    ));
    expect(await screen.findByRole("button", { name: /mark resolved/i })).toBeInTheDocument();
    expect(screen.getByText("IN PROGRESS")).toBeInTheDocument();
  });

  it("marks an in-progress issue as resolved", async () => {
    const inProgress = { ...assignedIssue, status: "IN_PROGRESS" };
    mocks.updateIssueStatus.mockResolvedValue({ ...inProgress, status: "RESOLVED" });
    const user = userEvent.setup();
    render(pageWith(inProgress));

    await user.click(await screen.findByRole("button", { name: /mark resolved/i }));
    await waitFor(() => expect(mocks.updateIssueStatus).toHaveBeenCalledWith(
      "staff-token", 77, "RESOLVED", "Issue marked as resolved by assigned staff."
    ));
    expect(await screen.findByText("RESOLVED")).toBeInTheDocument();
  });
});
