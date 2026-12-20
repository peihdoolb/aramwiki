# AAA ARAM Wiki VN

Ứng dụng Android tra cứu nhanh **Liên Minh Huyền Thoại: Tốc Chiến — AAA ARAM** bằng tiếng Việt. Ứng dụng hoạt động offline ngay từ lần mở đầu, dùng dữ liệu miễn phí của [aramwiki.com](https://aramwiki.com/) (snapshot **Patch 7.3h**, cập nhật `2026-12-17`) và có nút tải dữ liệu lõi mới khi có mạng.

- **Package:** `com.peihdoolb.aramwiki`
- **Tên hiển thị:** AAA ARAM Wiki VN
- **Nền tảng:** Android native, Kotlin + Jetpack Compose + Material 3 (Dark Mode `#0B1020`)
- **minSdk / targetSdk / compileSdk:** 24 / 35 / 35
- **Repo:** <https://github.com/peihdoolb/aramwiki>

## Tính năng

1. **Tướng** — tìm không dấu bằng cả tiếng Việt và tiếng Anh; lọc Tier/vai trò; ghim yêu thích; xem gần đây. Chi tiết tướng gồm hướng dẫn nhanh, điều chỉnh ARAM, toàn bộ combo ghim/đề xuất, lộ trình trang bị cốt lõi + giày + món Đại Gia, thẻ cốt lõi/linh hoạt, bảng ngọc, thẻ cộng hưởng và cơ chế ẩn.
2. **Combo** — tra 93 combo theo Tier, nhóm lối chơi, tên thẻ/tướng/trang bị; xem hướng dẫn vận hành, thẻ bắt buộc/tùy chọn, trang bị và tướng phù hợp.
3. **Thẻ & Bộ Thẻ** — 209 thẻ cường hóa và 23 bộ; lọc Tier, bộ, vai trò, tag; mở bộ để xem các thẻ; chi tiết thẻ có mô tả, bộ cộng hưởng, ngọc kích hoạt, mô phỏng cấp 15 và combo liên quan.
4. **Đồ & Ngọc** — 113 trang bị chuẩn + **20 trang bị độc quyền Đại Gia 4000 vàng**, 55 ngọc. Lọc trang bị theo nhóm, cờ **Chỉ AAA ARAM**, nhóm Đại Gia; lọc ngọc theo nhánh/Tier; chi tiết có chỉ số, nội tại, hướng dẫn mua, thẻ cộng hưởng và mẹo ARAM.
5. **Hướng dẫn & Cài đặt** — quy trình chọn build trong 30 giây, giải thích Tier (EX/S+/S/A/B/C; không còn Silver/Gold/Prismatic), cách dùng bộ thẻ, bảng thuật ngữ Anh ↔ Việt có tìm kiếm, đổi ngôn ngữ (Song ngữ / Tiếng Việt / English), cập nhật dữ liệu từ aramwiki.com, xóa cache ảnh/dữ liệu tải về, ghi nguồn và miễn trừ liên kết.

### Ngôn ngữ & dữ liệu

- Overlay tiếng Việt được hợp nhất trong `app/src/main/assets/vi/translations_vi.json`: 209 thẻ, 23 bộ, 93 combo, 133 trang bị (113 chuẩn + 20 Đại Gia), 55 ngọc, 144 hồ sơ tướng.
- Mặc định **Song ngữ**: nội dung tiếng Việt, tên gốc tiếng Anh hiển thị nhỏ. Có thể chọn thuần Việt hoặc English; tìm kiếm vẫn khớp cả tên tiếng Anh khi ở chế độ tiếng Việt.
- Nếu patch mới có ID chưa được dịch, ứng dụng tự fallback về tiếng Anh và gắn nhãn **EN · chưa có bản dịch** ở tiêu đề.
- Toàn bộ icon thẻ, trang bị, ngọc, tướng (143 ảnh Data Dragon + avatar chữ cái dự phòng cho Norra) được đóng gói offline: **540 icon**. Có 209 + 133 + 55 + 143 = 540 tệp.

## Cấu trúc chính

```text
.github/workflows/build-apk.yml    CI: kiểm tra dữ liệu → test → build APK → artifact/release
app/src/main/java/.../data/       Repository, tìm kiếm không dấu, model, DataStore
app/src/main/java/.../ui/         AramWikiRoot, 5 màn hình, bottom sheet chi tiết
app/src/main/assets/data/         Snapshot JSON offline (gồm kejin_items.json)
app/src/main/assets/icons/        Icon WebP/PNG offline
app/src/main/assets/vi/           Overlay bản dịch đã hợp nhất
app/src/test/                     Unit test JUnit cho tìm kiếm/localization
scripts/sync_data.py              Tải snapshot đầy đủ từ aramwiki.com + Data Dragon
scripts/sync_big_spender.py       Cập nhật riêng 20 trang bị Đại Gia + icon
scripts/kejin_sync.py             Chuyển đổi kejinItems từ static catalog
scripts/vi_parts/                 Các phần bản dịch nguồn do người biên tập
scripts/build_vi_overlay.py       Hợp nhất vi_parts → translations_vi.json
scripts/validate_project.py       Kiểm tra số lượng, ID, icon, độ phủ và số liệu
```

## Build bằng GitHub Actions (không build nặng trên PC)

Workflow `.github/workflows/build-apk.yml` chạy trên `ubuntu-latest`, JDK 17, Android SDK 35 và Gradle 8.11.1 (kèm Gradle Wrapper):

1. `python3 scripts/validate_project.py`
2. `./gradlew testDebugUnitTest assembleDebug --no-daemon --stacktrace`
3. Upload artifact **AAA-ARAM-Wiki-VN-debug**.
4. Khi push tag `v*`: build thêm release, upload `AAA-ARAM-Wiki-VN-<tag>.apk` vào GitHub Release.

Các lần chạy: <https://github.com/peihdoolb/aramwiki/actions/workflows/build-apk.yml>

```powershell
git tag v1.0.0
git push origin v1.0.0
```

> **Ký APK:** cấu hình hiện tại dùng chung debug signing cho bản release tiện cài đặt/thử nghiệm. Đây chưa phải khóa phát hành cố định cho production; muốn cài đè lâu dài nên tạo keystore riêng và đưa vào GitHub Secrets (Giai đoạn 2, tùy chọn trong kế hoạch).

## Kiểm tra và cập nhật dữ liệu

Yêu cầu Python 3 (chỉ dùng thư viện chuẩn):

```powershell
# Kiểm tra offline, không cần mạng
python scripts/validate_project.py

# Hợp nhất lại overlay sau khi sửa scripts/vi_parts/*.json
python scripts/build_vi_overlay.py

# Chỉ cập nhật 20 trang bị Đại Gia và icon của chúng
python scripts/sync_big_spender.py

# Cập nhật toàn bộ snapshot từ aramwiki.com + Riot Data Dragon
python scripts/sync_data.py
```

`validate_project.py` hiện chạy **15.183 phép kiểm tra**: số lượng/ID duy nhất, tham chiếu giữa thẻ–bộ–combo–tướng–trang bị–ngọc, đủ 540 icon đúng magic bytes, độ phủ bản dịch theo từng ID/trường, và mọi token số trong nội dung gốc tiếng Anh đều xuất hiện trong bản dịch tiếng Việt.

### Lưu ý về cập nhật trong ứng dụng

Nút **Cập nhật dữ liệu mới từ aramwiki.com** tải và kiểm tra trước các gói thẻ, bộ, trang bị, ngọc, danh sách tướng và mô phỏng, rồi mới ghi cache. Nếu tải lỗi, snapshot đang dùng được giữ nguyên. Bản build chi tiết 144 tướng là snapshot nặng nên vẫn đọc từ APK; muốn cập nhật chi tiết tướng theo patch mới, chạy `sync_data.py`, build lại APK qua Actions và phát hành phiên bản mới.

## Ghi nguồn & miễn trừ

- Dữ liệu, công thức build, tên thẻ/bộ/combo/trang bị/ngọc: [aramwiki.com](https://aramwiki.com/) — dự án ghi nguồn và liên kết về trang gốc.
- Ảnh tướng và danh hiệu tiếng Việt tham khảo Riot Data Dragon (phiên bản trong snapshot hiện tại: `16.24.1`), theo chính sách sử dụng tài sản của Riot Games.
- AAA ARAM Wiki VN là dự án cộng đồng, **không liên kết chính thức với Riot Games hay aramwiki.com**. Liên Minh Huyền Thoại: Tốc Chiến và các tài sản liên quan thuộc về Riot Games.
