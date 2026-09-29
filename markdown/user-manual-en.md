# Sleepy Monitor User Manual

> Version: 0.10.5 (96) ｜ Updated: 2026-09-28 ｜ Applies to: Sleepy Monitor (cn.oarc.sleepymonitor)
> 中文版：[user-manual.md](user-manual.md)

Sleepy Monitor turns your phone into a "watchdog camera": it records continuously while the screen is off or in the background, and alerts you by rule when it detects frame changes, people, sound, or device movement.

---

## 1. Getting started

### 1.1 First launch
1. Open the app and grant **Camera** and **Microphone** permissions when prompted (without the microphone there is no sound detection or audio recording).
2. For background/lock-screen recording, allow the app to **display over other apps** and exempt it from battery optimisation.
3. Optionally grant **Notifications** (alerts) and **Location** (site information).

> Tip: Some Android 15+ devices require "background activity / auto-start" to be enabled for the app, otherwise the system may kill background recording.

### 1.2 First recording
1. Tap the record button in the preview to start; tap again to stop.
2. By default videos are saved to `Movies/SleepyMonitor` in the system gallery.
3. After stopping, open the **History** tab to browse recordings, events and details.

---

## 2. Interface overview

| Area | Description |
| --- | --- |
| Preview | Viewfinder, record/monitor toggles, flashlight, camera switching, watermark preview, settings entry |
| History | Recording list (thumbnail, share, sorting, empty state), player, event details |
| Settings | General / Sampling / Triggers & Alerts / Recording / Permissions / About / Experimental |

---

## 3. Monitoring & detection

| Detection | Description | Tunable parameters |
| --- | --- | --- |
| Frame change | Grayscale frame comparison above a threshold | Sensitivity (%), duration (ms) |
| Human detection | ML Kit body keypoints; more keypoints than the threshold means a person is present | Keypoint count, duration |
| Sound above threshold | Microphone level above the dB threshold | Sensitivity (dB), duration (ms) |
| Device moved | Accelerometer above the threshold | Sensitivity (m/s²), duration (ms) |

- **Frame skip for monitoring**: while monitoring (not recording), analyse 1 of every X frames; `0` disables monitoring analysis.
- **Detection test**: immediately fires a simulated trigger to verify the pipeline.
- While the flashlight is flashing, frame-change triggers it causes are **auto-exempted** to avoid a flash → frame-change → flash loop.

---

## 4. Alerts: Off / Global / Mapping

The **Triggers & Alerts** page has a three-state mode switch at the top.

### 4.1 Off
No alerts at all; use it when you only want quiet recording or monitoring.

### 4.2 Global
Any enabled detection that fires runs all enabled alert actions (a simplified preset).
- **WHEN detected**: enable triggers (frame change / human / sound / device moved / monitoring start·end / recording start·end); tap "…" on the right to tune thresholds.
- **THEN alert by**: notification, flashlight, play a recorded clip, ringtone, etc.

### 4.3 Mapping (when … if … then …)
Build independent "mapping cards" for each combination; several cards can be enabled at once.

```
┌──────────────────────────────┐
│ [✓] Living room night   − ⛶ ⋯ │
│ WHEN           any trigger    │
│ [Frame change] [Human] [+]    │
│ IF      all conditions  any   │
│ [Sound above threshold] [+]   │
│ THEN            in order     │
│ [Notification] [Flashlight][+]│
└──────────────────────────────┘
```

**Card actions**
- Checkbox: enable/disable the card; name: tap to rename.
- `−` / `+`: shrink / enlarge the card; `⛶`: open the full-screen editor.
- `⋯` menu: rename, duplicate, clear "when…"/"if…"/"then…", delete (clearing asks for confirmation).
- Component strips scroll horizontally; `✕` removes a component, `+` adds one from the component library.
- Enlarge/shrink, create, import and delete are animated.

**Full-screen editor**
- WHEN / IF / THEN sections; component rows can be **reordered by long-press drag**; tap a row to edit its settings (duration, change level, keypoints, sensitivity, flash count, URL, phone number, brightness, seconds, …).
- **IF** offers *all conditions* or *any condition* (the unselected option is greyed out).

**Component library**
- Triggers: frame change, human detection, sound, device moved, monitoring start/end, recording start/end.
- Conditions: sound above threshold, frame-change level, human keypoints, time range, variable value.
- Actions: notification, flashlight, play recorded audio, ringtone, curl/wget, send SMS, place call, stop recording, enter/exit black screen, screen brightness, wait X seconds.

---

## 5. Presets (配置集)

Presets let you **switch quickly between multiple trigger/alert configurations** (visible in **Mapping** mode only).

