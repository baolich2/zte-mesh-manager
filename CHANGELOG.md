# ZTE Mesh Manager – Changelog

This file records the changes documented in the v0.8.8 source package. Entries are arranged in descending version order. Historical entries are retained from the source changelog; missing beta notes are not reconstructed where the source package did not contain enough information.

## v0.8.8 Stable (Version Code 114)

- Official stable release based on Beta 22.
- Header: reduce the app-version label font size by one step (12px to 11px) and match its background to the Router Data status pill in Light, Dark and AMOLED Black themes.
- Automatic refresh: change the default interval from 180 to 240 seconds across the Dashboard input, Tools status text, JavaScript fallback and Kotlin preference defaults. Existing explicitly saved refresh intervals are retained.
- Topology / Light appearance: change the `Main controller` badge from an opaque dark wine background to a softly translucent wine tint, with a matching translucent border and readable burgundy text, so it visually matches the translucent semantic Backhaul badges.
- Keep the established wine-red `Main controller` badge treatment in Dark and AMOLED Black unchanged.
- No Router API, parser, Login/Auth/Session, credential, or router-configuration behavior changed.
- Source-level checks only; Android Gradle compilation, APK build and physical-device/router testing are not confirmed.

## v0.8.8 Beta 22 (Version Code 113)

- AMOLED Black Topology: restore the Backhaul LAN Cable, Wi-Fi 5GHz and RSSI badges to the same colored backgrounds, borders and text colors used in Dark appearance, while keeping the surrounding AMOLED surfaces black.
- Topology: apply the subtle wine-red `Main controller` badge consistently across Light, Dark and AMOLED Black themes, using a dark wine background (`#2b171b`), muted red border (`#75404a`) and soft pink-red text (`#f0b7c0`).
- Replace the Android WebView's native theme `<select>` popup with a localized native single-choice dialog styled by the same `showZteStyled()` helper as the Router model picker. Keep the Appearance control in its existing Tools card and preserve the current theme-selection dialog's centered placement.
- Localize the Appearance dialog title, Light/Dark/AMOLED Black choices and Close action in Vietnamese, English and Simplified Chinese. The selected theme is applied immediately and continues to persist through the existing WebView localStorage setting.
- No Router API, parser, Login/Auth/Session, credential, or router-configuration behavior changed.
- versionCode 113 / versionName `0.8.8-beta22`. Source-level verification only; Android Gradle/APK build and physical-device/router testing are not confirmed.

## v0.8.8 Beta 21 (Version Code 112)

- Beta 21 correction: scope the improved status-text colors from Beta 20 to Light appearance only. Dark and AMOLED Black now restore the exact Beta 19 colors for the Router status badge and synchronization notice (`#4ade80`, `#fbbf24`, `#91a4bd`); Light keeps the higher-contrast colors (`#166534`, `#854d0e`, `#334155`).
- Reapply the status palette when the user changes appearance, so switching themes updates the badge and notice immediately without requiring a Router refresh.
- Login/Auth: recognize the exact captured invalid-credential response from HV3601P V9.3 FPT (`loginErrMsg`: `Username or password is error.`) and return the stable `AUTH_REJECTED` marker immediately after `login_entry`, rather than proceeding to Topology and misreporting the failure as an unknown/router-data error.
- Login/Auth: recognize the captured F6601P VT9.3.10P2N7 Vietnamese `loginErrMsg` indicating incorrect account/password; retain recognition of the established English error wording. Do not classify arbitrary non-empty `loginErrMsg` values as wrong credentials.
- Login UI: show the same concise localized credential-error message for both supported routers: VI `Sai tài khoản hoặc mật khẩu.`, EN `Incorrect username or password.`, CN `用户名或密码错误。`. Do not display the long F6601P firmware help text.
- Preserve the captured `login_token` GET → `login_entry` POST sequence, challenge hashing, cookie/session handling, `sess_token` handling, HV3601P/F6601P model-specific login flows, and the existing `lockingTime > 0` handling.
- `AUTH_REJECTED` clears saved credentials only for this explicit authentication rejection. Network, session, parsing and Topology failures remain distinct and do not clear saved credentials.
- No API endpoints, request payloads, credential storage format, preempt flow, topology parser or router-configuration behavior changed.
- versionCode 112 / versionName `0.8.8-beta21`. Source-level verification only; Android Gradle compilation, APK build and physical-router testing are not confirmed.

## v0.8.8 Beta 20 (Version Code 111)

- Fix Vietnamese translation of the complete `All Access Points` phrase. It now displays `Tất cả điểm truy cập` rather than the mixed-language `All Điểm truy cập`; English and Simplified Chinese remain `All Access Points` and `所有接入点`.
- Improve Light appearance contrast in the three Dashboard areas highlighted during review: Router online/stale badge text, the per-AP connected-device count, and the synchronization notice. Use darker semantic green/amber and blue/neutral text colors suited to the light background; retain the existing dark/AMOLED palette.
- Keep the device-count blue tied to the theme variable so it uses a darker accessible blue in Light appearance and the existing bright blue in dark themes.
- No Router API, parser, Login/Auth/Session, credential, topology or WLAN/LAN configuration behavior changed.
- Source-level JavaScript and ZIP integrity checks only. Android Gradle compilation, APK build and physical-device/router verification are not confirmed.

