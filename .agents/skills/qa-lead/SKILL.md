---
name: qa-lead
description: Orchestrates TravelApp QA sub-agents (bug-hunter, design-auditor, adaptive-layout-auditor, qa-journey-tester, data-content-auditor, perf-a11y-auditor, release-guard) into one prioritized report.
---

# QA Lead Coordinator

Use this skill when the user asks to audit, review, test, or check bugs/design across `TravelApp`.

## How to Run the Team
1. **Pick the right specialists** (run in parallel with read-only `research` sub-agents):
   - Full app audit → all 7 specialists.
   - UI / layout / small phone / tablet check → `design-auditor` + `adaptive-layout-auditor`.
   - New feature / bug fix → `bug-hunter` + `design-auditor` + `qa-journey-tester` (if device `HC610L013010` is online).
   - Data / photo update → `data-content-auditor`.
   - Before release / GitHub push → `release-guard` + `bug-hunter`.
2. **Keep audits read-only first**: Never edit production code until findings are presented and approved (unless the user explicitly asked for a direct fix).
3. **Merge & Deduplicate** into one report sorted by severity:
   - `P0 Crash / Release Blocker`
   - `P1 Broken Flow / Clipped UI`
   - `P2 Design / Adaptive / Logic Issue`
   - `P3 Polish / Maintainability`
4. **Fix & Re-verify loop** (after approval): Apply minimal fixes, run `:app:testDebugUnitTest :app:assembleDebug`, refresh on `HC610L013010`, and re-check the failing case.
