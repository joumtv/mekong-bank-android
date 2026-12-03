# Mekong Bank – Kịch bản Demo Video Chi Tiết (18 Phút)

Kịch bản này được thiết kế cho video demo dài khoảng 18 phút của ứng dụng Mekong Bank, bao gồm toàn bộ kiến trúc, cơ chế bảo mật, giao diện quản lý của nhân viên ngân hàng (Officer), thanh toán tiện ích, bản đồ chỉ đường, chatbot AI và lịch sử trò chuyện.

---

## Phần 1. Giới thiệu & Kiến trúc ứng dụng (0:00 đến 1:30)
- **Thực hiện**:
  - Hiển thị màn hình chính của thiết bị với **biểu tượng ứng dụng (App Icon) Mekong Bank** tùy chỉnh.
  - Chạm vào biểu tượng để khởi động ứng dụng. Hiển thị màn hình đăng nhập (`LoginActivity`) sạch sẽ và hiện đại.
- **Nói**:
  - *"Xin chào thầy cô và các bạn. Sau đây là buổi thuyết trình và demo ứng dụng Mekong Bank – một ứng dụng ngân hàng di động toàn diện được phát triển theo các tiêu chuẩn hiện đại của Android với Jetpack UI, Kotlin, Firebase Authentication và Cloud Firestore.*
  - *Ứng dụng cung cấp hai giao diện phân quyền rõ rệt: một dành cho Nhân viên ngân hàng (Officer) và một dành cho Khách hàng cá nhân. Trạng thái và dữ liệu được đồng bộ thời gian thực thông qua hệ thống Firestore."*

---

## Phần 2. Giao diện Quản lý Ngân hàng (Officer Console) (1:30 đến 4:30)
- **Thực hiện**:
  - Đăng nhập bằng tài khoản nhân viên ngân hàng (Officer).
  - **Nói**: *"Sau khi đăng nhập, hệ thống xác định vai trò và mở giao diện Quản lý của Nhân viên với thanh điều hướng dưới đáy (Bottom Navigation), cho phép dễ dàng chuyển đổi giữa Quản lý Khách hàng, Chính sách Ngân hàng và Mạng lưới Chi nhánh."*
- **Thực hiện**:
  - Tại tab **Khách hàng (`OfficerCustomersFragment`)**, chạm vào nút thêm (`+`) để mở màn hình tạo khách hàng mới (`CreateCustomerActivity`).
  - Nhập thông tin: Họ tên, số điện thoại (10 chữ số bắt đầu bằng 0), email, mật khẩu tạm thời, chọn **Loại tài khoản khởi tạo** (ví dụ: Tài khoản Tiết kiệm với số dư ban đầu và lãi suất), và nhấn Tạo khách hàng.
  - **Nói**: *"Nhân viên ngân hàng có thể khởi tạo tài khoản đăng nhập cho khách hàng và đồng thời thiết lập tài khoản ban đầu – có thể là Thanh toán, Tiết kiệm hoặc Vay thế chấp – ngay khi tạo hồ sơ."*
  - Mở chi tiết khách hàng vừa tạo (`CustomerDetailActivity`), chạm vào **Quét khuôn mặt (eKYC)** để ghi nhận dữ liệu sinh trắc học gương mặt qua ML Kit Face Detection.
  - **Nói**: *"Nhân viên cũng có thể hỗ trợ khách hàng đăng ký sinh trắc học khuôn mặt trực tiếp trên thiết bị để phục vụ cho các giao dịch giá trị cao."*
- **Thực hiện**: Đăng xuất tài khoản nhân viên.

---

## Phần 3. Bảo mật & Kiểm soát: Đóng băng Tài khoản & Khóa Đăng nhập (4:30 đến 7:00)
- **Thực hiện**:
  - Trong chi tiết khách hàng, nhấn vào dòng **Trạng thái Tài khoản (Account Status)** để chuyển đổi giữa **Đang hoạt động (Active)** và **Đã khóa / Đóng băng (Locked / Frozen)**.
  - **Nói**: *"Nhân viên ngân hàng có toàn quyền quản trị tài khoản khách hàng. Việc chạm vào trạng thái sẽ lập tức đóng băng hoặc mở khóa tài khoản phía ngân hàng, ngăn chặn mọi giao dịch rút tiền hoặc chuyển khoản trái phép."*
  - Hiển thị nút **Khóa quyền đăng nhập** (`Account Locked (Cannot Login)`). Chạm để khóa quyền đăng nhập ứng dụng của khách hàng.
  - **Nói**: *"Bên cạnh đó, nhân viên có thể vô hiệu hóa hoàn toàn quyền đăng nhập của khách hàng trong trường hợp nghi ngờ gian lận. Khi bị khóa, khách hàng sẽ không thể đăng nhập vào ứng dụng di động."*
  - Chuyển sang tab **Chính sách Ngân hàng (`OfficerPoliciesFragment`)**. Cập nhật **Lãi suất Tiết kiệm** toàn hệ thống (ví dụ: cập nhật lên 6.5%/năm, áp dụng tức thì cho tất cả tài khoản tiết kiệm) và nạp dữ liệu mẫu chi nhánh (Seed branches).

