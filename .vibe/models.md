# Data models

## RomResolution
| Variant | Fields | Notes |
|---|---|---|
| Prepared | file: File, core: Core, system: String | ROM written in the target folder under its base name; system = save subfolder (`gba`) |
| Disc | files: List<DiscFile>, core: Core, system: String, discNames: List<String>, generatedM3u: DiscM3u? | a game of an extension in its platform's `inPlaceExtensions` (`.chd`, `.cue`, `.m3u` for `psx`, `segacd` and `pcecd`, `.pbp` for `psx` too, `.iso` and `.cso` for `psp`), read in place from its ROM-folder documents: every file of its disc set (ADR 036), in order, the first being the game (its extension picks the disc reader); discNames are the disc entries as their sheet spells them, one per disc; generatedM3u lists the discs of a set with no `.m3u`, written to the cache and sent first by the launcher; a zipped disc or a PSP `.pbp` is `Prepared` |
| Failure.Unsupported | fileName | no bundled core for the extension, a picked `.bin` or `.chd`, a file whose platform is not the system the library listed, or zip without a supported entry |
| Failure.CorruptZip | fileName | unreadable or truncated zip |
| Failure.MissingDiscFile | fileName, missingFileName | a disc game whose `.cue` or `.m3u` lists a file its folder does not hold |
| Failure.Empty | fileName | zero-byte file or entry |
| Failure.Unreadable | fileName | the picked document could not be opened or read |
| Failure.MissingParent | fileName, parentFileName | an arcade clone whose parent romset zip is not in the same folder |
| Failure.MissingBios | fileName, biosFileNames: List<String> | none of these BIOS files is usable (one is enough): `neogeo.zip` for a Neo Geo arcade game, the region BIOS of a Sega CD game, `syscard3.pce` for a PC Engine CD game |
| Failure.WrongVersionBios | fileName, biosFileNames: List<String> | a Sega CD or PC Engine CD game whose BIOS is present under its name with other content |
| Failure.NeedsGles3 | fileName, system: String | the game's core needs OpenGL ES 3 and the phone lacks it (`CoreGate.NeedsGles3`, ADR 034) |
| Failure.CoreFilesFailed | fileName, system: String, reason: AssetsFailure | the core's bundled files could not be put in place (`CoreGate.AssetsFailed`); `AssetsFailure` is NoSpace, Rejected (an archive entry would leave the scratch folder) or Io |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/rom/RomResolver.kt`

## DiscFile
| Field | Type | Notes |
|---|---|---|
| virtualPath | String | path the core sees, under `/disc/`, named as the sheet spells it |
| documentUri | String | the ROM-folder document read in place (a file URI for a generated `.m3u`) |
`DiscM3u(virtualPath, text)` is the `.m3u` the app generates for several discs with no player `.m3u`. Defined in: `app/src/main/kotlin/dev/neolao/omniretro/rom/DiscLaunch.kt`

## DiscSet
| Field | Type | Notes |
|---|---|---|
| name | String | the `.m3u`'s or `.cue`'s base name, or the shared name without "(Disc N)"; the save name and the title when the database names nothing |
| discs | List<String> | file names to start from, in disc order (a `.cue`, `.chd` or `.pbp` each); the first is the game the library lists |
| hidden | Set<String> | the later discs, the bins of a cue and the `.m3u`, not listed on their own |
Built by `discSetsOf(names, references, readsInPlace)` over one folder; when an `.m3u` and "(Disc N)" names disagree, the `.m3u` decides. Defined in: `app/src/main/kotlin/dev/neolao/omniretro/rom/DiscSet.kt`