- **Global (read-only)**: built in and selected by default; it represents the live current configuration and cannot be deleted, renamed, or have its cards edited.
- **Selecting switches immediately**: tapping a preset applies its triggers, actions and thresholds.
- **Changes save immediately**: after selecting a user preset, any later change is written back to that preset.
- **New from current**: creates a **blank** preset (it does not copy the current configuration); configure it item by item.
- **Preset cards**: cards of the selected preset are listed underneath and can be renamed or deleted.
- **Import mapping cards from presets**: each preset is shown as a colour block with `>` on the right; tap a block, tick multiple preset cards with checkboxes, then confirm "Import (n)" to generate mapping cards in bulk.

---

## 6. Recording settings

| Setting | Description |
| --- | --- |
| Store video / Store audio | With "Store video" off the app records no video and only keeps implicit audio when needed |
| Save resolution | Same as sampling, or specify SD / HD / FHD / UHD / UHD+ |
| Frame skip when idle | While recording, 1 of every X frames is kept (recording frame rate drops), so larger values use **less storage** |
| Frame skip when triggered | The skip value used for 5 seconds after a detection (default 1 = no skipping) |
| Time watermark | Off / overlaid / white background black text / black background white text (burned into the file) |
| Storage location | Choose video and audio separately: default folder, app-internal folder, or a custom folder |
| Hide from gallery | Writes `.nomedia` into the target folder so galleries skip it |
| New folder per start | Creates a timestamped subfolder each time recording starts |
| Store audio and video separately | Video is recorded without audio; audio is saved as a separate file |
| File naming | Preset `YYYY/MM/DD_HH:mm-HH:mm.type` or custom placeholders |
| Record event log | When off, history no longer produces new recording entries |

**Naming placeholders**: `YYYY YY MM M DD D HH H mm m SS S E p Length type`
e.g. `p` is the segment index, `Length` the segment duration, `type` the extension. When a split continues and the pattern has no `p`, `_p2`, `_p3` are appended automatically.

### 6.1 Splitting
| Setting | Description |
| --- | --- |
| Max segment length (min) | Starts a new segment automatically; `0` disables |
| Split at size (MB) | Default 2048 MB, always active (an oversized file can break the system) |
| Loop overwrite limit (GB) | Deletes the oldest saved segments when exceeded; `0` disables |
| Max recording time (min) | Stops recording entirely; `0` means no limit |

### 6.2 Storage locations
- **Default folders**: video `Movies/SleepyMonitor`, audio `Recordings/SleepyMonitor`.
- **App-internal folder**: `Android/data/cn.oarc.sleepymonitor/files/record/...` (removed on uninstall).
- **Custom folder**: pick any folder (SAF); the file is moved there after finalisation.
- **SMB network storage**: enable it and fill in `smb://server/share` plus username/password/domain (all may be left empty for anonymous access); every finished segment is uploaded in the background and missing folders are created automatically.

---

## 7. History & events

- **List**: grouped by date, shows duration and event count, supports sorting and sharing.
- **Player**: play/pause, seek, ±3 s skip, delete.
- **Event tags**: below the playback controls only the events within **±3 seconds** of the current position are shown; the strip scrolls horizontally.
- **Event details**: lists every event of that recording (time, type, duration).

Event types: frame change, human detection, sound above threshold, device moved, monitoring start/end, recording start/end, segment finished, system notices, etc.

---

## 8. Permissions

| Permission | Purpose | If denied |
| --- | --- | --- |
| Camera | Viewfinder and recording | App unusable |
| Microphone | Sound detection and audio | No sound detection or audio |
| Notifications | Alert push | No notification alerts |
| File access (custom folder) | Saving to a chosen location | Only default/internal folders |
| Display over other apps | Black-screen overlay, background control | No black-screen overlay |
| Location | Site information | No location recorded |

---

## 9. FAQ

**Q: The app is killed while recording with the screen off.**
A: Allow background activity, disable battery optimisation, and permit auto-start in your device's vendor settings.

**Q: Where are my videos?**
A: By default in the gallery under `Movies/SleepyMonitor`. If you set a custom or app-internal folder, look there.

**Q: Why does a larger frame-skip value reduce quality?**
A: Frame skipping lowers the recording frame rate to save storage. Set it back to a small value (`1` = no skipping) for smooth video.

**Q: Will the flashlight alert trigger itself repeatedly?**
A: No. Frame-change triggers are auto-exempted while the flashlight flashes and for a short window afterwards.

**Q: How do mapping cards relate to Global mode?**
A: Mapping mode executes alerts through mapping cards; Global mode uses one shared trigger → action configuration. They do not overwrite each other's data.

**Q: How do I report a problem?**
A: Use "About → Export logs"; the About page also shows the version and build number.

---

## 10. Disclaimer

This app may only be used on premises you own or are authorised to monitor. Covert or privacy-invading recording and any illegal use are prohibited. You are responsible for any legal consequences of misuse.