## v0.8.8 Beta 19 (Version Code 110)

- Light appearance readability: darken the shared muted-text palette from `#64748b` to `#475569` and explicitly improve contrast for small/muted text, Client tree metadata, Local Network metadata/counts, All AP table headings/subtext and inactive tab labels. Keep blue active-tab and semantic status colors distinct.
- Clients filters: replace text-fragment translation for the four custom filter pickers with value-keyed Vietnamese, English and Simplified Chinese labels. This prevents mixed-language labels such as `All Điểm truy cập` and keeps the displayed selection and option sheet in the same language after switching languages.
- Native Router model picker: localize first-run and current-model titles plus Exit/Close actions in Vietnamese, English and Simplified Chinese in `MainActivity`.
- Admin Router model picker: localize the Close action in all three languages; retain the already localized title and Router-change confirmation.
- No Router API, parser, Login/Auth/Session, credential, topology or LAN/WLAN configuration behavior changed.
- Source-level JavaScript and ZIP integrity checks only. Android Gradle compilation, APK build and physical-device/router verification are not confirmed.

## v0.8.8 Beta 18 (Version Code 109)

- Simplified Chinese: translate the Support Development card subtitle (`Help support the continued development and maintenance of ZTE Mesh Manager.`) as `帮助支持 ZTE Mesh Manager 的持续开发与维护。`; the previous source only had a Vietnamese override, so Chinese fell back to English.
- Local Network: translate the WLAN subtab to `无线网络` in Simplified Chinese, matching the already localized LAN subtab (`有线网络`). Keep the technical label `WLAN` unchanged in Vietnamese and English.
- Remove the `data-no-translate` exception from the WLAN subtab so the selected-language dictionary can apply.
- Recheck AdminActivity sign-in UI for both HV3601P and F6601P: only the general localized sign-in instruction appears below Password; no model-specific API/process helper sentence remains. No additional sign-in description change was needed in this version.
- No Router API, parser, Login/Auth/Session, donation navigation/actions, or WLAN/LAN configuration behavior changed.
- Source-level JavaScript and ZIP checks only. Android Gradle compilation, APK build and physical-device/router verification are not confirmed.

## v0.8.8 Beta 17 (Version Code 108)

- HV3601P V9.3 FPT: add administrator-session preemption using the captured `POST /?_type=loginData&_tag=login_preempt` request, dynamically supplied `preempt_sessid`, and `action=preempt`.
- Discover the offered `preempt_sessid` from the Router conflict page on the same HTTP client that performed the failed login; require explicit user confirmation before disconnecting an existing administrator session.
- After `login_preempt` returns `login_need_refresh=true`, preserve the same client and Router-issued SID cookies, refresh `/`, read Mesh/Topology, and only complete login when a non-empty AP snapshot is verified. The HV3601P path does not submit `login_entry` a second time.
- Extend the existing session-conflict confirmation flow to HV3601P. Keep the established F6601P preempt/retry path unchanged and model-specific. The supplied capture confirms the Apply POST/response but not the preceding conflict-page HTML; HV3601P `preempt_sessid` extraction reuses the existing conflict-page parser and requires physical-router verification.
- Remove the model-specific Login/API helper sentence beneath the password field, restoring the concise general sign-in prompt in Vietnamese, English and Simplified Chinese.
- Preserve `applicationId`/namespace `com.ztemeshmanager.app`, credential storage, existing router APIs/parsers and other Beta 16 features.
- versionCode 108 / versionName `0.8.8-beta17`.
- Source-level checks only; Android Gradle compilation, APK build and physical-router verification are not confirmed.

## v0.8.8 Beta 16 (Version Code 107)

- Change Android Application ID and Kotlin/Gradle namespace to `com.ztemeshmanager.app`; relocate Kotlin source package declarations and directory. This creates a new Android app identity, not an in-place update of the previous `com.example.ztemeshmanager` package.
- Show the installed app version beside the ZTE Mesh Manager title, reading the value dynamically from Android `versionName` (`v0.8.8-beta16`).
- Translate Router-change confirmation title, message and buttons in both Tools and AdminActivity for Vietnamese, English and Simplified Chinese.
- Preserve router API behavior and Login/Auth/Session logic. No API endpoints, payloads, cookies, tokens or credential-storage behavior changed.
- Source-level checks only; Kotlin/Gradle compilation, APK build and physical-router testing are not confirmed.

## v0.8.8 Beta 15 (Version Code 106)

- Local Network: show WLAN Alias (e.g. `SSID1`) alongside the actual SSID name in WLAN Status and WLAN Client Status.
- Use the captured `Alias` / `AliasName` fields directly; do not infer SSID number from list position.
- Applied to HV3601P V9.3 FPT and F6601P VT9.3.10P2N7 read-only status views.
- No Login/Auth/Session, API endpoint, or router write behavior changed.
- Source-level verification only; Android Gradle build and physical-router testing remain pending.