## Core
| Value | Notes |
|---|---|
| MGBA | plays `.gba`, and `.gb` and `.gbc` when chosen (ADR 051); native library `libmgba_libretro_android.so` |
| FCEUMM | plays `.nes`; `libfceumm_libretro_android.so` |
| SNES9X | plays `.sfc`, `.smc`; `libsnes9x_libretro_android.so` |
| GAMBATTE | plays `.gb`, `.gbc` by default; `libgambatte_libretro_android.so` |
| GENESIS_PLUS_GX | plays `.md`, `.gen`, `.smd` (and a `.bin` placed by the folder hint), `.sms`, `.gg`, and Sega CD discs (a `.chd` under a Sega CD folder); `libgenesis_plus_gx_libretro_android.so` |
| MELONDS_DS | id `melondsds`, plays `.nds`; `libmelondsds_libretro_android.so` (libretro buildbot nightly, ADR 023) |
| STELLA | id `stella`, plays `.a26` (and a `.bin` under an Atari 2600 folder); `libstella_libretro_android.so` |
| PROSYSTEM | id `prosystem`, plays `.a78` (and a `.bin` under an Atari 7800 folder); `libprosystem_libretro_android.so` |
| HANDY | id `handy`, plays `.lnx`, `.lyx`; `libhandy_libretro_android.so` |
| MEDNAFEN_PCE_FAST | id `mednafen_pce_fast`, plays `.pce` and PC Engine CD discs, patched by us for the disk control (ADR 048); `libmednafen_pce_fast_libretro_android.so` |
| MEDNAFEN_NGP | id `mednafen_ngp`, plays `.ngp`, `.ngc`; `libmednafen_ngp_libretro_android.so` |
| MEDNAFEN_WSWAN | id `mednafen_wswan`, plays `.ws`, `.wsc`; `libmednafen_wswan_libretro_android.so` |
| FBNEO | id `fbneo`, plays arcade zips (no extension, placed by the library, ADR 033); `libfbneo_libretro_android.so` |
| PCSX_REARMED | id `pcsx_rearmed`, plays PlayStation discs (a `.chd` under a PlayStation folder); `libpcsx_rearmed_libretro_android.so` |
| MUPEN64PLUS_NEXT | id `mupen64plus_next_gles3`, plays `.z64`, `.n64`, `.v64`; `libmupen64plus_next_gles3_libretro_android.so`; needs OpenGL ES 3 (`CORE_REQUIREMENTS`) |
| PPSSPP | id `ppsspp`, plays `.iso`, `.cso`, `.pbp`; `libppsspp_libretro_android.so`; needs OpenGL ES 3 and its bundled `ppsspp.zip` unpacked into `PPSSPP/` of the system directory |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/rom/RomResolver.kt`

## SaveRead
| Variant | Fields | Notes |
|---|---|---|
| Loaded | bytes: ByteArray | existing save content |
| Missing | — | no save yet: the game starts fresh |
| Unreadable | cause: Exception | the file exists but cannot be read; never treated as Missing |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/save/SaveStore.kt`

## SaveWrite
| Variant | Fields | Notes |
|---|---|---|
| Written | — | the save replaced the previous one (old or new, never partial) |
| Skipped | — | unchanged or empty |
| Failed | cause: Exception | the previous save is left intact |
| Conflict | — | the folder's save changed on another device: the session's bytes were set aside |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/save/SaveStore.kt`

## SaveRoot
| Variant | Fields | Notes |
|---|---|---|
| AppStorage | folder: Folder | no folder chosen: app-private `saves/` |
| Chosen | folder: Folder, name: String | the folder the user picked |
| Unavailable | — | a chosen folder that cannot be reached; never replaced by app storage |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/save/SaveRoot.kt`

## SaveOpening
| Variant | Fields | Notes |
|---|---|---|
| Ready | saves: Folder, chosen: Boolean, read: SaveRead | the game's `<system>` folder and its save |
| Unreachable | cause | the chosen folder cannot be used |
| Failed | cause | app storage cannot be used |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/save/SaveOpening.kt`

## CopyReport
| Field | Type | Notes |
|---|---|---|
| copied | List<String> | saves copied into the chosen folder |
| skipped | List<String> | a save of that name was already there |
| failed | List<String> | could not be read or written |

After a retry, `joinedTo(earlier)` counts what the earlier tries copied as copied, not as already there.

Defined in: `app/src/main/kotlin/dev/neolao/omniretro/save/SaveStore.kt`

## SaveOutcome
| Variant | Notes |
|---|---|
| Saved | nothing to show |
| ShowWriteFailed(cause) | show the write-failure screen |
| ShowConflict | show the conflict warning (first conflict of the session) |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/game/GameSaves.kt`

## LibraryIndex
| Field | Type | Notes |
|---|---|---|
| folders | Map<String, FolderIndex> | by ROM folder id (`authority|treeDocumentId`) |
Stored with the header `omniretro-library\t9`; another version reads as an empty index (full rescan).
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/library/LibraryIndex.kt`

## FolderIndex
| Field | Type | Notes |
|---|---|---|
| reachable | Boolean | false when the last scan could not list the folder; its games are hidden, not dropped |
| entries | Map<String, LibraryEntry> | by path relative to the folder |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/library/LibraryIndex.kt`

