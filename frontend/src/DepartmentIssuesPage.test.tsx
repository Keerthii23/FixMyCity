import { cleanup, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import DepartmentIssuesPage from "./pages/DepartmentIssuesPage";
import { getDepartmentIssues, getIssueCategories } from "./services/issueService";

vi.mock("./context/AuthContext", () => ({
  useAuth: () => ({
    accessToken: "department-token",
    user: { id: 23, fullName: "Department Admin", email: "admin@example.test", role: "DEPARTMENT_ADMIN" },
    updateUser: vi.fn(),
    signOut: vi.fn(),
    authenticate: vi.fn()
  })
}));
vi.mock("./services/issueService", () => ({ getDepartmentIssues: vi.fn(), getIssueCategories: vi.fn() }));
vi.mock("./services/authService", () => ({ getApiErrorMessage: () => "Unable to load department issues." }));

describe("department issue queue page", () => {
  beforeEach(() => { vi.clearAllMocks(); vi.mocked(getIssueCategories).mockResolvedValue([{ id: 2, name: "Waste Management", slug: "waste-management", description: "Waste issues" }]); });
  afterEach(() => cleanup());

  it("loads only the authenticated department's issue queue", async () => {
    vi.mocked(getDepartmentIssues).mockResolvedValue({
      items: [{
        id: 91, title: "Overflowing public bin", description: "Waste bin is overflowing.",
        categoryId: 2, categoryName: "Waste Management", reporterId: 7,
        assignedEmployeeId: 19, assignedEmployeeName: "Field Employee",
        assignedDepartmentId: 5, assignedDepartmentName: "Sanitation",
        status: "ASSIGNED", priority: "MEDIUM",
        createdAt: "2026-12-18T00:00:00Z", updatedAt: "2026-12-18T00:00:00Z",
        slaDueAt: "2026-12-20T00:00:00Z", slaBreached: false
      }],
      page: 0, size: 10, totalElements: 1, totalPages: 1, first: true, last: true
    });
    render(<MemoryRouter><DepartmentIssuesPage /></MemoryRouter>);

    expect(await screen.findByRole("heading", { name: "Overflowing public bin" })).toBeInTheDocument();
    expect(screen.getByText(/Assigned employee: Field Employee/)).toBeInTheDocument();
    expect(screen.getByText(/Department: Sanitation/)).toBeInTheDocument();
    expect(screen.getByRole("status", { name: "Resolution target" })).toBeInTheDocument();
    expect(getDepartmentIssues).toHaveBeenCalledWith("department-token", 0, 10, undefined, undefined, undefined, undefined, undefined);
  });

  it("filters the department queue by status and priority", async () => {
    vi.mocked(getDepartmentIssues).mockResolvedValue({
      items: [], page: 0, size: 10, totalElements: 0, totalPages: 0, first: true, last: true
    });
    const user = userEvent.setup();
    render(<MemoryRouter><DepartmentIssuesPage /></MemoryRouter>);
    await screen.findByRole("heading", { name: "Department issue queue" });
    await user.selectOptions(screen.getByRole("combobox", { name: "Filter department issues by status" }), "IN_PROGRESS");
    await waitFor(() => expect(getDepartmentIssues).toHaveBeenLastCalledWith("department-token", 0, 10, "IN_PROGRESS", undefined, undefined, undefined, undefined));
    await user.selectOptions(screen.getByRole("combobox", { name: "Filter department issues by priority" }), "HIGH");
    await waitFor(() => expect(getDepartmentIssues).toHaveBeenLastCalledWith("department-token", 0, 10, "IN_PROGRESS", "HIGH", undefined, undefined, undefined));
  });

  it("searches department issues by title or description", async () => {
    vi.mocked(getDepartmentIssues).mockResolvedValue({ items: [], page: 0, size: 10, totalElements: 0, totalPages: 0, first: true, last: true });
    const user = userEvent.setup();
    render(<MemoryRouter><DepartmentIssuesPage /></MemoryRouter>);
    await screen.findByRole("heading", { name: "Department issue queue" });
    await user.type(screen.getByRole("searchbox", { name: "Search department issues" }), "blocked footpath");
    await user.click(screen.getByRole("button", { name: "Search queue" }));
    await waitFor(() => expect(getDepartmentIssues).toHaveBeenLastCalledWith("department-token", 0, 10, undefined, undefined, "blocked footpath", undefined, undefined));
  });

  it("filters the department queue by category", async () => {
    vi.mocked(getDepartmentIssues).mockResolvedValue({
      items: [], page: 0, size: 10, totalElements: 0, totalPages: 0, first: true, last: true
    });
    const user = userEvent.setup();
    render(<MemoryRouter><DepartmentIssuesPage /></MemoryRouter>);
    await screen.findByRole("heading", { name: "Department issue queue" });
    await user.selectOptions(screen.getByRole("combobox", { name: "Filter department issues by category" }), "2");
    await waitFor(() => expect(getDepartmentIssues).toHaveBeenLastCalledWith("department-token", 0, 10, undefined, undefined, undefined, 2, undefined));
  });

  it("sorts the department queue oldest first when selected", async () => {
    vi.mocked(getDepartmentIssues).mockResolvedValue({
      items: [], page: 0, size: 10, totalElements: 0, totalPages: 0, first: true, last: true
    });
    const user = userEvent.setup();
    render(<MemoryRouter><DepartmentIssuesPage /></MemoryRouter>);
    await screen.findByRole("heading", { name: "Department issue queue" });
    await user.selectOptions(screen.getByRole("combobox", { name: "Sort issues by age" }), "OLDEST");
    await waitFor(() => expect(getDepartmentIssues).toHaveBeenLastCalledWith(
      "department-token", 0, 10, undefined, undefined, undefined, undefined, true
    ));
  });

  it("shows an empty state for an unassigned department administrator", async () => {
    vi.mocked(getDepartmentIssues).mockResolvedValue({
      items: [], page: 0, size: 10, totalElements: 0, totalPages: 0, first: true, last: true
    });
    render(<MemoryRouter><DepartmentIssuesPage /></MemoryRouter>);
    expect(await screen.findByRole("heading", { name: /no department issues/i })).toBeInTheDocument();
  });
});
