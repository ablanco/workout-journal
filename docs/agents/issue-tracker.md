# GitHub issue tracker

Issues and specs live in [ablanco/workout-journal](https://github.com/ablanco/workout-journal/issues). Use `gh` from the checkout and pass `--repo ablanco/workout-journal` if repository resolution is ambiguous.

## Issue operations

- Publish a ticket or spec with `gh issue create --title "<title>" --body-file <file>`.
- Fetch a ticket with `gh issue view <number> --json number,title,body,labels,comments`. Use `gh issue list` with the relevant `--state` and `--label` filters to list tickets.
- Link a child when creating it with `gh issue create --parent <parent>`, or attach an existing child with `gh issue edit <parent> --add-sub-issue <child>`. If sub-issues are unavailable, put `Part of #<parent>` at the top of the child body.
- Record blockers with `gh issue create --blocked-by <number>` or `gh issue edit <child> --add-blocked-by <blocker>`. If dependencies are unavailable, put `Blocked by: #<blocker>` near the top of the child body. A ticket is unblocked when every blocker is closed. List open native blockers with `gh issue view <number> --json blockedBy --jq '[.blockedBy.nodes[] | select(.state == "OPEN")]'`.
- Comment with `gh issue comment <number> --body-file <file>`. Manage labels with `gh issue edit <number> --add-label <label>` or `--remove-label <label>`. Post any closure explanation as a comment, then run `gh issue close <number>` if the issue is open.

## Pull requests

**PRs as a request surface: no.** Set this to `yes` to include external pull requests in the triage queue.

## Wayfinder

- Store the map in an issue labelled `wayfinder:map`. Link tickets as sub-issues and label them by type with `wayfinder:research`, `wayfinder:prototype`, `wayfinder:grilling`, or `wayfinder:task`. If sub-issues are unavailable, also list the linked tickets in the map body.
- Read sub-issues in map order using `gh api --paginate repos/ablanco/workout-journal/issues/<map>/sub_issues`. Select the first open, unassigned ticket whose blockers are closed.
- Claim the ticket with `gh issue edit <number> --add-assignee @me`. When resolving it, comment with the outcome, close the ticket, and add a short summary and link under `## Decisions so far` in the map.
