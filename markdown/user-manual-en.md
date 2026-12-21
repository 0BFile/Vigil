# Sleepy Monitor User Manual

> Version: 0.11.21 (218) ｜ Updated: 2026-12-22 ｜ Applies to: Sleepy Monitor (cn.oarc.sleepymonitor)
> 中文版：[user-manual.md](user-manual.md)

Sleepy Monitor turns your phone into a "watchdog camera": it records continuously while the screen is off or in the background, and alerts you by rule when it detects frame changes, people, sound, device movement or device-state changes. By default all data stays on the device.

---

## 1. Getting started

### 1.1 First launch
1. Open the app and grant **Camera** and **Microphone** permissions when prompted (without the microphone there is no sound detection or audio recording).
2. For background/lock-screen recording, allow the app to **display over other apps**, add it to the **battery optimisation whitelist**, and disable battery optimisation.
3. Optionally grant **Notifications** (alerts), **Location** (watermark/location records), SMS/phone permissions for alert actions, and photos/media read permissions to read system-gallery videos and audio in History.
4. Custom storage folders are authorised through the system file picker (SAF); the app does not request "all files access".

> Tip: Some Android 15+ devices require "background activity / auto-start" to be enabled for the app, otherwise the system may kill background recording.

### 1.2 First recording
1. Tap the record button in the preview to start; tap again to stop.
2. By default videos are saved to `Movies/SleepyMonitor` in the system gallery.
3. After stopping, open the **History** tab to browse recordings, events and details.

---

## 2. Interface overview

| Area | Description |
| --- | --- |
| Preview | Viewfinder, record/monitor toggles, flashlight (off/on/auto), camera switching, watermark preview, time-watermark toggle |
| History | Recording list (thumbnail, share, 6 sort modes, search, filters, empty state), player, event details |
| Settings | General / Sampling / Triggers & Alerts / Recording / Playback / App permissions / About / Experimental |

---

## 3. Monitoring & detection

| Detection | Description | Tunable parameters |
| --- | --- | --- |
| Frame change | Grayscale frame comparison above a threshold | Sensitivity (%), duration (ms) |
| Human detection | ML Kit body keypoints; more keypoints than the threshold means a person is present (on-device) | Keypoint count, duration |
| Sound above threshold | Microphone level above the dB threshold | Sensitivity (dB), duration (ms) |
| Device moved | Accelerometer above the threshold | Sensitivity (m/s²), duration (ms) |

- **Monitoring area**: drag to select the analysed picture region on the dedicated "Sampling → Monitoring area" page; tap "Restore default" to reset to the full frame. Frame changes and human keypoints outside the selection are ignored.
- **Frame skip for monitoring**: while monitoring (not recording), analyse 1 of every X frames; `0` disables monitoring analysis.
- **Auto torch**: in Auto mode the torch turns on or off according to ambient light (requires an ambient-light sensor); frame-change and human triggers are exempted briefly after torch changes to avoid false alarms.
- **Detection test**: immediately fires a simulated trigger to verify the pipeline.
- While the flashlight flashes, frame-change triggers it causes are **auto-exempted** to avoid a flash → frame-change → flash loop.

> Tip: Object, action and gesture recognition need extra models and are not bundled; these detections are not offered in the UI.

---

## 4. Alerts: Off / Global / Mapping

The **Triggers & Alerts** page has a three-state mode switch at the top.

### 4.1 Off
No alerts at all; use it when you only want quiet recording or monitoring.

### 4.2 Global
Any enabled detection that fires runs all enabled alert actions.

- **WHEN detected**: enable triggers (frame change / human / sound / device moved / monitoring start·end / recording start·end / system triggers); tap "…" on the right to tune thresholds.
- **THEN alert by**: notification, flashlight, play audio, ringtone, curl/wget request, send SMS, place call, stop recording, enter/exit black screen, screen brightness, wait X seconds.
- SMS/call need a number, curl needs a URL, wait needs seconds, and the corresponding permissions must be granted.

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

**Full-screen editor**
- WHEN / IF / THEN sections; component rows can be **reordered by long-press drag**; tap a row to edit its settings (duration, change level, keypoints, sensitivity, flash count, URL, phone number, brightness, seconds, …).
- **IF** offers *all conditions* or *any condition* (the unselected option is greyed out); time ranges look like `22:00-06:00` and may wrap past midnight.