## v0.8.8 Beta 14 (Version Code 105)

- Fix Simplified Chinese Router Information empty state: remove the partial-prefix translation that left the English word “Information” appended to Chinese text; the complete empty-state sentence now translates as one phrase.
- Localize the F6601P sign-in helper below the password field in Vietnamese, English and Simplified Chinese, using the same concise model-specific helper style as HV3601P. Add the matching HV3601P helper text for consistency.
- No Router API, parser, Login/Auth/Session or router-control behavior changed.
- Source package only. JavaScript syntax and ZIP integrity checked; Kotlin/Gradle build and physical-router testing are not confirmed.

## v0.8.8 Beta 13 (Version Code 104)

- Dashboard and Clients terminology: replace user-facing `AP` abbreviations with `Access Point` in English and `điểm truy cập` in Vietnamese; update the All Access Points heading, filters and related labels.
- Tools: Router Information is collapsed by default and can be expanded on demand.
- Local Network: retain the technical label `WLAN` instead of translating it to Wi-Fi; correct WLAN Status and WLAN Client Status labels.
- Simplified Chinese: add exact translations for Local Network, LAN Management, DNS Configuration and WLAN loading/placeholder messages to prevent mixed Vietnamese/Chinese text.
- Support Development card and donation page follow the currently selected app language (Vietnamese, English or Simplified Chinese). Both the card/chevron and main button open the donation page. Android Back closes the donation page and returns to Tools.
- Format DHCP lease/expiry and DHCP Server Lease Time values as `HH:MM:SS`, including values returned with a seconds suffix. Remove the redundant DHCP Binding explanatory note.
- Preserve existing router API behavior, Login/Auth/Session, QR assets, MoMo number and QR save/copy actions.
- Source package only. JavaScript syntax and ZIP integrity checked; Kotlin/Gradle build and physical-router testing are not confirmed.

## v0.8.8 Beta 12 (Version Code 103)

- Added a collapsible Router Information section in Tools; it starts expanded and can be collapsed/expanded with a chevron.
- Added an App Feedback section with the contact email `baolichhoang92@gmail.com` and a Copy email action.
- Added Vietnamese, English and Simplified Chinese translations for the new feedback section and action.
- No Router API, Login/Auth/Session or router-control behavior changed.
- versionCode 103 / versionName `0.8.8-beta12`.
- Source package only; Kotlin/Gradle compilation and real-device verification are not confirmed.

## v0.8.8 Beta 11

- Fixed Vietnamese localization for the LAN Management loading message.
- Fixed Vietnamese localization for the DNS Configuration loading message.
- Translated the Support Development card subtitle into Vietnamese.
- No API, router communication, or authentication/session behavior changes.

## v0.8.8 Beta 10 (Version Code 101)

- Local Network: format F6601P and HV3601P DHCP Server Lease Time as `HH:MM:SS` instead of raw seconds.
- Support Development: make the right chevron open the donation page, matching the main action button.
- Android Back: close the donation page and return to the previous Tools screen instead of exiting the app.
- MoMo: display phone number `0967880456` and add a copy action.
- Donation QR: add Save QR image actions for Vietcombank and MoMo using Android's document picker, allowing the user to choose where to save each PNG.
- Audit donation localization strings for Vietnamese, English and Simplified Chinese.
- Preserve router APIs, DHCP behavior, Login/Auth/Session and existing QR source images.
- Source-level verification only; Kotlin/Gradle compilation and device testing remain pending.

## v0.8.8 Beta 9 (Version Code 100)

- Added F6601P DHCP Binding Edit using captured Apply request with existing `_InstID`; Add/Delete retained.
- Hid internal DHCP Binding `_InstID` from the UI while retaining it for operations; removed the obsolete Add/Delete-only note.
- Formatted DHCP lease/expiry seconds as `HH:MM:SS` on HV3601P and F6601P; `-1`/invalid values display as `—`.
- Simplified Dashboard Synchronization status to AP, Agent and Client counts only; removed the Source/API URL line and verbose read-detail suffix.
- Added a dedicated Support Development page with the user-provided Vietcombank and MoMo VietQR images and account details. Donations are voluntary; app features remain free.
- Source package history also associates the following F6601P DHCP decoding and LAN/DNS read improvements with this development stage; the original changelog placed them under the Beta 9 heading but recorded versionCode 99 / versionName `0.8.8-beta8`:
  - Decode F6601P DHCP Server fields using the Web UI AES-256-CBC flow: SHA-256 key and the first 16 bytes of the SHA-256 IV (AES block size).
  - Display LAN IP, DHCP start/end range and DNS fields when decoded; never display ciphertext. Preserve readable DHCP fields and expose a field-level warning if an encrypted value cannot be decoded.
  - Avoid falsely reporting DHCP Server as Disabled when its configuration object was not returned; show unknown status instead.
  - Move LAN Management and DNS reads to a dedicated two-thread executor so they are not queued behind unrelated topology/login work on the single-thread executor.
  - Explicitly apply the selected language after dynamically rendering LAN/DNS panels; add missing English and Simplified Chinese translations for loading and empty Host Name states.
  - Keep F6601P DHCP Server and DHCP Port Control read-only; preserve separate HV3601P/F6601P APIs and existing Login/Auth/Session behavior.
