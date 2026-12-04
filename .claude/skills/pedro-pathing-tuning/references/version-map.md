# Identifying the Pedro Pathing version, and translating names across generations

Verified against the Pedro-Pathing/PedroPathing repository at tags `v1.0.9`, `v2.1.2`, and `v3.0.2` (current release as of December 2026).

## Contents

- [Why this matters](#why-this-matters)
- [How to tell the version from the repository](#how-to-tell-the-version-from-the-repository)
- [Follower / algorithm parameters across generations](#follower--algorithm-parameters-across-generations)
- [Two-wheel localizer config across generations](#two-wheel-localizer-config-across-generations)
- [What changed conceptually in 3.x](#what-changed-conceptually-in-3x)
- [Full 3.x Foresight parameter list](#full-3x-foresight-parameter-list)

## Why this matters

The three generations are not variations on a theme. In 1.x the tunables are public static fields you edit in place. In 2.x they are builder methods returning `FollowerConstants`. In 3.x there is no `FollowerConstants` class at all — configuration goes through `ConfigVar` wrappers, and the follower algorithm was replaced, so several 1.x/2.x concepts (`centripetalScaling`, `drivePIDFCoefficients`, `mass`) have no 3.x equivalent.

Most tutorials, videos, and forum answers online describe 1.x or 2.x. Teams upgrading to 3.x find that every piece of advice they can search for refers to constants their code does not have. Expect this confusion and address it directly rather than working around it.

## How to tell the version from the repository

The dependency line is the most reliable signal. Look in `build.dependencies.gradle` (the usual location in an FTC quickstart) or `TeamCode/build.gradle`:

| Dependency line | Version |
|---|---|
| `implementation 'com.pedropathing:pedro:1.x.x'` | 1.x |
| `implementation 'com.pedropathing:ftc:2.x.x'` | 2.x |
| `implementation 'com.pedropathing:revhub:3.x.x'` | 3.x |

The artifact name is what changed: `pedro` → `ftc` → `revhub`. A project may also pull `com.pedropathing:core` (2.x and 3.x both have it) and `com.pedropathing:telemetry`, plus `com.bylazar:fullpanels` for the Panels dashboard. The `core` artifact alone does not distinguish 2.x from 3.x — look for `ftc` versus `revhub`.

Cross-check against imports if the Gradle file is ambiguous:

| Import seen in code | Version |
|---|---|
| `com.pedropathing.localization.constants.TwoWheelConstants` | 1.x |
| `com.pedropathing.ftc.localization.constants.TwoWheelConstants` | 2.x |
| `com.pedropathing.revhub.localizers.TwoWheelConfig` | 3.x |
| `com.pedropathing.util.CustomPIDFCoefficients` | 1.x |
| `com.pedropathing.algorithm.ForesightConfig` | 3.x |
| `com.pedropathing.config.ConfigVar` | 3.x |

A `Configuration`/`ConfigVar` based config class, or any mention of `Foresight`, means 3.x with no further checking needed.

## Follower / algorithm parameters across generations

Rows marked "—" have no direct equivalent; do not substitute a similar-sounding name.

| Concept | 1.x (static field on `FollowerConstants`) | 2.x (builder method) | 3.x (`ForesightConfig` ConfigVar) |
|---|---|---|---|
| Translational correction | `translationalPIDFCoefficients` | `.translationalPIDFCoefficients()` | `forwardTranslational` and `strafeTranslational` (split by axis) |
| Heading correction | `headingPIDFCoefficients` | `.headingPIDFCoefficients()` | `headingFeedback` |
| Heading static feedforward | `headingPIDFFeedForward` | — (inside coefficients) | `headingStaticFF` |
| Drive/velocity control | `drivePIDFCoefficients` | `.drivePIDFCoefficients()` | `brake` and `coast` (two controllers) |
| Forward decel measurement | `forwardZeroPowerAcceleration` | `.forwardZeroPowerAcceleration()` | `naturalForwardDeceleration` |
| Lateral decel measurement | `lateralZeroPowerAcceleration` | `.lateralZeroPowerAcceleration()` | `naturalStrafeDeceleration` |
| Max forward velocity | `xMovement` | — | `maxAchievableForwardVelocity` |
| Max strafe velocity | `yMovement` | — | `maxAchievableStrafeVelocity` |
| Centripetal correction | `centripetalScaling` | `.centripetalScaling()` | — (replaced by brake-displacement model) |
| Robot mass | `mass` | `.mass()` | — |
| Braking model | `zeroPowerAccelerationMultiplier` | `PathConstraints.brakingStrength` (plus `.predictiveBrakingCoefficients()` on `FollowerConstants`) | `linearBrakeCoefficients`, `quadraticBrakeCoefficients`, `headingBrakeCoefficients`, `brakeAggression` |
| Secondary (close-range) PIDs | `useSecondaryTranslationalPID`, `secondary*PIDFCoefficients`, `*PIDFSwitch` | `.useSecondaryTranslationalPIDF()`, `.secondary*PIDFCoefficients()`, `.*PIDFSwitch()` | — (piecewise controllers instead; see `PiecewiseController`) |
| Hold-point scaling | `holdPointTranslationalScaling`, `holdPointHeadingScaling` | `.holdPointTranslationalScaling()`, `.holdPointHeadingScaling()` | `holdPointTranslationalScaling`, `holdPointHeadingScaling` (same names) |
| Path-end tolerances | `pathEndTranslationalConstraint`, `pathEndHeadingConstraint`, `pathEndVelocityConstraint`, `pathEndTValueConstraint`, `pathEndTimeoutConstraint` | same as builder methods | `translationalConstraint`, `headingConstraint`, `velocityConstraint`, `parametricTConstraint`, `timeoutConstraint` |

Note the renamed tolerances in 3.x: the `pathEnd` prefix is gone. A team upgrading will find their `pathEndTranslationalConstraint` tweak silently absent.

## Two-wheel localizer config across generations

ASPIRE runs two-wheel odometry plus IMU, so this is the relevant table.

| Concept | 1.x `TwoWheelConstants` | 2.x `TwoWheelConstants` | 3.x `TwoWheelConfig` |
|---|---|---|---|
| Forward pod scale | `forwardTicksToInches` | `.forwardTicksToInches()` | `forwardTicksToInches` |
| Strafe pod scale | `strafeTicksToInches` | `.strafeTicksToInches()` | `strafeTicksToInches` |
| Forward pod offset | `forwardY` | `.forwardPodY()` | `xPodOffset` |
| Strafe pod offset | `strafeX` | `.strafePodX()` | `yPodOffset` |
| Forward pod device name | `forwardEncoder_HardwareMapName` | (set via constants) | `xPodName` |
| Strafe pod device name | `strafeEncoder_HardwareMapName` | (set via constants) | `yPodName` |
| Forward pod direction | `forwardEncoderDirection` | `.forwardEncoderDirection()` | `xPodDirection` |
| Strafe pod direction | `strafeEncoderDirection` | `.strafeEncoderDirection()` | `yPodDirection` |
| IMU device name | `IMU_HardwareMapName` | (via `customIMU`) | `imuName` |
| IMU orientation | `IMU_Orientation` | `.customIMU()` | `imu` (a `CustomIMU`) |

**The 3.x `xPod` / `yPod` naming is the single most dangerous trap in this table, so it is worth knowing where the mapping comes from rather than trusting a table.** In 1.x/2.x the names describe the pod's *function*: the "forward" pod measures forward travel. In 3.x they describe an axis, and which axis means which pod is fixed by `TwoWheelLocalizer.update()`:

```java
double deltaX = forwardTicksToInches * xPodEncoder.getDeltaPosition() - xPodOffset * deltaRadians;
double deltaY = strafeTicksToInches * yPodEncoder.getDeltaPosition() - yPodOffset * deltaRadians;
```

So, unambiguously, in Pedro 3.x:

- **`xPod` is the forward pod** — its ticks are scaled by `forwardTicksToInches`, and `xPodOffset` is its offset.
- **`yPod` is the strafe pod** — its ticks are scaled by `strafeTicksToInches`, and `yPodOffset` is its offset.

A config that sets `xPodName` to a device called something like `"strafeEncoder"` is therefore suspect: either the device names are misleading, or the two pods are genuinely crossed. Crossed pods produce no scale symptom at all when `forwardTicksToInches` and `strafeTicksToInches` happen to be equal (common, since both pods are usually the same hardware), so this can hide for a long time. Flag it for a push test rather than swapping names blind — never guess a value that changes how the robot moves.

All ten 3.x `TwoWheelConfig` fields are `ConfigVar.required()` — none has a default, so a missing one fails at configuration time rather than driving badly. If a team reports a configuration validation error rather than bad motion, a missing required field is the first thing to check.

One more 2.x trap worth knowing, since it produces the same "I searched and the constant isn't there" complaint: in 2.x the braking-strength knob is a **positional argument** to `PathConstraints`, not a named setter. The four-argument constructor is `PathConstraints(tValueConstraint, timeoutConstraint, brakingStrength, brakingStart)`, so a team's `new PathConstraints(0.99, 100, 1, 1)` has `brakingStrength` sitting there as the bare third `1`. Searching the repository for the word finds nothing, which is why people conclude it does not exist.

## What changed conceptually in 3.x

Useful to know so you can explain why their old advice does not apply:

- **The follower became predictive.** Foresight projects the robot's pose forward by a modeled braking displacement and steers against the *projected* error rather than the current one. This is why the braking coefficients matter so much in 3.x: they are not just a stopping behavior, they feed the whole correction loop.
- **Translational correction split by axis.** `forwardTranslational` and `strafeTranslational` are separate controllers, because a mecanum robot does not accelerate equally in both directions. One shared translational PIDF, as in 1.x/2.x, had to compromise.
- **Deceleration is a measured physical property, used directly.** `naturalForwardDeceleration` and `naturalStrafeDeceleration` are required with no default, and they are consumed by the coast planner. A wrong value here produces consistent overshoot or early stopping that no gain change corrects cleanly.
- **Controllers are objects, not coefficient structs.** `headingFeedback`, `brake`, `coast` and the translational pair are `Controller` instances (`PIDController`, `PiecewiseController`, `Controller.staticFeedforward(...)`). This is what replaced the secondary-PID switching of earlier versions: a `PiecewiseController` can change behavior by error magnitude directly.
- **Constraints default to "off" via infinity.** `ForesightConfig.Constraint.NONE` is `Double.POSITIVE_INFINITY`. `maxVelocityConstraint`, `maxAccelerationConstraint`, `maxDecelerationConstraint`, `maxPathSpeed` and `maxDecelerationScale` all default to it. A team who expected a default speed cap will find there is none.

## Full 3.x Foresight parameter list

With defaults, from `core/src/main/java/com/pedropathing/algorithm/ForesightConfig.java` at v3.0.2. "required" means no default — configuration fails if unset.

**Controllers**

| Parameter | Default |
|---|---|
| `headingFeedback` | required |
| `headingStaticFF` | `Controller.staticFeedforward(0)` |
| `forwardTranslational` | required |
| `strafeTranslational` | required |
| `brake` | required |
| `coast` | required |

**Robot physical properties**

| Parameter | Default |
|---|---|
| `maxAchievableForwardVelocity` | required |
| `maxAchievableStrafeVelocity` | required |
| `naturalForwardDeceleration` | required |
| `naturalStrafeDeceleration` | required |
| `linearBrakeCoefficients` | required |
| `quadraticBrakeCoefficients` | required |
| `headingBrakeCoefficients` | required |

**Behavior and limits**

| Parameter | Default |
|---|---|
| `holdPointTranslationalScaling` | 0.45 |
| `holdPointHeadingScaling` | 0.35 |
| `maxBrakingPower` | 0.2 |
| `brakeAggression` | 1.0 |
| `coastDownToVelocity` | 0.0 |
| `brakeAtEnd` | true |
| `pathSkip` | true |
| `cosineScale` | false |
| `headingDriveRatio` | 0.5 |
| `minCorrectionDistance` | 1e-3 |
| `maxAccelerationConstraint` | `Constraint.NONE` |
| `maxVelocityConstraint` | `Constraint.NONE` |
| `maxDecelerationConstraint` | `Constraint.NONE` |
| `maxPathSpeed` | `Constraint.NONE` |
| `maxDecelerationScale` | `Constraint.NONE` |

**Tolerances**

| Parameter | Default |
|---|---|
| `headingDeviationTolerance` | `Math.toRadians(11.25)` |
| `translationalDeviationTolerance` | 2.5 |
| `parametricTConstraint` | 0.025 |
| `headingConstraint` | 0.007 |
| `translationalConstraint` | 0.1 |
| `velocityConstraint` | 0.1 |
| `timeoutConstraint` | 100.0 |

Headings are radians throughout. `headingConstraint` of 0.007 rad is about 0.4°, which is tight — a team reporting "the follower never finishes" with a default-ish config should check whether their heading can actually settle that close given IMU noise.
