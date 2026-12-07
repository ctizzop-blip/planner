# Planner

A native Android planner (calendar, Eisenhower Matrix to-do list and calculator) with an original
Windows 7 "Aero"-inspired look: glass, glossy gradients and soft glows, all drawn in code.

## Build

Requirements: JDK 17+ and the Android SDK with platform **android-37.1** (Compose 1.13 requires
compileSdk 37.1).

```bash
./gradlew assembleDebug                # build the APK
./gradlew testDebugUnitTest            # JVM unit tests
./gradlew connectedDebugAndroidTest    # Compose UI tests (needs a device or emulator)
./gradlew lintDebug
```

CI: every push runs `.github/workflows/build-debug.yml`, which builds the debug APK, runs the unit
tests and lint, and attaches the APK to the run as `planner-debug-<commit>` (kept 30 days) and the
test and lint reports as `reports-<commit>` (kept 14 days). Download them from the run's summary
page on the repository's Actions tab. The APK is uploaded even if tests or lint then fail.

## Toolchain

| Tool | Version | Note |
|---|---|---|
| AGP | 9.5.3 | built-in Kotlin support |
| Gradle | 9.9.3 | |
| Kotlin | 2.4.21 | Hilt 2.61 cannot yet read Kotlin 2.5 metadata |
| Compose BOM | 2026.12.00 | |
| compileSdk / targetSdk / minSdk | 37.1 / 37 / 26 | |

`settings.gradle.kts` lists Google's Maven Central mirror ahead of `mavenCentral()`. It serves
the same artifacts and avoids Central's rate limits on CI machines.

## Layout

```
ui/theme/            design system (colors, type, glass, components, icons, transitions)
ui/shell/            activity root, desktop background, taskbar navigation
feature/<name>/      calendar, tasks, calculator, settings
domain/              pure logic: task ordering, recurrence, reminder times, day-timeline layout
data/                Room database and repositories, settings (DataStore)
reminders/           AlarmManager scheduling, notifications, boot/time-change receivers
```

## Reminders

Each reminder has at most one pending alarm, for its next occurrence; when it fires, the next one
is scheduled. Alarms are re-armed on boot, time or time-zone change, app update, app start and
when exact-alarm permission is granted. Exact alarms are used when allowed; otherwise inexact
while-idle alarms (may be a few minutes late), and the calendar shows an info bar about it.

Time handling: timed events store an instant plus the zone they were created in and repeat on
that zone's wall clock (a weekly 09:00 stays at 09:00 across DST). All-day events store plain
dates, so they show on the same dates in every time zone.

## Task ↔ event links

A task and an event can be linked one-to-one through a nullable, unique `events.linkedTaskId`
(`ON DELETE SET NULL`). Linking either side to something new releases its previous partner;
deleting either side only removes the link.

## Settings

Styled like a classic control panel: a task pane of section links (Appearance, Calendar, Tasks,
Notifications, About) beside a page of grouped options; on narrow screens the links wrap above
the page. Options: theme (Aero, Basic Dark, follow system), glass tint, first day of week,
default reminder, show completed tasks, and notification / exact-alarm status with shortcuts
to the system settings.

## Device calendars (optional)

Off by default. Turning on *Show device calendars* asks for `READ_CALENDAR` and then shows
events from the phone's visible calendars (via `CalendarContract.Instances`) read-only next to
Planner's own. Tapping one opens it in the system calendar app. Planner never writes to them,
and they have no reminders or task links.

## Square and landscape screens

When the window is short (under 520dp tall) and about as wide as it is tall or wider, as on
square phones (720×720, 1440×1440), landscape phones and short split screens, the layout
switches to a compact mode (`CompactLayout`, `LocalCompactHeight`):

- the taskbar docks on the left edge, giving its height back to content;
- window margins and title bars shrink, and screen toolbars (Today, Day, New, Show completed)
  move into the window title bar;
- the month grid uses shorter rows so a whole month fits, with month and agenda side by side
  when the window is 560dp or wider;
- the calculator puts memory and edit keys in a column beside the number pad instead of scrolling;
- settings section links fit on one scrolling line above the options.

## Performance

Real blur behind glass needs API 31+, and is skipped on devices that report low RAM
(`ActivityManager.isLowRamDevice`). There, glass falls back to a translucent tinted gradient.

Fonts: Noto Sans, bundled under the SIL Open Font License (`licenses/NotoSans-OFL.txt`).
