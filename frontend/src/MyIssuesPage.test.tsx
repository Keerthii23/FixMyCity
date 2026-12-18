import { cleanup, render, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { MemoryRouter } from "react-router-dom";
import MyIssuesPage from "./pages/MyIssuesPage";
import { getMyIssues } from "./services/issueService";

vi.mock("./context/AuthContext", () => ({
  useAuth: () => ({
    accessToken: "citizen-token",
    user: { id: 7, fullName: "Test Citizen", email: "citizen@example.test", role: "CITIZEN" },
    authenticate: vi.fn(),
    signOut: vi.fn()
  })
}));
vi.mock("./services/issueService", () => ({ getMyIssues: vi.fn() }));
vi.mock("./services/authService", () => ({ getApiErrorMessage: vi.fn(() => "Unable to load reports.") }));

describe("citizen issue history page", () => {
  afterEach(() => { cleanup(); vi.clearAllMocks(); });

  it("renders the citizen's issues and their current statuses", async () => {
    vi.mocked(getMyIssues).mockResolvedValue([{
      id: 12, title: "Blocked public drain", description: "The drain is blocked after heavy rain.",
      categoryId: 4, categoryName: "Drainage and Sewage", reporterId: 7, status: "IN_REVIEW",
      priority: "MEDIUM", createdAt: "2026-12-18T00:00:00Z", updatedAt: "2026-12-18T00:00:00Z"
    }]);
    render(<MemoryRouter><MyIssuesPage /></MemoryRouter>);

    expect(await screen.findByRole("heading", { name: "Blocked public drain" })).toBeInTheDocument();
    expect(screen.getByText("IN REVIEW")).toBeInTheDocument();
    expect(screen.getByText(/Drainage and Sewage · #12/)).toBeInTheDocument();
    expect(getMyIssues).toHaveBeenCalledWith("citizen-token");
  });

  it("shows a helpful empty state when the citizen has no reports", async () => {
    vi.mocked(getMyIssues).mockResolvedValue([]);
    render(<MemoryRouter><MyIssuesPage /></MemoryRouter>);
    expect(await screen.findByRole("heading", { name: /no reports yet/i })).toBeInTheDocument();
  });
});
