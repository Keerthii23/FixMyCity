import { render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it } from "vitest";
import App from "./App";

describe("FixMyCity landing page", () => {
  it("explains the civic reporting purpose and provides account entry points", () => {
    render(<MemoryRouter><App /></MemoryRouter>);

    const heading = screen.getByRole("heading", { level: 1 });
    expect(heading.textContent).toContain("See an issue?");
    expect(heading.textContent).toContain("Make it heard.");
    expect(screen.getByRole("link", { name: /create an account/i })).toHaveAttribute("href", "/register");
    expect(screen.getByRole("link", { name: /sign in/i })).toHaveAttribute("href", "/login");
  });
});
