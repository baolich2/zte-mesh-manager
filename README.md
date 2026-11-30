<img width="576" height="1280" alt="20261129_144132" src="https://github.com/user-attachments/assets/7dded639-9f50-4ca1-b7bc-9797aca3d046" />
<img width="576" height="1280" alt="20261129_144134" src="https://github.com/user-attachments/assets/03c22817-6bfa-46c8-9bd6-77c64dbadcd2" />
<img width="576" height="1280" alt="20261129_144135" src="https://github.com/user-attachments/assets/1c2ea172-ef76-4e81-845f-be99c19ecec8" />
<img width="576" height="1280" alt="20261129_144137" src="https://github.com/user-attachments/assets/f8f2996d-eec4-490a-930d-7dc992618d81" />
<img width="576" height="1280" alt="20261129_144138" src="https://github.com/user-attachments/assets/b482ea65-7307-4f69-80ef-607cffed5146" />
<img width="576" height="1280" alt="20261129_144140" src="https://github.com/user-attachments/assets/91ac2426-4746-4b33-8bb2-4b562dc36a9e" />
<img width="1080" height="2340" alt="IMG_20261201_004412" src="https://github.com/user-attachments/assets/8dff9732-00d1-4a38-9c39-5006d606c687" />
# ZTE Mesh Manager — v0.8.7

## v0.8.6
- Completed Vietnamese localization across the Local Network tab and its read-only WLAN/LAN status panels.
- No API, parser, authentication, session or router-control behavior changed.


> **v0.8.5:** Fix the Tools refresh label so it is translated as a complete phrase (`Làm mới ngay` / `Refresh Now` / `立即刷新`) and simplify the Router sign-in helper text in all three languages. No authentication, session, API, parser or router-control behavior is changed.

> **v0.8.4:** Display-only terminology update: wired Backhaul is labeled `LAN Cable` in English, `Cáp LAN` in Vietnamese and `网线` in Simplified Chinese, including the Mesh link label and legend. No API, parser, authentication, session or router-configuration behavior is changed.

Android application for managing supported ZTE Router/Mesh systems through their native HTTPS APIs. The app reads Router, Topology, Access Point, Client and Local Network status without using the router's administration WebView for the normal dashboard workflow.

## Current release

**v0.8.7 · versionCode 91**

#### Changes in v0.8.7
- Fixed the English navigation label for the Local Network tab; it now consistently displays `Local Network` instead of the Vietnamese `Mạng nội bộ`.
- Kept the Vietnamese label `Mạng nội bộ` and Simplified Chinese label `本地网络` unchanged.
- Updated README and CHANGELOG to reflect this release.
- No API, parser, authentication, cookie, token, session, router-control or network-configuration behavior changed.
- versionCode 91 / versionName `0.8.7`.
- Source package only; APK compilation and physical-router verification are not confirmed.

#### Changes in v0.8.5
- Tools action label is localized as `Làm mới ngay` (Vietnamese), `Refresh Now` (English) and `立即刷新` (Simplified Chinese).
- Router sign-in helper text is localized as `Đăng nhập vào router của bạn.`, `Sign in to your router.` and `登录您的路由器。`.
- Remove the previous implementation-specific HTTPS API / Admin WebView explanation from the sign-in screen.
- No authentication, session, API, parser, Dashboard, Topology, Clients, Local Network or reboot behavior is changed.
- versionCode 89 / versionName `0.8.5`.
- Source package only; APK compilation and physical-router verification are not confirmed.

#### Changes in v0.8.4
- Replace the user-visible wired Backhaul abbreviation `ETH` with the localized label: `Cáp LAN` (Vietnamese), `LAN Cable` (English) and `网线` (Simplified Chinese).
- Apply the label consistently to the Mesh node connection tag and Mesh legend; existing All AP and Node detail labels continue using the same localized terminology.
- Keep `eth` identifiers and detection logic unchanged; only visible text is changed. No API endpoints, parsing, authentication, cookies, tokens, sessions, topology relationships or router settings are modified.
- versionCode 88 / versionName `0.8.4`.
- Source package only; APK compilation and on-device verification must be performed in Android Studio.

