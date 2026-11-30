# Acceptance Test 6.2.1: Recruiter-to-Job-Seeker Status Synchronization

## Traceability

- Sprint 4 task: #169
- Parent user story: #46, Job Seeker Status Tracker
- Related user story: #68, Recruiter Changes Applicant Status
- Tester: Mark Kouka
- Test type: Manual acceptance test

## Purpose

Verify that a status changed by the recruiter is displayed consistently in the
job seeker's application tracker and history.

## Preconditions

1. A job seeker account and a recruiter account are available.
2. The recruiter owns an active job posting.
3. The job seeker has submitted an application to that posting.
4. The application is initially displayed as `Applied`.

## Acceptance Test AT-6.2.1-01: Active Status Synchronization

| Step | Action | Expected result | Actual result / evidence |
| --- | --- | --- | --- |
| 1 | Sign in as the posting's recruiter. | The recruiter dashboard is available. | Passed during manual execution. |
| 2 | Open Applications and select the submitted applicant. | The application is visible for the recruiter's own posting. | Passed during manual execution. |
| 3 | Change the status from `Applied` to `Under Review` and save. | A success message appears and the new status is displayed. | Passed during manual execution. |
| 4 | Sign in as the job seeker and open My Applications. | The same application displays `Under Review`. | Passed during manual execution. |
| 5 | Review the application-history entry. | The entry remains `Active`. | Passed during manual execution. |

## Acceptance Test AT-6.2.1-02: Rejected Status Synchronization

| Step | Action | Expected result | Actual result / evidence |
| --- | --- | --- | --- |
| 1 | Sign in as the posting's recruiter. | The recruiter dashboard is available. | Passed during manual execution. |
| 2 | Change the same application's status to `Rejected` and save. | A success message appears and the new status is displayed. | Passed during manual execution. |
| 3 | Sign in as the job seeker and open My Applications. | The application displays `Rejected`. | Passed during manual execution. |
| 4 | Review the application-history entry. | The history entry is `Closed` and remains visible for reference. | Passed during manual execution. |

## Result

Status: Passed by manual execution.

The tester manually verified the expected results in the running application.
No screenshots were retained for this test record.
