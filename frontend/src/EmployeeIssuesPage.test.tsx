import { cleanup, render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import EmployeeIssuesPage from "./pages/EmployeeIssuesPage";
import { getEmployeeIssues } from "./services/issueService";

vi.mock("./context/AuthContext", () => ({
  useAuth: () => ({
    accessToken: "employee-token",
    user: { id: 19, fullName: "Staff Member", email: "staff@example.test", role: "EMPLOYEE" },
    updateUser: vi.fn(),
    signOut: vi.fn(),
    authenticate: vi.fn()
  })
}));
vi.mock("./services/issueService", () => ({ getEmployeeIssues: vi.fn() }));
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
  updatedAt: "2026-12-18T00:00:00Z"
};

describe("employee assigned issues page", () => {
  beforeEach(() => vi.clearAllMocks());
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
    expect(getEmployeeIssues).toHaveBeenCalledWith("employee-token", 0, 10);
  });

  it("shows an empty state when no issues are assigned", async () => {
    vi.mocked(getEmployeeIssues).mockResolvedValue({
      items: [], page: 0, size: 10, totalElements: 0, totalPages: 0, first: true, last: true
    });
    render(<MemoryRouter><EmployeeIssuesPage /></MemoryRouter>);
    expect(await screen.findByRole("heading", { name: /no assigned issues/i })).toBeInTheDocument();
  });
});
