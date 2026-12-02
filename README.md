# A Little Care — ứng dụng check-in "Tôi vẫn ổn"

## Description

A Little Care là ứng dụng Android viết bằng Kotlin và Jetpack Compose, giúp người sống một mình (sinh viên xa nhà, người đi làm thuê trọ, người lớn tuổi) báo **"Tôi vẫn ổn"** cho người thân chỉ bằng một chạm mỗi ngày. Ứng dụng tự nhắc khi quên và tự cảnh báo người thân khi bỏ lỡ, chạy hoàn toàn trên gói Firebase miễn phí (Spark).

<!-- Thêm ảnh chụp màn hình: tạo thư mục docs/ trong repo, chép ảnh vào rồi bỏ dấu chú thích dòng dưới
<p align="center">
  <img src="docs/home.png" width="230"> <img src="docs/relatives.png" width="230"> <img src="docs/widget.png" width="230">
</p>
-->

## Key Features

- **Check-in một chạm:** nút "Tôi vẫn ổn" (tối đa một lần mỗi ngày), chuỗi ngày liên tiếp, vẫn ghi nhận khi mất mạng.
- **Widget màn hình chính:** check-in không cần mở app; chuyển đỏ "Sắp hết ngày rồi!" từ 21:00.
- **Nhắc hằng ngày:** 08:00 và 21:00 nếu chưa xác nhận, chạy cả khi app đã tắt (WorkManager).
- **Người thân kiểu Locket:** mời bằng mã 6 ký tự, gửi lời mời, đồng ý thì theo dõi nhau hai chiều; huy hiệu số lời mời cập nhật tức thì.
- **Tình trạng và cảnh báo:** chấm xanh / vàng / đỏ cho từng người thân; 10:00 mỗi ngày tự cảnh báo người bỏ lỡ.
- **Lịch sử và hồ sơ:** lịch tháng các ngày đã xác nhận; đổi tên, ảnh đại diện (thư viện hoặc ảnh Google).
- **Bảo mật:** Firestore Security Rules chỉ cho người đã được đồng ý đọc tình trạng của nhau.

## Technologies Used

- **Ngôn ngữ, giao diện:** Kotlin 2.4, Jetpack Compose (Material 3), Navigation Compose, ViewModel, Coroutines
- **Firebase:** Authentication (Google, Credential Manager), Cloud Firestore, Crashlytics, Analytics, Cloud Messaging
- **Nền và widget:** WorkManager 2.10, Jetpack Glance 1.1
- **Công cụ:** Android Studio, Gradle (Kotlin DSL), Git/GitHub, Figma

## Getting Started

1. Clone repository: `git clone https://github.com/khongphainhuan/ALittleCare`
2. Mở thư mục bằng Android Studio, chờ Gradle Sync xong (dùng JDK đi kèm Android Studio).
3. Build trên máy khác thì thêm SHA-1 của máy vào Firebase (Project settings → Your apps) để đăng nhập Google.
4. Chọn máy ảo hoặc điện thoại Android 8.0 trở lên, bấm **Run**.

## Project Structure

```
app/src/main/java/com/nhuanmai/alittlecare/
├── ui/            AppNavigation, screens/ (Screen + ViewModel), components/, theme/
├── data/          AuthRepository, CheckInRepository, RelativeRepository, ProfileRepository, ...
├── model/         Connection, CheckInSummary, InviteCode, Profile
├── reminder/      nhắc 08:00 / 21:00 (WorkManager)
├── alert/         cảnh báo người thân bỏ lỡ (WorkManager)
├── widget/        widget màn hình chính (Jetpack Glance)
└── announcement/  thông báo chung (Firebase Cloud Messaging)
```

## Future Enhancements

- **Cloud Functions + FCM:** máy chủ tự kiểm tra và đẩy cảnh báo, lời mời tức thì.
- **Cài đặt cá nhân:** giờ nhắc, mốc báo 1/2/3 ngày, chế độ Tạm vắng, nút "Đã liên lạc được".
- **Kênh khẩn cấp:** SMS, gọi điện tự động, đăng nhập bằng số điện thoại; phát hành Google Play.

---

**Một thao tác nhỏ mỗi ngày giúp người sống một mình và người thân yên tâm hơn.**

Đồ án môn Lập trình thiết bị di động.