**Component library**
- Triggers: frame change, human detection, sound, device moved, monitoring start/end, recording start/end, IP lost/online, power connected/disconnected, battery below/above, Bluetooth disconnected, network lost/on, device input, recording duration reached.
- Conditions: sound above threshold, frame-change level, human keypoints, time range, variable value.
- Actions: notification, flashlight, play recorded audio, ringtone, curl/wget, send SMS, place call, stop recording, enter/exit black screen, screen brightness, wait X seconds.

Evaluation: match "WHEN" → check "IF" → execute "THEN" in order; each card has an 800 ms debounce and conditions use a 3-second latch. The variable condition is not satisfied in this version.

---

## 5. Presets

Presets let you **switch quickly between multiple trigger/alert configurations** (visible in **Mapping** mode only).

- **Global (read-only)**: built in and selected by default; it represents the live current configuration and cannot be deleted, renamed, or have its cards edited.
- **Selecting switches immediately**: tapping a preset applies its triggers, actions and thresholds.
- **Changes save immediately**: after selecting a user preset, any later change is written back to that preset.
- **New blank preset**: creates a blank preset (it does not copy the current configuration); configure it item by item.
- **Import mapping cards from presets**: tap a preset colour block, tick multiple preset cards with checkboxes, then confirm "Import (n)" to generate mapping cards in bulk (trigger thresholds and flash counts are preserved).
- Cyclic-overwrite pruning supports app-internal subfolders, SAF folders and MediaStore session subfolders.

---

## 6. Recording settings

| Setting | Description |
| --- | --- |
| Store video / Store audio | With "Store video" off the app records no video and only keeps implicit audio when needed |
| Save resolution | Same as sampling, or specify SD / HD / FHD / UHD / UHD+ |
| Frame skip when idle | While recording, 1 of every X frames is kept (recording frame rate drops), so larger values use **less storage**; `0` means detection only without saving video in that interval |
| Frame skip when triggered | The skip value used during "trigger hold time" after a detection (default 1 = no skipping; `0` = detection only) |
| Trigger hold time (s) | Seconds to keep using the triggered frame-skip value after a detection; default 10 s |
| Switch recording frame rate on trigger | Off by default; when enabled, a trigger rebuilds the recording session at the triggered frame rate, finishing the current segment and continuing with the next |
| Time watermark | Off / overlaid / white background black text / black background white text (burned into the file) |
| Storage location | Choose video and audio separately: default folder, other built-in folders, app-internal folder, or a custom SAF folder |
| Hide from gallery | Writes `.nomedia` in an app-internal folder or writable SAF custom folder; public system folders cannot hold it |
| New folder per start | Creates a timestamped subfolder each time recording starts |
| Store audio and video separately | Video is recorded without audio; audio is saved as a separate file |
| File naming | Preset `YYYY/MM/DD_HH:mm-HH:mm` or custom placeholders |
| Record event log | When off, no new frame-change/sound events are recorded (the recording log is still kept) |

**Naming placeholders**: `YYYY/yyyy YY MM M DD/dd D HH H mm m SS S E p Length`

- `p` is the segment index, `Length` is the segment duration in minutes, and the extension is appended automatically; legacy `type` / `.type` in old patterns is cleaned up.
- When a split continues and the pattern has no `p`, `_p2`, `_p3` are appended automatically.

### 6.1 Splitting

| Setting | Description |
| --- | --- |
| Max segment length (min) | Starts a new segment automatically; `0` disables |
| Split at size (MB) | Range 50–3800, default 2048 MB, always active (an oversized file can break the system) |
| Loop overwrite limit (GB) | Deletes the oldest saved segments when exceeded; `0` disables |
| Max recording time (min) | Stops recording entirely; `0` means no limit |

### 6.2 Storage locations

- **Default folders**: video `Movies/SleepyMonitor` (also `DCIM/SleepyMonitor`, `Pictures/SleepyMonitor`), audio `Recordings/SleepyMonitor` (also `Music/SleepyMonitor`).
- **App-internal folder**: `Android/data/cn.oarc.sleepymonitor/files/record/...` (removed on uninstall).
- **Custom folder**: any folder granted via the system file picker (SAF); records to a temp file, then moves it. The app only accesses the selected folder and does not request "all files access".
- **Hide from gallery**: writes `.nomedia` only in app-internal folders or writable SAF custom folders; public system folders such as `Movies/…` cannot hold it and unsupported locations are rejected with a hint.
- **SMB network storage**: enable it and fill in `smb://server/share` plus username/password/domain (all may be left empty for anonymous access); every finished segment is uploaded in the background and missing folders are created automatically.

