import { cleanup, fireEvent, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { MemoryRouter } from "react-router-dom";
import MyIssuesPage from "./pages/MyIssuesPage";
import { addIssueComment, getIssueAttachments, getIssueCategories, getIssueFeedbackStatus, getMyIssueStatusHistory, searchMyIssues, submitIssueFeedback, updateIssueFeedback } from "./services/issueService";

vi.mock("./context/AuthContext", () => ({
  useAuth: () => ({
    accessToken: "citizen-token",
    user: { id: 7, fullName: "Test Citizen", email: "citizen@example.test", role: "CITIZEN" },
    authenticate: vi.fn(),
    signOut: vi.fn()
  })
}));
vi.mock("./services/issueService", () => ({ searchMyIssues: vi.fn(), getIssueCategories: vi.fn(), getMyIssueStatusHistory: vi.fn(), getIssueAttachments: vi.fn(), addIssueComment: vi.fn(), getIssueFeedbackStatus: vi.fn(), submitIssueFeedback: vi.fn(), updateIssueFeedback: vi.fn() }));
vi.mock("./services/authService", () => ({ getApiErrorMessage: vi.fn(() => "Unable to load reports.") }));

const issue = {
  id: 12, title: "Blocked public drain", description: "The drain is blocked after heavy rain.",
  categoryId: 4, categoryName: "Drainage and Sewage", reporterId: 7, status: "IN_REVIEW",
  priority: "MEDIUM", createdAt: "2026-12-18T00:00:00Z", updatedAt: "2026-12-18T00:00:00Z",
  slaDueAt: "2026-12-21T00:00:00Z", slaBreached: false
};

function issuePage(items: typeof issue[], page = 0, totalPages = 1) {
  return { items, page, size: 10, totalElements: totalPages * 10, totalPages, first: page === 0, last: page === totalPages - 1 };
}

describe("citizen issue history page", () => {
  beforeEach(() => {
    vi.mocked(getIssueCategories).mockResolvedValue([
      { id: 4, name: "Drainage and Sewage", slug: "drainage", description: "Drainage issues" }
    ]);
  });

  afterEach(() => { cleanup(); vi.clearAllMocks(); });

  it("searches issue titles and descriptions while preserving citizen ownership", async () => {
    vi.mocked(searchMyIssues).mockResolvedValue(issuePage([issue]));
    const user = userEvent.setup();
    render(<MemoryRouter><MyIssuesPage /></MemoryRouter>);
    await screen.findByRole("heading", { name: "Blocked public drain" });
    await user.type(screen.getByRole("searchbox", { name: "Search issue reports" }), "blocked drain");
    await user.click(screen.getByRole("button", { name: "Search" }));
    await waitFor(() => expect(searchMyIssues).toHaveBeenLastCalledWith("citizen-token", {
      page: 0, size: 10, query: "blocked drain"
    }));
    await user.click(screen.getByRole("button", { name: "Clear filters" }));
    await waitFor(() => expect(searchMyIssues).toHaveBeenLastCalledWith("citizen-token", { page: 0, size: 10 }));
  });

  it("lets citizens rate a resolved issue and then displays the saved feedback", async () => {
    const resolvedIssue = { ...issue, status: "RESOLVED" };
    vi.mocked(searchMyIssues).mockResolvedValue(issuePage([resolvedIssue]));
    vi.mocked(getIssueFeedbackStatus).mockResolvedValue({ submitted: false, feedback: null });
    vi.mocked(submitIssueFeedback).mockResolvedValue({ id: 71, issueId: 12, rating: 4, comment: "Resolved quickly.", createdAt: "2026-12-18T12:00:00Z" });
    const user = userEvent.setup();
    render(<MemoryRouter><MyIssuesPage /></MemoryRouter>);
    await screen.findByRole("heading", { name: "Blocked public drain" });
    await user.click(screen.getByRole("button", { name: "Rate this resolution" }));
    await screen.findByLabelText("Your rating");
    await user.selectOptions(screen.getByLabelText("Your rating"), "4");
    await user.type(screen.getByLabelText("Comment (optional)"), "Resolved quickly.");
    await user.click(screen.getByRole("button", { name: "Submit feedback" }));
    expect(await screen.findByText("You rated this resolution 4 out of 5.")).toBeInTheDocument();
    expect(screen.getByText("Resolved quickly.")).toBeInTheDocument();
    expect(submitIssueFeedback).toHaveBeenCalledWith("citizen-token", 12, 4, "Resolved quickly.");
  });

  it("shows previously submitted feedback without offering a second submission", async () => {
    const resolvedIssue = { ...issue, status: "RESOLVED" };
    vi.mocked(searchMyIssues).mockResolvedValue(issuePage([resolvedIssue]));
    vi.mocked(getIssueFeedbackStatus).mockResolvedValue({ submitted: true, feedback: { id: 70, issueId: 12, rating: 5, comment: "Great work.", createdAt: "2026-12-18T11:00:00Z" } });
    const user = userEvent.setup();
    render(<MemoryRouter><MyIssuesPage /></MemoryRouter>);
    await screen.findByRole("heading", { name: "Blocked public drain" });
    await user.click(screen.getByRole("button", { name: "Rate this resolution" }));
    expect(await screen.findByText("You rated this resolution 5 out of 5.")).toBeInTheDocument();
    expect(screen.getByText("Great work.")).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: "Submit feedback" })).not.toBeInTheDocument();
  });

  it("lets a citizen edit previously submitted resolution feedback", async () => {
    const resolvedIssue = { ...issue, status: "RESOLVED" };
    vi.mocked(searchMyIssues).mockResolvedValue(issuePage([resolvedIssue]));
    vi.mocked(getIssueFeedbackStatus).mockResolvedValue({
      submitted: true,
      feedback: { id: 70, issueId: 12, rating: 3, comment: "Initial feedback.", createdAt: "2026-12-18T11:00:00Z" }
    });
    vi.mocked(updateIssueFeedback).mockResolvedValue({
      id: 70, issueId: 12, rating: 5, comment: "Updated after the repair.", createdAt: "2026-12-18T11:00:00Z"
    });
    const user = userEvent.setup();
    render(<MemoryRouter><MyIssuesPage /></MemoryRouter>);
    await screen.findByRole("heading", { name: "Blocked public drain" });
    await user.click(screen.getByRole("button", { name: "Rate this resolution" }));
    await screen.findByText("Initial feedback.");
    await user.click(screen.getByRole("button", { name: "Edit feedback" }));
    await user.selectOptions(screen.getByLabelText("Your rating"), "5");
    await user.clear(screen.getByLabelText("Comment (optional)"));
    await user.type(screen.getByLabelText("Comment (optional)"), "Updated after the repair.");
    await user.click(screen.getByRole("button", { name: "Save feedback changes" }));
    expect(await screen.findByText("You rated this resolution 5 out of 5.")).toBeInTheDocument();
    expect(screen.getByText("Updated after the repair.")).toBeInTheDocument();
    expect(updateIssueFeedback).toHaveBeenCalledWith("citizen-token", 12, 5, "Updated after the repair.");
  });

  it("filters citizen reports by category and clears the category selection", async () => {
    vi.mocked(getIssueCategories).mockResolvedValue([
      { id: 4, name: "Drainage and Sewage", slug: "drainage", description: "Drainage issues" },
      { id: 5, name: "Road Damage", slug: "roads", description: "Road issues" }
    ]);
    vi.mocked(searchMyIssues).mockResolvedValue(issuePage([issue]));
    const user = userEvent.setup();
    render(<MemoryRouter><MyIssuesPage /></MemoryRouter>);
    await screen.findByRole("heading", { name: "Blocked public drain" });
    await user.selectOptions(await screen.findByRole("combobox", { name: "Filter by category" }), "4");
    await waitFor(() => expect(searchMyIssues).toHaveBeenLastCalledWith("citizen-token", {
      page: 0, size: 10, categoryId: 4
    }));
    await user.click(screen.getByRole("button", { name: "Clear filters" }));
    await waitFor(() => expect(searchMyIssues).toHaveBeenLastCalledWith("citizen-token", {
      page: 0, size: 10
    }));
    expect(screen.getByRole("combobox", { name: "Filter by category" })).toHaveValue("ALL");
  });

  it("loads evidence metadata on demand and displays downloadable files", async () => {
    vi.mocked(searchMyIssues).mockResolvedValue(issuePage([issue]));
    vi.mocked(getIssueAttachments).mockResolvedValue([{
      id: 31, issueId: 12, uploadedById: 7, originalFileName: "drain-photo.png", contentType: "image/png",
      fileSize: 2048, createdAt: "2026-12-18T08:00:00Z"
    }]);
    const user = userEvent.setup();
    render(<MemoryRouter><MyIssuesPage /></MemoryRouter>);
    await screen.findByRole("heading", { name: "Blocked public drain" });
    await user.click(screen.getByRole("button", { name: "View evidence" }));
    expect(await screen.findByText("drain-photo.png")).toBeInTheDocument();
    expect(screen.getByText(/2.0 KB/)).toBeInTheDocument();
    expect(getIssueAttachments).toHaveBeenCalledWith("citizen-token", 12);
  });

  it("allows a citizen to add a follow-up comment to an active report", async () => {
    vi.mocked(searchMyIssues).mockResolvedValue(issuePage([issue]));
    vi.mocked(getMyIssueStatusHistory).mockResolvedValue([]);
    vi.mocked(addIssueComment).mockResolvedValue({
      id: 42, previousStatus: "IN_REVIEW", newStatus: "IN_REVIEW", comment: "The drain is still blocked.",
      changedByName: "Test Citizen", changedAt: "2026-12-18T10:00:00Z"
    });
    const user = userEvent.setup();
    render(<MemoryRouter><MyIssuesPage /></MemoryRouter>);
    await screen.findByRole("heading", { name: "Blocked public drain" });
    await user.type(screen.getByLabelText("Add a follow-up comment"), "The drain is still blocked.");
    await user.click(screen.getByRole("button", { name: "Post follow-up" }));
    expect(await screen.findByText("The drain is still blocked.")).toBeInTheDocument();
    expect(addIssueComment).toHaveBeenCalledWith("citizen-token", 12, "The drain is still blocked.");
    expect(screen.getByText("Your follow-up was added to the issue history.")).toBeInTheDocument();
    expect(screen.getByText("IN REVIEW")).toBeInTheDocument();
    expect(screen.getByRole("status", { name: "Resolution target" })).toBeInTheDocument();
  });

  it("loads and displays a status timeline", async () => {
    vi.mocked(searchMyIssues).mockResolvedValue(issuePage([issue]));
    vi.mocked(getMyIssueStatusHistory).mockResolvedValue([{ id: 1, previousStatus: "OPEN", newStatus: "IN_REVIEW", comment: "Assigned for review", changedByName: "City Officer", changedAt: "2026-12-18T10:00:00Z" }]);
    const user = userEvent.setup();
    render(<MemoryRouter><MyIssuesPage /></MemoryRouter>);
    await screen.findByRole("heading", { name: "Blocked public drain" });
    await user.click(screen.getByRole("button", { name: "View status history" }));
    expect(await screen.findByText("OPEN → IN REVIEW")).toBeInTheDocument();
    expect(screen.getByText("Assigned for review")).toBeInTheDocument();
    expect(screen.getByText(/Updated by City Officer/)).toBeInTheDocument();
    expect(getMyIssueStatusHistory).toHaveBeenCalledWith("citizen-token", 12);
  });

  it("shows an empty state for issues without status transitions", async () => {
    vi.mocked(searchMyIssues).mockResolvedValue(issuePage([issue]));
    vi.mocked(getMyIssueStatusHistory).mockResolvedValue([]);
    const user = userEvent.setup();
    render(<MemoryRouter><MyIssuesPage /></MemoryRouter>);
    await screen.findByRole("heading", { name: "Blocked public drain" });
    await user.click(screen.getByRole("button", { name: "View status history" }));
    expect(await screen.findByText("No status changes have been recorded yet.")).toBeInTheDocument();
  });

  it("renders the citizen's issues and their current statuses", async () => {
    vi.mocked(searchMyIssues).mockResolvedValue(issuePage([issue]));
    render(<MemoryRouter><MyIssuesPage /></MemoryRouter>);

    expect(await screen.findByRole("heading", { name: "Blocked public drain" })).toBeInTheDocument();
    expect(screen.getByText("IN REVIEW")).toBeInTheDocument();
    expect(screen.getByText(/Drainage and Sewage · #12/)).toBeInTheDocument();
    expect(searchMyIssues).toHaveBeenCalledWith("citizen-token", { page: 0, size: 10 });
  });

  it("shows a helpful empty state when the citizen has no reports", async () => {
    vi.mocked(searchMyIssues).mockResolvedValue(issuePage([]));
    render(<MemoryRouter><MyIssuesPage /></MemoryRouter>);
    expect(await screen.findByRole("heading", { name: /no reports yet/i })).toBeInTheDocument();
  });

  it("applies status and priority filters and resets pagination", async () => {
    vi.mocked(searchMyIssues)
      .mockResolvedValueOnce(issuePage([issue], 1, 2))
      .mockResolvedValueOnce(issuePage([{ ...issue, status: "RESOLVED", priority: "HIGH" }]));
    const user = userEvent.setup();
    render(<MemoryRouter><MyIssuesPage /></MemoryRouter>);
    await screen.findByRole("heading", { name: "Blocked public drain" });

    await user.selectOptions(screen.getByRole("combobox", { name: "Filter by status" }), "RESOLVED");
    await waitFor(() => expect(searchMyIssues).toHaveBeenLastCalledWith("citizen-token", {
      page: 0, size: 10, status: "RESOLVED"
    }));
    await user.selectOptions(screen.getByRole("combobox", { name: "Filter by priority" }), "HIGH");
    await waitFor(() => expect(searchMyIssues).toHaveBeenLastCalledWith("citizen-token", {
      page: 0, size: 10, status: "RESOLVED", priority: "HIGH"
    }));
  });

  it("loads the next page and disables next on the last page", async () => {
    vi.mocked(searchMyIssues)
      .mockResolvedValueOnce(issuePage([issue], 0, 2))
      .mockResolvedValueOnce(issuePage([{ ...issue, id: 13, title: "Second report" }], 1, 2));
    const user = userEvent.setup();
    render(<MemoryRouter><MyIssuesPage /></MemoryRouter>);
    await screen.findByRole("heading", { name: "Blocked public drain" });
    await user.click(screen.getByRole("button", { name: "Next" }));
    expect(await screen.findByRole("heading", { name: "Second report" })).toBeInTheDocument();
    await waitFor(() => expect(searchMyIssues).toHaveBeenLastCalledWith("citizen-token", { page: 1, size: 10 }));
    expect(screen.getByText("Page 2 of 2")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "Next" })).toBeDisabled();
  });

  it("applies an inclusive submitted date range and can clear all filters", async () => {
    vi.mocked(searchMyIssues).mockResolvedValue(issuePage([issue]));
    const user = userEvent.setup();
    render(<MemoryRouter><MyIssuesPage /></MemoryRouter>);
    await screen.findByRole("heading", { name: "Blocked public drain" });

    await user.selectOptions(screen.getByRole("combobox", { name: "Filter by status" }), "RESOLVED");
    await user.selectOptions(screen.getByRole("combobox", { name: "Filter by priority" }), "HIGH");
    fireEvent.change(screen.getByLabelText("Filter submitted from"), { target: { value: "2026-12-01" } });
    fireEvent.change(screen.getByLabelText("Filter submitted to"), { target: { value: "2026-12-18" } });

    await waitFor(() => expect(searchMyIssues).toHaveBeenLastCalledWith("citizen-token", {
      page: 0,
      size: 10,
      status: "RESOLVED",
      priority: "HIGH",
      createdFrom: new Date("2026-12-01T00:00:00").toISOString(),
      createdTo: new Date("2026-12-18T23:59:59.999").toISOString()
    }));

    await user.click(screen.getByRole("button", { name: "Clear filters" }));
    await waitFor(() => expect(searchMyIssues).toHaveBeenLastCalledWith("citizen-token", {
      page: 0, size: 10
    }));
    expect(screen.getByLabelText("Filter submitted from")).toHaveValue("");
    expect(screen.getByLabelText("Filter submitted to")).toHaveValue("");
  });
});
