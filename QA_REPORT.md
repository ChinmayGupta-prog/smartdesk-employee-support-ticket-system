# SmartDesk verification report

Initial review date: 2026-09-16. Latest automated verification: 2026-09-18.

## Automated test milestone - 2026-09-18

- Existing baseline rerun: 15 backend tests and 4 frontend tests passed.
- Added five TicketWorkflowTest cases: assigned-agent resolution with trimmed explanation and owner notification; blank resolution rejection; rejection of skipping ASSIGNED directly to RESOLVED; owner reopening to ASSIGNED with cleared resolution and agent notification; rejection of closing before resolution.
- Successful transitions verify audit records; rejected transitions verify unchanged ticket state and no audit/notification writes.
- Final result: **24 automated tests passed (20 backend, 4 frontend)**, with no failures or skipped tests.
- Commands: `mvn test` from `backend/`; `npm test -- --maxWorkers=1 --minWorkers=1` from `frontend/`.
- README now documents the suite breakdown, commands, and a portfolio summary.
- This run used mocked repositories and mocked frontend API responses. Docker, live HTTP checks, deployment, and real-browser tests were not rerun for this milestone; earlier live results below retain their original dates.

## Verdict

The application runs and the tested core workflows work. The notification, pagination, and search issues identified below have now been fixed and verified. This is not a claim of exhaustive project coverage.

## Fix verification — 2026-09-16

- Notification list and mark-read responses now use the ticket identifier getter and retain the correct ticket ID.
- Users and notifications have page controls, page-specific query keys, and stable sort parameters.
- Changing ticket search resets the selected page to one.
- Notifications show loading and error states instead of treating failed requests as empty results.
- Icon imports load only the icons used by the app.
- Backend tests: 15 passed, including four new notification regression cases.
- Frontend tests: four passed in jsdom, covering user pagination, search reset, older notification paging/read behavior, and load errors. Command: npm test -- --maxWorkers=1 --minWorkers=1.
- Live verification: 11 checks passed, including both notification ID responses, distinct pages of users and notifications, ticket search, login, and the previous attachment fix.
- Docker production builds succeeded; backend and frontend are running and PostgreSQL is healthy.
- Real-browser visual/mobile checks remain unverified. npm installation also reported seven dependency audit findings (four moderate, two high, one critical); dependency upgrades were outside this fix.

The findings and counts below describe the initial review before these fixes.

## Executed checks

- Core live HTTP/API workflow: 35 checks passed.
- Extended account and notification workflow: 29 checks passed, 2 checks failed. Both failures concern missing ticket IDs in notifications.
- Backend automated tests: 11 passed, zero failures or errors.
- Frontend test command: exits with code 1 because no test files exist.
- Docker backend and frontend image builds succeeded. The backend starts with the replacement Java runtime.

### Verified behavior

- Employee, support-agent, and administrator login; session refresh and logout.
- Ticket creation, assignment, comments, waiting/in-progress/resolved transitions, reopening, and closing.
- Attachment uploads and exact-content downloads by ticket owner, assigned agent, and administrator.
- Anonymous, unrelated employee, and unassigned agent access restrictions.
- Closed-ticket edit rejection and continued attachment download access.
- Ticket search, dashboard statistics, notification listing, notification ownership and read-count updates.
- Employee provisioning, activation-code regeneration, invalidation of previous codes, activation, and single-use codes.
- Account disabling, rejection of disabled sessions and refresh requests, reactivation, promotion, and role-history retrieval.
- Invalid status handling, missing ticket handling, and administrator self-transfer rejection.

## Confirmed live defect

### Notification responses lose their associated ticket ID

Both GET /api/v1/notifications and PATCH /api/v1/notifications/{id}/read returned ticketId: null for a notification whose message identifies SD-2026-000006.

Reproduction used notification 62. Its message was "Ticket SD-2026-000006 changed to RESOLVED"; expected ticketId was 6.

Source: backend/src/main/java/com/smartdesk/controller/NotificationController.java, lines 15 and 20. Both paths read n.ticket.id directly from a lazy Hibernate relationship. Use the ticket identifier getter and add regression coverage.

The current notification panel displays message text, so notifications remain visible, but the API loses their ticket association.

## Frontend issues found by source review

These findings were not exercised in an interactive browser:

1. User management requests only the default first page of /users and has no pagination controls. Accounts beyond the first 20 cannot be reached from this screen.
2. Ticket search changes the query without resetting the current page. Searching from a later page can show an empty result even when matches exist on page one.
3. The notification panel requests only the default first page and has no pagination controls. Older notifications cannot be reached or marked read from the panel.

## Previous blockers resolved

- Attachment authorization now uses ticket relationship getters inside a read-only download transaction. The previously failing attachment downloaded successfully for owner, assigned agent, and administrator.
- backend/Dockerfile now uses eclipse-temurin:21-jre-jammy. Java starts successfully, unlike the previous runtime image that repeatedly returned an input/output error in this environment.

## Scope limits

- No browser connection was available: rendering, mobile layouts, actual button interactions, and browser download behavior remain unverified.
- Successful administrator handover was covered by existing unit tests, not executed against the live active administrator account.
- No load/concurrency, backup/restore, full attachment format/size matrix, or production security assessment was performed.
- Passing API checks does not prove every application path works.

## Test data

- SD-2026-000006 is a closed test ticket with qa-verified.txt attached.
- QA Review Temporary, user ID 10, was provisioned and promoted for account tests, then disabled.
- Notification 62 was marked read during notification verification.
- Test refresh sessions were logged out.

## Recommended next work after fixes

Perform real-browser tests for the main employee/agent/admin workflows and mobile layouts, and assess the dependency audit findings separately.
