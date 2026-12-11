---
name: normes-code-thibault
description: Thibault's code standards (BDD/TDD, coverage above 95%, small functions, linters, root-cause bug fixing, review points tracked to a status, no push without asking). Use when writing, reviewing, fixing or committing code in any of his projects.
---

# Thibault's code standards

Apply these from the first commit of every project, POCs included. If you skip one, say so explicitly and explain why.

## BDD/TDD workflow
- Write Given/When/Then scenarios (`.feature` files) for every new behaviour. Use natural language and keep the scenarios unaware of the code structure.
- Run each scenario and watch it fail before you implement it.
- Write a custom parser/runner as glue between the scenario language and the production code. Reference: `__tests__/features/parse-feature.ts` and `runner.ts` in Clrk/photoframe-expo-v2, with vitest and `*.steps.test.ts`.
- Make each scenario pass by following the three laws of TDD.
- Never create or accept a no-op, pending or skeleton step definition. Every step must exercise real production code and must have failed first.

## Fixing a reported bug
1. Find the root cause: the heart of the problem, not the symptom. Explain it before touching the code.
2. Write a test or scenario that reproduces the bug, and watch it fail for the right reason.
3. Fix the cause, then watch that test pass along with the rest of the suite.
Never patch the symptom without a test that proves the bug is gone.

## Code quality
- Keep functions small, with a cyclomatic complexity of 5 or less where practical (eslint `complexity: ['error', 5]`).
- Decouple the tests from the production code through a testing API: the more specific the tests become, the more generic the code becomes.
- Keep line and branch coverage in the high 90s.
- Use the available linters (eslint, `tsc --noEmit`).
- Write token-lean code. Reject any committed text file over 5,000 tokens (bytes / 4) with a pre-commit hook. Reference: `scripts/hooks/check-staged-file-tokens.mjs` in photoframe.

## Git discipline
- Check test coverage before every commit.
- Never push to git without asking first.

## Code review
Analyse in this order: context, correctness, security, performance, readability, architecture, tests, documentation.
For each issue, give:
- the severity: 🔴 Critical, 🟠 Important, 🟡 Suggestion or 💡 Nitpick;
- the location (file and line);
- the problem and why it matters;
- a concrete suggestion, with an example when it helps.

End with a verdict: ✅ Approved, 🔄 Changes requested or ❓ Needs discussion.

## Handling review findings

"Non-blocking" never means "ignored". Every point of every review (review, counter-review, PR comments) gets exactly one status:

- **Fixed here**: the default for anything small (about half an hour, same files) that needs no product decision. Fix it in the same PR, before asking for the merge.
- **Tracked**: too big or out of scope. Open a GitHub issue labelled `relecture` that links the review report.
- **Dismissed**: with one sentence giving the reason.
- **Thibault decides**: wording, UX or product choices. Group them all in one message to him.

Rules:
- The reviewer numbers each point and proposes a status; the author confirms it.
- The review report ends with a table "Suivi des points de relecture" (review, number, point, status, commit or issue).
- The PR description has a section "Points de relecture": how many were fixed, tracked and dismissed, with the reasons for dismissals.
- No point marked "Fixed here" may still be open when asking for the merge.
- Before each production release, list the open `relecture` issues; Thibault chooses which ones to include.