## LibraryEntry
| Field | Type | Notes |
|---|---|---|
| size | Long | bytes, as the provider reports it |
| lastModified | Long | ms; with size, decides whether the file is read again |
| crc | Long | unsigned CRC32 of the ROM content (of the game entry for a zip), after a SNES copier header, an Atari 7800 header or a Lynx header (ADR 025); for an arcade zip, the CRC32 of its lowercase romset name (`arcadeKey`, ADR 033) |
| system | String? | null for a zip without game, a corrupt zip, or a non-ROM file indexed for BIOS detection; a `.bin` is `md`, `atari2600` or `atari7800`, a `.chd` `psx`, `segacd` or `pcecd`, only under a folder name of that system (folder hint, ADR 025); a zip is `arcade` under an `arcade` or `fbneo` folder, or when it holds no playable ROM and the arcade list knows its name |
| fileName | String | the file's name, used for the save name |
| references | List<String> | the file names a `.cue` (FILE lines) or `.m3u` (disc lines) lists, empty for any other file; stored after the serial in index v9; a sheet's crc is the CRC32 of the sheet itself |
| serial | String? | the serial read in a PlayStation, PSP or Sega CD disc; empty when it has none, null when not read; stored before the references in index v9 (ADR 049) |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/library/LibraryIndex.kt`

## Game
| Field | Type | Notes |
|---|---|---|
| title | String | the serial list's title of a PlayStation, PSP or Sega CD disc (ADR 049), else the libretro database name, else the set name or the file name without extension |
| folderId | String | ROM folder id |
| path | String | relative to the ROM folder |
| fileName | String | names the save |
| system | String | e.g. `gba` |
| crc | Long | content CRC32 from the index; with system, makes the game's `GameKey`; the launch keeps the zip entry of this CRC |
| setName | String? | the disc set's name (ADR 036) when the game is the first disc of one, null for a one-file game; `saveBaseName()` returns it, else the file's game name, and it is the title when no list names the game |
| coverTitle | String | the title its box art is named after: the title, or the one of disc 1 for a game on several discs |
A disc set is one `Game` described by its first disc (path, fileName, crc), so favorites, history and keys of a "(Disc 1)" file are kept.
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/library/Game.kt`