#### Changes in v0.8.3 Stable
- Promoted the tested v0.8.3 beta line to Stable without changing the existing router authentication/session, Dashboard, Topology, Clients, All AP or Reboot implementations.
- Keep separate read-only Local Network API/parser paths for **HV3601P V9.3 FPT** and **F6601P VT9.3.10P2N7**. The two router profiles are not treated as interchangeable.
- Local Network Status includes WLAN Status, LAN status/information, WLAN Client Status and LAN Client Status, using the captured API endpoints for each supported profile.
- Keep the four Local Network Status panels collapsible and closed by default.
- Remove the internal `(Native API)` label and explanatory implementation paragraph from Tools in all three languages; retain the concise localized `Router Connection` heading.
- Remove the internal Node-popup data-source/debug note from the connected-device count.
- Complete English and Simplified Chinese translations for the affected Local Network placeholders/status messages and wired Backhaul label (`LAN Cable` in English).
- WLAN and LAN configuration pages remain informational placeholders. No SSID, Wi-Fi radio, LAN, WAN, VLAN, Routing or PON configuration write/apply actions are included.
- Supported profiles remain limited to HV3601P V9.3 FPT (`V9.0.10P1_VN2` family) and F6601P (`VT9.3.10P2N7`). This does not imply compatibility with all ZTE models or firmware.
- Source package prepared. APK compilation and final on-device Stable verification have not been performed in this environment.

## Changes in v0.8.3-beta1
- Fix the Clients tree vertical connector so it ends at the final Client's horizontal branch; remove the short dashed tail below the last Client.
- Preserve AP grouping, Client ordering, row spacing, horizontal branches, filters and all existing Client data behavior.
- CSS-only presentation change; no API, parsing, authentication, cookie, token or session changes.
- Source package only; APK compilation and on-device visual verification are not confirmed.

### Changes in v0.7.9.5-beta
- Fix Topology animated-arrow flicker at the upper-left corner: newly created SVG arrow polygons start hidden and are shown only after a valid position/rotation transform has been calculated.
- Keep the existing red connector paths, arrow direction, animation timing, Topology layout and observer scheduling.
- Add a guarded `Reboot Router` action to Tools for both supported profiles (HV3601P v9.3 FPT and F6601P VT9.3.10P2N7).
- Reboot requires an explicit confirmation dialog warning that Wi-Fi/Internet will be interrupted and that startup may take about 5 minutes.
- Reboot reads the one-time `_sessionTmpToken` dynamically, then signs the exact URL-encoded form body with the ZTE RSA `Check` header (`Base64(RSA-PKCS1v1.5(SHA-256(body)))`).
- Sends `POST /?_type=menuData&_tag=devmgr_restartmgr_lua.lua` with `IF_ACTION=Restart`, `Btn_restart` and `_sessionTOKEN`, then validates the Router's XML success response.
- Reboot confirmation uses the same dark rounded ZTE dialog style as Router selection.
- No factory-reset action is exposed. Reboot does not clear saved credentials or the existing Mesh snapshot.
- Source package only; Android APK build and physical-router reboot testing are not verified in this environment.

### Changes in v0.7.9.2
- Add the `Wi-Fi` prefix to wireless Backhaul labels in Dashboard overview and All AP.
- Add the `Wi-Fi` prefix to client band labels in the Node detail popup and Clients tree: `Wi-Fi 2.4GHz` / `Wi-Fi 5GHz`.
- Wired Backhaul continues to display as `Cáp LAN`.
- Existing Node detail popup connection type remains `Wi-Fi 5GHz` / `Wi-Fi 2.4GHz`.
- Display-only changes; no changes to source API values, parsing, authentication or session handling.

### Changes in v0.7.9.1
- Correct the Vietnamese Node detail popup heading from `THÔNG TIN NÚT MẠNG` to `THÔNG TIN NODE`.
- Keep `Agent` and `Node` as English technical terms, as requested.
- This is a translation/display-only correction. No API, parsing, topology, login/session, or other labels are changed.