- Source-level verification only; Kotlin/Gradle build and real-router verification are not confirmed.

## v0.8.8 Beta 8 (Version Code 99)

- F6601P DHCP Server: decode only fields declared in the XML `<encode>` list using the firmware Web UI algorithm (AES-256-CBC, SHA-256-derived key and reversed-token IV, ZeroPadding), with the per-page `_sessionTmpToken` read dynamically.
- Keep DHCP Server read-only; no configuration write actions added.
- Dashboard: translate the saved-login/no-data notice consistently in English and Simplified Chinese, including its last-read suffix.
- Clients: replace native Android/WebView filter dropdown popup with an in-app picker sheet styled to match the app's cards and tables; filter values and behavior remain unchanged.
- Preserve existing Login/Auth/Session and router-specific API flows.
- Verification: source-level checks only; Kotlin/Gradle build and real-router verification remain pending.

## v0.8.8 Beta 7

- No standalone Beta 7 entry was present in the source changelog. The recorded version sequence jumps from Beta 6 (Version Code 97) to Beta 8 (Version Code 99). No Beta 7 changes are reconstructed here.

## v0.8.8 Beta 6 (Version Code 97)

- F6601P DNS Configuration: Domain Name, DNS Server and Host Name panels now use collapsible headers matching Local Network > Status; all start collapsed.
- Audited localization for newly added LAN and DNS features across Vietnamese, English and Simplified Chinese, including field labels, counters, empty states, warnings and action text.
- Removed the visible “Read only” wording from DHCP Server and DHCP Port Control headings and explanatory text. Their existing read-only behavior and lack of write actions remain unchanged.
- No API endpoints, parsers, authentication, session handling or router write permissions changed.
- versionCode 97 / versionName `0.8.8-beta6`.
- Source package only; APK compilation and physical-router testing are not confirmed.

## v0.8.8 Beta 5 (Version Code 96)

- Added collapsible accordion headers to every LAN Management section, matching Local Network > Status.
- Applied consistently to both HV3601P and F6601P LAN sections.
- All sections start collapsed; section counts/status remain visible before opening.
- No API endpoints, parsers, router write operations, DNS behavior or Login/Auth/Session behavior changed.
- Source package only; APK compilation and physical-router testing are not confirmed.

## v0.8.8 Beta 4

- No standalone Beta 4 entry was present in the source changelog. Changes are not reconstructed without supporting source notes.

## v0.8.8 Beta 3 (Version Code 94)

- Add F6601P LAN Management: Allocated Address (DHCP), DHCP Server, DHCP Binding, DHCP Port Control.
- DHCP Server and DHCP Port Control are read-only and expose no write action.
- DHCP Binding supports Add/Delete only; Edit is not implemented because its request was not captured.
- Encoded DHCP Server IP/pool/DNS fields are intentionally not displayed as plaintext.
- versionCode 94 / versionName `0.8.8-beta3`.

## v0.8.8 Beta 2

- No standalone Beta 2 entry was present in the source changelog. Changes are not reconstructed without supporting source notes.

## v0.8.8 Beta 1

- No standalone Beta 1 entry was present in the source changelog. Changes are not reconstructed without supporting source notes.

## v0.8.7
- Fixed the English navigation label for the Local Network tab; it now displays `Local Network` instead of the Vietnamese `Mạng nội bộ`.
- Preserved the Vietnamese (`Mạng nội bộ`) and Simplified Chinese (`本地网络`) labels.
- No API, parser, authentication, session, router-control or network-configuration behavior changed.
- Updated README and CHANGELOG for v0.8.7.
- versionCode 91 / versionName `0.8.7`.
- Source package only; APK compilation and on-device verification are not confirmed.

## v0.8.6
- Completed Vietnamese localization across the Local Network tab and read-only status panels, including WLAN/LAN status headings, client status labels, refresh/update text, connection states and network statistics labels.
- Localized the Local Network tab name as `Mạng nội bộ` in Vietnamese while retaining standard WLAN/LAN technical terms where appropriate.
- Kept the existing English and Simplified Chinese Local Network wording, router-specific APIs/parsers, read-only behavior and all Login/Session logic unchanged.
- No WLAN/LAN configuration writes or new router-control functions added.
- versionCode 90 / versionName `0.8.6`.
- Source package only; APK compilation and physical-router verification are not confirmed.

## v0.8.5
- Fix the Tools refresh action localization by using a complete, unique source phrase: `Làm mới ngay` (Vietnamese), `Refresh Now` (English) and `立即刷新` (Simplified Chinese). This prevents partial translation such as `Refresh ngay`.
- Replace the Router sign-in helper text with `Đăng nhập vào router của bạn.` / `Sign in to your router.` / `登录您的路由器。` in the three supported languages.
- Remove the previous explanation about the HTTPS API and Admin WebView from the sign-in screen.
- No authentication, cookie, token, session, API, parser, router control or other app behavior is changed.
- versionCode 89 / versionName `0.8.5`.
- Source package only; APK compilation and physical-router verification are not confirmed.

