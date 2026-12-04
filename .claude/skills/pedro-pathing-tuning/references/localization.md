# Verifying two-wheel odometry before tuning anything

## Contents

- [The principle](#the-principle)
- [What two-wheel odometry actually measures](#what-two-wheel-odometry-actually-measures)
- [The three isolating tests](#the-three-isolating-tests)
- [Symptom table](#symptom-table)
- [Computing the correction](#computing-the-correction)
- [Things that look like tuning problems but are not](#things-that-look-like-tuning-problems-but-are-not)

## The principle

Localization errors and follower errors produce the same visible symptoms. A robot that overshoots may have a weak brake model, or it may have a pod scale that under-reports distance so it believes it has further to go. From the driver's seat these look identical.

The difference is that localization can be tested without the follower running at all. Push the robot by hand, or drive it in a straight line under manual control, and compare what the telemetry reports against a tape measure. That measurement is ground truth, it takes two minutes, and it removes an entire category of cause. Do it first, every time, before adjusting any gain.

Each of the three tests below is designed to be sensitive to exactly one class of parameter and insensitive to the others. That isolation is the whole point — a test that could fail for three different reasons tells you almost nothing.

## What two-wheel odometry actually measures

Two dead-wheel pods plus an IMU. The pods are unpowered encoder wheels that roll freely, so they measure ground travel rather than wheel rotation, which is what makes them immune to drive wheel slip.

- One pod is oriented to measure **forward** travel, the other to measure **sideways** travel.
- **Heading comes entirely from the IMU**, not from the pods. This is the key difference from three-wheel odometry, where heading is derived from the difference between two parallel pods.

Two consequences follow, and they matter for reading symptoms:

1. **A heading error is an IMU problem, not a pod problem.** If the reported heading is wrong after turning, look at IMU orientation configuration (`RevHubOrientationOnRobot` logo and USB facing directions) or IMU mounting, not at pod scales. No pod parameter affects reported heading in a two-wheel setup.

2. **Pod offsets exist because the pods are not at the center of rotation.** When the robot rotates, a pod displaced from the center of rotation travels along an arc and registers ticks, even though the robot's center did not translate at all. The localizer subtracts this out using the configured offsets. If an offset is wrong, rotation leaks into reported translation — which is why the in-place turn test is so diagnostic.

## The three isolating tests

Run these with the follower not controlling the robot. Record the reported pose before and after each.

### 1. Straight forward, measured

Push or drive the robot forward a known distance — 48 inches is a good choice, long enough that percentage errors are obvious and short enough to stay on the tile. Compare reported Δ-forward against the tape measure.

- Sensitive to: **forward pod scale** (`forwardTicksToInches`).
- Insensitive to: pod offsets (no rotation), strafe scale (no sideways travel).
- Reported Δ-sideways should be near zero. If it is not, either the push was not straight, or the pod directions are mixed up.

Ratio form: `corrected = current × (actual / reported)`.

### 2. Straight sideways, measured

Same thing, 48 inches of pure sideways travel.

- Sensitive to: **strafe pod scale** (`strafeTicksToInches`).
- Insensitive to: pod offsets, forward scale.
- Reported Δ-forward should be near zero.

A robot whose forward scale is correct but strafe scale is off by 10% will follow straight paths well and curve on diagonals — a confusing symptom that sends people straight to the gains.

### 3. In-place turn — but read the pose at 90°, 180° and 270°, not only at 360°

Rotate the robot in place and record the reported pose at each quarter turn.

- Sensitive to: **pod offsets** (`xPodOffset` / `yPodOffset` in 3.x, `forwardY` / `strafeX` in 1.x, `.forwardPodY()` / `.strafePodX()` in 2.x), and to **IMU orientation** for the heading part.
- Insensitive to: pod scales, if the rotation is truly in place.

Expected result: heading changes by the amount turned; **x and y do not change**. Any translation reported during a pure rotation is offset error.

**A full 360° is the one angle where offset error hides, so do not use it as your only measurement.** The offset correction is a constant bias in the robot's own frame per radian turned — look at the update math:

```java
double deltaX = forwardTicksToInches * xPodEncoder.getDeltaPosition() - xPodOffset * deltaRadians;
double deltaY = strafeTicksToInches * yPodEncoder.getDeltaPosition() - yPodOffset * deltaRadians;
```

Those body-frame deltas are rotated into the world frame before being accumulated. Integrating a constant body-frame vector through a complete revolution sums to approximately zero, so a wrong offset shows a large excursion at 180° and then returns close to the origin by 360°. A team who turns a full circle and reads 3 inches of residual error is seeing something else — real chassis translation because the robot circled about a point away from its tracking center, a pod slipping, or an encoder glitch.

So: mark the tile, turn in quarters, and record pose at each stop. A reading that peaks mid-turn and comes back is an offset error. A reading that grows monotonically and stays is mechanical. This distinction is the whole value of the test, and reading only the endpoint throws it away.

## Symptom table

| Observation | Cause | Parameter to change |
|---|---|---|
| Forward distance reported short or long, consistently, by a fixed ratio | Forward pod scale | `forwardTicksToInches` |
| Sideways distance reported short or long by a fixed ratio | Strafe pod scale | `strafeTicksToInches` |
| Forward travel reported as negative | Forward pod direction | forward/`y` pod direction |
| Sideways travel reported as negative | Strafe pod direction | strafe/`x` pod direction |
| Forward and strafe readings swapped | Pod device names assigned to the wrong roles | pod name fields |
| In-place turn drifts x/y at 90/180/270 but returns near origin at 360 | Pod offset wrong | the offset for the axis that drifted |
| In-place turn drift grows and stays through 360 | Mechanical: robot circling off its tracking center, or a pod slipping | not a parameter |
| Forward and strafe readings plausible but paths curve, with both ticksToInches equal | Pods crossed (`xPodName` / `yPodName` swapped in 3.x) | pod name fields, after a push test confirms |
| In-place turn reports heading backwards | IMU orientation | `RevHubOrientationOnRobot` logo/USB directions |
| Heading drifts steadily while sitting still | IMU not initialized, or being re-read before it settles | IMU init sequence |
| Reported heading correct, position correct standing still, but both degrade over a long path | Accumulating scale error, or a pod lifting off the tile | re-run tests 1 and 2; then check pod spring preload mechanically |
| Pose jumps discontinuously | Loose encoder cable, or a pod slipping in its mount | mechanical, not a parameter |
| Everything correct when pushed by hand, wrong when driven | Pod lifting under acceleration, or drivetrain vibration | mechanical, not a parameter |

That last row is worth remembering. If hand-pushed measurements are perfect and driven ones are not, no software parameter is wrong. The pods are losing contact or bouncing, and the fix is preload or mounting.

## Computing the correction

For scale parameters the correction is a simple ratio:

```
newTicksToInches = oldTicksToInches × (actualDistance / reportedDistance)
```

If the robot moved 48 inches and reported 45.6, multiply the current value by 48 / 45.6 ≈ 1.0526.

For offsets, the drift direction during the in-place turn tells you the sign. Work out which pod's arc could produce the drift observed, adjust that offset, and re-run the turn test — do not adjust both offsets in one pass, because then you cannot attribute the change.

Pedro's quickstart provides OpModes for the scale measurements rather than making you do the arithmetic. In 2.x these live in the `Tuning` OpMode's **Localization** folder: `Forward Tuner`, `Lateral Tuner`, `Turn Tuner`, plus `Localization Test` for watching live pose. Use them when present; they apply the ratio for you and remove a transcription error.

## Things that look like tuning problems but are not

- **Low battery.** Pedro's braking and velocity models assume a nominal voltage, and a sagging battery changes the robot's actual deceleration. A robot that tuned well at 13V and overshoots at 11.5V does not need new gains. Check voltage before concluding anything, and re-run comparisons at similar charge.
- **A different starting pose than the code assumes.** If `setStartingPose` does not match where the robot was physically placed, every subsequent pose is offset by that error and the whole path is shifted. Verify the physical placement matches the code before diagnosing drift.
- **Headings in the wrong unit.** Pedro works in radians. A path built with degrees will be wildly wrong in a way that looks like catastrophic tuning failure. Check for stray `Math.toRadians` calls, or their absence.
- **The field coordinate convention.** Confirm which way x and y point, and where the origin is, in this repository's own paths before deciding a path goes "the wrong way". A path that is correct in a different convention is not a tuning problem.
