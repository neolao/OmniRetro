<h1 align="center">OmniRetro</h1>

<p align="center"><b>Your retro games from 23 systems in one Android library, on a phone, a handheld or a TV, with every emulator included.</b></p>

<p align="center">
  <a href="https://github.com/neolao/OmniRetro/releases/latest"><img src="https://img.shields.io/github/v/release/neolao/OmniRetro?style=for-the-badge&label=Download&color=6A3DE8" alt="Download the latest release"></a>
</p>

<p align="center">
  <a href="https://neolao.github.io/OmniRetro/">Website</a> ·
  <a href="https://neolao.github.io/OmniRetro/fr/">Site en français</a> ·
  <a href="CHANGELOG.md">What's new</a> ·
  <a href="#help">Help</a>
</p>

<p align="center">
  <img src="site/images/landscape.webp" width="69%" alt="The city-building game uCity in landscape, with the touch controls on each side of the picture">
  <img src="site/images/home-en.webp" width="14%" alt="The OmniRetro home screen: recent games and favorites as large cards">
</p>

Android 6 or later. No ads, no account. OmniRetro comes with no game and no BIOS file: use your own.

## Highlights

- **One library**: choose your game folders, and OmniRetro finds the games, names them, sorts them by system and adds their box art.
- **Pick up where you left off**: quit in the middle of a level and the game resumes right there. Add a quick save and four slots per game, and rewind on most systems.
- **Touch controls that fit your thumbs**: each console has its own pad on the screen, and every button can be moved and resized. Tilt can steer too.
- **Gamepads**: map each button per console, and play with up to four gamepads on home consoles.
- **Android TV**: browse with the remote, play with a gamepad.
- **Your saves are plain files**: they are named as RetroArch names them, in a folder you choose, so a tool like Syncthing can share them between devices. A save changed elsewhere while you play is never overwritten.
- **The picture you like**: LCD and CRT filters, an HD mode, aspect ratios, and several layouts for the two Nintendo DS screens.
- **Another emulator for a console?** Choose one installed on your device, and its games open straight in it.
- **In English and French**, with light and dark themes.

## Consoles

