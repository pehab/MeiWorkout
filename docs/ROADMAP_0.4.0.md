# MeiWorkout 0.4.0 release candidate

Implemented: active workout checkpoint, paused restore, live swaps, extra sets, extended rests, voice/vibration, editable equipment, JSON backup, daily form, individual technique approvals, benchmark-aware repetitions, duration and weight progression, weighted recovery, exercise records and calendar, signed/checksummed in-app updates, smiley icon, FIT activity summary import and sport-specific timed workout export.

Illustrations: expanded offline schematic poses and reference variants. Not every exercise has a validated image or animation; unsupported movements retain text instructions rather than misleading fallback poses.

Garmin: local FIT import is a limited session-summary parser, no direct Garmin Connect sync. Real Fenix device interoperability still requires testing. Imported activities estimate recovery from duration/sport, not physiological measurements.

CI: JVM tests plus Android API 35 emulator storage/backup/migration tests and signed build. Release depends on successful device tests. Physical device and visual exercise technique QA remain separate.
