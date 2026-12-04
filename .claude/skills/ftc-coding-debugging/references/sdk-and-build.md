# SDK versions, dependencies, and where they are declared

Current as of December 2026. Verify against the repository rather than trusting this file — a project pinned to an older version is normal and not a problem to fix unprompted.

## The current season

- **Game:** BIOBUZZ presented by RTX, the 2026–2027 FTC game, part of the *FIRST* CANOPY season. Kickoff was September 2026.
- **FTC SDK:** v12.0, released 12 September 2026, is the official release for the 2026–2027 season.
- **Android Studio:** v12.0 requires Narwhal 3 Feature Drop or later to build.

The previous season was DECODE with SDK v11.x. A project still on v11 will build and run, but is not competition-legal for BIOBUZZ events without updating, since the RC and DS apps must match the season's required version. Check event rules rather than assuming.

## Where versions are declared

| What | File | Looks like |
|---|---|---|
| SDK version | `build.dependencies.gradle` | `implementation 'org.firstinspires.ftc:RobotCore:12.0.0'` |
| SDK version (alternative) | root `build.gradle` or `FtcRobotController/build.gradle` | a `ftcVersion` or similar property |
| Pedro Pathing | `build.dependencies.gradle` | `implementation 'com.pedropathing:revhub:3.0.2'` |
| Panels dashboard | `build.dependencies.gradle` | `implementation 'com.bylazar:fullpanels:1.0.6'` |
| Repositories | `build.dependencies.gradle` or root `build.gradle` | a `repositories { ... }` block |
| Gradle wrapper | `gradle/wrapper/gradle-wrapper.properties` | `distributionUrl=...gradle-X.Y-bin.zip` |

`build.dependencies.gradle` is the FTC-specific file most teams edit; it is applied from `TeamCode/build.gradle`. A dependency added to the wrong one of these files will sometimes resolve and sometimes not, depending on module, which produces confusing partial failures.

## Pedro Pathing artifact names by generation

The artifact name is the reliable version signal, because it changed:

| Generation | Artifact | Config style |
|---|---|---|
| 1.x | `com.pedropathing:pedro` | static fields on `FollowerConstants` |
| 2.x | `com.pedropathing:ftc` (+ `core`) | builder chains |
| 3.x | `com.pedropathing:revhub` (+ `core`) | `ConfigVar` / `Configuration` |

3.0.2 is the current Pedro release. If a task touches Pedro constants or localizers, the `pedro-pathing-tuning` skill has the full cross-version parameter map — the names differ almost completely between generations, so confirm the version before naming a constant.

## Common SDK API points worth getting right

- **`DcMotor` vs `DcMotorEx`.** `setVelocity`, `getVelocity`, `setPIDFCoefficients` and `setTargetPositionTolerance` exist only on `DcMotorEx`. Declare mechanisms that use velocity control as `DcMotorEx` from the start.
- **`setPower` units are −1.0 to 1.0.** A fraction of available power, affected by battery voltage.
- **`setVelocity` units are encoder ticks per second** by default, or an angular unit if one is passed. These are not interchangeable with power values — this is the single most common unit error in mechanism code.
- **`DcMotorSimple.Direction`** for motors (`FORWARD` / `REVERSE`); `Servo.Direction` for servos. Different enums, similar names.
- **`ZeroPowerBehavior`** is `BRAKE` or `FLOAT`. A lift or arm that drifts down when released wants `BRAKE`; a drivetrain intended to coast wants `FLOAT`.
- **IMU.** The modern `IMU` interface with `RevHubOrientationOnRobot` replaced `BNO055IMU`. Orientation is given as a logo-facing direction plus a USB-facing direction, and both must match the physical mounting of the hub. A wrong orientation produces heading that is rotated, mirrored, or on the wrong axis entirely.
- **`ElapsedTime`** from `com.qualcomm.robotcore.util` is the timer to use. It does not block, which is what makes it suitable inside a loop.

## Build commands

```
./gradlew :TeamCode:assembleDebug          # macOS / Linux
gradlew.bat :TeamCode:assembleDebug        # Windows
```

Useful flags: `--stacktrace` for Gradle-level failures, `--info` for configuration-phase problems, `--offline` only deliberately. A first build after changing dependencies downloads a lot and is slow; that is not a hang.

Report what the build printed. "It should compile" and "it compiled" are different claims, and only one of them is evidence.
