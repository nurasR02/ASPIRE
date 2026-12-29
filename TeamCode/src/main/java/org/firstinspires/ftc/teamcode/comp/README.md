# Competition code setup (do in this order, robot on blocks for steps 1-4)

Config names: `frontLeft`, `frontRight`, `backLeft`, `backRight`, `pinpoint` (I2C), `flywheel`, `flywheel2`, `intake`,
`stopper`, `turret1`, `turret2`. Mechanism numbers are at the top of `Robot.java`; drive, Pinpoint and
path-following numbers are in `../pedro/Constants.java`. Every one is a placeholder.

**Build:** Gradle Sync in Android Studio first (needs internet; installs Android SDK 34 and Pedro 3.0.2).

**Pedro tuning (before driving TeleOp seriously or any auto):** connect to the robot's Wi-Fi and open
`http://192.168.43.1:10158`. Run Mecanum Tuner, Pinpoint Tuner, then Foresight Tuner, pasting each result
into `Constants.java` and reinstalling. Keep `resetMode` as `NONE`. Then run the Line and Curve tests.
The tuners move the robot at full speed: clear field, hand on stop.

1. **Stopper:** set `STOPPER_CLOSED` / `STOPPER_OPEN`. Flip the sign of `INTAKE_POWER` if the intake spits out.
2. **Turret:** check the servos do not fight each other (set `TURRET2_REVERSED`). Set `TURRET_TRAVEL_DEG`
   so that dpad trim of 30 deg moves the turret a real 30 deg, and `TURRET_SIGN` so dpad left turns it left.
   Only then widen `TURRET_LIMIT_DEG`.
3. **Flywheel:** run "Flywheel PIDF Tuner", copy P and F into `SHOOTER_P`, `SHOOTER_F`.
4. **Pinpoint:** after the Pedro tuning above, spin in place: X and Y should stay within about 1 in.
5. **Goal:** measure `GOAL_X`, `GOAL_Y` from the auto start pose. The turret should follow it as you drive.
6. **Shot table:** at 4 distances, trim speed with dpad up/down until shots land, and record distance and speed.
7. **Auto:** set `SHOOT`, `PICKUPS`, `PARK` in `CompAuto.java`, set `AUTO_CONFIGURED = true`, and first run
   in a clear field, hand on stop. To go slower at first, add `c.maxPathSpeed.set(0.4);` to
   `foresightConfig`, and remove it once the path is right.

Run TeleOp after auto without power cycling, so the position carries over.
Self-check for the aiming math: run `Aim.main` with assertions on.