## v0.8.4
- Replace the user-visible wired Backhaul abbreviation `ETH` with the localized label: `Cáp LAN` (Vietnamese), `LAN Cable` (English) and `网线` (Simplified Chinese).
- Apply the wording consistently to the Mesh node connection tag and Mesh legend. All AP and Node detail wired-connection labels continue using the same localized terminology.
- Keep internal `eth` matching, CSS class names, API values and all router detection/parsing logic unchanged; this is a display-only update.
- No changes to Login, Session, Dashboard data, Topology parsing, Clients, Local Network APIs or Reboot behavior.
- versionCode 88 / versionName `0.8.4`.
- Source package only; Android APK compilation and physical-router verification are not confirmed in this environment.

## v0.8.3 Stable
- Promote the v0.8.3 beta line to Stable for the currently implemented Mesh-management/monitoring scope (versionCode 87 / versionName `0.8.3`).
- Preserve separate read-only Local Network API paths for HV3601P V9.3 FPT and F6601P VT9.3.10P2N7; do not share router-specific endpoint/parser assumptions.
- Retain WLAN Status, LAN Status/Information, WLAN Client Status and LAN Client Status with collapsible sections closed by default.
- Remove `(Native API)` from the Tools connection heading and remove the explanatory implementation paragraph in Vietnamese, English and Simplified Chinese.
- Remove the internal Node-popup data-source/debug note; show only the connected-device count.
- Complete translations for the affected English/Simplified Chinese Local Network strings and the wired Backhaul label.
- No WLAN/LAN configuration writes, SSID changes, Wi-Fi on/off controls, WAN/PON configuration or other deep configuration actions are added.
- README and CHANGELOG synchronized for the Stable release. Source package only; APK compilation and final device verification are not confirmed.

## v0.8.3-beta4
- Added read-only F6601P Local Network Status API support using captured Viettel Web UI GET endpoints: WLAN Status, LAN Information, WLAN Client Status and LAN Client Status.
- Kept F6601P configuration pages/actions out of scope; no WLAN/LAN/WAN/PON settings are written.
- Changed Local Network Status sections to collapsible panels, collapsed by default.

# Changelog

## v0.8.3-beta3
- Rebuilt from the v0.8.3-beta1 source baseline.
- Add dedicated Local Network tab and Status view.
- Integrate WLAN Status, LAN Status, WLAN Client Status and LAN Client Status APIs captured from HV3601P V9.3 FPT only.
- Gate API calls by selected router profile in both MainActivity and ZteApiClient; F6601P displays an unsupported notice and does not call these endpoints.
- WLAN and LAN configuration remain placeholders for later research.
- versionCode 85 / versionName `0.8.3-beta3`.
- Source package only; APK compilation and physical-router verification are not confirmed.

## v0.8.3-beta1
- Fix the Clients tree connector: the vertical dashed trunk now ends at the horizontal branch of the final Client instead of continuing below it.
- Keep the existing AP grouping, Client ordering, row spacing, horizontal branches, filters and Client data rendering unchanged.
- CSS-only presentation change; no API, parsing, authentication, cookie, token or session changes.
- versionCode 83 / versionName `0.8.3-beta1`.
- Source package only; APK compilation and on-device visual verification are not confirmed.

## v0.8.2
- HV3601P Dashboard header displays the exact Work Mode label from Router Information, e.g. `Controller(Bridge)`, without translating it.
- F6601P Dashboard header displays the `Software Version` value from Router Information instead of a generic controller-mode label.
- AMOLED Black theme uses absolute black (`#000000`) for the app background and major surfaces, with dark controls and subtle borders.
- Other Router/API behavior remains unchanged.

## v0.8.1
- Dashboard header: for HV3601P, show the actual Work Mode from Router Information (for example, `Controller(Bridge)`) instead of the generic translated controller label.
- Remove the duplicate Refresh button from the Router Information card; use the existing Tools > Refresh now action to synchronize Router data.
- Keep F6601P header behavior and all other features unchanged.

## v0.8.0 – Dashboard Work Mode and System Information
- Fix HV3601P System Information retrieval by reading CPU, memory and uptime before opening the Work Mode page, preserving Status Manager page context.
- Keep the Work Mode value in Router Information as the original English mode label (for example, `Controller(Bridge)`) in all app languages.
- Preserve the existing device-info and reboot behavior.

## v0.8.0 – Router Information Request Order
- Fix HV3601P Router Information request order: initialize Status Manager and read `OBJ_DEVINFO_ID` before opening the Work Mode page.
- Keep Work Mode retrieval on `mpworkmode` + `multiap_work_mode_lua.lua`.
- Preserve reboot implementation from v0.7.9.8-beta.

