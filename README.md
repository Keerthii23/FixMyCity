# FixMyCity

A Smart Civic Issue Reporting and Resolution Platform.

FixMyCity helps residents report civic problems, track their resolution, and communicate with the responsible departments. Authorized department employees manage assigned issues, while administrators oversee departments, users, service levels, and platform activity.

## Project goals
- Make civic issue reporting accessible and transparent.
- Provide reliable issue ownership, status history, and resolution tracking.
- Protect accounts and personal information with role-based access control.
- Give departments practical tools to prioritize and resolve reported problems.
- Maintain a testable, maintainable codebase with documented APIs and automated quality checks.

## Planned technology
### Backend
- Java 21
- Spring Boot 3.x
- Spring Security and JWT
- Spring Data JPA / Hibernate
- Maven
- MySQL 8
- Redis only where a measured use case justifies it

### Frontend
- React
- TypeScript
- Vite
- Tailwind CSS
- React Router
- Axios

### Quality and delivery
- JUnit 5, Mockito, Spring Boot Test
- React Testing Library
- GitHub Actions
- Docker and Docker Compose
- OpenAPI / Swagger
- Static analysis, dependency checks, and coverage reporting

## Core roles
- **Citizen:** register, sign in, submit issues, attach evidence, track progress, and provide feedback.
- **Department employee:** view assigned issues, update permitted statuses, and record resolution details.
- **Administrator:** manage users, departments, categories, assignments, and platform-wide reporting.

## Planned capabilities
1. Authentication, authorization, and account management
2. Civic issue categories and reporting
3. Secure evidence upload and location details
4. Duplicate issue suggestions
5. Department and employee management
6. Assignment and status history
7. Citizen notifications
8. Resolution feedback and ratings
9. Administrative dashboard and analytics
10. Search, filtering, sorting, and pagination
11. Audit trail, validation, security, and operational monitoring

## Architecture
The application will use a modular-monolith architecture. Backend modules will follow clear controller, service, repository, entity, DTO, mapper, and test boundaries. Shared infrastructure will be kept separate from domain modules. The frontend will use feature-oriented pages and components with typed API services.

Detailed architecture, API contracts, database design, security decisions, and development instructions will be documented under docs/ as implementation progresses.

## Development status
The repository has been initialized. Features will be delivered incrementally through focused pull requests. A feature is not considered complete until its implementation, relevant tests, and documentation are checked.

## License
License selection and full project licensing documentation will be added before public release.