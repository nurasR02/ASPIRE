# FTC error signatures and what they actually mean

## Contents

- [Runtime failures on the robot](#runtime-failures-on-the-robot)
- [The OpMode does not appear on the Driver Station](#the-opmode-does-not-appear-on-the-driver-station)
- [Build and Gradle failures](#build-and-gradle-failures)
- [Connection and pairing failures](#connection-and-pairing-failures)
- [Behavior with no error message](#behavior-with-no-error-message)
- [Reading a stack trace from the Robot Controller](#reading-a-stack-trace-from-the-robot-controller)

## Runtime failures on the robot

### `Unable to find a hardware device with name "..."`

The single most common FTC runtime error. The name in `hardwareMap.get(...)` does not match a name in the active configuration file on the Robot Controller phone or Control Hub.

Causes, in rough order of frequency:

- **The wrong configuration is active.** The config exists but is not selected. Check the Driver Station's active configuration name.
- **A spelling or case mismatch.** `hardwareMap` lookups are case-sensitive. `frontLeft` and `frontleft` are different devices.
- **A whitespace difference.** A trailing space in the configuration name is invisible in the UI and breaks the match exactly.
- **The device is configured under a different type.** A motor configured as a continuous-rotation servo will not be found by `hardwareMap.get(DcMotor.class, ...)`. The name matches, the type does not.
- **The device was renamed in the config but not in the code**, or vice versa.

Worth telling a student directly: this error never means the hardware is broken or unplugged. It is purely a name lookup, resolved before anything is energized. A disconnected motor produces a different symptom entirely — it is found successfully and simply does not move.

### `NullPointerException` in `init()` or on the first loop

Usually a device that was declared but never assigned from `hardwareMap` — the field is still null when something calls a method on it. Check that every declared hardware field has a corresponding `hardwareMap.get(...)` in `init()` or `runOpMode()` before the first use.

Also common: assigning inside a conditional that did not run, or inside `start()` while something in `init_loop()` already uses it.

### `OpModeManagerImpl ... Error during Thread.run` / the OpMode stops immediately

An uncaught exception. The real cause is in the stack trace below this line, not in this line. See [reading a stack trace](#reading-a-stack-trace-from-the-robot-controller).

### `Stuck in stop()` / `Stuck in loop()` / the Robot Controller restarts the OpMode

The SDK watchdog enforces that `loop()` returns and that `stop()` completes promptly. Something is blocking.

Causes:

- A `sleep()` or `Thread.sleep()` in a `loop()` of an iterative OpMode.
- A `while` loop waiting for a condition that depends on hardware, without an escape.
- A `while` loop in a `LinearOpMode` that does not also check `opModeIsActive()` or `isStopRequested()`.

This is the error behind most "my TeleOp freezes when I run the arm sequence" reports. `references/opmode-patterns.md` covers the non-blocking alternative.

### The flywheel or intake keeps running after the OpMode stops

Not an error message, but a safety issue worth catching in code review. Motors hold their last commanded power when an OpMode ends unless something sets them to zero. For a `LinearOpMode`, set powers to zero after the main loop exits; for an iterative `OpMode`, do it in `stop()`.

### `Expansion Hub ... not responding` / `Lynx module ... failed to respond`

A communications failure with a hub, not a code problem. Check the RS-485 cable between hubs, the XT30 power connection, and whether the hub's address matches the configuration. A hub that browns out under load produces this intermittently, which points at battery or a motor stalling.

## The OpMode does not appear on the Driver Station

Nearly always one of these, and all are checkable without deploying again:

- **No `@TeleOp` or `@Autonomous` annotation**, or it is commented out.
- **`@Disabled` is present.** The quickstart's sample OpModes ship with it; a copied sample keeps it.
- **The class is not public**, or is nested inside another class.
- **The class does not extend `OpMode` or `LinearOpMode`.**
- **The app did not actually rebuild or install.** The Driver Station lists what is on the Robot Controller, not what is in Android Studio. Confirm the install succeeded.
- **A compile error in any file in `TeamCode`.** The whole module fails to build, so no new OpMode appears — including ones that are themselves fine. Check the build output rather than the new file.

The last one causes real confusion: a student adds a correct OpMode, it does not appear, and they rewrite the correct file while an unrelated broken file is the actual cause.

## Build and Gradle failures

### `Unsupported class file major version` / Java toolchain errors

A JDK mismatch between what Gradle is using and what the project expects. Check the Gradle JDK setting in Android Studio rather than the system `java -version`, since Android Studio ships and uses its own.

### `Could not find com.pedropathing:...` or `Could not resolve` a dependency

- **A missing repository.** Pedro Pathing and Panels are not on Maven Central alone; the project needs the repositories declared in `build.dependencies.gradle` or the root `build.gradle`. A `repositories` block that was edited or lost breaks resolution.
- **A wrong artifact name for the version.** Pedro's artifact changed across generations: `pedro` for 1.x, `ftc` for 2.x, `revhub` for 3.x. Requesting `com.pedropathing:ftc:3.0.2` fails because that combination does not exist.
- **Offline mode.** Gradle's offline setting fails every uncached dependency. Easy to leave on after working without internet.

### `Duplicate class` errors

Two copies of a library, usually from both a direct dependency and a transitive one, or a leftover `.jar` in `libs/` duplicating a Gradle dependency.

### Gradle sync succeeds but the build fails on `:TeamCode:compileDebugJavaWithJavac`

An ordinary Java compile error. The message names the file and line. Common ones in FTC code:

- Using `DcMotor` where `DcMotorEx` is needed — `setVelocity` and `getVelocity` are only on `DcMotorEx`.
- Importing the wrong `Direction` — `DcMotorSimple.Direction` for motors, `Servo.Direction` for servos.
- Mixing `com.qualcomm.robotcore.util.ElapsedTime` with `java.util.Timer`.
- A Pedro API call from a different generation than the declared dependency.

### Build commands

From the project root:

```
./gradlew :TeamCode:assembleDebug          # macOS / Linux
gradlew.bat :TeamCode:assembleDebug        # Windows
```

Add `--stacktrace` for a Gradle-level failure, or `--info` when the failure is in configuration rather than compilation. Report what the build actually printed rather than what it was expected to print.

## Connection and pairing failures

### The Driver Station says the Robot Controller is an incompatible version

The RC app and DS app must come from the same SDK release. Updating one and not the other is the usual cause, often when one device updated from the Play Store and the other was installed from a build.

### Android Studio cannot see the Control Hub or phone

- The USB cable is charge-only rather than data.
- USB debugging is not enabled, or the authorization prompt was dismissed.
- For wireless connection to a Control Hub, the computer is not on the hub's Wi-Fi network.

## Behavior with no error message

These produce no diagnostic at all, which is what makes them expensive. They belong in code review as much as debugging.

| Symptom | Likely cause |
|---|---|
| One drive motor runs backwards | Motor direction not set, or set on the wrong motor. Mecanum drives need the left or right side reversed depending on mounting. |
| Robot drives diagonally when commanded straight | One motor's direction wrong, or the mecanum roller orientation does not match the mixing math. |
| Robot strafes when commanded to rotate | Mixing signs wrong on one pair. |
| Field-centric drive correct at start, wrong after turning | IMU heading sign, or the rotation applied to the joystick vector. |
| Field-centric drive offset by a constant angle | IMU not reset at the expected orientation, or `RevHubOrientationOnRobot` does not match the physical mounting. |
| Mechanism moves in the wrong direction | Motor direction, or a sign in the command. |
| Mechanism runs at the wrong speed | Confusion between `setPower` (fraction of full power, −1 to 1) and `setVelocity` (ticks per second, requires `DcMotorEx`). Passing 0.5 to `setVelocity` requests half a tick per second, which looks like a dead motor. |
| Motor stalls instead of holding position | `RUN_TO_POSITION` without a tolerance, or a target it cannot physically reach. |
| Encoder reads zero | Encoder cable in the wrong port, or `STOP_AND_RESET_ENCODER` called every loop. |
| Everything works slowly and telemetry lags | `telemetry.update()` called many times per loop, or a `telemetry.addData` per item in a long collection. |
| Behavior differs between practice and competition | Battery voltage. Velocity and deceleration both scale with it. |

That `setPower` versus `setVelocity` row accounts for a surprising share of "the motor is dead" reports, and it is worth checking which mode a mechanism uses before changing any speed value.

## Reading a stack trace from the Robot Controller

The useful line is the topmost one naming a class in `org.firstinspires.ftc.teamcode` — that is team code, and the frames above it are SDK internals that were called correctly. Read the exception type and message first, then that line, then work outward only if needed.

Full traces are in the Robot Controller log, reachable from the RC app's menu or via `adb logcat`. The Driver Station toast truncates the message, so a student reporting only the toast text often has not seen the actual cause. Ask for the log when the toast is not conclusive.