---

## 7. History & events

- **List**: newest first, showing date, duration, size and event count; supports search, 6 sort modes, multi-select (select all / clear selection) delete and share; deleting asks for confirmation.
- **Sources**: indexes, thumbnails, playback, sharing and deletion work for recordings in the system gallery, app-internal storage and SAF custom folders.
- **Player**: left side has video, progress bar and controls (rewind / play-pause / forward / speed / speaker / fullscreen); right side shows current status and the event list; supports play/pause, seek, jump by the configured step and delete.
- **Event list**: supports search, type filters and sorting by time/type, and "Export events" shares a CSV file; below the controls only events within **±0.5 seconds** of the playhead are shown and scroll horizontally.
- **Playback settings**: time format (relative / 24-hour / 12-hour), date dividers, type icons, event ranges on the bar, default speed, autoplay, loop, remember position, start muted, seek step, and toggles for date/location/frame rate in the top info row.
- Event types: frame change, human detection, sound above threshold, device moved, monitoring start/end, recording start/end, segment finished, system notices, etc.

---

## 8. Permissions

| Permission | Purpose | If denied |
| --- | --- | --- |
| Camera | Viewfinder, analysis and recording | App unusable |
| Microphone | Sound detection and audio | No sound detection or audio |
| Notifications | Alert push | No notification alerts |
| Location (coarse/fine) | Location watermark and location records | No location records |
| SMS / Phone | Alert actions you configure | Corresponding action unavailable |
| Display over other apps | Black-screen overlay; floating/transparent overlay for leaving the app | Those features are unavailable (picture-in-picture does not require this permission) |
| Nearby devices (Bluetooth) | Bluetooth-disconnect trigger | Corresponding trigger unavailable |
| Network access | IP monitoring, curl/wget and SMB | Corresponding network features unavailable |
| Photos/media read access | Read system-gallery videos and audio in History | Cannot read system-gallery media; app-internal or SAF folders still work |

> The app does not request "all files access" or accessibility permissions. Review each permission in Settings → App permissions and jump to system settings; a battery optimisation whitelist card is available at the bottom.

---

## 9. FAQ

**Q: The app is killed while recording with the screen off.**
A: Allow background activity, disable battery optimisation, join the battery whitelist, and permit auto-start in your device's vendor settings.

**Q: Where are my videos?**
A: By default in the gallery under `Movies/SleepyMonitor`. If you set a custom or app-internal folder, look there.

**Q: "Hide from gallery" cannot be enabled, or a storage change is rejected.**
A: Public system folders such as `Movies` and `Recordings` cannot hold `.nomedia`. Pick a SAF folder via "Custom location / New folder" under Storage location, or use an app-internal folder, then enable it again.

**Q: Why does a larger frame-skip value reduce quality?**
A: Frame skipping lowers the recording frame rate to save storage. Set it back to a small value (`1` = no skipping, `0` = detection only without saving video) for smooth video.

**Q: Will the flashlight alert trigger itself repeatedly?**
A: No. Frame-change triggers are auto-exempted while the manual flashlight flashes and for a short window afterwards; auto torch also briefly exempts frame-change and human triggers after switching.

**Q: A mapping card is configured but nothing alerts.**
A: Check ① the card is enabled ② the trigger is in "WHEN" ③ "IF" conditions can be met (time range / latch) ④ the mode is Mapping ⑤ action parameters, numbers/URLs and permissions are complete.

**Q: Where is the high-temperature frame drop?**
A: Enable "Experimental → Advanced settings" first, then go to "Sampling → Other → Auto frame-drop when hot".

**Q: How do I report a problem?**
A: Use "About → Export logs"; the About page also shows the version and build number.

---

## 10. Disclaimer

This app may only be used on premises you own or are authorised to monitor. Covert or privacy-invading recording and any illegal use are prohibited. See the Terms of Service and Privacy Policy in the app. You are responsible for any legal consequences of misuse.
