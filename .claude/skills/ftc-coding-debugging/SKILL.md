---
name: ftc-coding-debugging
description: Write and debug FTC Java robot code for team ASPIRE — OpModes, TeleOp, autonomous sequences, mechanism control, hardware mapping, and FTC SDK or Gradle build failures. Use this whenever the user wants a new or modified OpMode, reports that something on the robot behaves wrong (a motor runs backwards, a mechanism will not stop, field-centric drive turns the wrong way, the OpMode is missing from the Driver Station list), or pastes a build error, stack trace, or crash from Android Studio or the Robot Controller. Use it for anything touching TeamCode or FtcRobotController, even when the user does not mention FTC by name.
---

# FTC code and debugging

Robot code fails differently from ordinary software. The compiler cannot tell you that a motor is reversed, and a test run costs a battery change and a walk to the field. So the goal is to get the diagnosis right before the robot moves, and when it does move, to have predicted what should happen so the run actually settles the question.

## Read before writing

The hardware configuration is the part you cannot guess. Device names, motor directions, IMU orientation, gamepad bindings and tuning constants are facts about this robot that live in the repository, and a plausible-looking guess at any of them produces code that compiles, deploys, and then drives into a wall.

So find the active OpMode in `TeamCode`, read the classes it calls, and read the constants it depends on. If a needed file is not available, ask for it by path. Asking costs one message; guessing a motor direction costs a damaged mechanism.

Check the SDK and Pedro Pathing versions in the Gradle files whenever the change depends on an API. `references/sdk-and-build.md` covers where versions are declared, what the current ones are, and what the Gradle setup expects.

## Trace before changing

Work from the symptom to the cause along the actual path the value takes: gamepad input or autonomous state → the logic that transforms it → the hardware call that moves something. For a mechanism, that chain is short, and walking it is usually faster than reasoning about what the code probably does.

For a crash or build failure, the error text is evidence and usually names the cause precisely. `references/error-signatures.md` maps the errors FTC teams actually hit to their causes — hardware map failures, Gradle sync problems, OpModes that do not appear, version mismatches between the Robot Controller and Driver Station.

When the cause is genuinely uncertain, say so and propose the smallest test that would distinguish the candidates. A telemetry line that prints the value you are unsure about is nearly always that test, and it costs one deploy.

Resist the pull of the plausible-looking fix. Flipping a sign because the robot went the wrong way works about half the time, and the other half it moves the bug somewhere less obvious. Find out which sign is wrong first.

## Change the smallest thing that works

Reuse what is there. A new helper method on an existing hardware class beats a new framework; a new OpMode that copies an existing one's initialization beats one written from scratch with different device names.

Preserve, unless the task is specifically to change them: device names, motor directions, IMU orientation, gamepad bindings, and unrelated tuning values. These were established by testing on the robot and they are not safe to tidy up.

`references/opmode-patterns.md` covers the structural things that bite: keeping a TeleOp loop responsive, running timed sequences without blocking, handling stop requests, and what should happen when a driver releases a control. Field-centric drive and its sign conventions are in there too, since that is where sign errors concentrate.

## Deliver so it can be tested

Give the complete file for a new OpMode — package, imports, annotation — because a fragment that needs assembly is a fragment that gets assembled wrong. For an edit, give the exact path and what to replace.

Then explain the fix in plain language: what was wrong, why the change addresses it, and what the robot should do differently. A student has to be able to maintain this and explain it to teammates, so an explanation that only works if you already understood the bug is not finished.

End with a short supervised test and a prediction. Name the telemetry value or behavior that confirms the fix, and say what it means if that value is different — that is what makes the next message useful instead of "still broken". Drive tests start at low power in a clear area. Hands clear of the intake, wrist, and flywheel, and for a flywheel specifically, remember it keeps spinning after power is cut.

If a build is possible, run it and report what actually happened rather than what should happen. Be explicit about what remains untested on hardware.

## Example

> "My field-centric drive rotates the wrong way after I turn the robot."

The suspects are the IMU heading sign, the rotation applied to the joystick vector, and the motor mixing — and they are distinguishable before touching anything. Print the IMU heading and confirm it increases counter-clockwise as the convention expects; print the transformed vector and confirm it stays field-fixed as the robot turns. Whichever of those is wrong tells you which sign to change. Flipping one at random can produce correct behavior in one quadrant and wrong behavior in the other three, which is harder to debug than the original problem.
