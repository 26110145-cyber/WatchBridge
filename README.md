# WatchMaps Bridge (Redmi Watch 5 Active)

Ứng dụng Android tối giản dùng `NotificationListenerService` để đọc thông báo dẫn đường từ Google Maps, lọc gọn nội dung và chống rung lặp (debounce), sau đó đẩy thành thông báo sạch để **Mi Fitness** chuyển tiếp lên **Redmi Watch 5 Active**.

## Cách xuất file APK để cài lên điện thoại
1. Giải nén file `.zip` này.
2. Mở **Android Studio** -> chọn **Open** -> trỏ vào thư mục `WatchMapsBridge`.
3. Chờ Gradle Sync tải thư viện xong.
4. Trên thanh menu chọn: **Build -> Build Bundle(s) / APK(s) -> Build APK(s)**.
5. Sau khi build xong, bấm **locate** ở góc phải để lấy file `app-debug.apk`, gửi vào điện thoại và cài đặt.

## Cách cấu hình trên điện thoại
1. Mở app **WatchMaps Bridge** -> bấm **Mở cài đặt cấp quyền Notification Access** -> gạt BẬT cho *WatchMaps Bridge*.
2. Mở app **Mi Fitness** -> **Thiết bị** -> **Thông báo ứng dụng**:
   - **TẮT** thông báo của *Google Maps* (để không bị nhảy 2 thông báo cùng lúc).
   - **BẬT** thông báo của *WatchMaps Bridge*.
3. Vào Cài đặt điện thoại -> Ứng dụng -> chọn *WatchMaps Bridge* và *Mi Fitness* -> **Pin** -> chọn **Không hạn chế (Unrestricted)**.
4. Quay lại app *WatchMaps Bridge*, bấm **Gửi thử thông báo lên đồng hồ** để test.