## GameKey
| Field | Type | Notes |
|---|---|---|
| system | String | e.g. `gba` |
| crc | Long | CRC32 of the content (the inner game's for a zip) |
`text` = `system:crc8hex`, the stored form; a moved or renamed file keeps its key, two copies share it.
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/library/GameRecords.kt`

## ArcadeGame
| Field | Type | Notes |
|---|---|---|
| title | String | FBNeo title (`Metal Slug 3 (NGH-2560)`) |
| name | String | romset name, the zip name without `.zip` |
| parent | String | parent romset name of a clone, empty for none |
| bios | String | BIOS romset the game needs through its parents (`neogeo`), empty for none |
| width | Int | displayed picture width, already rotated for a vertical game |
| height | Int | displayed picture height |
| vertical | Boolean | `v` in the list: a game played upright |
Read by `ArcadeList.parse` from `assets/gamedb/arcade.tsv` (8 tab-separated columns, the first the key CRC, `arcadeKey` of the romset name), looked up by `ArcadeList.game(crc)`.
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/library/ArcadeList.kt`

## ArcadePlan
| Variant | Fields | Notes |
|---|---|---|
| Ready | parent: TreeNode? | nothing missing; the sibling zip of the parent romset, null without one (or for a game the list does not know) |
| MissingParent | fileName | the parent romset zip expected next to the game |
| MissingBios | fileName | `neogeo.zip`, needed by a game whose BIOS romset is `neogeo` |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/library/ArcadeLaunch.kt`

## ArcadeView
| Field | Type | Notes |
|---|---|---|
| gameSize | GameSize | the list's displayed size, `ARCADE_DEFAULT_SIZE` for an unknown game |
| padId | String | `arcade`, or `arcade_vertical` for a vertical game |
| keepClear | Boolean | true for a vertical game: the picture leaves room for the controls in portrait |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/display/ArcadeView.kt`

## GameRecords
| Field | Type | Notes |
|---|---|---|
| favorites | Set<GameKey> | starred games |
| history | List<GameKey> | launches, newest first, each key once, at most 50 |
Never pruned for an absent file; kept apart from the library index.
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/library/GameRecords.kt`

## StoredRecords
| Field | Type | Notes |
|---|---|---|
| favorites | String | one key text per line |
| history | String | one key text per line, newest first; a garbled line is skipped on decode |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/library/GameRecords.kt`

## LibraryState
| Field | Type | Notes |
|---|---|---|
| games | List<Game> | playable games of reachable, current folders, sorted by title |
| unreachable | Set<String> | ids of folders the last scan could not read |
| hasFolders | Boolean | any ROM folder set |
| loaded | Boolean | stored index read |
| scanning | Boolean | a scan is running |
| scanned | Boolean | a scan has ended in this process; the no-game messages (empty list, no system, no match) wait for it |
| found | Int | playable games confirmed by the running scan pass; 0 when no scan runs |
| mayStillFindGames | Boolean | computed: true until the index is read and during the first scan |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/library/Library.kt`

## FoundEntry
| Field | Type | Notes |
|---|---|---|
| folderId | String | ROM folder id |
| path | String | file path in the folder |
| entry | LibraryEntry | size, date, CRC, system |
| read | Boolean | true when the scan read the file, false when it reused the previous entry |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/library/LibraryScan.kt`

## Platform
| Field | Type | Notes |
|---|---|---|
| system | String | system folder name, names the save subfolder |
| core | Core | the core running it |
| screen | ScreenKind | Handheld or Television |
| size | GameSize | native picture size |
| thumbnails | String | libretro-thumbnails repository of its box art (`Nintendo_-_Game_Boy_Advance`) |
| inPlaceExtensions | Set<String> | extensions of the images read in place (`discResolution`): `chd`, `cue` and `m3u` for `psx` (with `pbp`), `segacd` and `pcecd`, `iso` and `cso` for `psp`; anything else, zipped or not, is copied; default empty |
One row per file extension in the single platform table (gba, nes, sfc and smc for snes, gb, gbc, md, gen and smd for md, sms, gg, nds, a26 for atari2600, a78 for atari7800, lnx and lyx for lynx, pce, ngp, ngc, ws, wsc, z64, n64 and v64 for n64 (MUPEN64PLUS_NEXT, Television, 320x240, `Nintendo_-_Nintendo_64`), iso, cso and pbp for psp (PPSSPP, Handheld, 480x272, `Sony_-_PlayStation_Portable`)); `.bin` and `.chd` have no row and are resolved by the folder hint or the listed system (`.bin` to md, atari2600 or atari7800; `.chd` to psx, segacd or pcecd). `PLATFORMS` adds the platforms no extension reaches: PlayStation (PCSX_REARMED, Television, 320x240, `Sony_-_PlayStation`), Sega CD (GENESIS_PLUS_GX, Television, 320x224, `Sega_-_Mega-CD_-_Sega_CD`), PC Engine CD (MEDNAFEN_PCE_FAST, Television, 256x224, `NEC_-_PC_Engine_CD_-_TurboGrafx-CD`) and arcade (FBNEO, Television, `ARCADE_DEFAULT_SIZE` 320x224, `FBNeo_-_Arcade_Games`).
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/rom/RomResolver.kt`

## RomFolderSource
| Field | Type | Notes |
|---|---|---|
| id | String | ROM folder id |
| tree | ReadTree? | null when the folder cannot be reached |
| rootName | () -> String | the folder's own name, asked lazily by the scan for the folder hint |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/library/LibraryScan.kt`

## ZipGame
| Variant | Notes |
|---|---|
| Found(value) | what the caller's `read` returned for the first playable entry it did not refuse (null) |
| NoPlayableEntry | a valid zip without game |
| Corrupt | not a zip, truncated, or an entry name that is not valid UTF-8 |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/rom/RomResolver.kt`

## RomFolderResult
| Variant | Notes |
|---|---|
| Done | folder added or replaced |
| Overlaps | same as, inside or containing a ROM folder already listed |
| NoAccess | read permission could not be kept |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/settings/RomFolderChoice.kt`


## TouchPlacement
| Field | Type | Notes |
|---|---|---|
| picture | Rect | where the game picture goes, in dp |
| scale | Float | base default control scale, 0.75..1; the D-pad above a stick and the right stick at scale × YPAD_SIZE / DPAD_SIZE |
| landscape | Boolean | content wider than tall |
| overlapsPicture | Boolean | default controls cover part of the picture |
| controls | Map<TouchControl, Shape> | one shape per control (Circle or Rect), draw and hit order |
| abSpot | Circle? | spot between A and B pressing both, only while they are close |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/touch/ScreenSplit.kt`

## CustomLayout
| Field | Type | Notes |
|---|---|---|
| spots | Map<TouchControl, ControlSpot> | every control; ControlSpot = x, y (fractions of the touch area) and size (factor of the nominal size, 0.25..2) |
Stored as text `v2;Dpad:x:y:size;…;hide:L;combo:…;action:…` per system and orientation (v1 still read); decoded against the console's pad: a control the pad lacks or a missing one rejects the text. Defined in: `app/src/main/kotlin/dev/neolao/omniretro/touch/CustomLayout.kt`, `CustomLayoutCodec.kt`

## Guides
| Field | Type | Notes |
|---|---|---|
| x, y | Float? | vertical and horizontal alignment line, dp in the touch area, null when none |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/touch/Snap.kt`

## TouchEditor
| Field | Type | Notes |
|---|---|---|
| defaultPlacement, area | TouchPlacement, Rect | frozen when editing opens; give the default layout and the orientation Done saves into |
| entry, entryOpacity | CustomLayout, Float | what editing started from |
| layout, opacity | CustomLayout, Float | working values |
| selected | TouchControl? | selected control |
| panel | Rect? | measured edit panel, forbidden to controls |
| magnet | Boolean | snap to guides on; true for every new editor, never saved |
| guides, snapEngaged | Guides, Boolean | alignment lines the dragged control holds; whether the last drag step newly held one (haptic tick) |
Done gives a `LayoutChange`: Keep, Clear or Store(layout). Defined in: `app/src/main/kotlin/dev/neolao/omniretro/game/TouchEditor.kt`

## PadEvent
| Variant | Fields | Notes |
|---|---|---|
| ButtonDown | button: PadButton | never a direction |
| ButtonUp | button: PadButton | sent before presses |
| DpadMoved | axes: DpadAxes | x/y in -1, 0, 1, up is -1; only when an axis changes |
| RightStickMoved | axes: DpadAxes | the right stick at full deflection from the `RightStick*` buttons (the Nintendo 64 C cross), same axes; only when an axis changes |
| StickMoved | side: StickSide, axes: StickAxes | a touch analog stick's push, neutral once its finger lifts; only when the push changes |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/touch/PressDiff.kt`

## StickHold
| Field | Type | Notes |
|---|---|---|
| side | StickSide | Left or Right, each drawn as one `TouchControl` (`LeftStick`, `RightStick`) |
| anchor | Point | where the finger landed: the stick's centre for this hold |
| point | Point | where the finger is now |
`StickHolds` = Map<Long, StickHold> by finger id; a finger keeps its stick until it lifts (ADR 035). `StickAxes(x, y)`: each axis -1..1, whole push at most 1 long, down positive. Defined in: `app/src/main/kotlin/dev/neolao/omniretro/touch/Sticks.kt`

## InputDeviceInfo
| Field | Type | Notes |
|---|---|---|
| sources | Int | Android input source flags |
| isVirtual | Boolean | virtual devices never count as a gamepad |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/touch/Gamepads.kt`

## InputTexts
| Field | Type | Notes |
|---|---|---|
| mode | String | name of the Mode key |
| back | String | name of the Back key |
| button | (number: String) -> String | "Button N" template, for a bare key code number and `KEYCODE_BUTTON_n` |
The words of an input name that are not printed on a pad, from string resources (ADR 037); other Android key code words stay English. Defined in: `app/src/main/kotlin/dev/neolao/omniretro/gamepad/PadInputNames.kt`

## PadMapping
| Field | Type | Notes |
|---|---|---|
| inputs | Map<Role, Int?> | the physical input (Android key code) of each role of the console; null only for a shortcut that may be none; no input serves two roles |
| pauseChord | Pair<Int, Int>? | the pause combination (ADR 038), greater key code first (`chordOf`); Select + Start by default; may share inputs with game buttons and Pause, never with another shortcut; null: none |
`Assignment` (result of `assign`): Done(mapping), Taken(role) (the input serves another role), InChord (a shortcut on a key of the combination; nothing changed). `SwapCheck` (result of `canSwap`): Possible, NeedsInput (the holder would be left without an input it needs), InChord. Defined in: `app/src/main/kotlin/dev/neolao/omniretro/gamepad/PadMapping.kt`

## PadsChange
| Field | Type | Notes |
|---|---|---|
| lostPlayers | List<Int> | 1-based players whose pad left, sorted; the game pauses on the first while running |
| portChanged | Boolean | a pad that had a port lost it or got another one; its held input is released |
Returned by `PlayerPads.sync`; a pad's port is its rank among the connected numbered pads, none beyond `playersOf(system, multitap)` (ADR 038, 050). Defined in: `app/src/main/kotlin/dev/neolao/omniretro/game/PlayerPads.kt`

## SaveResult
| Field | Type | Notes |
|---|---|---|
| outcome | SaveOutcome | what the screen must show |
| saveRam | ByteArray? | the save RAM the save took, null when none was taken; the autosave records its hash |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/game/GameSaves.kt`

## StateFile
| Field | Type | Notes |
|---|---|---|
| coreId | String | core that made the state, as `stateOwnerOf` names it (`Core.id`, or `<id>-32bit`); another one reads as `OtherCore`, or unreadable when that core has no display name |
| takenAt | Long | epoch ms, display only |
| srmAtStart | ByteArray? | SHA-256 of the save RAM at session start |
| srmAtWrite | ByteArray? | SHA-256 of the save RAM written with this state |
| png | ByteArray | screenshot, empty when none |
| state | ByteArray | emulator state |
| disc | Int? | index of the disc in the drive when the core had several, else null |
Encoded as magic `OMNISTATE`, version (2; version 1, without the disc field, is still read), length-prefixed fields, SHA-256 footer, into one array sized up front (no intermediate copy). Defined in: `app/src/main/kotlin/dev/neolao/omniretro/state/StateFile.kt`

## StateRead
| Variant | Notes |
|---|---|
| Loaded(file) | decoded state |
| Missing | no file |
| Unreadable(cause) | file present but not decodable; never treated as Missing |
| OtherCore(coreName) | written by another core with a display name, given by `checkedCore`; never loaded |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/state/StateStore.kt`

## StateSummary
| Field | Type | Notes |
|---|---|---|
| coreId | String | core that made the state |
| takenAt | Long | epoch ms, display only |
| png | ByteArray | screenshot, empty when none |
What a list shows of a `StateFile`, without the emulator state (tens of megabytes for a PSP state); `decodeStateSummary` checks the footer like `decodeStateFile` but steps over the state bytes (`StateSummaryDecode`: `Valid(summary)`, `Invalid(reason)`).
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/state/StateFile.kt`

## StateListing
| Variant | Notes |
|---|---|
| Present(summary) | a valid state of this core, as a list row shows it |
| Missing | no file |
| Unreadable(cause) | file present but not decodable, or of the same core at the other width or a core without a name; never treated as Missing |
| OtherCore(coreName) | written by another core with a display name: occupied, never loaded |
Given by `listState`, `listSlots` and `listStates` (pause slots, quick load hint, the library's Save states screen); loading still goes through `StateRead`.
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/state/StateStore.kt`

## ResumeDecision
| Variant | Notes |
|---|---|
| StartFromSave | switch off or no autosave |
| Resume(file) | save RAM missing or matching one of the autosave's hashes |
| AutosaveUnreadable | message, start from the save |
| AutosaveOtherCore(coreName) | message naming the other core, start from the save |
| Choose(file) | save RAM changed since the autosave: the player picks |
| SaveUnreadable | save RAM unreadable: the existing unreadable-save handling applies |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/state/StateStore.kt`

## StateSaving
| Variant | Notes |
|---|---|
| Saved | state written |
| Skipped | autosave not asked (switch off or game not started) |
| Unavailable | no save folder (playing without saving) |
| Failed(cause) | serialize timeout or write failure |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/game/GameStates.kt`

## DisplaySettings
| Field | Type | Notes |
|---|---|---|
| filter | Filter | Auto, Sharp, Smooth, Lcd, Crt; stored by its `id` |
| hdMode | Boolean | on replaces the filter |
| hdQuality | HdQuality | Low, Medium, High; stored by its `id` |
| aspect | AspectRatio | Original, FourThree, SixteenNine, Stretch; stored by its `id` |
| integerScaling | Boolean | whole multiple of the game size on the width in portrait, the height in landscape |
| dsScreens | DsScreensSetting | Nintendo DS screens; only matters to the Nintendo DS |
| sideBands | Boolean | side bands on; only used in landscape with touch controls shown (ADR 027) |
| sideBandWidth | Int | width of each band in % of the content width, 5–30 (`MIN_BAND_PERCENT`, `MAX_BAND_PERCENT`), clamped by `clampBandWidth` |
| picturePosition | PicturePosition | Centred, Top, Bottom; where the picture sits vertically in its slot, stored by its `id`, unknown id → Centred (ADR 028) |
`DEFAULT` = Auto, HD off, Medium, Original, integer scaling off, side bands off at 15 % (`DEFAULT_BAND_PERCENT`), picture position Centred; `defaultDisplayOf(system)` gives 4:3 instead of Original for a Television system; an unknown stored id falls back to that system's default field.
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/display/DisplaySettings.kt`

## DsScreensSetting
| Field | Type | Notes |
|---|---|---|
| portrait | DsOrientationSetting | layout (`DsLayout`: STACKED, SIDE_BY_SIDE, HYBRID, ONE_SCREEN; stored by its `id`) and swap used upright |
| landscape | DsOrientationSetting | same, used turned |
| hybridRatio | DsHybridRatio | HALF (`2`) or THIRD (`3`): how many times the small screen of Big + small fits in the big one |
| gap | DsGap | NONE (`0`), SMALL (`16`), MEDIUM (`32`), LARGE (`64`): native pixels between stacked screens |
`DEFAULT` = portrait Stacked, landscape Side by side, no swap, HALF, NONE. Read from `DsStoredIds` by `dsScreensOf`: a missing or unknown id gives its field's default; a console stored with only the legacy single layout reads "automatic" (or none) as each orientation's default and any other layout and swap as both halves. A game overrides it with `DsOverrides` (one `DsOrientationOverride` per orientation, ratio, gap; null follows the console).
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/display/DsScreens.kt`, `app/src/main/kotlin/dev/neolao/omniretro/options/GameOverrides.kt`

## DsView
| Variant | Fields | Notes |
|---|---|---|
| Stacked | swap: Boolean, gap: DsGap | 256x(384 + gap) |
| SideBySide | swap: Boolean | 512x192 |
| Hybrid | big: DsScreen, ratio: DsHybridRatio | big screen `ratio` times a screen, the other alone in the small slot; 768x384 or 1024x576 |
| OneScreen | shown: DsScreen | 256x192; no touch area when the top screen is shown |
Given by `resolve(setting, landscape, shown)`; the only source of the melonDS layout options (`coreOptions`, every app-owned key each time), the native picture size (`gameSize`) and the touch area (`touchArea`).
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/display/DsScreens.kt`

## PictureLayout
| Field | Type | Notes |
|---|---|---|
| rect | PictureRect | the game view on the screen, in pixels (left, top, width, height) |
| buffer | PixelSize | the surface buffer behind the view: the core's aspect, one to one with the view on the integer axis |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/display/PictureRect.kt`

## GameSize
| Field | Type | Notes |
|---|---|---|
| width | Int | native picture width (GBA 240) |
| height | Int | native picture height (GBA 160) |
| ratioWidth | Int | shape the core shows the picture in; defaults to width (Game Gear 4) |
| ratioHeight | Int | defaults to height (Game Gear 3) |
`aspect` = ratioWidth / ratioHeight. Written in the platform table, since LibretroDroid does not expose the core geometry.
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/rom/RomResolver.kt`

## PausedRedraw
| Variant | Notes |
|---|---|
| Redrawn | the frame was drawn with the new display and the state restored |
| NotRedrawn | no snapshot or no frame in time; the new picture shows on resume |
| RestoreFailed | the frame was drawn but the state could not be put back (one frame ahead) |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/game/PausedRedraw.kt`

## PauseScreen
| Variant | Notes |
|---|---|
| Menu | the panel's entries; Back resumes |
| Grid(mode) | slots to save to or load from; Back → Menu |
| Confirm(mode, slot) | overwrite or load confirmation; Back → Grid |
| Display | filter, HD, aspect ratio and integer scaling controls; Back → Menu |
| ConfirmRestart | restart confirmation; Back → Menu |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/game/PauseNavigation.kt`

## Release
| Field | Type | Notes |
|---|---|---|
| version | Version | from `tag_name`, strict `vX.Y.Z` |
| notes | String | release body, Markdown heading markers removed; "" when none |
| apkUrl | String | `browser_download_url` of `OmniRetro-<tag>.apk`, https only |
| apkSize | Long | bytes, > 0 |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/update/Release.kt`

## UpdateState
| State | Fields | Notes |
|---|---|---|
| Idle | — | nothing shown |
| Checking | origin: CheckOrigin | Launch (silent) or Manual (Settings) |
| UpToDate | installed: Version | shown in Settings |
| Available | release | dialog: Update / Later |
| Downloading | release, received | progress `fraction` 0..1, Cancel |
| Installing | release | the activity opens the installer |
| PermissionNeeded | release | "install unknown apps" not allowed |
| Failed | reason: UpdateFailure, release? | Check (Settings) or Download (dialog), Retry |
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/update/UpdateFlow.kt`

## GameState
| Variant | Fields | Notes |
|---|---|---|
| Loading | — | core and save being prepared |
| Running | — | the only state that forwards the gamepad to the core (`forwardsToCore`) |
| Paused | — | pause panel open, emulation stopped |
| WaitingForGamepad | — | on a television, no pad plays port 0: Running starts when one connects (`mustWaitForGamepad`) |
| ChooseProgress | autosave: StateFile, saveModified: Long?, loaded: ByteArray? | autosave and save RAM differ; the player picks |
| Error | — | the game cannot start |
| SaveUnreadable | — | play without saving, or go back |
| SaveWriteFailed | — | retry, choose another folder, or quit and lose it |
| FolderUnavailable | — | choose the folder again, play without saving, or go back |
| SaveConflict | — | save changed on another device; session progress set aside |
| SaveBackupFailed | — | |
| SaveRejected | wiped: Boolean, fileSize: Int, coreSize: Int | the core refused the save or the game erased it; the original is kept |
Leaving Running for any other state releases the pad (`releasesPad`). Only Running and Loading run the engine (`runsEngine`); the state setter applies it on every change, so every other screen leaves the game frozen and silent.
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/game/GameState.kt`

## Palette
| Field | Type | Notes |
|---|---|---|
| background, surface, surfaceHigh | Long | `0xAARRGGBB` surfaces |
| text, textMuted | Long | text on the surfaces |
| border, outline | Long | outline at least 3:1 (field and outlined-button boundaries) |
| primary, onPrimary, primaryContainer, onPrimaryContainer | Long | accent |
| focus, focusHalo | Long | focus ring and its halo |
| error, onError, success, warning, info | Long | status colours |
Two values, `LightPalette` and `DarkPalette`, mapped onto the Material 3 colour scheme by `OmniRetroTheme`; a JVM test checks the contrast of their pairs.
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/ui/Palette.kt`

## ThemeChoice
| Value | id | Notes |
|---|---|---|
| LIGHT | `light` | light palette |
| DARK | `dark` | dark palette |
| AUTOMATIC | `automatic` | the phone's dark mode; default, and read for a missing or unknown id |
Stored as `theme` in the settings file; the game screen ignores it (always dark).
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/settings/ThemeChoice.kt`

## BiosEntry
| Field | Type | Notes |
|---|---|---|
| system | String | system the BIOS serves (`segacd`) |
| fileName | String | name the core looks for in the system directory |
| size | Long? | bytes; null for a file known by its name only (`neogeo.zip`) |
| crcs | Set<Long> | unsigned CRC32 of each accepted version; empty for a file known by name and size (`firmware.bin`) |
| required | Boolean | true when games do not start without it (Sega CD region BIOS, `syscard3.pce`, `neogeo.zip`) |
One row per file in `BIOS_CATALOG`.
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/bios/BiosCatalog.kt`

## BiosGate
| Variant | Fields | Notes |
|---|---|---|
| Go | — | a BIOS the game may start with is usable in the system directory |
| Missing | fileNames: List<String> | none of the BIOS files the game may start with is on the phone |
| WrongVersion | fileNames: List<String> | one of them is present under its name with other content; wins over Missing |
Decided by `checkDiscBios` before a Sega CD or PC Engine CD launch.
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/bios/DiscBiosGate.kt`

## CoreRequirement
| Variant | Fields | Notes |
|---|---|---|
| Gles3 | — | the phone must do OpenGL ES 3 |
| BundledAssets | archive: String, folder: String, version: String, unpackedBytes: Long | the APK asset `archive` holding the top-level `folder`, unpacked into `<system directory>/<folder>`; `version` is the archive's SHA-256 prefix, written last as the `.assets-version` marker; `unpackedBytes` is the free space needed |
`CORE_REQUIREMENTS` gives the list per core (ADR 034): MUPEN64PLUS_NEXT needs Gles3; PPSSPP needs Gles3 and `BundledAssets("ppsspp.zip", "PPSSPP", "4c4c4fad", 17125388)`; other cores have no row.
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/bios/CoreGate.kt`

## CoreGate
| Variant | Fields | Notes |
|---|---|---|
| Go | — | every requirement of the core is met |
| NeedsGles3 | — | the core needs OpenGL ES 3 and the phone lacks it; the assets are not prepared |
| AssetsFailed | reason: AssetsFailure | `prepareAssets` could not put the bundled files in place (NoSpace, Rejected, Io) |
Decided by `checkCore(core, gles3, prepareAssets)` in `MainActivity.open()` for library and picker launches alike (ADR 034); mapped to `RomResolution.Failure.NeedsGles3` or `CoreFilesFailed`.
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/bios/CoreGate.kt`

## CrashMarker
| Field | Type | Notes |
|---|---|---|
| system, core, romPath, gameName | String | what the game screen was started with |
| launchId | String | tells the launches apart; a screen clears only its own marker |
| pid | Int | the `:game` process that wrote it; 0 for an older marker |
| gameKey, romName | String? | library key and file name; null outside the library |
| gameTitle | String? | name shown to the player (`shownName` falls back to gameName) |
| romUri | String? | document a disc game is read from in place; null for a copied game |
Stored as `game-running.properties` while a core is loaded; read back to offer Restart after a crash.
Defined in: `app/src/main/kotlin/dev/neolao/omniretro/game/CrashMarker.kt`

## SyncRecord (drive flavor)
| Field | Type | Notes |
|---|---|---|
| folder | String | the save folder it was made for (tree URI, or `app`); of no use for another |
| files | Map<SavePath, SyncedFile> | `SavePath(system, name)` → `SyncedFile(md5, localModified?)`, the content both sides had after the last sync |
Stored as `drive/record.json` beside `drive/account.json` (`DriveAccount(refreshToken, lastSyncAt?)`), both app-private and deleted on sign-out.
Defined in: `app/src/drive/kotlin/dev/neolao/omniretro/sync/SyncRecord.kt`, `app/src/drive/kotlin/dev/neolao/omniretro/sync/DriveAccountFile.kt`
