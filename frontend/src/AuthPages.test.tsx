import { cleanup, render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { AuthProvider } from "./context/AuthContext";
import LoginPage from "./pages/LoginPage";
import RegisterPage from "./pages/RegisterPage";
import DashboardPage from "./pages/DashboardPage";
import { login, register } from "./services/authService";

vi.mock("./services/authService", () => ({
  login: vi.fn(),
  register: vi.fn(),
  getApiErrorMessage: vi.fn(() => "Request failed")
}));

const authResponse = {
  accessToken: "test-access-token",
  tokenType: "Bearer" as const,
  expiresInSeconds: 900,
  user: { id: 42, fullName: "Test Citizen", email: "citizen@example.test", role: "CITIZEN" as const }
};

function renderAuthRoute(page: "login" | "register") {
  return render(
    <AuthProvider>
      <MemoryRouter initialEntries={[page === "login" ? "/login" : "/register"]}>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />
          <Route path="/dashboard" element={<DashboardPage />} />
        </Routes>
      </MemoryRouter>
    </AuthProvider>
  );
}

describe("authentication pages", () => {
  beforeEach(() => vi.clearAllMocks());
  afterEach(() => cleanup());

  it("registers a citizen and navigates to the authenticated dashboard", async () => {
    vi.mocked(register).mockResolvedValue(authResponse);
    const user = userEvent.setup();
    renderAuthRoute("register");

    await user.type(screen.getByLabelText(/full name/i), "Test Citizen");
    await user.type(screen.getByLabelText(/email address/i), "citizen@example.test");
    await user.type(screen.getByLabelText(/password/i), "Strong-Password-123!");
    await user.click(screen.getByRole("button", { name: /create account/i }));

    await waitFor(() => expect(register).toHaveBeenCalledWith({
      fullName: "Test Citizen", email: "citizen@example.test", password: "Strong-Password-123!"
    }));
    expect(await screen.findByRole("heading", { name: /welcome, test citizen/i })).toBeInTheDocument();
  });

  it("logs in an existing citizen and navigates to the dashboard", async () => {
    vi.mocked(login).mockResolvedValue(authResponse);
    const user = userEvent.setup();
    renderAuthRoute("login");

    await user.type(screen.getByLabelText(/email address/i), "citizen@example.test");
    await user.type(screen.getByLabelText(/password/i), "Strong-Password-123!");
    await user.click(screen.getByRole("button", { name: /^sign in$/i }));

    await waitFor(() => expect(login).toHaveBeenCalledWith({
      email: "citizen@example.test", password: "Strong-Password-123!"
    }));
    expect(await screen.findByRole("heading", { name: /welcome, test citizen/i })).toBeInTheDocument();
  });

  it("redirects unauthenticated visitors away from the dashboard", async () => {
    render(
      <AuthProvider>
        <MemoryRouter initialEntries={["/dashboard"]}>
          <Routes>
            <Route path="/login" element={<LoginPage />} />
            <Route path="/dashboard" element={<DashboardPage />} />
          </Routes>
        </MemoryRouter>
      </AuthProvider>
    );
    expect(await screen.findByRole("heading", { name: /sign in/i })).toBeInTheDocument();
  });
});
