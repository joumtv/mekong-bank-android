# Mekong Bank – Kịch bản Thuyết trình Demo (Chỉ có lời thoại)

Kịch bản này được biên soạn dạng văn bản thuyết trình liền mạch, chỉ bao gồm nội dung lời thoại (không có hướng dẫn thao tác), giúp bạn dễ dàng đọc hoặc ghi hình bài demo.

---

## 1. Giới thiệu tổng quan (0:00 – 1:30)
"Xin chào thầy cô và các bạn. Sau đây là buổi thuyết trình và demo ứng dụng Mekong Bank – một ứng dụng ngân hàng di động toàn diện được phát triển theo các tiêu chuẩn hiện đại của Android với Jetpack UI, Kotlin, Firebase Authentication và Cloud Firestore.

Ứng dụng cung cấp hai giao diện phân quyền rõ rệt: một dành cho Nhân viên ngân hàng (Officer) và một dành cho Khách hàng cá nhân. Trạng thái và dữ liệu được đồng bộ thời gian thực thông qua hệ thống Firestore, đảm bảo trải nghiệm mượt mà, bảo mật và đáng tin cậy."

---

## 2. Giao diện Quản lý Ngân hàng – Officer Console (1:30 – 4:30)
"Đầu tiên, chúng ta đăng nhập bằng tài khoản nhân viên ngân hàng. Sau khi đăng nhập, hệ thống xác định vai trò và mở giao diện Quản lý của Nhân viên với thanh điều hướng dưới đáy (Bottom Navigation), cho phép dễ dàng chuyển đổi giữa Quản lý Khách hàng, Chính sách Ngân hàng và Mạng lưới Chi nhánh.

Tại tab Quản lý Khách hàng, nhân viên có thể tìm kiếm hồ sơ hoặc thêm mới khách hàng. Khi tạo khách hàng, nhân viên có thể khởi tạo tài khoản đăng nhập và đồng thời thiết lập tài khoản ban đầu – có thể là Thanh toán, Tiết kiệm hoặc Vay thế chấp – ngay khi tạo hồ sơ.

Ngay sau đó, nhân viên có thể hỗ trợ khách hàng đăng ký sinh trắc học khuôn mặt trực tiếp trên thiết bị thông qua công nghệ ML Kit Face Detection để phục vụ cho các giao dịch giá trị cao."

---

## 3. Bảo mật & Kiểm soát: Đóng băng Tài khoản & Khóa Đăng nhập (4:30 – 7:00)
"Bên cạnh đó, nhân viên ngân hàng có toàn quyền quản trị tài khoản khách hàng. Từng tài khoản đều có trạng thái hiển thị rõ ràng. Việc chạm vào trạng thái sẽ lập tức đóng băng hoặc mở khóa tài khoản phía ngân hàng, ngăn chặn mọi giao dịch rút tiền hoặc chuyển khoản trái phép từ tài khoản đó.

Ngoài ra, nhân viên còn có thể vô hiệu hóa hoàn toàn quyền đăng nhập của khách hàng trong trường hợp cần thiết. Khi bị khóa, khách hàng sẽ không thể đăng nhập vào ứng dụng di động.

Tại tab Chính sách Ngân hàng, nhân viên có thể cập nhật lãi suất tiết kiệm toàn hệ thống – tính năng này sẽ áp dụng tức thì cho tất cả tài khoản tiết kiệm của khách hàng – cũng như nạp dữ liệu mẫu chi nhánh và ATM."

---

## 4. Xác thực Khách hàng & 3 Loại Tài khoản (7:00 – 9:30)
"Bây giờ, chúng ta thử đăng nhập bằng tài khoản khách hàng đã bị khóa để thấy hệ thống lập tức thông báo hạn chế và từ chối truy cập.

Khi đăng nhập với tư cách khách hàng thông thường, màn hình chính hiển thị tổng số dư khả dụng, danh sách tài khoản chi tiết và các hoạt động gần đây (với khoản vay thế chấp được quản lý tách biệt với số dư thanh khoản).

Ứng dụng hỗ trợ ba loại tài khoản với giao diện và thông tin riêng biệt:
- Tài khoản Thanh toán hiển thị số dư khả dụng và các công cụ giao dịch nhanh.
- Tài khoản Tiết kiệm hiển thị số dư, lãi suất hàng năm và lợi nhuận ước tính hàng tháng.
- Tài khoản Vay thế chấp hiển thị dư nợ gốc, lãi suất, thời hạn vay, khoản trả góp định kỳ và ngày đến hạn tiếp theo.

Bên cạnh đó, tab Thẻ cho phép khách hàng kiểm tra thẻ ảo, sao chép thông tin thẻ và bật/tắt các tính năng bảo mật như đóng băng thẻ hoặc thanh toán chạm."