---

## Phần 4. Xác thực Khách hàng & 3 Loại Tài khoản (7:00 đến 9:30)
- **Thực hiện**:
  - Thử đăng nhập bằng tài khoản khách hàng đã bị khóa để hiển thị thông báo lỗi bảo mật (*"Tài khoản của bạn đã bị khóa bởi ngân hàng"*).
  - Đăng nhập bằng tài khoản khách hàng thông thường (số dư tài khoản thanh toán ≥ 11.000.000 ₫ và đã đăng ký khuôn mặt).
  - **Nói**: *"Khi đăng nhập với tư cách khách hàng, màn hình chính hiển thị tổng số dư khả dụng, danh sách tài khoản chi tiết và các hoạt động gần đây (với khoản vay thế chấp được quản lý tách biệt với số dư thanh khoản)."*
- **Thực hiện**:
  - Mở 3 loại tài khoản:
    1. **Tài khoản Thanh toán (Checking)**: Hiển thị số dư khả dụng, nút nạp/rút tiền nhanh và lịch sử giao dịch.
    2. **Tài khoản Tiết kiệm (Saving)**: Hiển thị số dư, lãi suất hàng năm và lợi nhuận ước tính hàng tháng.
    3. **Tài khoản Vay thế chấp (Mortgage)**: Hiển thị dư nợ gốc, lãi suất, thời hạn vay, khoản trả góp hàng tháng/định kỳ và ngày đến hạn tiếp theo.
  - Mở tab **Thẻ (Cards)**: Kiểm tra thẻ ngân hàng ảo, sao chép thông tin thẻ và bật/tắt các tính năng bảo mật (đóng băng thẻ, thanh toán trực tuyến, thanh toán chạm).

---

## Phần 5. Giao dịch, Xác thực 2FA OTP & Kiểm tra Khuôn mặt Giá trị Cao (9:30 đến 12:00)
- **Thực hiện**:
  - Vào màn hình Chuyển tiền (`TransferActivity`). Nhập số tài khoản người nhận. Hệ thống thực hiện tra cứu tên người nhận theo thời gian thực trên Firestore.
  - Nhập số tiền **50.000 ₫**, chọn danh mục và nhấn Tiếp tục để hiển thị bảng xác nhận (Review Sheet). Nhấn Xác nhận.
  - **Nói**: *"Mọi giao dịch tài chính đều tuân thủ xác thực hai lớp nghiêm ngặt. Mã OTP được gửi đến ngay lập tức dưới dạng thông báo trong ứng dụng, mô phỏng cổng SMS bảo mật."*
  - Nhập mã OTP để hoàn tất giao dịch và xem biên lai chính thức.
  - Thực hiện giao dịch chuyển khoản giá trị cao **10.000.000 ₫**.
  - **Nói**: *"Đối với các giao dịch từ 10 triệu đồng trở lên, hệ thống tự động kích hoạt yêu cầu xác thực sinh trắc học khuôn mặt trước khi bước sang giai đoạn nhập OTP."*
  - Hoàn thành bước kiểm tra khuôn mặt trực tiếp trên camera thiết bị.
  - Thử thực hiện chuyển số tiền vượt quá số dư tài khoản hoặc chuyển tiền từ **Tài khoản bị khóa** để chứng minh hệ thống từ chối giao dịch không hợp lệ.

---

## Phần 6. Nạp tiền qua VNPay, Thanh toán Tiện ích & Quét mã QR (12:00 đến 14:30)
- **Thực hiện**:
  - **Nạp tiền qua VNPay**: Mở hộp thoại nạp tiền, nhập số tiền và chuyển đến cổng thanh toán sandbox VNPay (`VnPayActivity`). Hoàn thành thanh toán bằng thẻ thử nghiệm trong tài liệu VNPay.
  - **Nói**: *"Tính năng nạp tiền được tích hợp cổng thanh toán sandbox VNPay. URL yêu cầu được ký mã hóa bằng HMAC-SHA512 và số dư chỉ được cộng vào tài khoản sau khi xác thực thành công chữ ký trả về (`verifyReturn`)."*
  - **Thanh toán Tiện ích (`PayFragment`, `ServiceActivity`)**:
    - Mở tab Thanh toán (`Pay`). Nạp tiền điện thoại di động sử dụng các chip mệnh giá nhanh.
    - Thanh toán tiền điện bằng tính năng tra cứu mã khách hàng.
    - Giới thiệu các dịch vụ tích hợp khác: Đặt vé máy bay, vé xem phim, mua sắm thương mại điện tử và đặt phòng khách sạn (với biểu tượng khách sạn mới `ic_hotel`).
  - **Quét mã QR (`ScanQrActivity`, `QrUtil`)**:
    - Mở **Mã QR của tôi (My QR)** để xem thẻ VietQR cá nhân và lưu/tải về thư viện ảnh.
    - Mở máy quét QR, chạm vào **Thư viện ảnh (Choose Photo)** và chọn ảnh thẻ QR vừa lưu.
    - **Nói**: *"Sử dụng công nghệ ImageDecoder hiện đại của Android kết hợp thuật toán giải mã ZXing, ứng dụng lập tức đọc mã VietQR/VNPay QR và tự động điền form chuyển tiền một cách chính xác."*

