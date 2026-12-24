# Employee Leave Management System (ELMS)

## Project overview
ELMS is a REST backend for employees, departments, leave policies, holidays, balances, leave requests and approvals, notifications, audit history and reports. Roles: Employee, Manager and HR Administrator.

> **Branch notice:** `main` currently holds only the project scaffold. The implementation is on `develop`, and the implementation with tests is on `Test`. Check out `Test` to run the application.

## Backend tech stack
Java 17, Spring Boot 3.2.5 (Web, Security, Validation, Data JPA), H2 in-memory database, Maven, JUnit 5, Mockito.

## How it works
- Layered design: controller, service, repository, H2.
- Login returns an opaque bearer token valid for 60 minutes.
- Submitting leave reserves balance; approval consumes it; rejection or cancellation returns it.
- Weekends and holidays are not charged.
- Changes are audited; notifications are recorded after commit.
- Accrual runs on a monthly schedule and can be triggered by HR.

## How to run
Prerequisites: JDK 17+ and Maven.

```bash
git clone https://github.com/kislaykaushal-lang/CodeMie_Capstone.git
cd CodeMie_Capstone
git checkout Test
export ELMS_ADMIN_PASSWORD='choose-a-strong-password'   # 8 to 72 characters
mvn spring-boot:run
```
The application starts on `http://localhost:8080`. The first HR administrator (`hr.admin@elms.local`, override with `ELMS_ADMIN_EMAIL`) is created only when `ELMS_ADMIN_PASSWORD` is set. Data is lost on restart.

Run tests with `mvn test`.

## Using the APIs
```bash
curl -X POST http://localhost:8080/api/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"hr.admin@elms.local","password":"<password>"}'
curl http://localhost:8080/api/leave-types -H 'Authorization: Bearer <token>'
```
API groups: `/api/auth`, `/api/employees`, `/api/departments`, `/api/leave-types`, `/api/holidays`, `/api/balances`, `/api/leave-requests`, `/api/notifications`, `/api/audit-logs`, `/api/reports`. Full contracts are in the Technical Documentation.

## References
- [Technical Documentation](https://kb.epam.com/spaces/~kislay_kaushal@epam.com/pages/3046133607/Employee+Leave+Management+System+%E2%80%93+Technical+Documentation)
- [Product Requirement Document (PRD)](https://kb.epam.com/spaces/~kislay_kaushal@epam.com/pages/3046132857/Employee+Leave+Management+System+%E2%80%93+Product+Requirement+Document+PRD)
- [System Design](https://kb.epam.com/spaces/~kislay_kaushal@epam.com/pages/3046132965/System+Design+Employee+Leave+Management+System)
- [JIRA project EPMCDMETST](https://jiraeu.epam.com/browse/EPMCDMETST)
