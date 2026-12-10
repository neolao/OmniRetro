---
date: 2026-12-10
status: accepted
---
# Touch Opacity Per Touch Profile
**Context:** Item 075: the player wants a different touch controls opacity in portrait and in landscape; ADR 011 had made the opacity one global value.
**Decision:** The opacity is a field of each touch profile (profiles are per system and orientation), saved from the editor into the edited profile; a profile without its own opacity uses the legacy global `touch_opacity` value, now read-only. This supersedes the opacity clause of ADR 011 only.
**Reason:** The PO chose per profile; it gives portrait and landscape their own value for free and keeps an existing player's opacity until they change it.
**Rejected alternatives:** One value per orientation shared by every console and profile (less fine-grained, PO declined); one value per console and orientation shared by its profiles.
