# ZTE Mesh Manager for Android
- APK Release: v0.9.8 beta 7
- Latest Published Source Code: v0.8.8

### Dashboard & Clients
<img width="1600" height="1803" alt="ZTE-Mesh-Manager-v0 9 7-GitHub-Screenshots-Described" src="https://github.com/user-attachments/assets/b21a40c4-ce66-40d0-b073-5138631eff1c" />

### Topology & Node Information
<img width="1600" height="1803" alt="ZTE-Mesh-Manager-v0 9 7-GitHub-Topology-Node-Info" src="https://github.com/user-attachments/assets/c722abe7-db52-4d99-b01b-d2c8d207b7a8" />

### Local Network
<img width="1600" height="1803" alt="ZTE-Mesh-Manager-v0 9 7-GitHub-Local-Network" src="https://github.com/user-attachments/assets/98c1c63a-106d-48ff-86bd-c821447f061d" />

### Tools & Router Information
<img width="1600" height="1803" alt="ZTE-Mesh-Manager-v0 9 7-GitHub-Settings" src="https://github.com/user-attachments/assets/a2453440-4ac0-40a4-bfb6-c61300fbdd3b" />

## Supported Router Profiles

| Selected profile | Firmware | Default HTTPS address |
|---|---|---|
| HV3601P v9.3 | `FPT` | `https://192.168.1.11/` |
| F6601P | `VT9.3.10P2N7` | `https://192.168.1.1/` |
| F6600P | `FPT` | `https://192.168.1.1/` |
| H196A | `Brazil` | `https://192.168.1.1/` |
| F6201B | `VP9.3.10P6N3` | `https://192.168.1.1/` |

## Default Account Names

- H196A: multipro
- HV3601P V9.3, F6601P, F6201B and F6600P: admin

These are prefilled defaults only; users can edit the username field.

Support has been verified only for the tested router and firmware profiles listed above. Compatibility with other firmware revisions of the same router model is not guaranteed.

The default IP address shown is for reference only. It may vary depending on your network configuration and can be changed to match your router's actual IP address. When changing router models, the app automatically updates the address only if the saved address matches the previous model's default IP. Any user-customized address is retained.

## Features

- Dashboard: Overview of Controller, Agents, Access Points and connected Clients.
- Mesh Topology: Visual diagram showing Controller/Agent hierarchy, backhaul type, Link Speed, RSSI where available, client counts and animated directional arrows.
- Node Information: Detailed Access Point information, including IP address, MAC address, role, backhaul type, Link Speed and connected Client details.
- Clients Management: AP-parent/client-child tree view with device search and filtering options. Supports renaming connected Clients and Access Points.
- Local Network: LAN and WLAN status, wireless radio and SSID configuration, LAN port information, and connected LAN/WLAN client status. Available features depend on the router model and firmware.
- Router Information: Device model, serial number, hardware/software/boot versions, manufacturer, CPU, memory and uptime where available.
- Router Management: Router connection and session management, data synchronization and supported router reboot actions.
- Multi-language Support: Vietnamese, English and Simplified Chinese. Common technical terms such as Dashboard, Topology, Mesh, Agent, Node, Backhaul and Link Speed are retained where appropriate.
- Appearance: Four themes: Light, Dark, Black and Gradient.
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
See the [LICENSE](LICENSE) file for the full license terms.

## Repository

https://github.com/baolich2/zte-mesh-manager
