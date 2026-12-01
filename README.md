# MacroKey (Fabric 1.21.11)

Nhấn 1 phím tắt → mod tự "bấm" lần lượt các nút đã thiết lập (chuột phải, ô 1, ô 2, nhảy...).
Menu thiết kế kiểu Dynamic Island, tự vẽ hoàn toàn (không dùng texture của Minecraft).

## Cách dùng
1. Vào game, bấm **K** để mở menu (hoặc gõ `/macrokey`).
   Đổi phím mở menu tại **Cài đặt > Điều khiển > MacroKey > Mở menu MacroKey**.
2. **+ Thêm macro** → bấm ô **Phím kích hoạt** rồi nhấn phím/nút chuột muốn gán (nút X để xoá phím).
3. **+ Thêm bước**. Mỗi bước gồm:
   - **Nút**: bấm vào để chọn (Chuột phải, Chuột trái, Ô 1-9, Nhảy, Ngồi, Ném đồ, Đổi tay, Chờ...)
   - **Thời gian**: bấm vào để đặt **tick / mili giây / giây / phút / giờ** chờ trước khi bước này chạy
     (tính từ lúc bước trước chạy; bước đầu tính từ lúc nhấn phím tắt).
     Toàn bộ = 0 (mặc định) thì bước chạy theo ô tick của macro.
     Nếu đặt cả tick lẫn thời gian thì bước chờ đủ cả hai rồi mới chạy.
   - Mũi tên lên/xuống để đổi thứ tự, X để xoá bước.
4. Trong game, nhấn phím kích hoạt để chạy, nhấn lần nữa để dừng. Mở menu/inventory/chat cũng sẽ dừng macro.

## Thời gian và tick
   - Ví dụ: `Chuột phải` (1 giây) → `Chuột trái` (5 giây): nhấn phím tắt, 1 giây sau bấm chuột phải, 5 giây nữa bấm chuột trái.
   - Bước thời gian 0 liền nhau chạy theo ô **Chạy hết trong (tick)** của macro (mặc định **1** = tất cả cùng 1 tick, 0,05 giây).
     `N` = trải đều trong N tick. Bước có thời gian > 0 mở đầu một đoạn mới, đoạn đó cũng tính tick như vậy.
   - Thời gian chạy theo tick của game nên sai số tối đa 1 tick (50 ms); ms dưới 50 coi như tick kế.
   - **Ô 1-9**: đổi ô tức thì. **Chuột phải/trái/giữa, Ném đồ, Đổi tay**: thực hiện ngay trong tick, đúng thứ tự.
   - Nút khác (Nhảy, Ngồi, Đi...): bấm giữ phím 1 tick.
   - Bước **Chờ** không bấm gì, chỉ dùng để tạo khoảng chờ bằng thời gian của nó.

Cấu hình lưu ở `config/macrokey.json`.

## Lưu ý
- Mod chạy phía client, không cần cài lên server.
- Các nút dùng theo phím đang gán trong Controls của game; nút nào chưa gán thì bước đó bị bỏ qua.
- Launcher điện thoại: gán 1 nút ảo trong launcher vào phím kích hoạt / phím mở menu.

## Build
Đẩy lên GitHub, workflow `.github/workflows/build.yml` sẽ build và xuất file jar trong Artifacts.
Hoặc chạy `gradle build` (Gradle 9.2+, Java 21).
