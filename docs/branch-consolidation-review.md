# Branch consolidation review

Reviewed local branches, origin branches, the sole linked worktree, open pull requests,
and the saved Operations stash on 2026-09-13.

- PR #111 merged the template studio, claims sandbox Example agent, and related fixes.
- Recovered billing commits `4e2baf3` and `35d3bd2`: invoice PDF/email delivery and
  platform-admin Razorpay reconciliation were genuinely absent from main.
- Corrected recovered refund reconciliation to count only successful refunds.
- Made payment-history pagination fail explicitly instead of silently truncating at its limit.
- Sanitized unsupported PDF characters and made currency formatting locale-independent.
- Preserved both existing synthetic-check settings and new email settings in the configuration merge.
- LeadSquared, inbound routing, telephony credentials, Zendesk requester, and Oracle CCS
  branch commits are already patch-equivalent to commits in main; do not replay them.
- The old QA rubric branch is superseded: its implementation is present, with additional
  rubric versioning and service behavior in main.
- Compliance commit `10cc4bb` has identical implementation and tests in main.
- Stash `codex/operations-full-data-before-demo-seed-update` is retained as a backup.
  Its backend changes and tests are already present; main adds subsequent Operations UI,
  search, and webhook improvements. Applying the old stash would regress newer work.
- No other linked worktrees or uncommitted/untracked source changes were found.

Email remains mock by default. Live delivery requires explicit SMTP configuration.
Reconciliation reads provider records; it does not issue payments or refunds.
