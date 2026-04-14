# ServerHide

Plugin Minecraft cho **Folia 1.21.11**.

## Tính năng
- `/hide` bật / tắt ẩn tên cho chính mình
- Khi bật hide:
  - nametag mặc định của player bị ẩn
  - một `TextDisplay` hiện trên đầu với hiệu ứng kiểu `&k` / ký tự nhảy liên tục cho người chơi thường
  - **không thay đổi tên trong tab list**
- `/hide check` dành cho admin để nhìn vào player và hiện tên thật nếu người đó đang hide
- `/hide reveal true|false` cho phép admin bật / tắt chế độ luôn nhìn thấy **tên thật trên đầu** của các player đang hide

## Quyền
- `hide.use`
- `hide.admin`

## Build
```bash
mvn clean package
```

Jar sau khi build nằm trong:
```bash
target/serverhide-1.1.0.jar
```

## Cách hoạt động
Plugin dùng **scoreboard team** để ẩn nametag mặc định, sau đó tạo `TextDisplay` bám trên đầu player:
- một display obfuscated cho người chơi thường
- một display tên thật chỉ hiện với admin đã bật `/hide reveal true`

## Lưu ý quan trọng
Bản này dùng **scoreboard team** để ẩn nametag mặc định. Nếu server của bạn đang dùng plugin khác cũng quản lý team / nametag / prefix (ví dụ TAB, NametagEdit, LuckPerms prefix kiểu team-based), có thể sẽ bị xung đột vì một player chỉ có thể nằm trong một team trên cùng scoreboard.

Nếu server của bạn đang có hệ thống nametag phức tạp, hướng an toàn hơn là viết bản packet/NMS hoặc dùng ProtocolLib.


## Ghi chú Folia
- Bản này dùng `teleportAsync(...)` cho TextDisplay vì Folia chặn `Entity#teleport(...)` trong region threading.
- Hiệu ứng tên kiểu `&k` được giả lập bằng cách server random lại chuỗi mỗi tick, vì `TextDecoration.OBFUSCATED` trên TextDisplay có thể không tạo cảm giác chữ chạy liên tục.