## v0.8.0 – F6601P Compilation Fix
- Fix Kotlin compilation: restore `initializeStatusManagerPage()` required by the F6601P Router Information path.
- Keep the dedicated HV3601P Work Mode API flow (`mpworkmode` + `multiap_work_mode_lua.lua`) unchanged.

## v0.8.0 – Work Mode Detection API
- Fix HV3601P Work Mode detection using the same two-step API sequence as the Web UI: `menuView` page `mpworkmode`, followed by `menuData` API `multiap_work_mode_lua.lua`.
- Parse `CurrentWorkMode` from `OBJ_MAWORKMODE_ID`, with `ShowWorkMode` as fallback.
- Keep router authentication/session flow and F6601P Router Information behavior unchanged.

## 0.7.9.6-beta
- HV3601P Router Information: read Work Mode from the Status Manager HTML/JavaScript page because this firmware does not include it in `OBJ_DEVINFO_ID`.
- Parse the mode code and display its Web UI label (for example, `controller_bridge` → `Controller(Bridge)`). Unknown mode codes remain visible rather than being silently discarded.
- Add localized Work Mode row labels in Vietnamese, English and Simplified Chinese.
- F6601P Router Information, login/session, Mesh parsing and reboot behavior are unchanged.
- versionCode 76 / versionName `0.7.9.6-beta`.
- Source package only; APK compilation and physical-router verification have not been performed in this environment.

# Changelog

## 0.7.9.5-beta
- Fix Reboot HTTP 400: include the mandatory ZTE `Check` header, calculated as Base64(RSA-PKCS1v1.5(SHA-256(exact URL-encoded form body))).
- Keep the one-time `_sessionTmpToken` dynamic and send the exact reboot form fields (`IF_ACTION`, `Btn_restart`, `_sessionTOKEN`).
- Apply the shared ZTE dark rounded dialog style to the Reboot confirmation, matching Router selection dialogs.

# Changelog

## v0.7.9.5-beta
- Add automatic recovery after a confirmed Router Reboot on HV3601P v9.3 and F6601P VT9.3.10P2N7.
- Pause scheduled sync while rebooting and preserve stored credentials.
- Poll Router reachability every 10 seconds for up to 5 minutes.
- After the Router responds, create a new API client, auto-login with saved credentials, and refresh Topology/Clients/Router Information.
- Retry login if the Router HTTP service is back before its login endpoint is ready.
- On timeout, show a retry-needed status; do not clear credentials.
- versionCode 74 / versionName `0.7.9.5-beta`.
- Source package only; APK compilation and physical Router reboot tests have not been performed in this environment.

## v0.7.9.3-beta — Topology arrow fix + Router reboot
- Topology SVG flow arrows are now created hidden and remain hidden until their first valid position and rotation are assigned. This prevents the brief flash at the SVG origin/top-left corner after an animation/layout restart.
- Preserve existing connector geometry, red path styling, arrow direction, animation duration, layout observer and resize scheduling.
- Add `Reboot Router` to Tools for both supported profiles: HV3601P v9.3 FPT and F6601P VT9.3.10P2N7.
- Show a confirmation dialog before sending the command. It warns about temporary Wi-Fi/Internet interruption and an estimated reboot period of about 5 minutes.
- Reboot page is initialized first; the current `_sessionTmpToken` is extracted dynamically from its HTML. The app then posts `IF_ACTION=Restart` to `devmgr_restartmgr_lua.lua` using the existing authenticated native client/cookies.
- Validate the XML success fields `IF_ERRORPARAM=SUCC` and `IF_ERRORTYPE=SUCC`; report failure without claiming the router rebooted.
- No Factory Reset control is added. Credentials and Mesh snapshot are not cleared by the reboot command.
- versionCode 73 / versionName `0.7.9.3-beta`.
- Source package only. APK build and physical-router reboot testing have not been performed in this environment.

## v0.7.9.2 — Patch Release
- Dashboard overview: wireless Agent Backhaul now displays `Wi-Fi 5GHz` / `Wi-Fi 2.4GHz` instead of a bare band value.
- All AP list: wireless Backhaul now displays with the `Wi-Fi` prefix; wired remains `Cáp LAN`.
- Node detail popup: keep the Backhaul field as `Wi-Fi 5GHz` / `Wi-Fi 2.4GHz` (inherited from v0.7.9).
- Node detail popup Client list and Clients tree: client band now displays `Wi-Fi 2.4GHz` / `Wi-Fi 5GHz`; 802.11 mode labels remain unchanged.
- Display-only changes. No API, parsing, authentication, session, Topology connections, or router control behavior changed.
- versionCode 72 / versionName `0.7.9.2`.
- Source package only; APK build and physical-device verification have not been performed in this environment.

## v0.7.9.1 — Patch Release
- Vietnamese Node detail popup heading changed from `THÔNG TIN NÚT MẠNG` to `THÔNG TIN NODE`.
- Preserve the English technical terms `Agent` and `Node`.
- Only the Vietnamese translation value for `NODE INFORMATION` is changed. Other translations and all other UI locations remain unchanged.
- No changes to API requests, data parsing, Topology, login, authentication or session handling.
- versionCode 71 / versionName `0.7.9.1`.
- Source package only; APK build and physical-device verification have not been performed in this environment.

