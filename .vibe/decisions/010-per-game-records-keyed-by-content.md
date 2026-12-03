---
date: 2026-12-03
status: accepted
---
# Per-game records keyed by content, covers from libretro-thumbnails

**Context:** Item 007 adds favorites and a launch history, the first per-game data the app cannot rebuild by a rescan, and the first network use, to show box-art covers.

**Decision:** A game is identified by its system and the CRC32 of its content (the inner game's for a zip), so a moved or renamed file keeps its star and history and two copies share them. Favorites and history live in their own SharedPreferences file, apart from the library index (ADR 004), are updated in memory first, and are never pruned because a file is absent; the history is trimmed by count only. Covers are the libretro-thumbnails "Named_Boxarts" images fetched over HTTPS from the project's GitHub repositories and loaded by one app-wide Coil image loader with a capped disk cache; the URL is built by a pure function.

**Reason:** Keying by path would lose the star on a rename, and keeping user data in the index would let a rebuild erase it. On 2026-12-03 the thumbnails.libretro.com host Lemuroid uses returned 404 for a known game while the GitHub copy answered over HTTPS. Hand-written image loading (decode, sampling, cancellation in lists, disk cache) is a lot of code for one screen.

**Rejected alternatives:** Keying by folder and path (loses data on rename). A TSV file in filesDir written like the index, or an append-only event log (more code for the same guarantees as SharedPreferences, which writes atomically). Storing the records in the user's save folder to travel with Syncthing (the Product Owner chose to keep them on the phone). A hand-written HttpsURLConnection image pipeline (more code to own; smaller disk use is also reachable by capping Coil's cache).