---

## 5. Giao dịch, Xác thực 2FA OTP & Kiểm tra Khuôn mặt Giá trị Cao (9:30 – 12:00)
"Đối với các giao dịch tài chính, hệ thống tuân thủ xác thực hai lớp nghiêm ngặt. Khi thực hiện chuyển tiền, hệ thống thực hiện tra cứu tên người nhận theo thời gia thực trên Firestore. Sau khi xác nhận thông tin, mã OTP được gửi đến ngay lập tức dưới dạng thông báo trong ứng dụng, mô phỏng cổng SMS bảo mật.

Đặc biệt, đối với các giao dịch từ 10 triệu đồng trở lên, hệ thống tự động kích hoạt yêu cầu xác thực sinh trắc học khuôn mặt trước khi bước sang giai đoạn nhập OTP.

Ứng dụng cũng xử lý chặt chẽ các trường hợp ngoại lệ như thử chuyển số tiền vượt quá số dư tài khoản hoặc thực hiện giao dịch từ tài khoản đã bị đóng băng."

---

## 6. Nạp tiền qua VNPay, Thanh toán Tiện ích & Quét mã QR (12:00 – 14:30)
"Tính năng nạp tiền được tích hợp cổng thanh toán sandbox VNPay. URL yêu cầu được ký mã hóa bằng HMAC-SHA512 và số dư chỉ được cộng vào tài khoản sau khi xác thực thành công chữ ký trả về. Người dùng cũng có thể rút tiền mặt với sự xác thực của OTP.

Tab Thanh toán cung cấp đầy đủ các tiện ích thiết yếu: nạp tiền điện thoại di động với các mệnh giá nhanh, thanh toán tiền điện nước qua tính năng tra cứu hóa đơn, đặt vé máy bay, vé xem phim, mua sắm thương mại điện tử và đặt phòng khách sạn.

Đặc biệt, tính năng quét mã QR sử dụng công nghệ ImageDecoder hiện đại kết hợp thuật toán giải mã ZXing, cho phép đọc mã VietQR hoặc VNPay QR từ camera hoặc thư viện ảnh để tự động điền form chuyển tiền."

---

## 7. Thống kê Tài chính, Lịch sử Giao dịch & Bản đồ Chi nhánh (14:30 – 16:30)
"Mục Thống kê tài chính cung cấp biểu đồ cột chi tiêu và phân loại danh mục chi tiêu theo tháng. Khi thay đổi tháng thông qua bộ chọn, cả dữ liệu giao dịch lẫn nhãn trục X ngày tháng đều tự động cập nhật linh hoạt.

Mục Lịch sử giao dịch cho phép lọc theo 2 tuần, 1 tháng hoặc khoảng thời gian tùy chỉnh, đồng thời hỗ trợ xem chi tiết biên lai của từng giao dịch.

Bên cạnh đó, bản đồ chi nhánh hiển thị vị trí người dùng, danh sách các chi nhánh lân cận kèm khoảng cách và vẽ đường đi bộ thông minh sử dụng Google Routes API."

---

## 8. Trợ lý Chatbot AI & Lịch sử Trò chuyện (16:30 – 18:00)
"Cuối cùng là Trợ lý ảo AI tích hợp, hỗ trợ giải đáp các thắc mắc ngân hàng bằng cả tiếng Anh và tiếng Việt thông qua khớp ý định và kết nối Google Gemini LLM. Người dùng có thể nhấn vào các câu hỏi gợi ý hoặc liên kết hành động để chuyển đến tính năng ngay lập tức.

Đặc biệt, ứng dụng hỗ trợ lưu trữ lịch sử trò chuyện cục bộ. Khi đóng bảng chat và mở lại, một phiên chat mới sẽ bắt đầu tự động, nhưng người dùng vẫn có thể nhấn vào nút Lịch sử để mở bảng điều khiển lịch sử, duyệt qua các cuộc trò chuyện trước đó theo mốc thời gian và xem lại toàn bộ nội dung."

---

## Kết luận (18:00 – 19:00)
"Tóm lại, ứng dụng Mekong Bank đã đáp ứng thành công toàn bộ các yêu cầu chức năng và kỹ thuật trong đề tài: giao diện phân quyền hai vai trò với thanh điều hướng Material 3, bảo mật sinh trắc học eKYC và OTP 2FA, ba loại tài khoản với quyền quản lý đóng băng/khóa, chuyển tiền tích hợp cổng thanh toán VNPay, thanh toán tiện ích đa dạng, bản đồ chỉ đường thông minh, và chatbot AI lưu trữ lịch sử trò chuyện.

Xin chân thành cảm ơn thầy cô và các bạn đã lắng nghe!"
