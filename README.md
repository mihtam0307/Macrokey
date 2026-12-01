# MacroKey (Fabric 1.21.11)

Nhấn 1 phím tắt → mod tự "bấm" lần lượt các nút đã thiết lập (chuột phải, ô 1, ô 2, nhảy...).
Menu thiết kế kiểu Dynamic Island, tự vẽ hoàn toàn (không dùng texture của Minecraft).

## Cách dùng
1. Vào game, bấm **K** để mở menu (hoặc gõ `/macrokey`).
   Đổi phím mở menu tại **Cài đặt > Điều khiển > MacroKey > Mở menu MacroKey**.
2. **+ Thêm macro** → bấm ô **Phím kích hoạt** rồi nhấn phím/nút chuột muốn gán (nút X để xoá phím).
3. **+ Thêm bước**. Mỗi bước gồm:
   - **Nút**: bấm vào để chọn (Chuột phải, Chuột trái, Ô 1-9, Nhảy, Ngồi, Ném đồ, Đổi tay, Chờ...)
   - **Giữ**: số tick giữ nút (20 tick = 1 giây). Bấm giữ nút +/- để tăng giảm nhanh.
   - **Chờ**: số tick nghỉ thêm sau khi giữ xong, rồi mới sang bước sau. `0` = sang bước sau ngay.
     Các bước luôn chạy **lần lượt**: bước sau chỉ bắt đầu khi bước trước đã xong (Giữ + Chờ).
   - Mũi tên lên/xuống để đổi thứ tự, X để xoá bước.
4. Trong game, nhấn phím kích hoạt để chạy, nhấn lần nữa để dừng. Mở menu/inventory/chat cũng sẽ dừng macro.

Ví dụ "Chuột phải → 1 → 2": 3 bước `Chuột phải`, `Ô 1`, `Ô 2`, Giữ 1, Chờ 0 → chạy lần lượt, mỗi bước cách nhau 1 tick (0,05 giây).

Cấu hình lưu ở `config/macrokey.json`.

## Lưu ý
- Mod chạy phía client, không cần cài lên server.
- Các nút dùng theo phím đang gán trong Controls của game; nút nào chưa gán thì bước đó bị bỏ qua.
- Launcher điện thoại: gán 1 nút ảo trong launcher vào phím kích hoạt / phím mở menu.

## Build
Đẩy lên GitHub, workflow `.github/workflows/build.yml` sẽ build và xuất file jar trong Artifacts.
Hoặc chạy `gradle build` (Gradle 9.2+, Java 21).