### Changes in v0.7.9
- Node detail popup: clarify the connection-type value. Wireless backhaul is displayed as `Wi-Fi 5GHz` or `Wi-Fi 2.4GHz`; wired backhaul is displayed as `Cáp LAN`.
- This is a display-only change limited to the **Loại kết nối** field in the Node detail popup. Other Topology cards, All AP, Dashboard, Clients, filters, parsing and API values remain unchanged.
- Promoted the v0.7.8-beta source baseline to the v0.7.9 release version without changing its Topology connector scheduling/observer logic or Node popup gesture behavior.

## Supported Router profiles

| Selected profile | Firmware/API profile | Default HTTPS address |
|---|---|---|
| HV3601P v9.3 | FPT · `V9.0.10P1_VN2` family | `https://192.168.1.11/` |
| F6601P | `VT9.3.10P2N7` | `https://192.168.1.1/` |

Support is confirmed for these tested profiles, not every firmware revision carrying the same model name. When changing Router model, the app changes the address only when the saved address matches the previous model's default; a user-customized address is retained.

## Main features

- Native HTTPS login and session handling for each supported Router profile.
- Dashboard summary for Controller, Agents, Access Points and Clients.
- Topology diagram with Controller/Agent hierarchy, backhaul type, Link Speed, RSSI where supplied, client counts and animated directional arrows.
- Node detail popup with AP information and Client details read from that Node's detail response.
- Clients view with AP-parent/client-child tree and device search/filter.
- Router Information in Tools: model, serial, hardware/software/boot versions, manufacturer, CPU, memory and uptime where supplied by firmware.\n- Tools includes a confirmed Reboot Router action for both tested firmware profiles; Factory Reset is intentionally not included.
- Vietnamese, English and Simplified Chinese interface; technical terms such as Dashboard, Topology, Mesh, Agent, Node, Backhaul and Link Speed are retained where appropriate.
- Light, Dark and AMOLED themes.
- Configurable automatic refresh (new installations default to 180 seconds; supported saved preferences are retained).

## Node detail popup — connection type display

In the Node detail popup, the field translated as **Loại kết nối** now shows:
- Wireless backhaul: `Wi-Fi 5GHz` or `Wi-Fi 2.4GHz`.
- Wired backhaul: `Cáp LAN`.

The change is intentionally scoped to that one popup field. It does not alter the underlying backhaul value or the text shown in other parts of the app.

## Router Information API profiles

### HV3601P v9.3 FPT
- Device information: `menuData/devmgr_statusmgr_lua.lua` → `OBJ_DEVINFO_ID`.
- CPU, memory and uptime: `menuData/SystemInfo_lua.lua` → `OBJ_CPUINFO_ID`, `OBJ_MEMINFO_ID`, `OBJ_UPTIME_ID`.
- The Status Manager page is initialized before the XML data requests.

### F6601P VT9.3.10P2N7
- One data endpoint: `menuData/devmgr_statusmgr_lua.lua`.
- Device information: `OBJ_DEVINFO_ID`.
- CPU/memory: `OBJ_CPUMEMUSAGE_ID`.
- Uptime: `OBJ_POWERONTIME_ID`.
- The Status Manager page is initialized before reading the XML response.

The two Router profiles use separate parsing paths. A Router Information read failure is best-effort and must not invalidate a successful login or Mesh snapshot. Firmware fields absent from the response are not fabricated as zero values.

## Topology connector behavior (inherited from v0.7.8-beta)

- SVG paths are measured only when the Mesh page is active, visible and has a non-zero layout width.
- Geometry is deferred by two `requestAnimationFrame` callbacks after a render or tab activation so node cards have final positions before connector calculation.
- `ResizeObserver` watches the rendered tree and node cards; viewport resize remains a debounced fallback.
- Arrow animation is paused outside the Mesh tab and restarted after returning.
- The implementation uses actual rendered card positions rather than fixed coordinates or an assumed number of nodes.

