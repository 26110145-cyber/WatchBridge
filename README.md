# WatchBridge v2 (Redmi Watch 5 Active Companion)

Bản nâng cấp All-in-One gộp 3 tính năng vào **1 app duy nhất** với giao diện dark OLED lấy cảm hứng từ widget của Redmi Watch 5 Active và **logo adaptive icon vector riêng**:

1. **Maps:** Lọc chỉ đường Google Maps kèm mũi tên (`↱`, `↰`, `↗`, `↖`, `↑`, `↻`, `↺` hoặc tùy chọn mũi tên cơ bản `→ ← ↑`), chống rung lắt nhắt theo mốc `550m / 220m / 60m`, có khung xem trước giống màn đồng hồ.
2. **Morning Brief:** Hẹn giờ sáng sớm (AlarmManager) tự gom **Lịch Google** (`CalendarContract`), **Gmail & thông báo qua đêm** (`NotificationListenerService` — không cần OAuth), **Tin tức RSS**, gửi **Gemini API** tóm tắt ngắn gọn rồi bắn 4 thông báo `[1/4]..[4/4]` lên cổ tay. Để trống API key vẫn chạy tóm tắt nhanh offline.
3. **Watch Remote (PPT + AI):** Mượn tạm màn hình Nhạc (`MediaSession`) trên Redmi Watch 5 Active làm menu 3 nút:
   - `MENU`: `⏮ / ⏭` đổi giữa `PPT` / `GEMINI` / `NHAC THAT`, `⏯` để vào.
   - `PPT`: `⏭` qua slide, `⏯` lùi slide, `⏮` quay về MENU (tự bắn Speaker Notes lên đồng hồ).
   - `GEMINI`: `⏯` tóm tắt nhanh ngay lúc đó, `⏭` tạo Morning Brief, `⏮` quay về MENU.
   - Chọn `NHAC THAT` hoặc tắt công tắc trong app để trả lại quyền điều khiển Spotify / YouTube bình thường.

## Cách build ra APK bằng GitHub Actions (không cần Android Studio)
1. Giải nén file zip này.
2. Trên repo GitHub (`WatchMapsBridge` hoặc tạo repo mới tên `WatchBridge`), tải toàn bộ file/thư mục bên trong `WatchBridge` lên (giữ nguyên cấu trúc `.github/`, `app/`, `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`).
3. Vào tab **Actions** → chờ dòng `Build Android APK` báo **tích xanh ✅** (đã khóa sẵn **Gradle 8.7**).
4. Kéo xuống mục **Artifacts** → tải **`WatchBridge-APK`** → giải nén lấy `app-debug.apk` và cài đè lên điện thoại!

## Cách chạy Remote Slide PPT trên Laptop
1. Mở terminal/cmd trong thư mục `laptop_remote`.
2. Chạy: `python laptop_remote.py` (tùy chọn cài `pip install pyautogui` để gửi phím mượt nhất; Windows cài thêm `pip install pywin32` để tự đọc Speaker Notes thật trong PowerPoint).
3. Nhập địa chỉ `IP:8765` hiện trên màn hình terminal vào tab **Remote** của app điện thoại (đảm bảo điện thoại và laptop dùng chung Wi-Fi).
4. Mở slide (PowerPoint, Google Slides, PDF) toàn màn hình, bật Remote trên app → mở mục Nhạc trên Redmi Watch 5 Active là bấm chuyển slide ngay!
