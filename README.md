[Tiếng Việt](https://github.com/baolich2/zte-mesh-manager/blob/main/README.md) | [English](https://github.com/baolich2/zte-mesh-manager/blob/main/README_EN.md)
# ZTE Mesh Manager for Android
- Phiên bản APK phát hành: v0.9.9
- Mã nguồn mới nhất đã công bố: v0.8.8

### Tổng quan & Thiết bị
<p align="center">
<img width="49%" alt="IMG_20261212_213806" src="https://github.com/user-attachments/assets/a86276cf-2a9f-423c-a728-eb7003e5eedc" />
<img width="49%" alt="IMG_20261212_213907" src="https://github.com/user-attachments/assets/2c6b1457-b2b9-41c6-9c60-8a7c0938f5a2" />
</p>

### Sơ đồ kết nối & Thông tin Node
<p align="center">
<img width="49%"
alt="Screenshot_2026-12-12-21-36-37-045_com ztemeshmanager app" src="https://github.com/user-attachments/assets/ff8367cc-2a70-4eb4-b907-c3ce7d91688b" />
<img width="49%"
alt="IMG_20261212_213833" src="https://github.com/user-attachments/assets/5e8c5c3c-63f9-4067-bc95-3553b5aa2e94" />
</p>

### Mạng nội bộ
<p align="center">
<img width="32%"
alt="Screenshot_2026-12-12-21-33-53-368_com ztemeshmanager app" src="https://github.com/user-attachments/assets/0e129d1c-4f79-4b12-983f-5d151088e8e5" />
<img width="32%"
alt="Screenshot_2026-12-12-21-34-37-528_com ztemeshmanager app" src="https://github.com/user-attachments/assets/6bddc391-4f11-4fa3-853d-42b27f1daf33" />
<img width="32%"
alt="Screenshot_2026-12-12-21-34-16-925_com ztemeshmanager app" src="https://github.com/user-attachments/assets/601c6b7e-f9ef-414e-8e85-bc880a331227" />
</p>

### Công cụ & Thông tin Router
<p align="center">
<img width="49%"
alt="Screenshot_2026-12-12-21-34-56-287_com ztemeshmanager app" src="https://github.com/user-attachments/assets/3640bdaa-9ee1-46d9-a875-e5d5ccd5e486" />
<img width="49%"
alt="IMG_20261212_215257" src="https://github.com/user-attachments/assets/32a7c24c-749d-4268-9de7-02b4c4d6ebea" />
</p>

## Các loại Router được hỗ trợ

| Loại Router | Firmware | Địa chỉ HTTPS mặc định | Tài khoản mặc định |
|---|---|---|---|
| HV3601P v9.3 | `FPT` | `https://192.168.1.2/` | `admin` |
| F6601P | `Viettel` | `https://192.168.1.1/` | `admin` |
| F6600P | `FPT` | `https://192.168.1.1/` | `admin` |
| H196A | `Brazil` | `https://192.168.1.1/` | `multipro` |
| F6201B | `FPT` | `https://192.168.1.1/` | `admin` |

- Đây chỉ là các thông tin mặc định được điền sẵn. Người dùng có thể thay đổi cho phù hợp với địa chỉ IP và tài khoản thực tế của Router.
- Khi thay đổi loại Router, ứng dụng sẽ tự động cập nhật địa chỉ IP nếu địa chỉ đã lưu trùng với IP mặc định của model trước đó. Các địa chỉ IP do người dùng tự chỉnh sửa sẽ được giữ nguyên.

- Ứng dụng chỉ được xác nhận hỗ trợ trên các cấu hình Router và phiên bản firmware đã được kiểm thử liệt kê ở trên. Khả năng tương thích với các phiên bản firmware khác của cùng model Router không được đảm bảo.
- Một số tính năng chỉ khả dụng trên những model Router và phiên bản firmware nhất định. Hiện tại, hỗ trợ cho F6600P và F6201B vẫn đang trong giai đoạn thử nghiệm.

## Tính năng

- Tổng quan: Tổng quan về Controller, Agent, Access Point và các Client đang kết nối.
- Sơ đồ kết nối: Hiển thị trực quan cấu trúc kết nối giữa Controller và Agent, loại kết nối Backhaul, Link Speed, RSSI (nếu có), số lượng Client.
- Thông tin Node: Hiển thị chi tiết thông tin Access Point, bao gồm địa chỉ IP, địa chỉ MAC, vai trò, loại kết nối Backhaul, Link Speed và thông tin các Client đang kết nối.
- Quản lý Client: Hiển thị cây phân cấp AP cha – Client con, hỗ trợ tìm kiếm và lọc thiết bị. Cho phép đổi tên các Client và Access Point đang kết nối.
- Mạng nội bộ (Local Network): Hiển thị trạng thái LAN và WLAN, cấu hình sóng Wi-Fi và SSID, thông tin các cổng LAN, trạng thái kết nối của Client qua mạng LAN/WLAN. Các tính năng khả dụng tùy thuộc vào model Router và phiên bản firmware.
- Thông tin Router: Hiển thị model thiết bị, số sê-ri, phiên bản phần cứng/phần mềm/boot, nhà sản xuất, CPU, bộ nhớ và thời gian hoạt động (nếu có).
- Quản lý Router: Quản lý kết nối và phiên đăng nhập Router, đồng bộ dữ liệu và thực hiện các thao tác khởi động lại Router được hỗ trợ.
- Hỗ trợ đa ngôn ngữ: Tiếng Việt, tiếng Anh và tiếng Trung giản thể. Các thuật ngữ kỹ thuật thông dụng như Dashboard, Topology, Mesh, Agent, Node, Backhaul và Link Speed được giữ nguyên ở những vị trí phù hợp.
- Giao diện: Hỗ trợ 7 giao diện: Light, Dark, Black, Gradient, Glass, Cyber và Hacker HUD
- Tự động làm mới dữ liệu và cho phép tùy chỉnh chu kỳ làm mới. Cài đặt mới mặc định là 360 giây; các tùy chọn đã lưu và được hỗ trợ sẽ được giữ nguyên.
- Ứng dụng chủ động không tích hợp chức năng Factory Reset nhằm tránh việc vô tình làm mất cấu hình mạng và thông tin cấp phát dịch vụ từ nhà mạng (ISP).
  
## Biên dịch bằng Android Studio
1. Giải nén file ZIP chứa mã nguồn.
2. Trong Android Studio, chọn Open và mở thư mục gốc của dự án, nơi chứa file settings.gradle.kts.
3. Chờ quá trình Gradle Sync hoàn tất.
4. Chọn Build → Build APK(s).
5. Nếu quá trình biên dịch thất bại, hãy kiểm tra lỗi đầu tiên có ý nghĩa trong mục Build Output và gửi nội dung đó để được hỗ trợ chẩn đoán.

Cấu hình biên dịch: Android Gradle Plugin 8.7.3, Kotlin 2.0.21, compile SDK 35, Java/JVM target 17.
Gói mã nguồn không bao gồm file gradle-wrapper.jar; Android Studio cần có bản Gradle và cấu hình tương thích để thực hiện biên dịch.

## Tuyên bố miễn trừ trách nhiệm
Đây là dự án cộng đồng độc lập, không liên kết, không được ZTE Corporation xác nhận, bảo trợ hoặc tài trợ.

## Lời cảm ơn

Được phát triển dựa trên tài liệu tham khảo từ [zte_tracker](https://github.com/juacas/zte_tracker) của [juacas](https://github.com/juacas), và [zte-tracker-bot](https://github.com/ppptran/zte-tracker-bot) của [ppptran](https://github.com/ppptran).

Xin gửi lời cảm ơn đặc biệt đến cả hai tác giả vì đã chia sẻ công trình và những đóng góp của mình.

## Giấy phép

Dự án này được cấp phép theo PolyForm Noncommercial License 1.0.0.
Bạn có thể sử dụng, chỉnh sửa và phân phối phần mềm này cho các mục đích phi thương mại, với điều kiện tuân thủ các điều khoản của giấy phép.
Mọi hoạt động sử dụng cho mục đích thương mại đều phải được sự cho phép riêng của chủ sở hữu bản quyền.
Vui lòng xem file [LICENSE](
LICENSE) để biết đầy đủ các điều khoản cấp phép.

## Kho lưu trữ mã nguồn

https://github.com/baolich2/zte-mesh-manager
