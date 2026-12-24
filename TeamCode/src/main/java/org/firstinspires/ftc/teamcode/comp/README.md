# Competition code setup (do in this order, robot on blocks for steps 1-4)

Config names: the drive names + `imu`, `pinpoint` (I2C), `flywheel`, `intake`, `stopper`, `turret1`, `turret2`.
All numbers live at the top of `Robot.java`. Every one is a placeholder.

1. **Stopper:** set `STOPPER_CLOSED` / `STOPPER_OPEN`. Flip the sign of `INTAKE_POWER` if the intake spits out.
2. **Turret:** check the servos do not fight each other (set `TURRET2_REVERSED`). Set `TURRET_TRAVEL_DEG`
   so that dpad trim of 30 deg moves the turret a real 30 deg, and `TURRET_SIGN` so dpad left turns it left.
   Only then widen `TURRET_LIMIT_DEG`.
3. **Flywheel:** run "Flywheel PIDF Tuner", copy P and F into `SHOOTER_P`, `SHOOTER_F`.
4. **Pinpoint:** set pod offsets and directions. Pushing forward must raise X, left must raise Y,
   turning left must raise heading. Spin in place: X and Y should stay within about 1 in.
5. **Goal:** measure `GOAL_X`, `GOAL_Y` from the auto start pose. The turret should follow it as you drive.
6. **Shot table:** at 4 distances, trim speed with dpad up/down until shots land, and record distance and speed.
7. **Auto:** set `SHOOT`, `PICKUPS`, `PARK` in `CompAuto.java`, set `AUTO_CONFIGURED = true`, and first run
   with `MAX_POWER = 0.3` in a clear field, hand on stop.

Run TeleOp after auto without power cycling, so the position carries over.
Self-check for the aiming math: run `Aim.main` with assertions on.
