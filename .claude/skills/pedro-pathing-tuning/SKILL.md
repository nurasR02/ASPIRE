---
name: pedro-pathing-tuning
description: Diagnose and tune Pedro Pathing autonomous path following and odometry on team ASPIRE's FTC robot. Use this whenever the robot's reported pose is wrong or drifts, a path overshoots, undershoots, oscillates, curves when it should go straight, ends at the wrong heading, or the follower never finishes a path — and also for first-time Pedro setup, re-tuning after a hardware change, or any question about Pedro constants, localizers, or tuning OpModes. Use it even when the user just says "our auto is off" or "the robot doesn't go where it should" without naming Pedro.
---

# Pedro Pathing tuning

Tuning Pedro is mostly an exercise in not fooling yourself. The follower can only drive as well as it can tell where it is, and almost every "the gains are wrong" report turns out to be a localizer that is quietly lying. So the work is ordered: establish what the robot believes, confirm that belief is true, and only then touch the thing that acts on it.

## Before anything else: find out which Pedro this is

Pedro has had three incompatible generations, and they share almost no parameter names. Version 1.x sets static fields on `FollowerConstants`; 2.x uses builder chains; 3.x replaced the whole model with a `ConfigVar` configuration system and a new follower algorithm called Foresight. Advice written for one generation is wrong in the others, and the names are similar enough that wrong advice looks plausible.

Read `references/version-map.md` and settle the version from the repository before giving any parameter name. The short version: look at the dependency line in `build.dependencies.gradle` or `TeamCode/build.gradle` — artifact `pedro` means 1.x, `ftc` means 2.x, `revhub` means 3.x.

If the repository is unavailable, ask for that dependency line and the localizer config file rather than guessing. Naming a constant that does not exist in their version costs them a build cycle and some trust.

**If there is no Pedro dependency at all, Pedro is not installed yet, and that is the thing to say.** As of this writing the ASPIRE repo has no Pedro dependency on either branch, so a question about tuning may really be a question about getting set up. Do not infer a version and start naming constants in that case. Say what is missing, and that the current release is 3.x (`com.pedropathing:core` plus `com.pedropathing:revhub`), which is a different architecture from the 1.x/2.x that nearly every tutorial and video covers — worth knowing before following a guide. Then offer to add the dependency and a localizer config for two-wheel odometry. Once it is installed, the version is knowable from the Gradle file and the rest of this skill applies normally.

## Then verify localization, before touching any gain

A follower chasing a bad pose produces exactly the symptoms people attribute to bad gains — overshoot, oscillation, curving, wrong final heading. Changing gains to compensate for a localization error can even appear to work on one path and then fail everywhere else, which is worse than not fixing it, because now there are two faults.

So separate the two. `references/localization.md` has the procedure: the three measurements that isolate ticks-to-inches from pod offsets from encoder direction, and a symptom table mapping what you observe to which single parameter causes it. The ASPIRE robot runs two-wheel odometry with an IMU for heading, so the heading comes from the IMU and the pods only supply translation — that split matters for reading the symptoms, and the reference covers it.

Only once a straight move, a sideways move, and an in-place turn all report what actually happened should you move on.

## Only then tune the follower

`references/follower-tuning.md` has the ordered procedure and the real tuning OpMode names, per generation. The order is not arbitrary: the automatic tuners measure physical properties of the robot that the manual gain tuners then depend on, so running them out of order means tuning gains against numbers that are about to change.

Change one parameter at a time and re-run the same test. If two things change at once and the behavior improves, you have learned nothing about which one did it, and you cannot undo the half that made things worse.

## How to report findings

Say what the evidence points to, which single parameter to change, in which file, and what should happen on the next run if the diagnosis is right. That last part matters most — a prediction that can fail is what makes the next test informative, and it tells the user when to stop trusting the diagnosis and come back.

Be explicit about what you verified in the code versus what needs a robot run to confirm. For anything that moves the robot, give a short supervised test: low speed, clear area, hand on the stop. Say which telemetry values to record so the next round has data instead of impressions.

If the symptom does not match anything in the references, say so rather than picking the closest-looking cause. Propose the smallest test that would distinguish the remaining possibilities.

## Example

> "The reported pose shifts when our robot turns in place. What should we test before changing tuning values?"

An in-place turn should leave x and y unchanged. If they move, the pods are not where the config says they are — that is a pod offset error, not a gain problem, and no PIDF value will fix it. Confirm the version, read the offsets out of the localizer config, run the turn test, and compare the drift direction against the table in `references/localization.md` to tell which offset is wrong and in which direction.