## v0.7.9 — Release
- Node detail popup: display wireless backhaul as `Wi-Fi 5GHz` / `Wi-Fi 2.4GHz` in the **Loại kết nối** field.
- Node detail popup: display wired backhaul as `Cáp LAN` in that same field.
- Scope is deliberately limited to the Node detail popup's connection-type value. Other UI locations, underlying data, parsers, API calls, login/session behavior and Topology layout/animation are unchanged.
- Promote the v0.7.8-beta source baseline to release version v0.7.9.
- versionCode 70 / versionName `0.7.9`.
- Source package only; APK build and physical-device verification have not been performed in this environment.

## v0.7.8-beta
- Topology connector layout: defer SVG connector geometry and animated-arrow startup until the Mesh tab is visible and has a measurable layout.
- Wait for two animation frames after rendering/tab activation before measuring node card positions, avoiding zero/stale coordinates while the Mesh page is hidden.
- Recalculate connector geometry when the mesh tree or individual node cards change size via `ResizeObserver`; retain a debounced window-resize fallback.
- Stop arrow animation while leaving the Mesh tab and restart it after returning, preventing animation against hidden/stale geometry.
- Node detail popup: reverse swipe-to-dismiss direction. A downward swipe while the popup is already scrolled to its top now closes it; upward swipes no longer dismiss it. The × button remains available.
- Preserve Router Information, login/session, topology parsing, Clients and Router API behavior.
- versionCode 69 / versionName `0.7.8-beta`.
- Source package only. APK build and on-device regression testing are not verified in this environment.

## v0.7.7-beta
- Router Information: initialize the ZTE Status Manager page before reading XML data on both HV3601P and F6601P.
- Request XML endpoints with an explicit XML Accept header.
- Add safe diagnostics for parsed XML object instance counts, missing-object response shape, and stage error details; do not log router secrets or response payloads.
- Node detail popup in Topology can be dismissed by swiping upward while already at the top of the popup; the close (×) button remains available.
- Preserve login/session, topology, clients, and existing router API flows.

\n## v0.6.12
- Clients/Topology: distinguish a successfully read Node with no Clients (reportedClientCount/clientCount = 0, no readError) from a Node with missing data or an API/parser error. An empty Node displays `0 Client`; its detail dialog says “No devices are connected to this Node.”
- Clients: an AP with a confirmed zero count displays “No Clients connected.”; retain the error message when data cannot be read.
- Router selection screen: mark both profiles as “Supported” and show HV3601P v9.3 FPT firmware and F6601P VT9.3.10P2N7 firmware consistently.
- Update README to list F6601P as a supported profile (VT9.3.10P2N7), without claiming compatibility with every other F6601P firmware.
- Preserve Login/Session and Topology parsing; do not change F6601P preemption or HV3601P authentication.
- Increase versionCode to 59 and versionName to 0.6.12.
- Source update. Android APK build was not confirmed because Android SDK, Gradle executable and `gradle-wrapper.jar` were unavailable.

## v0.6.11
- F6601P: preserve the ZteApiClient and CookieManager from the failed login when loading the conflict page, reading the session list and obtaining the dynamic preempt_sessid. Do not create a new client that would lose the SID before confirmation.
- Send login_preempt only after the user selects a session and confirms.
- Keep the HV3601P login flow unchanged.


## v0.6.3-beta6
- F6601P: after `closeaction`, follow the captured browser sequence: load `menuView/mmTopology`, fetch `topo_lua.lua`, then fetch `topo_save_lua.lua`.
- Fixes the previous out-of-order topology bootstrap that could produce an XML `SessionTimeout` response despite a successful `closeaction`.
- HV3601P authentication flow remains unchanged.
- APK not built in this environment; Android SDK/Gradle availability is not guaranteed.

# Changelog

## v0.6.3-beta6 – F6601P Session Initialization Follow-up
- Correct the F6601P session initialization order: after `login_need_refresh`, do not reload the root page; follow the captured browser sequence using `sntp_data` followed by `closeaction`.
- Validate the `closeaction` response while tolerating whitespace and letter-case differences; if the Router rejects the request, log a response with sensitive information filtered out.
- Do not change the HV3601P authentication flow or the baseline session mechanism.
- APK compilation and direct Router testing were not performed in the packaging environment.

# v0.6.3 Beta 4 – Language Switching Fixes

- Fix stale translations in some UI elements when repeatedly switching languages (VI → EN → Chinese → VI).
- Preserve each element’s original source text, process pending DOM mutations before switching languages, pause the observer while restoring source text, and then apply the new locale.
- Keep navigation labels in a dedicated dictionary while consistently using Vietnamese as the source string so repeated language switching works correctly.
- No app restart is required. Login, session tokens, Router APIs and Mesh data are unchanged.
- JavaScript syntax was checked with Node.js. APK compilation was not performed because a complete Android SDK/Gradle wrapper environment was unavailable.

# v0.6.3 Beta 3 – F6601P Easy Setup Completion

