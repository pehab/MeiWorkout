# Garmin FIT beta

Export a generated workout using the Android file picker. Copy the resulting .fit file via USB into Garmin/NewFiles on a compatible Garmin device; disconnect safely and look under the Cardio training activity, Training > My Workouts. Device acceptance and text display must be tested on the Fenix 7X Pro Solar.

The prototype uses the documented FIT workout sequence (File ID, Workout, Workout Step), timed intervals, open targets and descriptive text. Reps/weights are hints only. Garmin exercise IDs, rep counting, automatic phone-to-watch transfer and completed activity import are not implemented. The local test checks header, CRC and message sequence, not Garmin firmware behavior.

Reference: https://developer.garmin.com/fit/file-types/workout/
