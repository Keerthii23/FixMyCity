import { cleanup, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import EmployeeIssuesPage from "./pages/EmployeeIssuesPage";
import { getEmployeeIssues, getIssueCategories } from "./services/issueService";

vi.mock("./context/AuthContext", () => ({
  useAuth: () => ({
    accessToken: "employee-token",
    user: { id: 19, fullName: "Staff Member", email: "staff@example.test", role: "EMPLOYEE" },
    updateUser: vi.fn(),
    signOut: vi.fn(),
    authenticate: vi.fn()
  })
}));
vi.mock("./services/issueService", () => ({ getEmployeeIssues: vi.fn(), getIssueCategories: vi.fn() }));
vi.mock("./services/authService", () => ({ getApiErrorMessage: () => "Unable to load assigned issues." }));

const assignedIssue = {
  id: 88,
  title: "Damaged street light",
  description: "Street light is not working.",
  categoryId: 3,
  categoryName: "Street Lighting",
  reporterId: 7,
  assignedEmployeeId: 19,
  assignedEmployeeName: "Staff Member",
  assignedDepartmentId: 5,
  assignedDepartmentName: "Electrical",
  status: "ASSIGNED",
  priority: "HIGH",
  createdAt: "2026-12-18T00:00:00Z",
  updatedAt: "2026-12-18T00:00:00Z",
  slaDueAt: "2026-12-19T00:00:00Z",
  slaBreached: true
};

describe("employee assigned issues page", () => {
  beforeEach(() => { vi.clearAllMocks(); vi.mocked(getIssueCategories).mockResolvedValue([{ id: 3, name: "Street Lighting", slug: "street-lighting", description: "Lighting issues" }]); });
  afterEach(() => cleanup());

  it("loads only the authenticated employee's assigned issue page", async () => {
    vi.mocked(getEmployeeIssues).mockResolvedValue({
      items: [assignedIssue],
      page: 0,
      size: 10,
      totalElements: 1,
      totalPages: 1,
      first: true,
      last: true
    });
    render(<MemoryRouter><EmployeeIssuesPage /></MemoryRouter>);

    expect(await screen.findByRole("heading", { name: "Damaged street light" })).toBeInTheDocument();
    expect(screen.getByText(/Department: Electrical/)).toBeInTheDocument();
    expect(screen.getByText("ASSIGNED")).toBeInTheDocument();
    expect(screen.getByRole("status", { name: "SLA breached" })).toBeInTheDocument();
    expect(getEmployeeIssues).toHaveBeenCalledWith("employee-token", 0, 10, undefined, undefined, undefined, undefined, undefined);
  });

  it("filters assigned issues by status and priority", async () => {
    vi.mocked(getEmployeeIssues).mockResolvedValue({
      items: [], page: 0, size: 10, totalElements: 0, totalPages: 0, first: true, last: true
    });
    const user = userEvent.setup();
    render(<MemoryRouter><EmployeeIssuesPage /></MemoryRouter>);
    await screen.findByRole("heading", { name: "My assigned issues" });
    await user.selectOptions(screen.getByRole("combobox", { name: "Filter assigned issues by status" }), "IN_PROGRESS");
    await waitFor(() => expect(getEmployeeIssues).toHaveBeenLastCalledWith("employee-token", 0, 10, "IN_PROGRESS", undefined, undefined, undefined, undefined));
    await user.selectOptions(screen.getByRole("combobox", { name: "Filter assigned issues by priority" }), "HIGH");
    await waitFor(() => expect(getEmployeeIssues).toHaveBeenLastCalledWith("employee-token", 0, 10, "IN_PROGRESS", "HIGH", undefined, undefined, undefined));
  });

  it("searches assigned issues by title or description", async () => {
    vi.mocked(getEmployeeIssues).mockResolvedValue({ items: [], page: 0, size: 10, totalElements: 0, totalPages: 0, first: true, last: true });
    const user = userEvent.setup();
    render(<MemoryRouter><EmployeeIssuesPage /></MemoryRouter>);
    await screen.findByRole("heading", { name: "My assigned issues" });
    await user.type(screen.getByRole("searchbox", { name: "Search assigned issues" }), "broken street light");
    await user.click(screen.getByRole("button", { name: "Search queue" }));
    await waitFor(() => expect(getEmployeeIssues).toHaveBeenLastCalledWith("employee-token", 0, 10, undefined, undefined, "broken street light", undefined, undefined));
  });

  it("filters the employee queue by category", async () => {
    vi.mocked(getEmployeeIssues).mockResolvedValue({
      items: [], page: 0, size: 10, totalElements: 0, totalPages: 0, first: true, last: true
    });
    const user = userEvent.setup();
    render(<MemoryRouter><EmployeeIssuesPage /></MemoryRouter>);
    await screen.findByRole("heading", { name: "My assigned issues" });
    await user.selectOptions(screen.getByRole("combobox", { name: "Filter assigned issues by category" }), "3");
    await waitFor(() => expect(getEmployeeIssues).toHaveBeenLastCalledWith("employee-token", 0, 10, undefined, undefined, undefined, 3, undefined));
  });

  it("sorts the employee queue oldest first when selected", async () => {
    vi.mocked(getEmployeeIssues).mockResolvedValue({
      items: [], page: 0, size: 10, totalElements: 0, totalPages: 0, first: true, last: true
    });
    const user = userEvent.setup();
    render(<MemoryRouter><EmployeeIssuesPage /></MemoryRouter>);
    await screen.findByRole("heading", { name: "My assigned issues" });
    await user.selectOptions(screen.getByRole("combobox", { name: "Sort issues by age" }), "OLDEST");
    await waitFor(() => expect(getEmployeeIssues).toHaveBeenLastCalledWith(
      "employee-token", 0, 10, undefined, undefined, undefined, undefined, true
    ));
  });

  it("shows an empty state when no issues are assigned", async () => {
    vi.mocked(getEmployeeIssues).mockResolvedValue({
      items: [], page: 0, size: 10, totalElements: 0, totalPages: 0, first: true, last: true
    });
    render(<MemoryRouter><EmployeeIssuesPage /></MemoryRouter>);
    expect(await screen.findByRole("heading", { name: /no assigned issues/i })).toBeInTheDocument();
  });
});
