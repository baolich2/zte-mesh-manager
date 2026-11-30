# ZTE Mesh Manager

### Dashboard & Clients
<img width="1450" height="1664" alt="zte-mesh-manager-dashboard-clients-1" src="https://github.com/user-attachments/assets/f5c39123-26af-4288-90c0-4bf9bcdc74bd" />

### Topology & Node Information
<img width="1450" height="1664" alt="zte-mesh-manager-topology-node-info" src="https://github.com/user-attachments/assets/8b7b6de5-30a9-43ec-ab64-81b2f343bc7a" />

### Local Network
<img width="1450" height="1664" alt="zte-mesh-manager-local-network-status-lan" src="https://github.com/user-attachments/assets/8f799580-0eee-4e9b-b970-ceab79999710" />

### Tools & Router Information
<img width="1450" height="1664" alt="zte-mesh-manager-tools-router-information" src="https://github.com/user-attachments/assets/802358e5-1527-44e5-b519-07c29ff46122" />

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

## Build with Android Studio

1. Extract the source ZIP.
2. In Android Studio choose **Open** and select the project root containing `settings.gradle.kts`.
3. Allow Gradle Sync to complete.
4. Choose **Build → Build APK(s)**.
5. If the build fails, inspect the first meaningful error in **Build Output** and share that output for diagnosis.

Build configuration: Android Gradle Plugin `8.7.3`, Kotlin `2.0.21`, compile SDK `35`, Java/JVM target `17`. The source package does not include `gradle-wrapper.jar`; Android Studio must have a compatible Gradle installation/configuration.

##Disclaimer
This is an independent community project and is not affiliated with, endorsed by, or sponsored by ZTE Corporation.

## Repository

https://github.com/baolich2/zte-mesh-manager
