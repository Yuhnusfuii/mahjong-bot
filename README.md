# Mahjong Bot

Bot Android tự chơi game mạt chược ghép đôi (khay 4 ô): nhìn màn hình, tính nước đi, rồi tự chạm. / Android bot that plays a mahjong pair matching game (tray with 4 slots) by itself.

## Cài đặt

1. Tải `mahjongbot-x.y.z.apk` ở [Releases](https://github.com/Yuhnusfuii/mahjong-bot/releases/latest) và cài (Android 11 trở lên).
2. Mở app, cấp quyền **Hiển thị trên ứng dụng khác** và bật **Dịch vụ trợ năng** "Mahjong Bot".
   Nếu Android báo "Cài đặt bị hạn chế": Cài đặt → Ứng dụng → Mahjong Bot → ⋮ → Cho phép cài đặt bị hạn chế.
3. Bấm **Bật bot nổi**, mở game, vào màn rồi bấm **▶ Auto**.

## Bảng nổi

| Nút | Việc |
|---|---|
| ▶ Auto | Chơi hết màn, rồi tự sang màn sau |
| ⏭ 1 | Đi một nước |
| ⏹ | Dừng |
| 🐞 | Vẽ những gì bot nhìn thấy (chậm hơn một chút) |
| 📷 | Lưu ảnh màn hình và nhật ký để báo lỗi |

Khi đang chơi, bảng thu lại thành một thanh nhỏ ở mép trên để không che khay.
Nếu máy bạn có nút tròn nổi (phím Home ảo), nên kéo nó ra khỏi khay và bàn chơi: bot vẫn nhận ra quân bị nó che một phần, nhưng nhìn rõ thì chắc chắn hơn.

## Bot chơi thế nào

- Thấy hết quân thì tính sẵn đường đi tới khi sạch bàn, không để khay đầy.
- Có quân bị che thì mở dần, và nhớ quân nào nằm ở đâu. Thua thì bấm **Restart** và chơi lại, lần này đã biết quân bị che.
- Không bao giờ bấm **Continue** (nút xem quảng cáo). Hết nước đi thì bấm xáo bài (tối đa 3 lần mỗi ván), và chỉ khi nút còn hiện số 1, 2 hoặc 3.
- Tắt được tự chơi lại và tự xáo bài ở thẻ **Cài đặt**.

Thắng thì bot tự bấm **Continue** sang màn kế. Có quảng cáo chen giữa thì bot đứng chờ: bạn tắt quảng cáo đi là nó chơi tiếp.

## Cập nhật

App tự kiểm tra bản mới mỗi khi mở. Bấm **Tải & Cài đặt**, rồi **Cập nhật**.
Nếu Google Play Protect hỏi quét ứng dụng: bấm **Quét ứng dụng**, hoặc **Thông tin chi tiết** → **Cài đặt mà không quét**.