- Complete the F6601P Easy Setup → Advanced Setup transition using the `wizardData/closeaction` POST request.
- Use the captured payload: `_sessionTOKEN` uses the `sess_token` returned by `login_entry`, and `IF_CLOSE_REDIRECTPAGE` is sent empty.
- Verify `IF_ERRORPARAM=SUCC` and `IF_ERRORID=0` in the response before proceeding to Topology verification.
- Do not hard-code session tokens; preserve the HV3601P login flow.
- APK compilation and testing on a physical Router could not be confirmed in this packaging environment.

# v0.6.3 Beta 2 – Initial F6601P Integration

- Add a separate F6601P VT9.3.10P2N7 login path, independent of HV3601P.
- Add an F6601P Topology parser for `controllerData` and `agentlay1`–`agentlay8`, preserving parent-child relationships from `instID_Parent`.
- Add `GetALLAP`, `GetALLClients` and `GetPopData` requests; normalize AP/Client data into the existing Dashboard structure.
- Keep the HV3601P login flow unchanged.
- F6601P integration is experimental and requires verification on a physical Router with Agents and Clients connected.

## v0.6.3 Beta 1
- Add a Router model selection dialog on the first app launch.
- Add Router model switching in Tools and the connection-management screen; changing the selected profile restarts the Dashboard.
- Preserve saved login credentials when switching Router profiles.
- F6601P is included as an experimental profile only; login/API/parser integration remains disabled to avoid parsing its data with the HV3601P parser.
- Fix private IPv4 range validation for 172.16.0.0/12 to avoid comparing an `Int?` value with an `IntRange`.
- Remove the `return@setSingleChoiceItems` label from the Router selection callback to avoid a Kotlin compiler lambda-label resolution error.
- The HV3601P login algorithm is unchanged in this version.

# CHANGELOG

## v0.6.2 – Full Application Localization Review

- Reviewed static UI strings, dynamic JavaScript content and Kotlin-provided status messages across Vietnamese, English and Simplified Chinese.
- Added complete translations for the “data recently synchronized” status across automatic login, manual login and periodic synchronization states; preserved the last-read timestamp.
- Added handling for missing snapshots, logout, expired sessions and synchronization errors to prevent Vietnamese fallback text from appearing in the English or Chinese interfaces.
- Persisted the selected language in SharedPreferences so the native Router login screen also follows the selected language.
- Added translations for labels, instructions, buttons and messages on the native Router login screen.
- Updated the README and support-scope statement to indicate temporary support for ZTE HV3601P v9.3 with FPT firmware only.
- Did not change the login algorithm, session management, Mesh data, Topology connectors or synchronization functionality.
- Did not reintroduce Router Information or virtual nodes.

## v0.6.1 – Dashboard Status Localization Fixes

- Added translations for Kotlin-generated status messages and synchronization summaries.
- Fixed dynamic summary-string matching and text-node updates.

## v0.6.0 – Mesh Topology Cleanup

- Removed the custom virtual-node UI, virtual-node data and virtual-node creation logic.
- Added interface translations for Vietnamese, English and Simplified Chinese.
- Fixed IP/role metadata in Topology and replaced `<br>` line breaks with the ` · ` separator.

## History Before v0.6.0

The 0.5.x beta releases included topology-connector fixes, virtual-node experiments and Router Information diagnostics. Router Information was removed in v0.6.0.

## v0.6.11

- F6601P: retain the `ZteApiClient` and `CookieManager` from the failed login attempt when loading the session-conflict page, reading the session list and retrieving the dynamic `preempt_sessid`. Do not create a new client that would lose the SID before confirmation.
- Send `login_preempt` only after the user selects a session and confirms the action.
- Keep the HV3601P login flow unchanged.

## v0.6.12

- Clients/Topology: distinguish a successfully read Node with no Clients (`reportedClientCount`/`clientCount = 0` and no `readError`) from a Node with missing data or an API/parser error. Show `0 Client` for an empty Node; its detail dialog displays “No devices are connected to this Node.”
- Clients: show “No Clients are connected.” for an AP when the data confirms a count of zero; retain the error message when the data cannot be read.
- Router selection screen: mark both profiles as “Supported”; clearly identify HV3601P v9.3 with FPT firmware and F6601P with VT9.3.10P2N7 firmware, using consistent presentation.
- Updated the README to list F6601P (VT9.3.10P2N7) as a supported profile, while clarifying that compatibility with other F6601P firmware versions is not confirmed.
- Preserved the login/session flow and Topology parser; did not change F6601P preemption handling or HV3601P authentication.
- Increased `versionCode` to 59 and set `versionName` to `0.6.12`.
- Source update only. An Android APK build was not verified in this environment because the Android SDK, Gradle executable and `gradle-wrapper.jar` were unavailable.

## v0.6.2 Verification

- Checked the ZIP structure and reviewed the Kotlin, JavaScript and HTML source.
- Checked JavaScript syntax with Node.js.
- No Android Gradle build or testing on a physical Router/phone was performed in the source-package environment.
