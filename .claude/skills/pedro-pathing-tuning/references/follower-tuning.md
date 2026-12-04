# Tuning the follower, once localization is trusted

## Contents

- [Order, and why it is not arbitrary](#order-and-why-it-is-not-arbitrary)
- [The tuning OpModes (1.x / 2.x)](#the-tuning-opmodes-1x--2x)
- [Procedure for 1.x and 2.x](#procedure-for-1x-and-2x)
- [Procedure for 3.x](#procedure-for-3x)
- [Symptom table](#symptom-table)
- [Discipline that makes tuning converge](#discipline-that-makes-tuning-converge)

## Order, and why it is not arbitrary

The tuning steps divide into two kinds, and mixing them up is the most common way teams waste a practice session.

**Measurements** determine physical facts about the robot: how fast it can actually go, how quickly it coasts to a stop. These are properties of the hardware, measured by driving the robot and recording what it does. They are not preferences and there is no "better" value — there is only the correct one.

**Gains** determine how aggressively the follower corrects error. These are genuine tuning choices with a tradeoff between responsiveness and stability.

Gains are computed against the measurements. The follower uses measured velocity and deceleration to predict where the robot will end up, then applies gains to the remaining error. So if you tune gains first and then correct a measurement, every gain you chose was fitted to a prediction that has now changed, and you have to start over. Measure first, always.

## The tuning OpModes (1.x / 2.x)

The Pedro quickstart bundles these in a single `Tuning` OpMode that presents a selection menu (class `Tuning`, registered as a TeleOp in group "Pedro Pathing"). Verified against a 2.0.2 quickstart. The folders are, in intended order of use:

**Localization** — run these first; covered in `localization.md`
- `Localization Test` — live pose display, no automation
- `Forward Tuner` — forward ticks-to-inches
- `Lateral Tuner` — strafe ticks-to-inches
- `Turn Tuner` — heading scale check

**Automatic** — the measurements
- `Forward Velocity Tuner` — measures max achievable forward velocity
- `Lateral Velocity Tuner` — measures max achievable strafe velocity
- `Forward Zero Power Acceleration Tuner` — measures forward deceleration when power is cut
- `Lateral Zero Power Acceleration Tuner` — measures strafe deceleration when power is cut

**Manual** — the gains
- `Translational Tuner` — translational correction
- `Heading Tuner` — heading correction
- `Drive Tuner` — along-path velocity control
- `Centripetal Tuner` — correction for curve-induced drift

**Tests** — verification paths
- `Line`, `Triangle`, `Circle`

If a repository's quickstart predates this menu, the same tuners exist as individual OpModes with the same names. If they are missing entirely, the project was set up without the quickstart tuning package and the values have to be measured by hand using the same principle each tuner applies.

**These names are verified for a 2.x quickstart only.** The tuners live in the quickstart, not in the Pedro library, so they are not pinned by the dependency version, and the 3.x quickstart's menu has not been checked against this list. On a 3.x project, do not state a tuner OpMode name from this file as fact — ask what the team's `Tuning` menu actually offers, or have them read it off the Driver Station, and point them at their live pose readout (Panels) for the localization checks in the meantime. Inventing an OpMode name costs them a deploy cycle and some trust.

The automatic tuners need runway. The velocity tuners accelerate to full speed and need enough clear distance to reach it; the zero-power tuners need room to coast to a stop. Run them along the long axis of the field with nothing in the way, and expect the robot to move fast and not stop promptly — that is the measurement, not a malfunction.

## Procedure for 1.x and 2.x

1. **Velocity.** Run `Forward Velocity Tuner` and `Lateral Velocity Tuner`. Record into `xMovement` and `yMovement` (1.x static fields). Lateral will be meaningfully lower than forward on a mecanum drive — that asymmetry is real, not an error.

2. **Zero power acceleration.** Run `Forward Zero Power Acceleration Tuner` and `Lateral Zero Power Acceleration Tuner`. Record into `forwardZeroPowerAcceleration` and `lateralZeroPowerAcceleration` (1.x) or `.forwardZeroPowerAcceleration()` / `.lateralZeroPowerAcceleration()` (2.x). These are **negative** values — they are decelerations. A positive value here produces bizarre behavior.

3. **Translational.** `Translational Tuner`. Push the robot off the path and watch it return. Raise P until it returns briskly; back off when it overshoots and oscillates. Add D to damp the approach. Leave I alone — integral windup on a path follower causes slow oscillation that is hard to diagnose later, and the translational error is not a steady-state offset problem that needs it.

4. **Heading.** `Heading Tuner`. Same method, rotating the robot off its target heading instead. Heading usually tolerates higher P than translation because rotational inertia is lower.

5. **Drive.** `Drive Tuner`. This one controls velocity along the path, which determines overshoot at the end. Tune last among the PIDFs because it depends on the velocity and deceleration measurements being right.

6. **Centripetal.** `Centripetal Tuner`. Only relevant on curves: it compensates for the robot drifting outward through a bend. Tune on a curved path, not a straight one, and expect the value to be small — the 1.x default is 0.0005.

7. **Verify** with `Line`, then `Triangle`, then `Circle`. Each adds something: `Line` tests straight-line accuracy and stopping, `Triangle` adds heading changes and path transitions, `Circle` tests sustained curvature. A robot that passes `Line` and fails `Circle` points at centripetal, not translational.

## Procedure for 3.x

3.x has no `Centripetal Tuner` and no drive PIDF, because the algorithm changed. The required measurements are more extensive, and several parameters have no default at all, so an unconfigured 3.x project fails validation rather than driving badly.

1. **Velocity.** Measure and set `maxAchievableForwardVelocity` and `maxAchievableStrafeVelocity`. Both are required.

2. **Natural deceleration.** Measure and set `naturalForwardDeceleration` and `naturalStrafeDeceleration`. Both required, both validated as `positive()` — note the sign convention flipped from the 1.x/2.x zero-power-acceleration values, which were negative. Passing a negative number here fails validation.

3. **Brake coefficients.** `linearBrakeCoefficients`, `quadraticBrakeCoefficients` (both `Matrix`) and `headingBrakeCoefficients` (a `Vector2D`) are all required. These model how far the robot travels while stopping, as a linear plus quadratic function of velocity. Foresight uses this to project the robot's future pose and steers against the *projected* error — so these coefficients affect correction everywhere on the path, not just at the end. Getting them wrong produces errors that look like bad gains throughout.

4. **Translational controllers.** `forwardTranslational` and `strafeTranslational` are separate `Controller` objects, required. Tune them independently; the robot's forward and sideways dynamics differ, which is the reason they were split.

5. **Heading.** `headingFeedback` (required) plus optionally `headingStaticFF`, which defaults to `Controller.staticFeedforward(0)` — a constant push to overcome static friction when the heading error is small but the robot will not budge. Raise it if the robot settles persistently just short of its target heading.

6. **Brake and coast controllers.** `brake` and `coast` are both required `Controller` objects. `coast` governs approach velocity; `brake` governs the final stop. `maxBrakingPower` (default 0.2) caps braking output.

   **`brakeAggression` runs the opposite way to its name, so check the direction before advising a change.** In `Foresight.getVelocityToBrakeInTime` it *divides* the remaining distance:

   ```java
   Utils.solveQuadratic(k1, k2, -Math.abs(distanceRemaining) / config.brakeAggression.get());
   ```

   A larger value makes the follower behave as though more distance remains, so it begins braking **later** and overshoots **more**. To cut overshoot, *lower* it below the 1.0 default. This matters because the analogous 2.x knob, `PathConstraints.brakingStrength`, moves the intuitive way — so advice carried over from a 2.x tutorial or video is not just using a dead name, it is pointing in the wrong direction.

7. **Constraints, if wanted.** `maxVelocityConstraint`, `maxAccelerationConstraint`, `maxDecelerationConstraint`, `maxPathSpeed` and `maxDecelerationScale` all default to `Constraint.NONE`, which is `Double.POSITIVE_INFINITY`. There is no default speed cap. Set `maxPathSpeed` to a fraction below 1.0 for a slower, more repeatable auto while tuning.

A useful note when advising a 3.x team: `cosineScale` defaults to **false**. It scales drive power when the robot is badly off-path or badly off-heading, which keeps it from charging along a path it is not actually on. Teams with paths that start from an imperfect position often benefit from turning it on.

## Symptom table

| Symptom | 1.x / 2.x cause | 3.x cause |
|---|---|---|
| Overshoots the end of every path | `forwardZeroPowerAcceleration` wrong, or drive PIDF too weak | `naturalForwardDeceleration` or brake coefficients wrong |
| Stops short of the end | Drive PIDF too weak, or velocity overestimated | `coast` controller, or `coastDownToVelocity` too high |
| Oscillates around the path line | Translational P too high, or D too low | `forwardTranslational` / `strafeTranslational` P too high |
| Oscillates in heading | Heading P too high | `headingFeedback` P too high |
| Drifts outward on curves | `centripetalScaling` too low | Brake coefficients wrong (no centripetal param exists) |
| Follows straight paths but not diagonals | Strafe scale or `yMovement` wrong | `maxAchievableStrafeVelocity` or `strafeTranslational` wrong |
| Never reports the path as finished | Path-end constraints too tight | `translationalConstraint` / `headingConstraint` / `velocityConstraint` too tight, or `timeoutConstraint` too short |
| Settles just short of target heading | Heading feedforward too low | `headingStaticFF` too low |
| Charges off toward a path it is not on | — | `cosineScale` is false; consider enabling |
| Hesitates or stutters mid-path | Secondary PID switching thresholds | `PiecewiseController` breakpoints |

## Discipline that makes tuning converge

**One parameter per test run.** If two change together and the result improves, you cannot tell which helped, and you cannot revert the one that hurt. This feels slow and is the fastest route.

**Same test, every time.** Comparing a run on `Line` against a run on `Circle` compares two different things. Fix one test path for the parameter under adjustment.

**Write down the value and what happened.** Three practice sessions in, nobody remembers whether 0.1 was tried. The quickstart's `Tuning` OpMode keeps a `changes` list for this reason.

**Check battery voltage between runs.** Deceleration and achievable velocity both depend on it. A tuning session across a draining battery produces values that are an average of conditions the robot will never be in again.

**Know when to stop.** Autonomous points come from reliable repetition, not from the last 0.3 inches of accuracy. A path that lands within tolerance ten times out of ten is finished, even if it looks slightly lazy getting there.
