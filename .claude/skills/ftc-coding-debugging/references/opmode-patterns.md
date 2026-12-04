# OpMode structure, timing, and the patterns that avoid known failures

## Contents

- [Keeping a TeleOp loop responsive](#keeping-a-teleop-loop-responsive)
- [Timed sequences without blocking](#timed-sequences-without-blocking)
- [Stop handling](#stop-handling)
- [What happens when a control is released](#what-happens-when-a-control-is-released)
- [Field-centric drive and its sign conventions](#field-centric-drive-and-its-sign-conventions)
- [Autonomous sequences](#autonomous-sequences)
- [Telemetry that is actually useful](#telemetry-that-is-actually-useful)

## Keeping a TeleOp loop responsive

The loop must return quickly, every iteration. Everything the driver can control is read once per iteration, so a loop that takes 300 ms makes every control feel broken, not just the one doing the waiting.

This rules out, inside the loop:

- `sleep()` or `Thread.sleep()`
- `while` loops waiting on a sensor or encoder target
- anything that blocks until a mechanism finishes

The SDK enforces this: a blocking `loop()` triggers the "Stuck in loop()" watchdog and the OpMode is killed. But even a 200 ms block that stays under the watchdog limit makes driving unpleasant, and drivers describe it as lag or dropped inputs rather than as a code problem, which sends debugging in the wrong direction.

The pattern that works is to let the loop run freely and track progress in state that persists between iterations.

## Timed sequences without blocking

A mechanism action with steps — spin up, then feed, then stop — is a state machine plus a timer, checked once per loop.

```java
private enum ShotState { IDLE, SPINNING_UP, FEEDING, RECOVERING }
private ShotState shotState = ShotState.IDLE;
private final ElapsedTime shotTimer = new ElapsedTime();

// in the loop, once per iteration:
switch (shotState) {
    case IDLE:
        if (gamepad1.right_bumper) {
            flywheel.setVelocity(targetVelocity);
            shotTimer.reset();
            shotState = ShotState.SPINNING_UP;
        }
        break;

    case SPINNING_UP:
        // whichever comes first: up to speed, or we give up waiting
        if (flywheel.getVelocity() >= targetVelocity * 0.95) {
            feeder.setPower(FEED_POWER);
            shotTimer.reset();
            shotState = ShotState.FEEDING;
        } else if (shotTimer.seconds() > SPINUP_TIMEOUT) {
            shotState = ShotState.RECOVERING;   // never got there; bail out
        }
        break;

    case FEEDING:
        if (shotTimer.seconds() > FEED_DURATION) {
            feeder.setPower(0);
            shotState = ShotState.RECOVERING;
        }
        break;

    case RECOVERING:
        flywheel.setVelocity(0);
        shotState = ShotState.IDLE;
        break;
}
```

Each iteration does a comparison and returns. Driving stays responsive throughout, because nothing in here waits.

Two details that matter more than they look:

**Every wait needs an escape.** `SPINNING_UP` has a timeout, so a flywheel that never reaches speed — jammed, browning out, miswired — does not leave the OpMode stuck in that state for the rest of the match. A state machine without timeouts fails silently and permanently.

**Reset the timer on transition, not on read.** Resetting when entering a state means `shotTimer.seconds()` measures time in that state, which is what the condition wants.

## Stop handling

For a `LinearOpMode`, every loop that could run long checks for stop:

```java
while (opModeIsActive() && !finished) {
    // ...
}
```

`opModeIsActive()` is false once stop is requested, so this exits promptly. `isStopRequested()` is the one to use before `start()` — during a long init, where `opModeIsActive()` is still false for a different reason.

Then leave the robot safe. Motors hold their last commanded power when an OpMode ends; nothing zeroes them automatically.

```java
// after the main loop in a LinearOpMode
flywheel.setVelocity(0);
intake.setPower(0);
wrist.setPower(0);
```

For an iterative `OpMode`, the same belongs in `stop()`. This matters most for a flywheel, which stores enough energy to keep spinning well past the end of the match — and for anything that can fall, where `ZeroPowerBehavior.BRAKE` is the difference between holding position and dropping.

## What happens when a control is released

Worth deciding deliberately for each mechanism, because the right answer differs:

- **Intake:** usually stop. `intake.setPower(gamepad1.left_trigger)` gets this for free.
- **Flywheel:** usually keep running. Spin-up is slow, so toggling it off between shots wastes time. A toggle on a button press, not a held button.
- **Wrist or arm:** usually hold position, which means `BRAKE` and possibly a holding power, not zero. A wrist set to zero power will fall under its own weight.

A mechanism that should hold but is set to zero on release looks like a mechanical weakness and gets investigated as one. Decide this explicitly rather than inheriting whatever the last copy-paste did.

For a toggle, track the previous button state so one press is one action:

```java
boolean pressed = gamepad1.a;
if (pressed && !aWasPressed) {
    flywheelOn = !flywheelOn;
}
aWasPressed = pressed;
```

Without the edge detection the toggle flips on every loop iteration the button is held, which at ~50 Hz means the final state is effectively random.

## Field-centric drive and its sign conventions

Sign errors concentrate here, so the useful thing is to know what each piece should produce independently.

The transform rotates the driver's stick vector by the negative of the robot's heading, so that "forward on the stick" means "away from the driver" regardless of which way the robot faces:

```java
double y = -gamepad1.left_stick_y;   // stick y is inverted in the SDK
double x = gamepad1.left_stick_x;
double rx = gamepad1.right_stick_x;

double heading = imu.getRobotYawPitchRollAngles().getYaw(AngleUnit.RADIANS);

double rotX = x * Math.cos(-heading) - y * Math.sin(-heading);
double rotY = x * Math.sin(-heading) + y * Math.cos(-heading);
```

Three things to verify separately when it misbehaves, rather than flipping signs until it works:

1. **`-gamepad1.left_stick_y`.** The SDK reports stick y negative when pushed forward. The negation makes forward positive. Missing it inverts forward and back.
2. **Heading increases counter-clockwise.** Print it and turn the robot left; the value should rise. If it falls, the IMU orientation configuration does not match the physical mounting — fix `RevHubOrientationOnRobot`, not the math.
3. **The transformed vector stays field-fixed.** Print `rotX` and `rotY` while holding the stick in one direction and rotating the robot by hand. They should stay roughly constant. If they rotate with the robot, the transform's sign is wrong.

Each check isolates one cause. Flipping a sign at random can produce correct behavior in one quadrant and wrong behavior in the other three, which is a harder bug than the one it replaced.

Also: the IMU yaw is relative to wherever it was last reset. If field-centric drive is offset by a constant angle, the reset happened at the wrong orientation — the transform is fine.

## Autonomous sequences

Every step needs a way to end that does not depend on success. A path that cannot complete, a mechanism that does not reach its target, a sensor that never reads the expected value — without a timeout each of these ends the autonomous period early, and on the field it looks like the robot simply stopped.

```java
ElapsedTime stepTimer = new ElapsedTime();
while (opModeIsActive() && follower.isBusy() && stepTimer.seconds() < STEP_TIMEOUT) {
    follower.update();
    telemetry.addData("state", currentState);
    telemetry.addData("pose", follower.getPose());
    telemetry.update();
}
```

`follower.update()` inside the loop is required — the follower only acts when updated, and a loop that waits on `isBusy()` without calling `update()` waits forever.

Telemetry for the current state, every loop, is what makes a failed autonomous diagnosable. Without it, a robot that stopped mid-sequence gives you nothing except where it happened to be standing. With it, you know which step it was in when it gave up, which is usually enough.

## Telemetry that is actually useful

Call `telemetry.update()` **once** per loop iteration, at the end. Calling it per `addData` multiplies the transmission cost and shows up as lag in everything.

Prefer values that let you distinguish causes over values that confirm things are fine:

- The state machine's current state, by name.
- The value you are uncertain about — the raw heading, the velocity being compared against a target, the encoder count.
- Target alongside actual, so the error is visible without arithmetic.

`telemetry.addData("heading", heading)` during a sign problem settles the question in one deploy. `telemetry.addData("status", "running")` does not.
