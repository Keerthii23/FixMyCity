import { cleanup, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, describe, expect, it, vi } from "vitest";
import { MemoryRouter } from "react-router-dom";
import ReportIssuePage from "./pages/ReportIssuePage";
import { createIssue, findSimilarIssues, getIssueCategories, uploadIssueAttachment } from "./services/issueService";

vi.mock("./context/AuthContext", () => ({
  useAuth: () => ({ accessToken: "test-token", user: { id: 7, fullName: "Test Citizen", email: "citizen@example.test", role: "CITIZEN" } })
}));
vi.mock("./services/issueService", () => ({
  createIssue: vi.fn(),
  findSimilarIssues: vi.fn(),
  getIssueCategories: vi.fn(),
  uploadIssueAttachment: vi.fn()
}));
vi.mock("./services/authService", () => ({ getApiErrorMessage: vi.fn(() => "Unable to submit the report.") }));

describe("civic issue reporting form", () => {
  afterEach(() => { cleanup(); vi.clearAllMocks(); });

  it("submits a validated issue with its optional location and bearer token", async () => {
    vi.mocked(getIssueCategories).mockResolvedValue([
      { id: 2, name: "Street Lighting", slug: "street-lighting", description: "Street lights" }
    ]);
    vi.mocked(createIssue).mockResolvedValue({
      id: 21, title: "Broken street light", description: "The light is not working near the park.",
      categoryId: 2, categoryName: "Street Lighting", reporterId: 7, status: "OPEN", priority: "MEDIUM",
      createdAt: "2026-12-18T00:00:00Z", updatedAt: "2026-12-18T00:00:00Z"
    });
    const user = userEvent.setup();
    render(<MemoryRouter><ReportIssuePage /></MemoryRouter>);

    await user.type(screen.getByLabelText(/issue title/i), "Broken street light");
    await user.selectOptions(await screen.findByLabelText(/category/i), "2");
    await user.type(screen.getByLabelText(/description/i), "The light is not working near the park.");
    await user.type(screen.getByLabelText(/latitude/i), "16.3067");
    await user.type(screen.getByLabelText(/longitude/i), "80.4365");
    await user.type(screen.getByLabelText(/street address/i), "Main Road, Guntur");
    await user.type(screen.getByLabelText(/nearby landmark/i), "Near the public library");
    await user.click(screen.getByRole("button", { name: /submit issue/i }));

    await waitFor(() => expect(createIssue).toHaveBeenCalledWith("test-token", {
      title: "Broken street light",
      description: "The light is not working near the park.",
      categoryId: 2,
      location: {
        latitude: 16.3067,
        longitude: 80.4365,
        address: "Main Road, Guntur",
        landmark: "Near the public library"
      }
    }));
    expect(uploadIssueAttachment).not.toHaveBeenCalled();
  });

  it("checks for similar active reports without submitting a new issue", async () => {
    vi.mocked(getIssueCategories).mockResolvedValue([
      { id: 2, name: "Street Lighting", slug: "street-lighting", description: "Street lights" }
    ]);
    vi.mocked(findSimilarIssues).mockResolvedValue([
      { id: 45, title: "Street light out near park", status: "IN_PROGRESS", createdAt: "2026-12-17T00:00:00Z" }
    ]);
    const user = userEvent.setup();
    render(<MemoryRouter><ReportIssuePage /></MemoryRouter>);
    await user.type(screen.getByLabelText(/issue title/i), "Street light out");
    await user.selectOptions(await screen.findByLabelText(/category/i), "2");
    await user.click(screen.getByRole("button", { name: /check for similar reports/i }));
    expect(await screen.findByText(/Street light out near park/)).toBeInTheDocument();
    expect(findSimilarIssues).toHaveBeenCalledWith("test-token", 2, "Street light out");
    expect(createIssue).not.toHaveBeenCalled();
  });

  it("uploads selected evidence and retries without creating a duplicate issue", async () => {
    vi.mocked(getIssueCategories).mockResolvedValue([
      { id: 2, name: "Street Lighting", slug: "street-lighting", description: "Street lights" }
    ]);
    vi.mocked(createIssue).mockResolvedValue({
      id: 31, title: "Damaged light", description: "Light is broken near the crossing.",
      categoryId: 2, categoryName: "Street Lighting", reporterId: 7, status: "OPEN", priority: "MEDIUM",
      createdAt: "2026-12-18T00:00:00Z", updatedAt: "2026-12-18T00:00:00Z"
    });
    vi.mocked(uploadIssueAttachment)
      .mockRejectedValueOnce(new Error("temporary upload failure"))
      .mockResolvedValueOnce({
        id: 101, issueId: 31, uploadedById: 7, originalFileName: "evidence.png",
        contentType: "image/png", fileSize: 8, createdAt: "2026-12-18T00:00:00Z"
      });
    const user = userEvent.setup();
    render(<MemoryRouter><ReportIssuePage /></MemoryRouter>);

    await user.type(screen.getByLabelText(/issue title/i), "Damaged light");
    await user.selectOptions(await screen.findByLabelText(/category/i), "2");
    await user.type(screen.getByLabelText(/description/i), "Light is broken near the crossing.");
    const file = new File([new Uint8Array([137, 80, 78, 71, 13, 10, 26, 10])], "evidence.png", { type: "image/png" });
    await user.upload(screen.getByLabelText(/attach photos/i), file);
    await user.click(screen.getByRole("button", { name: /submit issue/i }));

    expect(await screen.findByText(/issue #31 was created, but an image could not be uploaded/i)).toBeInTheDocument();
    await user.click(screen.getByRole("button", { name: /retry attachment upload/i }));

    await waitFor(() => expect(uploadIssueAttachment).toHaveBeenCalledTimes(2));
    expect(createIssue).toHaveBeenCalledTimes(1);
    expect(uploadIssueAttachment).toHaveBeenLastCalledWith("test-token", 31, file);
  });
});
