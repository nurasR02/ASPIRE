# Code review notes

## Other repos: NOT reviewed
`nurasR02/FTC-BTEC`, `nurasR02/robot-code` and `nurasR02/FTC-TELEOP-CODE` were not attached to this scheduled run
(GitHub returned "access not enabled", and a scheduled run cannot add repos). Nothing from them is listed here.
To fix: in a new claude.ai chat, ask Claude to add all three repos, then recreate the scheduled task there.

## Bugs found in ASPIRE itself (not changed, outside TeleOp/drive scope)
- `mech/ServoMotors.java`: `Servo` and `CRServo` are both fetched with the same name `"servo_pos"`.
  One physical servo can't be both; the second `get` may fail or the two objects fight. Use two config names.
- `ServoExapmles.java` and `PIDF.java`: no `@TeleOp` annotation, so they never appear on the Driver Station list.
  (`ServoExapmles` is also misspelled; renaming is safe only if nothing references it.)
- `PIDF.java`: P and F start at 0 so the flywheel does not spin until you tune; prints "init complete" every loop.
  Also, velocity PIDF is usually tuned F first, then P.
- `BioBuzzAuto.java`: `TRACK_WIDTH_IN` and `STRAFE_MULTIPLIER` are guesses; the turn is open-loop (no IMU). Measure both.
  Wheel/ratio constants assume goBILDA 312 RPM motors and 96 mm wheels; confirm.

## Merge candidates from other repos
Unknown, see top.
