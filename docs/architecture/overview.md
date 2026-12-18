# Architecture Baseline

## 1. Architectural style

FixMyCity will start as a modular monolith. The backend will be deployed as one Spring Boot application, while domain responsibilities remain separated into cohesive modules. This avoids the operational cost of microservices while preserving clear boundaries that can be tested independently.

Modules must communicate through public application services or well-defined domain events. A module must not reach into another module's repositories or internal persistence implementation.

## 2. Backend module boundaries

| Module | Responsibility |
| --- | --- |
| auth | Registration, login, token lifecycle, authentication flows |
| user | User accounts, profiles, role assignment rules |
| issue | Civic issue lifecycle, descriptions, priorities, status transitions |
| category | Issue categories and category-specific validation |
| department | Department records and service ownership |
| employee | Employee profiles and department membership |
| assignment | Assignment rules and employee workload ownership |
| attachment | Secure upload metadata and evidence access |
| location | Coordinates, address metadata, and location validation |
| duplicate | Similarity candidates and duplicate review workflow |
| notification | In-app and email notification orchestration |
| feedback | Citizen feedback and resolution ratings |
| dashboard | Role-scoped operational summaries |
| analytics | Aggregated reporting and export |
| audit | Security-relevant and business audit events |

Each module should use a consistent internal structure where needed: controller, service, repository, entity, dto, mapper, and exception. Do not create empty layers or generic abstractions without a concrete use case.

## 3. Shared backend infrastructure

Cross-cutting packages will contain configuration, security, exception handling, validation, observability, API conventions, and narrowly scoped utilities. Shared code must remain small; domain rules belong in their owning module.

## 4. Frontend boundaries

The React application will separate routes, layouts, feature pages, reusable UI components, API clients, hooks, state providers, types, and utilities. Feature-specific behavior should remain close to its feature. API payloads and responses should have explicit TypeScript types.

## 5. API conventions

- Expose versioned REST endpoints under /api/v1.
- Use request and response DTOs; do not serialize JPA entities directly.
- Validate all untrusted input at the API boundary and enforce authorization in the service layer as well as the route security configuration.
- Return a consistent error response with a stable machine-readable code, safe message, timestamp, and request correlation identifier.
- Use pagination for collection endpoints and deterministic sorting.
- Document externally consumed endpoints with OpenAPI.

## 6. Identity and authorization

Roles are CITIZEN, EMPLOYEE, and ADMIN. Authorization must be deny-by-default. Citizens may access only their own private profile and issue records. Employees may access issues assigned to them or otherwise explicitly permitted by their department workflow. Administrative actions must be explicitly protected and audited.

Passwords must be stored using a modern adaptive password hash. Secrets must be supplied through environment variables or a secret manager and must never be committed. Token handling, expiry, revocation, refresh, and browser storage decisions require a documented threat-model review before production use.

## 7. Data and transaction rules

MySQL is the system of record. Schema changes must be versioned through migrations. Database constraints and indexes should reflect real invariants and query patterns. Multi-step issue transitions and assignment operations must be transactional. Avoid loading unbounded collections.

Redis is optional and must be introduced only for a demonstrated need such as distributed rate limiting, short-lived caching, or coordination. It must not become a second source of truth.

## 8. Quality gates

Every feature PR should include tests for changed behavior and regression cases. Backend checks will include compilation, unit tests, integration tests where appropriate, formatting/static analysis, and coverage reporting. Frontend checks will include type checking, linting, unit/component tests, and production build. Security-sensitive changes require explicit negative tests.

Quality targets are directional rather than incentives to game metrics: maintainable duplication, meaningful coverage, no committed secrets, no known critical vulnerabilities, and clear separation of concerns. A PR must not be split into artificial changes solely to increase PR count.

## 9. Pull request standard

Each PR must have one coherent purpose, a descriptive title, context, implementation notes, test evidence, and any migration or configuration impact. PRs should be independently reviewable and merged only after checks pass and the resulting branch state is verified.

## 10. Delivery sequence

1. Repository standards and architecture documentation
2. Backend bootstrap, configuration, migrations, and health checks
3. Authentication and role-based authorization
4. User and department foundations
5. Issue reporting and lifecycle
6. Attachments and location
7. Assignment and duplicate review
8. Notifications and feedback
9. Dashboards, analytics, and search
10. Hardening, accessibility, deployment, and final documentation