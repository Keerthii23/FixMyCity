import { cleanup, render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import AdminDashboardPage from "./pages/AdminDashboardPage";
import { buildAdminDashboardCsv } from "./services/adminDashboardService";
import { getAdminDashboard } from "./services/adminDashboardService";

const mocks = vi.hoisted(() => ({ getAdminDashboard: vi.fn(), getAdminCategoryBreakdown: vi.fn(), getAdminFeedbackSummary: vi.fn() }));
vi.mock("./context/AuthContext", () => ({
  useAuth: () => ({
    accessToken: "admin-token",
    user: { id: 3, fullName: "Department Admin", email: "admin@example.test", role: "DEPARTMENT_ADMIN" },
    updateUser: vi.fn(),
    signOut: vi.fn(),
    authenticate: vi.fn()
  })
}));
vi.mock("./services/adminDashboardService", async (importOriginal) => {
  const actual = await importOriginal<typeof import("./services/adminDashboardService")>();
  return { ...actual, getAdminDashboard: mocks.getAdminDashboard, getAdminCategoryBreakdown: mocks.getAdminCategoryBreakdown, getAdminFeedbackSummary: mocks.getAdminFeedbackSummary };
});
vi.mock("./services/authService", () => ({ getApiErrorMessage: () => "Unable to load dashboard." }));

describe("admin dashboard page", () => {
  beforeEach(() => vi.clearAllMocks());
  afterEach(() => cleanup());

  it("exports dashboard metrics as correctly escaped CSV", () => {
    const csv = buildAdminDashboardCsv({
      totalIssues: 3, totalAccounts: 2, issuesByStatus: { OPEN: 2, RESOLVED: 1 },
      scope: "DEPARTMENT", departmentId: 9, departmentName: "Public Works, North", generatedAt: "2026-12-18T08:00:00Z"
    }, [{ categoryName: 'Roads "North"', issueCount: 3 }]);
    expect(csv).toContain('"Department","Public Works, North"');
    expect(csv).toContain('"Roads ""North""","3"');
    expect(csv).toContain('"Total issues","3"');
  });

  it("renders department-scoped feedback counts and rating distribution", async () => {
    mocks.getAdminCategoryBreakdown.mockResolvedValue([]);
    mocks.getAdminDashboard.mockResolvedValue({ totalIssues: 0, totalAccounts: 0, issuesByStatus: {}, scope: "DEPARTMENT", departmentId: 9, departmentName: "Public Works", generatedAt: "2026-12-18T08:00:00Z" });
    mocks.getAdminFeedbackSummary.mockResolvedValue({ totalResponses: 3, averageRating: 4.33, ratingCounts: { "1": 0, "2": 0, "3": 1, "4": 0, "5": 2 } });
    render(<MemoryRouter><AdminDashboardPage /></MemoryRouter>);
    expect(await screen.findByText("4.33 / 5")).toBeInTheDocument();
    expect(screen.getByText("Responses")).toBeInTheDocument();
    expect(screen.getByText("3 stars")).toBeInTheDocument();
    expect(screen.getByText("2 stars")).toBeInTheDocument();
    expect(mocks.getAdminFeedbackSummary).toHaveBeenCalledWith("admin-token");
  });

  it("renders department-scoped metrics returned by the API", async () => {
    mocks.getAdminCategoryBreakdown.mockResolvedValue([{ categoryName: "Street Lighting", issueCount: 8 }]);
    mocks.getAdminFeedbackSummary.mockResolvedValue({ totalResponses: 6, averageRating: 4.5, ratingCounts: { "1": 0, "2": 0, "3": 1, "4": 1, "5": 4 } });
    mocks.getAdminDashboard.mockResolvedValue({
      totalIssues: 14,
      totalAccounts: 6,
      issuesByStatus: { OPEN: 3, IN_REVIEW: 2, ASSIGNED: 5, IN_PROGRESS: 3, RESOLVED: 1 },
      scope: "DEPARTMENT",
      departmentId: 9,
      departmentName: "Public Works",
      generatedAt: "2026-12-18T08:00:00Z"
    });
    render(<MemoryRouter><AdminDashboardPage /></MemoryRouter>);

    expect(await screen.findByRole("heading", { name: "Civic issue dashboard" })).toBeInTheDocument();
    expect(screen.getByText("Public Works")).toBeInTheDocument();
    expect(screen.getByText("14")).toBeInTheDocument();
    expect(screen.getByText("Department accounts").parentElement?.querySelector("h2")).toHaveTextContent("6");
    expect(screen.getByText("IN PROGRESS")).toBeInTheDocument();
    expect(screen.getByText("Street Lighting")).toBeInTheDocument();
    expect(screen.getByText("8")).toBeInTheDocument();
    expect(getAdminDashboard).toHaveBeenCalledWith("admin-token");
  });

  it("shows an explicit empty department scope when no department is assigned", async () => {
    mocks.getAdminCategoryBreakdown.mockResolvedValue([]);
    mocks.getAdminFeedbackSummary.mockResolvedValue({ totalResponses: 0, averageRating: 0, ratingCounts: { "1": 0, "2": 0, "3": 0, "4": 0, "5": 0 } });
    mocks.getAdminDashboard.mockResolvedValue({
      totalIssues: 0,
      totalAccounts: 0,
      issuesByStatus: { OPEN: 0, ASSIGNED: 0 },
      scope: "DEPARTMENT_UNASSIGNED",
      departmentId: null,
      departmentName: null,
      generatedAt: "2026-12-18T08:00:00Z"
    });
    render(<MemoryRouter><AdminDashboardPage /></MemoryRouter>);
    expect(await screen.findByText("No department is assigned to this account.")).toBeInTheDocument();
    expect(screen.getAllByText("0").length).toBeGreaterThanOrEqual(2);
  });
});
