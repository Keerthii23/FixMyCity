import { cleanup, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import ProfilePage from "./pages/ProfilePage";

const mocks = vi.hoisted(() => ({
  updateProfile: vi.fn(),
  changePassword: vi.fn(),
  updateUser: vi.fn()
}));

vi.mock("./context/AuthContext", () => ({
  useAuth: () => ({
    accessToken: "test-token",
    user: { id: 12, fullName: "Existing Name", email: "person@example.test", role: "CITIZEN" },
    updateUser: mocks.updateUser,
    signOut: vi.fn(),
    authenticate: vi.fn()
  })
}));

vi.mock("./services/authService", () => ({
  updateProfile: mocks.updateProfile,
  changePassword: mocks.changePassword,
  getApiErrorMessage: () => "Unable to save profile."
}));

describe("profile page", () => {
  beforeEach(() => vi.clearAllMocks());
  afterEach(() => cleanup());

  it("saves the authenticated user's display name and updates session state", async () => {
    const updated = {
      id: 12,
      fullName: "Updated Name",
      email: "person@example.test",
      role: "CITIZEN" as const
    };
    mocks.updateProfile.mockResolvedValue(updated);
    const user = userEvent.setup();
    render(<MemoryRouter><ProfilePage /></MemoryRouter>);

    const nameInput = screen.getByLabelText(/full name/i);
    await user.clear(nameInput);
    await user.type(nameInput, "Updated Name");
    await user.click(screen.getByRole("button", { name: /save changes/i }));

    await waitFor(() => expect(mocks.updateProfile).toHaveBeenCalledWith("test-token", "Updated Name"));
    expect(mocks.updateUser).toHaveBeenCalledWith(updated);
    expect(await screen.findByRole("status")).toHaveTextContent("Your profile has been updated.");
    expect(screen.getByLabelText(/email address/i)).toHaveValue("person@example.test");
  });

  it("changes the password after confirmation and clears the form", async () => {
    mocks.changePassword.mockResolvedValue(undefined);
    const user = userEvent.setup();
    render(<MemoryRouter><ProfilePage /></MemoryRouter>);
    await user.type(screen.getByLabelText(/current password/i), "Strong-Password-123!");
    await user.type(screen.getByLabelText(/^new password$/i), "New-Strong-Password-456!");
    await user.type(screen.getByLabelText(/confirm new password/i), "New-Strong-Password-456!");
    await user.click(screen.getByRole("button", { name: "Change password" }));
    await waitFor(() => expect(mocks.changePassword).toHaveBeenCalledWith("test-token", "Strong-Password-123!", "New-Strong-Password-456!"));
    expect(await screen.findByText("Your password has been changed.")).toBeInTheDocument();
    expect(screen.getByLabelText(/current password/i)).toHaveValue("");
  });

  it("rejects a password confirmation mismatch without calling the API", async () => {
    const user = userEvent.setup();
    render(<MemoryRouter><ProfilePage /></MemoryRouter>);
    await user.type(screen.getByLabelText(/current password/i), "Strong-Password-123!");
    await user.type(screen.getByLabelText(/^new password$/i), "New-Strong-Password-456!");
    await user.type(screen.getByLabelText(/confirm new password/i), "Different-Strong-Password-789!");
    await user.click(screen.getByRole("button", { name: "Change password" }));
    expect(await screen.findByRole("alert")).toHaveTextContent("The new password and confirmation do not match.");
    expect(mocks.changePassword).not.toHaveBeenCalled();
  });

  it("shows an API error without replacing the current profile", async () => {
    mocks.updateProfile.mockRejectedValue(new Error("request failed"));
    const user = userEvent.setup();
    render(<MemoryRouter><ProfilePage /></MemoryRouter>);

    await user.click(screen.getByRole("button", { name: /save changes/i }));

    expect(await screen.findByRole("alert")).toHaveTextContent("Unable to save profile.");
    expect(mocks.updateUser).not.toHaveBeenCalled();
  });
});
