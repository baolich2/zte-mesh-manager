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

# Changelog

## v0.8.8 Beta 16 (Version Code 107)
- Change Android Application ID and Kotlin/Gradle namespace to `com.ztemeshmanager.app`; relocate Kotlin source package declarations and directory. This creates a new Android app identity, not an in-place update of the previous `com.example.ztemeshmanager` package.
- Show the installed app version beside the ZTE Mesh Manager title, reading the value dynamically from Android `versionName` (`v0.8.8-beta16`).
- Translate Router-change confirmation title, message and buttons in both Tools and AdminActivity for Vietnamese, English and Simplified Chinese.
- Preserve router API behavior and Login/Auth/Session logic. No API endpoints, payloads, cookies, tokens or credential-storage behavior changed.
- Source-level checks only; Kotlin/Gradle compilation, APK build and physical-router testing are not confirmed.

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


## v0.8.8 Beta 12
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


## v0.8.8-beta9 (Version Code 100)
- Added F6601P DHCP Binding Edit using captured Apply request with existing `_InstID`; Add/Delete retained.
- Hid internal DHCP Binding `_InstID` from the UI while retaining it for operations; removed the obsolete Add/Delete-only note.
- Formatted DHCP lease/expiry seconds as `HH:MM:SS` on HV3601P and F6601P; `-1`/invalid values display as `—`.
- Simplified Dashboard Synchronization status to AP, Agent and Client counts only; removed the Source/API URL line and verbose read-detail suffix.
- Added a dedicated Support Development page with the user-provided Vietcombank and MoMo VietQR images and account details. Donations are voluntary; app features remain free.

- Fix F6601P DHCP Server decoding to match the Web UI AES-256-CBC flow: SHA-256 key and the first 16 bytes of the SHA-256 IV (AES block size).
- Display LAN IP, DHCP start/end range and DNS fields when decoded; never display ciphertext. Preserve readable DHCP fields and expose a field-level warning if an encrypted value cannot be decoded.
- Avoid falsely reporting DHCP Server as Disabled when its configuration object was not returned; show unknown status instead.
- Move LAN Management and DNS reads to a dedicated two-thread executor so they are not queued behind unrelated topology/login work on the single-thread executor.
- Explicitly apply the selected language after dynamically rendering LAN/DNS panels; add missing English and Simplified Chinese translations for loading and empty Host Name states.
- Keep F6601P DHCP Server and DHCP Port Control read-only; preserve separate HV3601P/F6601P APIs and existing Login/Auth/Session behavior.
- versionCode 99 / versionName `0.8.8-beta8`.
- Source package only. Kotlin/Gradle build and real-router verification are not confirmed.

# CHANGELOG

## v0.8.8 Beta 6
- F6601P DNS Configuration: Domain Name, DNS Server and Host Name panels now use collapsible headers matching Local Network > Status; all start collapsed.
- Audited localization for newly added LAN and DNS features across Vietnamese, English and Simplified Chinese, including field labels, counters, empty states, warnings and action text.
- Removed the visible “Read only” wording from DHCP Server and DHCP Port Control headings and explanatory text. Their existing read-only behavior and lack of write actions remain unchanged.
- No API endpoints, parsers, authentication, session handling or router write permissions changed.
- versionCode 97 / versionName `0.8.8-beta6`.
- Source package only; APK compilation and physical-router testing are not confirmed.


## v0.8.8 Beta 5
- Added collapsible accordion headers to every LAN Management section, matching Local Network > Status.
- Applied consistently to both HV3601P and F6601P LAN sections.
- All sections start collapsed; section counts/status remain visible before opening.
- No API endpoints, parsers, router write operations, DNS behavior or Login/Auth/Session behavior changed.
- versionCode 96 / versionName `0.8.8-beta5`.
- Source package only; APK compilation and physical-router testing are not confirmed.

## v0.6.2 – Rà soát bản dịch toàn ứng dụng

- Rà soát lại chuỗi giao diện tĩnh, nội dung động từ JavaScript và trạng thái do Kotlin truyền sang cho Tiếng Việt, English và 简体中文.
- Bổ sung dịch đầy đủ cho câu trạng thái “dữ liệu vừa đồng bộ” ở trạng thái tự đăng nhập, đăng nhập thủ công và đồng bộ định kỳ; giữ nguyên thời gian đọc.
- Bổ sung xử lý các trạng thái không có snapshot, đăng xuất, hết hạn phiên và lỗi đồng bộ để không đẩy nguyên văn tiếng Việt vào giao diện English/中文.
- Bổ sung lưu lựa chọn ngôn ngữ sang SharedPreferences để màn hình đăng nhập Router native cũng hiển thị theo ngôn ngữ đã chọn.
- Bổ sung bản dịch cho các nhãn, hướng dẫn, nút và thông báo của màn hình đăng nhập Router native.
- Cập nhật README và dòng phạm vi hỗ trợ: “Tạm thời chỉ hỗ trợ ZTE HV3601P v9.3 – firmware FPT.”
- Không thay đổi thuật toán đăng nhập, quản lý phiên, dữ liệu Mesh, topology connectors hoặc chức năng đồng bộ.
- Không thêm lại Router Information hoặc node ảo.

## v0.6.1 – Sửa bản dịch trạng thái Dashboard

- Bổ sung bản dịch trạng thái Kotlin và nội dung tổng kết đồng bộ.
- Sửa nhận diện chuỗi tổng kết động và cập nhật text node.