## Node popup gestures (inherited from v0.7.8-beta)

- Tap a Node card to open its details.
- Tap the × button to close the popup.
- Alternatively, when the popup is already scrolled to its top, swipe downward to dismiss it.
- Swiping upward does not dismiss the popup; normal vertical scrolling within the popup remains available.

## Login/session safeguards

- Preserve separate authentication and session flows for HV3601P and F6601P.
- The app auto-logs in on launch when credentials are saved and the user has not explicitly logged out.
- F6601P session-conflict handling reads the active session identifier dynamically and requires user confirmation before preempting another administrator session.
- When switching routers, retain the previous router's authenticated session/snapshot until the new router authenticates successfully.
- Do not hard-code passwords, cookies, session IDs or tokens. Sensitive values must not be written to diagnostic logs.
- Network/API errors after authentication must not be misclassified as invalid credentials or erase a valid snapshot.

## Build with Android Studio

1. Extract the source ZIP.
2. In Android Studio choose **Open** and select the project root containing `settings.gradle.kts`.
3. Allow Gradle Sync to complete.
4. Choose **Build → Build APK(s)**.
5. If the build fails, inspect the first meaningful error in **Build Output** and share that output for diagnosis.

Build configuration: Android Gradle Plugin `8.7.3`, Kotlin `2.0.21`, compile SDK `35`, Java/JVM target `17`. The source package does not include `gradle-wrapper.jar`; Android Studio must have a compatible Gradle installation/configuration.

## Verification status

- Router Information: user-confirmed working on HV3601P v9.3 and F6601P `VT9.3.10P2N7` with v0.7.7-beta.
- v0.7.8-beta Topology connector and popup gesture changes are inherited in this release; the v0.7.9 display-only change has been source-checked.
- The v0.7.9.2 source has not been built into an APK or tested on a physical device in this environment.
- Regression-test the **Loại kết nối** field in the Node detail popup on both Router profiles. Also recheck Topology on first entry, tab switching, multi-level Agent layouts, and popup scrolling/dismissal.

## Repository

https://github.com/baolich2/zte-mesh-manager

## Router reboot API profiles

Both captured firmware profiles use the same reboot data endpoint:
- Initialize the reboot page with `GET /?_type=menuView&_tag=rebootAndReset&Menu3Location=0`.
- Read the latest dynamically generated `_sessionTmpToken` from that page.
- Build the exact form body `IF_ACTION=Restart&Btn_restart=&_sessionTOKEN=<dynamic token>`.
- Calculate `Check` as Base64(RSA PKCS#1 v1.5 encryption of the lowercase hexadecimal SHA-256 digest of that exact body).
- Submit the body to `POST /?_type=menuData&_tag=devmgr_restartmgr_lua.lua` with the `Check` header.
- Treat the operation as accepted only when the XML response reports `IF_ERRORPARAM=SUCC` and `IF_ERRORTYPE=SUCC`.

The captured request's cookie, SID and session token are examples from one browser session only. The app must use its own authenticated CookieManager and the current page's dynamic token. A successful response means the Router accepted the command; it does not mean the reboot has completed. The device may be unreachable for several minutes.


## Post-Reboot recovery (v0.7.9.5-beta)
After a confirmed Reboot command, the app enters a dedicated recovery state. It pauses normal periodic Mesh refresh, retains saved credentials, marks the previous snapshot stale, and checks the Router every 10 seconds for up to five minutes. When the HTTP service responds, the app creates a fresh ZteApiClient and runs the existing saved-credential login flow, then reads Mesh and Router Information again. Login is retried if the Router's web service is reachable before its login service is fully ready. If recovery times out, the app reports that manual retry is needed and does not erase credentials.
\n\n### HV3601P Work Mode\nThe app opens the Work Mode page (`menuView`, `mpworkmode`) and reads `CurrentWorkMode` from `OBJ_MAWORKMODE_ID` returned by `multiap_work_mode_lua.lua`. `ShowWorkMode` is used only as a fallback.\n
