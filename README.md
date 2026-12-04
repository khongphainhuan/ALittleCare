<div align="center">

<img src="docs/logo.png" alt="A Little Care" width="120" />

# A Little Care

![platform](https://img.shields.io/badge/platform-Android%208.0%2B-3DDC84?logo=android&logoColor=white)
![kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)
![firebase](https://img.shields.io/badge/Firebase-Auth%20%7C%20Firestore-FFCA28?logo=firebase&logoColor=black)
![widget](https://img.shields.io/badge/widget-Jetpack%20Glance-557694)

**Mỗi ngày một chạm để người thân biết bạn vẫn ổn.**

[Tải APK](https://github.com/khongphainhuan/ALittleCare/releases/latest/download/ALittleCare.apk) ·
[Tính năng](#-tính-năng) ·
[Ảnh màn hình](#-ảnh-màn-hình) ·
[Cài đặt](#-cài-đặt-và-chạy) ·
[Thiết kế Figma](https://www.figma.com/design/YArWASW2XxWE7YcMjarF3P)

</div>

---

## 📖 Giới thiệu

**A Little Care** là ứng dụng Android dành cho người sống một mình: sinh viên xa nhà, người đi làm thuê trọ, người lớn tuổi có con cái ở xa. Mỗi ngày người dùng chỉ cần bấm **"Tôi vẫn ổn"** trong app hoặc ngay trên widget. Quên thì app nhắc; im lặng quá lâu thì người thân được báo để gọi hỏi thăm.

Người thân kết nối bằng **mã mời 6 ký tự** và phải **đồng ý hai chiều** (giống Locket), nên không ai bị theo dõi ngoài ý muốn. Ứng dụng chạy hoàn toàn trên **Firebase gói Spark miễn phí**, không cần máy chủ riêng.

> Đồ án môn **Lập trình thiết bị di động**, Trường Đại học Giao thông vận tải TP.HCM. Sinh viên thực hiện: **Mai Triệu Nhuần** (làm một mình).

## 📲 Tải và dùng thử

<table>
<tr>
<td width="200"><img src="docs/qr-download.png" alt="QR tải APK" width="180" /></td>
<td>

1. Quét mã QR hoặc bấm [**tải ALittleCare.apk**](https://github.com/khongphainhuan/ALittleCare/releases/latest/download/ALittleCare.apk).
2. Mở file vừa tải, cho phép **"Cài ứng dụng không rõ nguồn gốc"** khi máy hỏi.
3. Bấm **Cài đặt**. Nếu Google Play Protect cảnh báo, chọn **Chi tiết → Vẫn cài đặt**.

Yêu cầu: **Android 8.0 (API 26)** trở lên, có tài khoản Google và Internet.
Khi có bản mới, app tự hiện hộp thoại **Cập nhật**; cài đè lên bản cũ là giữ nguyên dữ liệu.

</td>
</tr>
</table>

## ✨ Tính năng

| Nhóm | Chức năng |
|---|---|
| **Check-in** | Nút tròn "Tôi vẫn ổn", mỗi ngày một lần; chuỗi ngày liên tiếp; mất mạng vẫn ghi nhận và tự gửi khi có mạng |
| **Widget** | Ba cỡ (Jetpack Glance): bấm xác nhận không cần mở app, xem người thân đã ổn chưa kèm ảnh đại diện |
| **Nhắc hằng ngày** | Nhắc buổi sáng và buổi tối theo giờ người dùng chọn, chỉ nhắc khi hôm nay chưa xác nhận |
| **Người thân** | Mời bằng mã 6 ký tự (hạn 7 ngày), gửi lời mời, đồng ý thì theo dõi nhau hai chiều |
| **Trạng thái và cảnh báo** | Xanh "Vẫn ổn", vàng "Hôm nay chưa xác nhận", đỏ "x ngày chưa xác nhận"; 10:00 mỗi ngày báo người bỏ lỡ |
| **Trò chuyện** | Nhắn tin thời gian thực, dòng ngày kiểu Locket, số tin chưa đọc (quá 9 hiện "9+"), nút Gọi |
| **Lịch sử** | Lịch theo tháng: ngày đã xác nhận, ngày bỏ lỡ |
| **Hồ sơ và cài đặt** | Ảnh đại diện, họ tên, số điện thoại, giờ nhắc, tiếng Việt / tiếng Anh, xoá tài khoản cùng toàn bộ dữ liệu |
| **Cập nhật** | Tự báo khi có bản mới trên GitHub Releases |

## 📸 Ảnh màn hình

| Giới thiệu | Trang chủ | Lịch sử | Người thân |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/gioi-thieu.jpg" width="180" /> | <img src="docs/screenshots/trang-chu.jpg" width="180" /> | <img src="docs/screenshots/lich-su.jpg" width="180" /> | <img src="docs/screenshots/nguoi-than.jpg" width="180" /> |
| **Mã mời** | **Trò chuyện** | **Cài đặt** | **Xoá tài khoản** |
| <img src="docs/screenshots/ma-moi.jpg" width="180" /> | <img src="docs/screenshots/tro-chuyen.jpg" width="180" /> | <img src="docs/screenshots/cai-dat.jpg" width="180" /> | <img src="docs/screenshots/xoa-tai-khoan.jpg" width="180" /> |

**Widget màn hình chính**

<img src="docs/screenshots/widget.jpg" width="640" />

## 🧰 Công nghệ

| Thành phần | Công nghệ | Mục đích |
|---|---|---|
| Ngôn ngữ, giao diện | Kotlin, Jetpack Compose, Material 3 | Giao diện khai báo, hiệu ứng, skeleton loading |
| Điều hướng | Navigation Compose | Chuyển màn hình, thanh điều hướng 4 tab |
| Kiến trúc | ViewModel + Repository, Coroutines | Tách giao diện, trạng thái và dữ liệu |
| Đăng nhập | Firebase Authentication, Credential Manager | Đăng nhập Google một chạm |
| Cơ sở dữ liệu | Cloud Firestore + Security Rules | Đồng bộ thời gian thực, phân quyền theo kết nối |
| Tác vụ nền | WorkManager | Nhắc giờ, kiểm tra người thân bỏ lỡ kể cả khi app tắt |
| Widget | Jetpack Glance | Widget viết theo kiểu Compose |
| Theo dõi | Crashlytics, Analytics, Cloud Messaging | Báo lỗi, thống kê, gửi thông báo chung |

## 🏗️ Kiến trúc

```
UI (Compose Screen) ──► ViewModel (trạng thái màn hình) ──► Repository ──► Firebase
                                                               ▲
                        Widget · WorkManager · Thông báo ──────┘   (dùng chung Repository)
```

Repository là nơi duy nhất gọi Firebase. Quyền đọc/ghi được kiểm soát bằng [`firebase/firestore.rules`](firebase/firestore.rules): chỉ người đã được đồng ý kết nối mới xem được trạng thái của nhau.

```
ALittleCare/
├── app/src/main/java/com/nhuanmai/alittlecare/
│   ├── ui/            # màn hình (Screen + ViewModel), components, theme, điều hướng
│   ├── data/          # AuthRepository, CheckInRepository, RelativeRepository, ChatRepository...
│   ├── model/         # Connection, Profile, CheckInSummary, InviteCode
│   ├── reminder/      # nhắc hằng ngày (WorkManager)
│   ├── alert/         # báo người thân bỏ lỡ (WorkManager)
│   ├── widget/        # widget màn hình chính (Glance)
│   └── announcement/  # thông báo chung (FCM)
├── firebase/firestore.rules
└── docs/              # ảnh dùng trong README
```

## 🚀 Cài đặt và chạy

1. Clone repository:
   ```bash
   git clone https://github.com/khongphainhuan/ALittleCare.git
   ```
2. Mở thư mục bằng **Android Studio**, chờ **Gradle Sync** xong (dùng JDK đi kèm Android Studio).
3. Chọn máy ảo hoặc điện thoại Android 8.0 trở lên, bấm **Run ▶**.

**Dùng Firebase project của riêng bạn:**

1. Tạo project Firebase, thêm app Android `com.nhuanmai.alittlecare`, tải `google-services.json` thay vào thư mục `app/`.
2. Bật **Authentication → Google** và **Cloud Firestore**.
3. Dán nội dung `firebase/firestore.rules` vào tab **Rules** → **Publish**.
4. Thêm **SHA-1** của máy (debug) và của keystore release vào Project settings để đăng nhập Google hoạt động.
5. (Tuỳ chọn) Tạo tài liệu `config/app` với `latestVersionCode` (number) và `apkUrl` để bật tự báo cập nhật.

## 👤 Thực hiện

| Sinh viên | GitHub | Công việc |
|---|---|---|
| **Mai Triệu Nhuần** – 082204007640 | [khongphainhuan](https://github.com/khongphainhuan) | Phân tích, thiết kế Figma, lập trình, kiểm thử, phát hành, báo cáo |

Giảng viên hướng dẫn: **Trương Quang Tuấn**.

## 📄 Ghi chú

- Dự án phục vụ mục đích học tập, không kinh doanh.
- App giúp người thân biết sớm để liên lạc, **không thay thế dịch vụ cấp cứu**; trường hợp khẩn cấp hãy gọi 115.
