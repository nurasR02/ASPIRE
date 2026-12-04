# FTC review checklist

Organized by what the change touches. Work the sections the diff actually involves rather than all of them.

## Contents

- [Hardware identity and configuration](#hardware-identity-and-configuration)
- [Units and modes](#units-and-modes)
- [TeleOp loop and controls](#teleop-loop-and-controls)
- [Autonomous](#autonomous)
- [Mechanisms](#mechanisms)
- [Safety at stop](#safety-at-stop)
- [Pedro Pathing changes](#pedro-pathing-changes)
- [Build and dependency changes](#build-and-dependency-changes)
- [Things that are not findings](#things-that-are-not-findings)
- [Before a competition](#before-a-competition)

## Hardware identity and configuration

The category with the worst failure mode: no error message, wrong behavior.

- Does every `hardwareMap.get(...)` name match the active robot configuration, exactly, including case?
- Were any device names changed? If so, was the configuration on the Control Hub updated too, and does anything else in the repository still use the old name?
- Are motor directions set explicitly for every drive motor? An unset direction defaults to `FORWARD`, which is correct for about half of a mecanum drive.
- Did any motor direction change? Which mixing math or mechanism depends on it, and was that updated consistently?
- Is the IMU orientation (`RevHubOrientationOnRobot` logo and USB facing directions) consistent with how the hub is physically mounted? A change here affects field-centric drive and every heading-dependent autonomous path.
- Is a device declared as `DcMotor` where the code calls `DcMotorEx` methods, or vice versa?
- Were any devices added to the code but not to the configuration, or removed from the configuration but still referenced?

## Units and modes

These compile cleanly and are wrong by a factor.

- **`setPower` versus `setVelocity`.** Power is −1.0 to 1.0. Velocity is encoder ticks per second and requires `DcMotorEx`. A value that was correct for one is badly wrong for the other — `setVelocity(0.5)` requests half a tick per second, which presents as a dead motor.
- **Degrees versus radians.** Pedro Pathing works in radians. The SDK's IMU can report either, depending on the `AngleUnit` passed. Check that a changed angle is in the unit its consumer expects, and watch for a `Math.toRadians` that was added or dropped.
- **Ticks versus inches.** Odometry constants convert between them. A changed constant should be traceable to a measurement, not to trial and error.
- **Did a `RunMode` change?** `RUN_USING_ENCODER`, `RUN_WITHOUT_ENCODER` and `RUN_TO_POSITION` interpret power and velocity differently. A mechanism switched to `RUN_WITHOUT_ENCODER` silently ignores velocity control.
- **Is `ZeroPowerBehavior` right for the mechanism?** `BRAKE` for anything that should hold position, `FLOAT` for anything that should coast. A lift on `FLOAT` descends on its own.

## TeleOp loop and controls

- Is anything blocking introduced into the loop — `sleep()`, `Thread.sleep()`, or a `while` waiting on hardware? This triggers the "Stuck in loop()" watchdog at worst, and makes driving feel broken at best.
- Is `telemetry.update()` called once per iteration rather than once per `addData`?
- Were gamepad bindings changed? Drivers have muscle memory, and an unannounced remapping costs matches. If the change is intentional, it should be called out so the drivers can practice it.
- Does a new binding conflict with an existing one on the same gamepad?
- Is a toggle implemented with edge detection (comparing against the previous button state), or does it flip on every loop iteration the button is held?
- For a held control, what happens on release? Confirm the intended behavior — stop, hold, or continue — matches what the code does.

## Autonomous

- Does every wait have a timeout? A loop on `follower.isBusy()`, an encoder target, or a sensor condition can fail to terminate, and the robot stops for the rest of the match with no indication why.
- Does every long loop check `opModeIsActive()` so it exits on stop?
- Is `follower.update()` called inside any loop waiting on the follower? Without it the follower never progresses and `isBusy()` stays true forever.
- Is there telemetry for the current state, every loop? This is what makes a failed autonomous diagnosable afterwards.
- Did the starting pose change, and does it match where the robot is physically placed? Every subsequent pose inherits this error.
- Is the coordinate convention and heading unit consistent with the rest of the repository's paths?
- Does a new path cross a part of the field where it could collide with a field element or an alliance partner?

## Mechanisms

- Is the motor controlled by power or velocity, and did the change respect that?
- What happens at the limits of travel? Is there a stop, a soft limit, or nothing?
- Can the mechanism stall against a hard stop under the new code? A stalled motor draws heavily and can brown out the hub, which presents as unrelated failures elsewhere.
- For an intake or flywheel, is there a path where it stays energized unintentionally?
- Did a tuning constant change, and is there a reason recorded for the new value?

## Safety at stop

Motors hold their last commanded power when an OpMode ends. Nothing zeroes them automatically.

- Are motor powers zeroed after the main loop in a `LinearOpMode`, or in `stop()` for an iterative one?
- A flywheel specifically: it stores enough energy to keep spinning well after power is cut. Anyone reaching toward the robot at the end of a match is at risk.
- Is anything that can fall left on `FLOAT` when the OpMode ends?

## Pedro Pathing changes

- Does the constant being changed exist in the Pedro version this project depends on? The names differ almost completely between 1.x, 2.x and 3.x — the `pedro-pathing-tuning` skill has the cross-version map.
- Was more than one tuning value changed at once? If so, the next test cannot attribute the result, and a regression cannot be bisected.
- Is a zero-power-acceleration value negative (1.x/2.x) or positive (3.x `naturalForwardDeceleration`)? The sign convention changed between generations.
- Did path-end tolerances get tighter? Too tight and the follower never reports completion.
- Does a changed localizer constant trace to an actual measurement?

## Build and dependency changes

- Did the SDK version change? The Robot Controller and Driver Station apps must match, so this affects every device, not just the build.
- Did a dependency version change? Check the artifact name is valid for that version — Pedro's artifact is `pedro` for 1.x, `ftc` for 2.x, `revhub` for 3.x, so a mismatched pair fails to resolve.
- Was a `repositories` block edited? Removing one breaks resolution for everything that came from it.
- Does the change require a newer Android Studio than the team has installed? SDK v12.0 needs Narwhal 3 Feature Drop or later.

## Things that are not findings

Say nothing about these unless the author asked, or unless they actually affect behavior:

- Variable and method naming, unless a name is actively misleading about units or direction.
- Formatting, import order, brace style.
- Comments that are missing from code whose behavior is clear.
- Absence of tests. FTC code is tested on a robot; there is no unit test culture to appeal to here.
- Refactoring opportunities in code the diff did not touch.
- A pattern that is unconventional but works and is consistent with the rest of the repository.

Padding a review with these buries the findings that matter, and trains the author to skim.

## Before a competition

A tighter pass when a change is going on the robot before an event. The question is not "is this good code" but "could this lose us a match":

- Does anything in the change have a path where the robot does not move at all? Missing device, uncaught exception in init, a wait with no timeout.
- Could anything leave a mechanism energized at the end of a match?
- Did gamepad bindings change without the drivers knowing?
- Is autonomous still able to complete if one step fails?
- Has this been run on the actual robot, or only built? Say which, explicitly.
- Is the Pedro tuning the same as what was tested, or was something adjusted after the last successful run?

The last one catches a specific and common failure: a tuning value changed between the last good practice run and the event, with no test in between.
