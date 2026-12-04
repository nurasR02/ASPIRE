---
name: ftc-code-review
description: Review FTC Java changes, diffs, branches, and pull requests for team ASPIRE before they are merged or tested on the robot. Use this whenever the user asks to review, check over, sanity-check, or look through a change to TeamCode or FtcRobotController — especially before a competition or a test session — and when they ask what a change might break, whether it is safe to merge, or whether anything in it could make the robot behave differently. Prefer this over general code review for any FTC repository, since the failure modes are about hardware behavior rather than code style.
---

# FTC code review

The point of reviewing robot code is to catch the things a compiler cannot and a test run would cost you. A sign error on a motor direction compiles cleanly, deploys cleanly, and then breaks a mechanism. Finding it by reading is worth a great deal more than finding it at a competition.

Review for behavior on the field, not for style. An unconventional variable name is not a finding. A missing timeout is.

## Read enough to judge the change

A diff shows what changed, not what depends on it. A changed constant is harmless or catastrophic depending entirely on what reads it, and that is usually not in the diff.

So read the callers, the hardware setup, and the constants the change touches. If the diff or the comparison branch is unavailable, ask for it rather than reviewing a fragment — a review that missed the caller is worse than no review, because it was reported as clean.

Review without editing files unless asked. The author needs to understand and test the change, and a review that silently rewrote it has taken that away.

## What to look for

`references/review-checklist.md` has the full list, organized by the kind of change. It is built around FTC's actual competition failures rather than generic code review concerns.

Concentrate on what this change introduced or exposed. A pre-existing missing timeout three files away is worth a brief mention at most; one added by this diff is the finding. Reviews that catalogue everything wrong with the repository get skimmed and then ignored, which costs you the findings that mattered.

The highest-value categories, consistently:

- **Hardware identity** — device names, motor directions, IMU orientation. Wrong here means the robot moves wrongly with no error message.
- **Units** — power versus velocity, degrees versus radians, ticks versus inches. These compile fine and are off by a factor nobody notices until the robot does something strange.
- **Loop responsiveness** — anything blocking introduced into a TeleOp loop.
- **Termination** — timeouts on autonomous steps and waits, stop handling, what happens when a control is released.
- **Safety at stop** — a flywheel or lift left energized when the OpMode ends.

## How to report

Highest-impact first. For each finding: the file and line if available, the scenario that triggers it, what the robot would actually do, and a practical fix. That second-to-last part is what makes a review persuasive to a student author — "this would make the intake run backwards when the driver releases the trigger" lands in a way "incorrect sign" does not.

Separate what you verified by reading from what needs a robot test to confirm, and say which telemetry value would confirm it. Flag anything that should be tested at low power in a clear area before a full run.

If there are no actionable findings, say so plainly. Then list the verification still worth doing — a clean review is not the same as a tested change, and conflating them is how an unreviewable risk reaches the field. Summarize any build or tests you actually ran, and distinguish those from ones you did not.

Keep the tone useful. The author is a student who will have to understand the finding and fix it, so an explanation that only makes sense if you already spotted the bug has not done its job.

## Example

> "Review this branch for anything that could make the drivetrain or intake behave differently on the field."

Read the diff, then the hardware initialization and the OpMode loop it affects. Check device names against the configuration, motor directions against what the mixing math expects, and whether any new wait can fail to terminate. Report what would change in observable robot behavior, and name the test that would confirm each finding.
