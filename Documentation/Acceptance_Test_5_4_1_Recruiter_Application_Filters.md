# Acceptance Test 5.4.1: Recruiter Application Filters

## Traceability

- Sprint 4 task: #170
- Parent user story: #70, Recruiter Applications Grouped by Job Posting
- Related user story: #43, Recruiter Receives Applications
- Tester: Mark Kouka
- Test type: Manual acceptance test

## Purpose

Verify that recruiters can narrow their own applicant list by status and
submitted date, and that invalid date ranges do not display misleading results.

## Preconditions

1. A recruiter account owns at least one job posting.
2. The posting has applications with more than one status or submitted date.
3. The recruiter is signed in and opens the Applications page.

## Acceptance Test AT-5.4.1-01: Status Filter

| Step | Action | Expected result | Actual result |
| --- | --- | --- | --- |
| 1 | Select `Applied` from the status filter. | Only applications with status `Applied` are displayed. | Passed during manual execution. |
| 2 | Apply the filter. | The displayed application count reflects the filtered list. | Passed during manual execution. |
| 3 | Select another status, such as `Under Review`. | Only applications with the newly selected status are displayed. | Passed during manual execution. |

## Acceptance Test AT-5.4.1-02: Submitted-Date Filter

| Step | Action | Expected result | Actual result |
| --- | --- | --- | --- |
| 1 | Enter a valid submitted-from and submitted-to date range. | Only applications submitted within the selected range are displayed. | Passed during manual execution. |
| 2 | Apply the filter. | The displayed application count reflects the date-filtered list. | Passed during manual execution. |

## Acceptance Test AT-5.4.1-03: Invalid Submitted-Date Range

| Step | Action | Expected result | Actual result |
| --- | --- | --- | --- |
| 1 | Enter a submitted-from date later than the submitted-to date. | The range is recognized as invalid. | Passed during manual execution. |
| 2 | Apply the filter. | No misleading application results are shown. | Passed during manual execution. |
| 3 | Review the page message. | The page explains that the start date must be on or before the end date. | Passed during manual execution. |

## Result

Status: Passed by manual execution.

The tester manually verified the expected results in the running application.
No screenshots were retained for this test record.
