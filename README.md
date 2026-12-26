# Expense Reimbursement Management System

Backend for internal employee expense claims: draft, policy validation, manager approval, finance approval and payment recording, with receipts, notifications, audit trail and reports. No UI and no real money movement.

## Branches

| Branch | Content |
|---|---|
| `main` | Default branch; this README |
| `develop` | Application code |
| `Test` | Application code and automated tests |

## Tech stack

Java 17, Spring Boot 3.3.5 (Web, Security, Data JPA, Validation), HS JWT (JJWT), BCrypt, H2 in-memory database, Maven.

## Build and run

Requires JDK 17+ and Maven.

```bash
git clone https://github.com/kislaykaushal-lang/CodeMie_Capstone.git
cd CodeMie_Capstone
git checkout develop
./build_scripts/build.sh   # mvn clean package, tests skipped
java -jar target/erms-0.0.1-SNAPSHOT.jar
```

`build_scripts/run.sh` only prints the run command; it does not start the application. To run tests: `git checkout Test && mvn test`.

The server uses the Spring Boot default port 8080.

## Configuration

| Setting | Purpose |
|---|---|
| `ERMS_JWT_SECRET` | Signing key. If blank, a random key is generated on each start. |
| `ERMS_SEED_PASSWORD` | Password for seeded test accounts. Set it; otherwise the test default in `application.yml` applies. |
| profile `local` | Enables the H2 console. |

Seeded users: `manager`, `employee`, `finance`, `finance2`, `admin`, `auditor`. Seeding is on by default (`erms.seed.enabled`); disable it outside testing. All data is lost on restart.

## API overview

Call `POST /api/auth/login`, then send the returned token in the `Authorization` header using the Bearer scheme.

| Area | Endpoints |
|---|---|
| Auth | `POST /api/auth/login` |
| Users | `/api/users`, `/api/users/{id}`, `/api/users/{id}/deactivate` |
| Claims | `/api/claims`, `/api/claims/{id}`, `/line-items`, `/submit`, `/withdraw` |
| Receipts | `/api/claims/{claimId}/line-items/{itemId}/receipts`, `/api/receipts/{id}` |
| Approvals | `/api/approvals/pending`, `/api/approvals/{claimId}/approve|reject|send-back` |
| Payments | `POST /api/payments` |
| Search and reports | `/api/claims/search`, `/api/reports/totals`, `/api/reports/unpaid` |
| Policy | `/api/categories`, `/api/policy` |
| Notifications | `/api/notifications`, `/api/notifications/{id}/read` |
| Audit | `/api/claims/{id}/history`, `/api/audit` |

Full contracts are in the Technical Documentation.

## Known gaps

- Deactivating a manager does not reassign their pending claims; update each report's `managerId` instead.
- Performance and coverage targets from the PRD are not verified.

## Documentation

- [Technical Documentation](https://kb.epam.com/spaces/~kislay_kaushal@epam.com/pages/3046524625/Expense+Reimbursement+Management+System+%E2%80%93+Technical+Documentation)
- [Product Requirement Document](https://kb.epam.com/spaces/~kislay_kaushal@epam.com/pages/3046133748/Expense+Reimbursement+Management+System+%E2%80%93+Product+Requirement+Document+PRD)
- [System Design](https://kb.epam.com/spaces/~kislay_kaushal@epam.com/pages/3046521918/System+Design+Expense+Reimbursement+Management+System)
- [JIRA project EPMCDMETST](https://jiraeu.epam.com/browse/EPMCDMETST)