---

## Phần 7. Thống kê Tài chính, Lịch sử Giao dịch & Bản đồ Chi nhánh (14:30 đến 16:30)
- **Thực hiện**:
  - **Lịch sử Giao dịch (`HistoryActivity`)**: Lọc giao dịch theo 2 tuần, 1 tháng và khoảng thời gian tùy chỉnh (Custom). Chạm vào bất kỳ giao dịch nào để xem chi tiết biên lai.
  - **Tab Thống kê (`InsightsFragment`)**: Sử dụng bộ chọn tháng để chuyển đổi giữa các tháng (ví dụ: Tháng 11 và Tháng 12).
  - **Nói**: *"Mục Thống kê tài chính cung cấp biểu đồ cột chi tiêu và phân loại danh mục. Lưu ý rằng khi thay đổi tháng, cả dữ liệu giao dịch lẫn nhãn trục X ngày tháng đều tự động cập nhật linh hoạt."*
  - **Bản đồ & Định vị Chi nhánh (`MapFragment`)**:
    - Cấp quyền vị trí.
    - Hiển thị vị trí người dùng, danh sách các chi nhánh ngân hàng lân cận kèm khoảng cách và vẽ đường đi bộ thông minh (Walking Route Polyline) sử dụng Google Routes API.

---

## Phần 8. Trợ lý Chatbot AI & Lịch sử Trò chuyện (16:30 đến 18:00)
- **Thực hiện**:
  - Chạm vào nút nổi Chat (`fabChat`) để mở bảng trợ lý AI (`sheet_chat.xml`).
  - Chạm vào câu hỏi gợi ý (ví dụ: *"Pay electricity bill"* hoặc *"Nearest branch"*), sau đó chạm vào liên kết hành động trực tiếp trong câu trả lời của bot để điều hướng tới tính năng đó.
  - Nhập một câu hỏi bất kỳ bằng tiếng Việt (ví dụ: *"Lịch sử giao dịch tháng này"*).
  - **Nói**: *"Trợ lý ảo AI tích hợp hỗ trợ giải đáp các thắc mắc ngân hàng bằng cả tiếng Anh và tiếng Việt, hỗ trợ khớp ý định (intent matching) và kết nối Google Gemini LLM. Các liên kết hành động cho phép người dùng chuyển đến tính năng ngay lập tức."*
  - Đóng bảng chat và mở lại để cho thấy một phiên chat mới bắt đầu tự động.
  - Chạm vào nút **Lịch sử (History)** trên thanh tiêu đề chat để mở **Bảng Lịch sử Trò chuyện (`sheet_chat_history.xml`)**, duyệt qua các thẻ cuộc trò chuyện cũ có kèm mốc thời gian, và chạm vào một cuộc trò chuyện bất kỳ để xem lại toàn bộ nội dung.
  - Mở lại một cuộc trò chuyện cũ để chứng minh lịch sử tin nhắn được lưu trữ đầy đủ.

---

## Tổng kết (18:00 đến 19:00)
- **Nói**: *"Tóm lại, ứng dụng Mekong Bank đã đáp ứng thành công toàn bộ các yêu cầu chức năng và kỹ thuật trong đề tài: giao diện phân quyền hai vai trò với thanh điều hướng Material 3, bảo mật sinh trắc học eKYC và OTP 2FA, ba loại tài khoản với quyền quản lý đóng băng/khóa, chuyển tiền tích hợp cổng thanh toán VNPay, thanh toán tiện ích đa dạng, bản đồ chỉ đường thông minh, và chatbot AI lưu trữ lịch sử trò chuyện. Một số phần tích hợp thực tế như gửi SMS thật hoặc thanh toán liên ngân hàng được mô phỏng như đã nêu trong phần hướng phát triển. Xin chân thành cảm ơn thầy cô và các bạn đã lắng nghe!"*