## v0.6.0 – Dọn sơ đồ Mesh

- Gỡ giao diện tùy chỉnh node ảo, dữ liệu node ảo và logic tạo node ảo.
- Bổ sung bản dịch giao diện Tiếng Việt, English và 简体中文.
- Sửa metadata IP/vai trò trong Topology, thay `<br>` bằng dấu phân cách ` · `.

## Lịch sử trước v0.6.0

Các phiên bản thử nghiệm 0.5.x: sửa đường nối sơ đồ, thử nghiệm node ảo và chẩn đoán Router Information. Router Information đã được loại bỏ từ v0.6.0.

## Kiểm chứng v0.6.2

- Đã kiểm tra cấu trúc ZIP và rà soát mã nguồn Kotlin/JavaScript/HTML.
- Đã kiểm tra cú pháp JavaScript bằng Node.js.
- Chưa chạy Android Gradle build và chưa kiểm thử trên Router/điện thoại thật trong môi trường tạo ZIP.


## v0.6.11
- F6601P: giữ nguyên ZteApiClient và CookieManager của lần đăng nhập thất bại khi tải trang xung đột, đọc danh sách phiên và lấy preempt_sessid động. Không tạo client mới làm mất SID trước bước xác nhận.
- Chỉ gửi login_preempt sau khi người dùng chọn phiên và xác nhận.
- Giữ nguyên luồng đăng nhập HV3601P.


## v0.6.12
- Clients/Topology: phân biệt Node đã đọc thành công nhưng không có Client (reportedClientCount/clientCount = 0, không có readError) với Node chưa có dữ liệu hoặc gặp lỗi API/parser. Node rỗng hiển thị `0 Client`; cửa sổ chi tiết thông báo “Không có thiết bị nào đang kết nối với Node này.”
- Clients: trạng thái rỗng của từng AP hiển thị “Không có Client đang kết nối.” khi dữ liệu xác nhận số lượng bằng 0; vẫn giữ thông báo lỗi khi không đọc được dữ liệu.
- Màn hình chọn Router: đánh dấu cả hai hồ sơ là “Đã hỗ trợ”; hiển thị rõ HV3601P v9.3 firmware FPT và F6601P firmware VT9.3.10P2N7, đồng bộ cách trình bày.
- README cập nhật F6601P thành hồ sơ đã hỗ trợ (VT9.3.10P2N7), đồng thời ghi rõ chưa khẳng định tương thích với mọi firmware F6601P khác.
- Giữ nguyên luồng đăng nhập/session và parser Topology; không thay đổi xử lý preempt F6601P hoặc xác thực HV3601P.
- Tăng versionCode lên 59, versionName lên 0.6.12.
- Source update. Chưa xác nhận Android APK build trong môi trường này vì không có Android SDK, Gradle executable hoặc gradle-wrapper.jar.


## v0.8.8 Beta 3

- Add F6601P LAN Management: Allocated Address (DHCP), DHCP Server, DHCP Binding, DHCP Port Control.
- DHCP Server and DHCP Port Control are read-only and expose no write action.
- DHCP Binding supports Add/Delete only; Edit is not implemented because its request was not captured.
- Encoded DHCP Server IP/pool/DNS fields are intentionally not displayed as plaintext.
- versionCode 94 / versionName `0.8.8-beta3`.


## v0.8.8 Beta 7 (Version Code 98)
- F6601P DHCP Server: decode only fields declared in the XML `<encode>` list using the firmware Web UI algorithm (AES-256-CBC, SHA-256-derived key and reversed-token IV, ZeroPadding), with the per-page `_sessionTmpToken` read dynamically.
- Keep DHCP Server read-only; no configuration write actions added.
- Dashboard: translate the saved-login/no-data notice consistently in English and Simplified Chinese, including its last-read suffix.
- Clients: replace native Android/WebView filter dropdown popup with an in-app picker sheet styled to match the app's cards and tables; filter values and behavior remain unchanged.
- Preserve existing Login/Auth/Session and router-specific API flows.
- Verification: source-level checks only; Kotlin/Gradle build and real-router verification remain pending.


## v0.8.8 Beta 10 (Version Code 101)
- Local Network: format F6601P and HV3601P DHCP Server Lease Time as `HH:MM:SS` instead of raw seconds.
- Support Development: make the right chevron open the donation page, matching the main action button.
- Android Back: close the donation page and return to the previous Tools screen instead of exiting the app.
- MoMo: display phone number `0967880456` and add a copy action.
- Donation QR: add Save QR image actions for Vietcombank and MoMo using Android's document picker, allowing the user to choose where to save each PNG.
- Audit donation localization strings for Vietnamese, English and Simplified Chinese.
- Preserve router APIs, DHCP behavior, Login/Auth/Session and existing QR source images.
- Source-level verification only; Kotlin/Gradle compilation and device testing remain pending.


## v0.8.8 Beta 15 (Version Code 106)
- Local Network: show WLAN Alias (e.g. `SSID1`) alongside the actual SSID name in WLAN Status and WLAN Client Status.
- Use the captured `Alias` / `AliasName` fields directly; do not infer SSID number from list position.
- Applied to HV3601P V9.3 FPT and F6601P VT9.3.10P2N7 read-only status views.
- No Login/Auth/Session, API endpoint, or router write behavior changed.
- Source-level verification only; Android Gradle build and physical-router testing remain pending.
