# DrinkCheck MVP Spec

## Goal
Build an Android app that detects active drinking motion using on-device pose landmarks from camera input.

## Functional Scope
- Open app and auto-start front camera preview after permission grant.
- Infer pose continuously and classify:
  - `DRINKING ✅`
  - `NOT DRINKING ❌`
- Provide a `Test Now` action that runs a short validation window and returns pass/fail.
- Run fully offline.

## Detection Rules
- Compute per-frame:
  - Wrist-to-nose distance (normalized)
  - Elbow angle
  - Wrist vertical velocity
- Keep temporal buffer and classify drinking only with sustained valid frames.

## Non-Functional Scope
- Keep pipeline lightweight (frame skipping + latest-frame strategy).
- Enable release shrinking and resource shrinking.

## Out of Scope
- Multi-person handling
- Cup object detection
- Cloud inference or server dependency
