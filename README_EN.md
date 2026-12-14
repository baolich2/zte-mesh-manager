[Tiếng Việt](https://github.com/baolich2/zte-mesh-manager/blob/main/README.md) | [English](https://github.com/baolich2/zte-mesh-manager/blob/main/README_EN.md)
# ZTE Mesh Manager for Android
- APK Release: [v0.9.9](https://github.com/baolich2/zte-mesh-manager/releases/tag/v0.9.9)
- Latest Published Source Code: v0.8.8

### Dashboard & Clients
<p align="center">
<img width="49%" alt="IMG_20261212_213806" src="https://github.com/user-attachments/assets/a86276cf-2a9f-423c-a728-eb7003e5eedc" />
<img width="49%" alt="IMG_20261212_213907" src="https://github.com/user-attachments/assets/2c6b1457-b2b9-41c6-9c60-8a7c0938f5a2" />
</p>

### Topology & Node Information
<p align="center">
<img width="49%"
alt="Screenshot_2026-12-12-21-36-37-045_com ztemeshmanager app" src="https://github.com/user-attachments/assets/ff8367cc-2a70-4eb4-b907-c3ce7d91688b" />
<img width="49%"
alt="IMG_20261212_213833" src="https://github.com/user-attachments/assets/5e8c5c3c-63f9-4067-bc95-3553b5aa2e94" />
</p>

### Local Network
<p align="center">
<img width="32%"
alt="Screenshot_2026-12-12-21-33-53-368_com ztemeshmanager app" src="https://github.com/user-attachments/assets/0e129d1c-4f79-4b12-983f-5d151088e8e5" />
<img width="32%"
alt="Screenshot_2026-12-12-21-34-37-528_com ztemeshmanager app" src="https://github.com/user-attachments/assets/6bddc391-4f11-4fa3-853d-42b27f1daf33" />
<img width="32%"
alt="Screenshot_2026-12-12-21-34-16-925_com ztemeshmanager app" src="https://github.com/user-attachments/assets/601c6b7e-f9ef-414e-8e85-bc880a331227" />
</p>

### Tools & Router Information
<p align="center">
<img width="49%"
alt="Screenshot_2026-12-12-21-34-56-287_com ztemeshmanager app" src="https://github.com/user-attachments/assets/3640bdaa-9ee1-46d9-a875-e5d5ccd5e486" />
<img width="49%"
alt="IMG_20261212_215257" src="https://github.com/user-attachments/assets/32a7c24c-749d-4268-9de7-02b4c4d6ebea" />
</p>

## Supported Router Profiles

| Router Model | Firmware | Default HTTPS address | Default Account |
|---|---|---|---|
| HV3601P v9.3 | `FPT` | `https://192.168.1.2/` | `admin` |
| F6601P | `Viettel` | `https://192.168.1.1/` | `admin` |
| F6600P | `FPT` | `https://192.168.1.1/` | `admin` |
| H196A / HV3601P v9.3 | `Brazil` | `https://192.168.1.1/` | `multipro` |
| F6201B | `FPT` | `https://192.168.1.1/` | `admin` |

These are prefilled defaults only, users can edit the username field.
The default IP address shown is for reference only. It may vary depending on your network configuration and can be changed to match your router's actual IP address. When changing router models, the app automatically updates the address only if the saved address matches the previous model's default IP. Any user-customized address is retained.

Support has been verified only for the tested router and firmware profiles listed above. Compatibility with other firmware revisions of the same router model is not guaranteed.

## Features

- Dashboard: Overview of Controller, Agents, Access Points and connected Clients.
- Mesh Topology: Visual diagram showing Controller/Agent hierarchy, backhaul type, Link Speed, RSSI where available, client counts and animated directional arrows.
- Node Information: Detailed Access Point information, including IP address, MAC address, role, backhaul type, Link Speed and connected Client details.
- Clients Management: AP-parent/client-child tree view with device search and filtering options. Supports renaming connected Clients and Access Points.
- Local Network: LAN and WLAN status, wireless radio and SSID configuration, LAN port information, and connected LAN/WLAN client status. Available features depend on the router model and firmware.
- Router Information: Device model, serial number, hardware/software/boot versions, manufacturer, CPU, memory and uptime where available.
- Router Management: Router connection and session management, data synchronization and supported router reboot actions.
- Multi-language Support: Vietnamese, English and Simplified Chinese. Common technical terms such as Dashboard, Topology, Mesh, Agent, Node, Backhaul and Link Speed are retained where appropriate.
- Appearance: Seven themes: Light, Dark, Black, Gradient, Glass, Cyber Security and Hacker HUD.
- Automatic Refresh: Configurable refresh interval. New installations default to 360 seconds, while supported saved preferences are retained.

### Safety

Factory Reset is intentionally not included to prevent accidental loss of ISP provisioning and network configuration.

Some features are specific to certain router models and firmware versions. Support for the F6600P and F6201B is currently experimental.

## Build with Android Studio

1. Extract the source ZIP.
2. In Android Studio choose **Open** and select the project root containing `settings.gradle.kts`.
3. Allow Gradle Sync to complete.
4. Choose **Build → Build APK(s)**.
5. If the build fails, inspect the first meaningful error in **Build Output** and share that output for diagnosis.

Build configuration: Android Gradle Plugin `8.7.3`, Kotlin `2.0.21`, compile SDK `35`, Java/JVM target `17`. The source package does not include `gradle-wrapper.jar`; Android Studio must have a compatible Gradle installation/configuration.

## Disclaimer

This is an independent community project and is not affiliated with, endorsed by, or sponsored by ZTE Corporation.

## Credits

Developed with reference to [zte_tracker](https://github.com/juacas/zte_tracker) by [juacas](https://github.com/juacas), and [zte-tracker-bot](https://github.com/ppptran/zte-tracker-bot) by [ppptran](https://github.com/ppptran).

Special thanks to both authors for sharing their work and contributions.

## License

This project is licensed under the PolyForm Noncommercial License 1.0.0.
You may use, modify and distribute this software for noncommercial purposes, subject to the license terms. Commercial use requires separate permission from the copyright holder.
See the [LICENSE](
LICENSE) file for the full license terms.

## Repository

https://github.com/baolich2/zte-mesh-manager