| Console | Files | Good to know |
|---|---|---|
| NES | `.nes` | |
| Super Nintendo | `.sfc` `.smc` | |
| Nintendo 64 | `.z64` `.n64` `.v64` | Needs OpenGL ES 3; no rewind |
| Game Boy | `.gb` | |
| Game Boy Color | `.gbc` | |
| Game Boy Advance | `.gba` | |
| Nintendo DS | `.nds` | No rewind |
| Master System | `.sms` | |
| Mega Drive | `.md` `.gen` `.smd` `.bin` | `.bin` needs a [console folder](#name-the-folders-of-disc-and-arcade-games) |
| Game Gear | `.gg` | |
| Sega CD | `.chd` `.cue` `.m3u` | Needs a [console folder](#name-the-folders-of-disc-and-arcade-games) and a [BIOS](#bios-files) |
| PlayStation | `.chd` `.cue` `.pbp` `.m3u` | Needs a [console folder](#name-the-folders-of-disc-and-arcade-games) |
| PSP | `.iso` `.cso` `.pbp` | Needs OpenGL ES 3; no rewind |
| Atari 2600 | `.a26` `.bin` | `.bin` needs a [console folder](#name-the-folders-of-disc-and-arcade-games) |
| Atari 7800 | `.a78` `.bin` | `.bin` needs a [console folder](#name-the-folders-of-disc-and-arcade-games) |
| Atari Lynx | `.lnx` `.lyx` | |
| PC Engine | `.pce` | |
| PC Engine CD | `.chd` `.cue` `.m3u` | Needs a [console folder](#name-the-folders-of-disc-and-arcade-games) and a [BIOS](#bios-files) |
| Neo Geo Pocket | `.ngp` | |
| Neo Geo Pocket Color | `.ngc` | |
| WonderSwan | `.ws` | |
| WonderSwan Color | `.wsc` | |
| Arcade | `.zip` | FinalBurn Neo romsets; Neo Geo games need a [BIOS](#bios-files) |

A cartridge game can also stay in a `.zip`.

## Get started

1. On your Android device, open the [latest release](https://github.com/neolao/OmniRetro/releases/latest) and download the `.apk` file **without** `-32bit` in its name. If Android refuses to install it, as on some TVs, take the one ending in `-32bit`.
2. Open the file. Android asks once for the permission to install apps from your browser.
3. Open OmniRetro. A short setup asks for three folders, and each step can be skipped:
   - **your ROM folders**, where your games are, subfolders included;
   - **your save folder**, where saves are written (without one, they stay in the app);
   - **your BIOS folder**, if you have BIOS files.
4. Tap a game to play. Press Back to pause, save, change the display or quit.

OmniRetro tells you when a new version is out. The folders can be changed later in **Settings**.

### Name the folders of disc and arcade games

Most games are recognized wherever they are. A few file types exist on several consoles, so the name of their folder tells which one it is:

| Games | Name their folder, for example |
|---|---|
| PlayStation | `psx` or `PlayStation` |
| Sega CD | `segacd` or `Mega CD` |
| PC Engine CD | `pcecd` or `TurboGrafx-CD` |
| `.bin` of a Mega Drive, Atari 2600 or Atari 7800 | `megadrive`, `atari2600`, `atari7800` |
| Arcade | `arcade` or `fbneo` |

```
Games/                  <- your ROM folder
├── Any Game.gba
├── snes/Another Game.sfc
├── psx/Disc Game.chd
└── arcade/romset.zip
Saves/                  <- your save folder
└── snes/Another Game.srm
```

### Saves

OmniRetro makes one subfolder per console in your save folder. A save is named after the game file, as in `snes/Another Game.srm`. PSP saves are folders named by the code of the game, as on a real PSP: `psp/PSP/SAVEDATA/ULUS00000`.

### BIOS files

Most games need none. These do, and the file goes in your BIOS folder or in a ROM folder:

| Games | File |
|---|---|
| Sega CD | `bios_CD_U.bin` (USA), `bios_CD_E.bin` (Europe) or `bios_CD_J.bin` (Japan), matching the game's region |
| PC Engine CD | `syscard3.pce` (Super System Card 3) |
| Neo Geo, under Arcade | `neogeo.zip` |

**BIOS files** in **Settings** lists the files each console can use, and says which ones were found.

## Help

- **No game shows up?** Check the folder in **Settings**, then choose **Rescan**. For a disc game, check [the name of its folder](#name-the-folders-of-disc-and-arcade-games).
- **A game does not start?** The message says what is missing, such as a BIOS, a disc file or an arcade romset.
- **Something else?** [Open an issue](https://github.com/neolao/OmniRetro/issues) with your device, its Android version, the console and what happened. Please do not attach games or BIOS files.

## Every feature in detail

<details>
<summary>Show all the features and the user guide</summary>

<!-- vibe:begin:features -->
## Features

- The app is in English and French: it follows the phone's language (French on a phone set to French, English for any other language), and on Android 13 and later OmniRetro's language can also be chosen on its own in Android's app settings. Sizes and percentages are written the French way in French (« 4,2 Mo », « 50 % »). Emulator options, update notes, game names and the labels printed on the consoles (A, B, Start, Select…) stay as they are, and touch profiles saved before keep their names.
- A short setup on first launch asks for your ROM folders, your save folder and your BIOS folder, explains what each is for, and lets you skip any of them. It comes back at each launch until a ROM folder is added, and **Set up again** in **Settings** reopens it.
- Add your ROM folders in **Settings**: the Game Boy Advance, NES, Super Nintendo, Game Boy, Game Boy Color, Mega Drive, Master System, Game Gear, Nintendo DS, Atari 2600, Atari 7800, Atari Lynx, PC Engine, Neo Geo Pocket, Neo Geo Pocket Color, WonderSwan, WonderSwan Color, PlayStation, Sega CD, PC Engine CD, Nintendo 64 and PSP games they hold, in subfolders and zips too, are listed by their name from the libretro database (or by file name when unknown; a PlayStation, PSP or Sega CD disc is recognized by the serial number it holds). A tap starts the game.
- The home screen has four tabs: **Home** shows the 10 games you launched last and all your favorites (or every game until you have launched or starred one), **Systems** lists each system with its number of games and opens its games, **Search** finds games as you type (every word, in any order, ignoring case and accents), and **Settings** holds the settings.
- Long-press a game to open its menu: **Play**, add it to or remove it from your favorites, or **Save states**, which shows the game's four slots, its quick save and its autosave with their screenshot and date and deletes one after a confirmation. The in-game save is never deleted. If a tool such as Syncthing shares your save folder, it carries the deletion to your other devices like any deleted file.
- A star on each game adds it to your favorites or removes it. Favorites and recent games stay on this phone, survive a restart and follow a game that is moved or renamed; a game that could not start is not added to the recent games.
- Each game shows its box art, downloaded once over HTTPS from the libretro thumbnails and kept on the phone, or a coloured tile with a few letters of its title. **Download covers** in **Settings** turns the downloads off. To use your own picture instead, choose **Choose cover image** in the game's menu (long press); **Remove custom cover** brings the automatic one back. Games with no libretro cover can get one from ScreenScraper, found by the content of the game: set **Covers from ScreenScraper** to **Automatic** in **Settings** and, if you have one, type the login and password of your ScreenScraper account. The option only shows in an app built with a ScreenScraper developer access. Covers found stay on the phone until you choose **Delete ScreenScraper covers**; if ScreenScraper is out of quota, closed or refuses the access, Settings says so and the library goes on with the covers it has. Once its daily quota is used up, OmniRetro asks nothing more for 24 hours; a game it has no cover for is asked again after 30 days, and a game ScreenScraper gives no answer for after 24 hours. This automatic search does not cover arcade games. To look for a cover yourself, set it to **On demand** or **Automatic** and choose **Search for a cover** in the game's menu: it searches ScreenScraper by name, for any game, and you pick one of the covers found. **Search for missing covers** in **Settings** asks for the whole library at once, by content, for the games that have no cover (arcade games excepted). Your covers stay on this device: they are not in the save folder, nor in an exported config.
- The list follows your folders: games added or removed, for example by Syncthing, show up or disappear each time you come back to the home screen. While it looks, the home screen shows "Looking for games… N found", and games appear in the list as they are found. A folder that cannot be reached is flagged in Settings and can be chosen again; its games come back once it is reachable.
- Play Game Boy Advance (`.gba`), NES (`.nes`), Super Nintendo (`.sfc`, `.smc`), Game Boy (`.gb`), Game Boy Color (`.gbc`), Mega Drive (`.md`, `.gen`, `.smd`), Master System (`.sms`), Game Gear (`.gg`), Nintendo DS (`.nds`), Atari 2600 (`.a26`), Atari 7800 (`.a78`), Atari Lynx (`.lnx`, `.lyx`), PC Engine (`.pce`), Neo Geo Pocket (`.ngp`), Neo Geo Pocket Color (`.ngc`), WonderSwan (`.ws`) and WonderSwan Color (`.wsc`) games, or a `.zip` holding one, with sound; the emulators are included in the app. A `.gb` file is listed under Game Boy and a `.gbc` under Game Boy Color, and a Super Nintendo or PC Engine dump with a 512-byte copier header is recognized like the original. WonderSwan games played with the console held upright are set per game under **Console held** (Horizontally or Vertically) in the pause menu's **Game options**: Vertically turns the picture upright and the touch controls with it, each way keeping its own touch layout. A `.bin` file is listed as a Mega Drive, Atari 2600 or Atari 7800 game when a folder above it, or the ROM folder itself, is named like the console (Mega Drive, Genesis, MD, Atari 2600, VCS, Atari 7800, …), and Atari 7800 and Lynx dumps are recognized with or without their header. Any `.md` file counts as a Mega Drive game, so a `README.md` may show up as a game that does not start, and `.smd` games may show under their file name. Nintendo DS games are played with the stylus on the lower screen (with or without a gamepad), in the screen layout chosen under **Settings** > **Systems** > **Nintendo DS** or per game in the pause menu, separately for portrait and landscape (Stacked, with an optional gap between the screens; Side by side; Big + small, the small screen half or a third of the big one; One large screen, switched with a touch button, a pause menu entry or a gamepad button; each with Swap screens); in landscape the screens fill the display and the touch controls sit on top; rewind is not offered for them.
- Play arcade games (FinalBurn Neo romsets) with sound; the emulator is included in the app. A `.zip` in a folder named `arcade` or `fbneo`, or a `.zip` named after an FBNeo game that holds no other console's game, is listed under **Arcade** with the game's real name. A clone whose parent romset is missing from the same folder, a Neo Geo game without `neogeo.zip`, or a romset that is incomplete or of another version than FBNeo expects does not start and says why. Vertical games are shown upright.
- Play PlayStation games in CHD (`.chd`), CUE/BIN (`.cue` with its `.bin` files) or PBP (`.pbp`) format and Sega CD and PC Engine CD games in CHD or CUE/BIN format, with sound, saves, save states and rewind; the emulators are included in the app. A disc game is listed when a folder above it, or the ROM folder itself, is named like the console (PlayStation, PSX, PS1, Sega CD, Mega CD, PC Engine CD, TurboGrafx-CD, …), and it is read straight from the folder without being copied (a `.chd` inside a `.zip` is extracted first; a `.cue` inside a `.zip` is not supported). A `.pbp` outside a PlayStation folder is a PSP game. A game on several discs shows once, under its name without "(Disc N)", when it comes with an `.m3u` list or with files named "(Disc 1)", "(Disc 2)"…; PlayStation, PSP and Sega CD games show their real title and cover whatever their file name, when the disc is a `.cue`, `.chd` or `.iso` whose serial number is known; **Change disc** in the pause menu switches discs, save states remember the disc in the drive, and all discs share one save (an existing save of disc 1 is taken over). A missing `.bin` or disc stops the launch with a message naming the file. A disc whose number is unknown or shared by several games, a PC Engine CD game, a `.pbp`, a `.cso` and a zipped disc are listed by their file name. A PlayStation game starts without its BIOS and uses it when found. A Sega CD game needs the BIOS of its region, read from its name (`(USA)`, `(Europe)`, `(Japan)`; any of the three when the name gives none): without it, or with a file that is not the right version, it does not start and the message names the file and where to put it.
- Play Nintendo 64 (`.z64`, `.n64`, `.v64`, or a `.zip` holding one) and PSP (`.iso`, `.cso`, `.pbp`) games with sound, saves and save states, without a BIOS; the emulators are included in the app and need a phone with OpenGL ES 3 (on another phone the game does not start and a message says so). A PSP `.iso` or `.cso` is read straight from the folder without being copied; a `.pbp` is copied first. The first PSP game unpacks the PSP system files once, while it loads; if that fails or is interrupted it is done again at the next PSP launch, and a failure shows its reason. Rewind is not offered for these two consoles. The touch controls have the console controller's analog sticks: one on Nintendo 64 and PSP, two on PlayStation, which now plays as a DualShock. A stick centres where your thumb lands, pushes harder the further you move, keeps your thumb even outside its circle without pressing other buttons, and returns to neutral when you lift it; a knob shows where it is, and the D-pad stays, smaller, above it. Sticks can be moved, resized and hidden like the other buttons; stick presses (L3, R3) are on a gamepad only.
- Open a game from your phone's files and play it.
- Play with a connected gamepad, and use the whole app with it or with a TV remote: the D-pad moves a clearly visible selection, A selects, B goes back, L and R switch the home screen tabs and Y (or Menu on a remote) opens a game's menu. In **Settings** > **Systems** > a console > **Gamepad**, choose which gamepad button does each of the console's buttons and each shortcut (Pause, on Back at first; fast forward; rewind; the Nintendo DS screen switch): pick a row and press the button, triggers and Back included, or wait 5 seconds to cancel. A button already used offers to swap, each gamepad model keeps its own mapping per console, a gamepad never set up plays with the default buttons, and **Reset** brings a console back to them.
- Use it on an Android TV: OmniRetro appears in the TV's launcher, and the library and settings are used with the remote (hold OK on a game to open its menu). Games are played with a gamepad: without one, a message asks to connect it, and the game starts as soon as it is there. The settings that need a touchscreen are hidden. A TV or streaming stick whose Android is 32-bit takes the `-32bit` APK of the release; Nintendo 64, PSP and Nintendo DS games may be slow there, and the app says so before it starts one. For some consoles (Mega Drive, PlayStation, Arcade and others), a save state made on a 32-bit device does not load on a 64-bit one, nor the reverse; in-game saves work on both.
- No folder picker on your device, as on many TVs? OmniRetro shows its own folder browser, after asking for the access to files. **Open ROM** and the import and export of a game's config are hidden on such a device.
- Play together with one gamepad per player on home consoles: two players on Master System and Atari 2600/7800, up to four on NES, Super Nintendo, Mega Drive, PC Engine, PC Engine CD, PlayStation, Sega CD, Nintendo 64 and Arcade, in the games that support it. On Super Nintendo, PlayStation, Mega Drive and Sega CD, players 3 and 4 needed an adapter plugged into the console: choose it once per game in the pause menu, under **Game options** > **Players 3 and 4** (**Multitap**; on Mega Drive and Sega CD, **Team Player** or **4-Way Play**, depending on the game). Leave it on **None** for a game for two: with it, player 2 may stop working. Some Mega Drive cartridges (J-Cart) need no adapter. If the game does not see players 3 and 4, restart it. Gamepads are players 1 to 4 in the order Android numbers them (usually the order they were connected), each with the console's own controller (6-button pad on Mega Drive, DualShock on PlayStation); on handheld consoles only the first gamepad plays. If a player's gamepad disconnects during a game, the game pauses and says which player lost it; when player 1's gamepad leaves, the remaining one becomes player 1. A pause combination, Select + Start unless changed, opens the pause menu from any gamepad, in addition to the Pause button; change the combination in the console's **Gamepad** screen by pressing the two buttons together (a button already used by a shortcut is refused, and **Reset to Select + Start** brings the default back).
- Choose **Light**, **Dark** or **Automatic** (the default, which follows your phone) under **Appearance** in **Settings**; the change applies at once. The game screen, its pause menu and the touch controls editor always stay dark. While you play, the Android navigation and status bars are hidden so the game uses the whole screen (keeping clear of the camera notch); a swipe from the screen edge shows them for a moment, and the keyboard brings the navigation bar back while you type. In landscape and on wide screens the home screen tabs sit in a side rail, and **Settings** groups its options by topic.
- No gamepad? On-screen touch controls show exactly the buttons of the console you play (D-pad with diagonals, A, B, Start, Select, plus L and R on the Game Boy Advance, and X, Y, L and R on the Super Nintendo, with A, B, X and Y in a diamond; the Mega Drive shows A, B and C in a row and Start, the Master System and Game Gear 1, 2 and Start, the Nintendo DS gets the Super Nintendo buttons, the Atari 2600 Fire, Reset, Select and the difficulty switch (Diff A, Diff B), the Atari 7800 1, 2, Pause and Select, the Atari Lynx A, B, Option 1, Option 2 and Pause, the PC Engine and PC Engine CD I, II, Select and Run, the Neo Geo Pocket A, B and Option, and the WonderSwan its X pad as D-pad, its Y1–Y4 pad, A, B and Start (held vertically: the Y pad as D-pad, X1–X4, A and B), an arcade game the D-pad, the buttons it uses (numbered 1 to 6), Coin and Start, the PlayStation ✕, ○, □, △, L1, R1, L2, R2, Start and Select, the Sega CD the Mega Drive buttons, the Nintendo 64 A, B, Z, L, R, Start and a C-button cross, and the PSP ✕, ○, □, △, L, R, Start and Select; a connected gamepad gets the 6-button Mega Drive pad) sit beside the game picture, below it in portrait and on its sides in landscape. Several buttons work at once, a spot between A and B presses both, and the controls hide as soon as a gamepad is connected. Each press gives a short vibration, which **Vibrate on touch** in **Settings** turns off.
- Make the touch controls your own: **Touch controls** in the pause menu lets you move each button, resize it from half to double its default size and set the controls' opacity, over the frozen game. The layout is kept per system and per orientation on this phone (on the Nintendo DS, per screen layout too), and each touch profile keeps its own opacity, so portrait and landscape can differ (an opacity set before this version applies to every profile until you change it); **Reset** brings back the default layout, and **Cancel**, Back or the gamepad B button discard your changes after a confirmation. Two overlapping buttons are both pressed by a touch on their shared area, and while editing, a button stops just below the editing panel instead of going under it. Without dragging, the two arrows at the top select each button in turn; with a gamepad, **Move** then lets the D-pad move it, until you press the button again. While you drag a button, it snaps into line with the centres and edges of the other buttons and with the edges and middle of the screen, a guide line shows the alignment, and a light tick confirms it when **Vibrate on touch** is on; drag a little further to place it freely. The **Size** slider snaps to 100% and to the size of buttons of the same shape. **Snap to guides: on**, under the sliders, turns snapping off; it is on again each time the editor opens.
- Feel the game: Game Boy, Game Boy Color, Game Boy Advance, Nintendo 64 and PlayStation games that rumble make your gamepad vibrate (when it has a vibration motor), or the phone when you play with the touch controls. The vibration stops while the game is paused and comes back when you resume. **Game vibration** in **Settings** turns it off. On Nintendo 64, pick the Rumble Pak in the console's emulator options.
- Steer by tilting the phone: in the pause menu's **Game options**, **Tilt control** lets the tilt drive the D-pad, or the left stick on PlayStation, Nintendo 64 and PSP, for that game only, and **Tilt sensitivity** sets how far to tilt (5° to 45°). The replaced touch control is hidden while tilt is on; **Recalibrate tilt** in the pause menu sets the rest position to the way you hold the phone. Tilt works with the touch controls, not with a gamepad.
- Play a console's games in another emulator app installed on the phone: pick it under **Emulator** in the console's settings, among the known emulators of that console; a game then opens straight in it.
- Pick the built-in emulator of the Game Boy and the Game Boy Color in the same **Emulator** row: Gambatte (the default) or mGBA. The in-game save is the same for both; a save state is loaded only by the emulator that made it, and the lists name the other one.
- Pin a game to the phone's home screen from its menu (**Add to home screen**) and start it in one tap.
- Pause a game with Back (the pause menu shows the game's name as the library lists it; a game opened from the phone's files shows its file name) to quick save, quick load, or save to and load from 4 slots, each showing a screenshot and its date; saving over a slot or loading one asks first. Leaving a game keeps its exact state, and reopening it picks up where you left off (**Resume where I left off** in **Settings**, on by default). States are kept in the save folder next to the save, so they sync too; if the save changed on another device since, you choose which progress to play.
- From the same pause menu, **Restart** starts the game over from the beginning (after a confirmation; your in-game save is kept), and **Display** changes how the picture looks: a filter (Auto, Sharp, Smooth, LCD or CRT; Auto gives LCD on handhelds and CRT on the NES, Super Nintendo, Mega Drive and Master System) or an HD mode with Low, Medium or High quality. The paused picture is redrawn at once, and the same choice is in **Settings** under **Systems**, on the console's own screen, next to its core options and default touch profile.
- Choose how the picture fills the screen, per system, in **Settings** or in the pause menu's **Display**: its original shape, 4:3 (the default for the NES, Super Nintendo, Mega Drive, Master System, Atari 2600 and Atari 7800, as on a TV, and the Game Gear's own shape), 16:9 or stretched, and an integer scaling for sharp pixels: the width in portrait, or the height in landscape, is a whole multiple of the game's size, the other side follows the chosen shape, and the picture is centred. In the pause menu the frozen picture changes at once.
- **Side bands** keep the picture out of a band on each side of the screen in landscape: turn them on per system in **Settings** or the pause menu's **Display**, or per game in **Game options**, and choose their width with a slider, from 5 to 30% of the screen width on each side (15% at first). The picture keeps its shape between the two bands; the touch controls stay where they are and may still cover it. They are off by default and do nothing in portrait or with a gamepad connected.
- **Picture position** puts the game picture at the top or bottom of the room it has instead of centring it: choose Centred, Top or Bottom per system in **Settings** or the pause menu's **Display**, or per game in **Game options**. It works in portrait and landscape and with a gamepad; the picture keeps its size and shape and stays between the side bands.
- Your in-game saves are kept: they are written each time you leave the game screen, named after the game file (`<game>.srm`, as RetroArch does), and never replaced by a half-written file. A Sega CD game has its own `<game>.brm`, which RetroArch reads too when its Genesis Plus GX option "CD System BRAM" is set to one file per game; saves on the Sega CD backup cartridge, unplugged at first, are not kept in the save folder. PSP saves keep the folders of a real PSP (`psp/PSP/SAVEDATA/<game code>`), which PPSSPP reads.
- Choose where saves are kept in **Settings**, for example a folder Syncthing shares with a RetroArch-based handheld: saves go in one subfolder per system (`gba/<game>.srm`) and are read fresh at each game start.
- When you choose a folder, the saves already in the app can be copied there; a save already in the folder is not replaced.
- Coming from DeSmuME? Put its `.dsv` save next to your saves (`nds/<game>.dsv`): when that Nintendo DS game has no save yet, OmniRetro asks whether to use it, then turns it into a regular save. The `.dsv` file is never changed or deleted, an existing save is never replaced, and a file that is not a DeSmuME save is left as it is with a short message.
- A save changed on another device while you play is never overwritten: your progress is set aside in the app and you are told. Syncthing conflict copies are ignored.
- If a save cannot be read or written, or the chosen folder cannot be reached, a message names the game and lets you decide (choose a folder, play without saving, retry, or quit).
- Choose a BIOS folder in **Settings** under **BIOS folder** (or in the third, skippable step of the first-launch setup), for example the `bios` folder of a handheld synced with Syncthing. BIOS files are recognized by their content whatever their name (the Nintendo DS `firmware.bin`, which differs on every console, by its name and size), in that folder and in your ROM folders, each time the app opens. **BIOS files** in **Settings** lists, for each playable system (Game Boy Advance, Game Boy, Game Boy Color, Mega Drive, Master System, Game Gear, Nintendo DS, Atari 7800, Atari Lynx and PlayStation, all optional; the Sega CD BIOS of each region, `bios_CD_U.bin`, `bios_CD_E.bin` and `bios_CD_J.bin`, required for the games of that region; the PC Engine CD `syscard3.pce` (Super System Card 3), required for all its games; and the Neo Geo BIOS `neogeo.zip` under Arcade, required for Neo Geo games and recognized by its name), whether its BIOS is found (and where), missing (optional: games still run without it) or not the right version. A BIOS that is found is used by the games. The Game Boy and Game Boy Color emulator reads its BIOS when the game starts, and the Mega Drive, Master System and Game Gear emulator uses its BIOS from the first launch, as does the Nintendo DS emulator. A BIOS file in a ROM folder is never listed as a game. A folder that can no longer be reached is flagged and can be chosen again, and **Remove** stops using it without touching its files.
- The released app tells you when a newer version is out: at launch, at most once a day, and from **Check now** in **Settings**. The message shows the new version, its download size and what's new; **Update** downloads it with a progress bar and **Cancel**, then opens the Android installer (Android asks once for the permission to install apps), and **Later** asks again at the next launch, even offline. The **Check automatically** switch in **Settings**, on by default, turns the launch check off. The debug app never checks.
- OmniRetro has its own launcher icon, with a themed (monochrome) variant on recent Android versions.
- A file OmniRetro cannot play is refused with a message naming it; a damaged game shows an error screen instead of crashing.
<!-- vibe:end:features -->

<!-- vibe:begin:usage -->
## Usage

1. Open OmniRetro: the setup asks for the folder holding your games (for example the synced `roms` folder of your handheld) with **Add folder**, then **Next**, for the folder where saves go with **Choose folder**, then for the folder holding your BIOS files, then **Done**. Any step can be skipped. Later, ROM folders are added in **Settings** under **ROM folders**.
2. On the **Home** tab, tap a game: it starts. Find others in the **Systems** tab, or type part of a title in the **Search** tab; tap the star of a game to keep it in your favorites on **Home**. To play a single file instead, tap the **Open ROM** icon (+) at the top of **Home** and pick a `.gba` file, or a `.zip` holding one.
3. Without a gamepad, play with the touch controls drawn on the screen; connect a gamepad and they disappear. Press Back to pause: the menu saves or loads a state, restarts the game, changes the picture filter and its shape, or opens **Touch controls** to move and resize the on-screen buttons (drag a button, use **Size** and **Opacity**, then **Done**), and **Quit** leaves the game after writing its in-game save and the state to resume from.
4. To keep saves in a folder of your choice, open the **Settings** tab, then **Choose folder** under **Save folder**, and pick the folder. To use your BIOS files, tap the row under **BIOS folder** and pick the folder that holds them; the row **BIOS files** below says how many were found and opens the list.
5. To update OmniRetro, tap **Update** when the app offers a new version, or tap **Check now** in the **Settings** tab, then confirm in the Android installer.
6. To stop listing a folder's games, tap **Remove** next to it in the **Settings** tab: the files themselves are not deleted. **Rescan**, under the folders, looks for new or removed games right away.

For development:

- Run the tests: `./gradlew testStandardDebugUnitTest testDriveDebugUnitTest`
- Check the code style: `./gradlew ktlintCheck`
<!-- vibe:end:usage -->

</details>

## For developers

<details>
<summary>Build the app, sign it, and publish it with GitHub</summary>

<!-- vibe:begin:install -->
## Installation

Prerequisites: JDK 17 and the Android SDK (platform 35) with NDK 27.0.12077973 and CMake 3.22.1 (the emulator engine, LibretroDroid, is built from source).

1. Clone with its submodules: `git clone --recurse-submodules <repository>`, or in an existing clone `git submodule update --init --recursive`
2. Point Gradle to the SDK: `echo "sdk.dir=$ANDROID_HOME" > local.properties`
3. Build the debug APK: `./gradlew assembleStandardDebug`. It is for 64-bit devices; for a device whose Android is 32-bit (some TVs and TV boxes), add `-Pomniretro.32bit`, which works for the release APK too.
4. Find it in `app/build/outputs/apk/standard/debug/`, then install it on a device with `adb install`. The debug app is named "OmniRetro debug" and installs next to the release app.

### Release APK

The release APK is signed with your own key, which never goes in the repository.

1. Create the keystore once, outside the repository: `keytool -genkeypair -v -keystore ~/omniretro.jks -alias omniretro -keyalg RSA -keysize 4096 -validity 36500`
2. **Back up the keystore and its passwords.** Without them, no update of the installed app is possible.
3. Give the four values as Gradle properties (for example in `~/.gradle/gradle.properties`) or as environment variables; a property wins over the variable:

   | Value | Gradle property | Environment variable |
   |---|---|---|
   | Keystore file path (absolute, or starting with `~/`) | `omniretro.storeFile` | `OMNIRETRO_STORE_FILE` |
   | Keystore password | `omniretro.storePassword` | `OMNIRETRO_STORE_PASSWORD` |
   | Key alias | `omniretro.keyAlias` | `OMNIRETRO_KEY_ALIAS` |
   | Key password | `omniretro.keyPassword` | `OMNIRETRO_KEY_PASSWORD` |

   With the default PKCS12 keystore, the key password is the keystore password: give the same value twice.

4. Build: `./gradlew assembleStandardRelease`. It fails at once, naming each missing or empty value, or the keystore path when no file is there.
5. Find `app-standard-release.apk` in `app/build/outputs/apk/standard/release/`.

### Google Drive build

A separate build syncs saves and save states with Google Drive. It is not published: the released app holds none of it, and this build does not update itself. It needs a Google client of your own:

1. In the [Google Cloud console](https://console.cloud.google.com/), create a project and enable the **Google Drive API**.
2. Set up the consent screen with the scope `https://www.googleapis.com/auth/drive.file` (only the files the app creates). While its status is **Testing**, Google ends each sign-in after 7 days: publish it to stay signed in.
3. Create an OAuth client of type **TVs and Limited Input devices**, and give its values as the Gradle properties `omniretro.drive.clientId` and `omniretro.drive.clientSecret` (or the variables `OMNIRETRO_DRIVE_CLIENT_ID` and `OMNIRETRO_DRIVE_CLIENT_SECRET`), outside the repository. They end up in the APK.
4. Build with `./gradlew assembleDriveDebug` (or `assembleDriveRelease`) and find the APK in `app/build/outputs/apk/drive/`. Without the values it still builds, but cannot sign in.

In **Settings**, under **Google Drive**, choose **Sign in with Google**, open the page shown on any device and enter the code. The saves go to the `OmniRetro` folder of your Drive. Deleting a save on one side does not delete it on the other. PSP in-game saves are not sent to Drive.

### ScreenScraper access

ScreenScraper answers only an app that has a developer access, asked for on [its forum](https://www.screenscraper.fr/forumsujets.php?frub=12&numpage=0). To build with one, give it as the Gradle properties `omniretro.screenscraper.devId` and `omniretro.screenscraper.devPassword` (or the variables `OMNIRETRO_SCREENSCRAPER_DEV_ID` and `OMNIRETRO_SCREENSCRAPER_DEV_PASSWORD`), outside the repository. It ends up in the APK, where it can be extracted. Without it the app still builds and does not offer ScreenScraper; with only one of the two values the build fails.

### APKs built by GitHub

No Android toolchain is needed to get the app:

- **Latest debug APK**: every push to `main` builds one. Open the repository's **Actions** tab, the latest **Build APK** run, and download `omniretro-debug-…` (a zip holding `app-debug.apk`; GitHub keeps it 90 days), or `omniretro-debug-32bit-…` (holding `app-debug-32bit.apk`) for a 32-bit device.
- **Release APK**: pushing a version tag (for example `git tag v0.2.0 && git push origin v0.2.0`) publishes a GitHub release with two APKs signed with your release key: `OmniRetro-v0.2.0.apk` for 64-bit devices and `OmniRetro-v0.2.0-32bit.apk` for those Android refuses the first one on, such as some TVs. Later updates pick the right one by themselves. Its description is the version's section of `CHANGELOG.md`, ending with a link to every change since the previous version; without such a section, GitHub writes the notes and the run log shows a warning. Re-running the workflow, or a release created before it, keeps its description and only replaces the APKs. Without the release secrets the build fails with the list of missing secrets and publishes nothing.

Secrets to set once (repository **Settings → Secrets and variables → Actions**, or `gh secret set NAME`):

| Secret | Value |
|---|---|
| `OMNIRETRO_KEYSTORE_BASE64` | the release keystore as one line of base64: `base64 -w0 ~/omniretro-keys/release.jks` |
| `OMNIRETRO_STORE_PASSWORD`, `OMNIRETRO_KEY_PASSWORD` | the release keystore password (twice with PKCS12) |
| `OMNIRETRO_KEY_ALIAS` | the release key alias |
| `OMNIRETRO_DEBUG_KEYSTORE_BASE64`, `OMNIRETRO_DEBUG_STORE_PASSWORD`, `OMNIRETRO_DEBUG_KEY_ALIAS`, `OMNIRETRO_DEBUG_KEY_PASSWORD` | optional, the same for a fixed debug key, so each new debug APK installs as an update over the previous one |
| `OMNIRETRO_SCREENSCRAPER_DEV_ID`, `OMNIRETRO_SCREENSCRAPER_DEV_PASSWORD` | optional, the ScreenScraper developer access; without them the APKs do not offer ScreenScraper |

A fixed debug key can also sign local debug builds: give the Gradle properties `omniretro.debug.storeFile`, `omniretro.debug.storePassword`, `omniretro.debug.keyAlias`, `omniretro.debug.keyPassword` (or the variables `OMNIRETRO_DEBUG_STORE_FILE`…). Without them, debug builds use the machine's default debug key.

### Website

The site is made from `site/` and published on GitHub Pages at each change of it, of the app's texts, and after each release. Its version, download links and list of consoles are filled in by the build: only the texts (`site/texts/`, one file per language) and the screenshots (`site/images/`) are written by hand. To see it locally:

1. `gh release view --json tagName,assets > /tmp/release.json`
2. `python3 site/build.py /tmp/release.json /tmp/site`
3. `python3 -m http.server --directory /tmp/site`

Its tests: `python3 -m unittest discover site`.

### Automatic checks

Every push runs two checks on GitHub; their results are in the repository's **Actions** tab, and a failure sends an email.

- **CI**: the lint, the unit tests and the debug builds, with and without Google Drive; the usual one must hold no Google code.
- **Vulnerability scan**: the exact libraries used by the app and its build tools, as locked in the Gradle lockfiles (`*.lockfile`), are checked against known advisories. A High or Critical one fails the check; the others are listed in the run summary, and one without a severity score raises a warning. The scan also runs every Monday.

When a library changes, refresh the locked versions: `./gradlew buildEnvironment :app:dependencies :libretrodroid:dependencies --write-locks`. A patched version can be forced over the one a build tool bundles in `gradle/security-overrides.properties`. An advisory with no fix, or with no effect on the app, can be accepted until a date in `osv-scanner.toml`; the check fails again after that date.
<!-- vibe:end:install -->

<!-- vibe:begin:docs-index -->
## Documentation

No additional documentation yet.
<!-- vibe:end:docs-index -->

</details>

## Credits

Games run on [libretro](https://www.libretro.com/) emulators through [LibretroDroid](https://github.com/Swordfish90/LibretroDroid); [the list of emulators](app/src/main/jniLibs/README.md) gives the version and licence of each. Box art comes from the [libretro thumbnails](https://github.com/libretro-thumbnails/libretro-thumbnails). Game titles come from [libretro-database](https://github.com/libretro/libretro-database) (No-Intro and Redump lists, [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/)); the lists made from it in [`gamedb`](tools/gamedb/README.md) keep that licence.

Games shown: [uCity](https://github.com/AntonioND/ucity) by Antonio Niño Díaz (GPLv3+, media CC BY-SA 4.0) and [Miniplanets](https://github.com/sikthehedgehog/miniplanets) by Javier Degirolmo (zlib license). The library also lists Nova the Squirrel and Libbet and the Magic Floor, both free software.

Console names belong to their owners. OmniRetro is not affiliated with them.
