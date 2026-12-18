import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import IssueSlaIndicator from "./IssueSlaIndicator";

describe("issue SLA indicator", () => {
  it("shows the resolution target for an issue within its SLA", () => {
    render(<IssueSlaIndicator issue={{ slaDueAt: "2026-12-21T12:00:00Z", slaBreached: false }} />);
    expect(screen.getByRole("status", { name: "Resolution target" })).toBeInTheDocument();
    expect(screen.getByText(/Resolution target:/)).toBeInTheDocument();
  });

  it("clearly identifies an issue whose SLA has been breached", () => {
    render(<IssueSlaIndicator issue={{ slaDueAt: "2026-12-18T08:00:00Z", slaBreached: true }} />);
    expect(screen.getByRole("status", { name: "SLA breached" })).toBeInTheDocument();
  });

  it("does not render when an older API response has no SLA deadline", () => {
    const { container } = render(<IssueSlaIndicator issue={{ slaDueAt: undefined, slaBreached: undefined }} />);
    expect(container).toBeEmptyDOMElement();
  });

  it("ignores an invalid deadline instead of showing an invalid date", () => {
    const { container } = render(<IssueSlaIndicator issue={{ slaDueAt: "not-a-date", slaBreached: false }} />);
    expect(container).toBeEmptyDOMElement();
  });
});
