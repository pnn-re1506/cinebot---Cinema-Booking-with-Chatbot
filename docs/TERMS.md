# CineBot – Terms Page Content

Source text for the `/terms` page (`DESIGN.md` §8.4, `BR-20a`, D-049). F5 copies it into the i18n namespace `legal` (`src/i18n/locales/{vi,en}/legal.json`), one key per heading and paragraph. Every clause restates an existing rule; the rule IDs in brackets are for maintainers and are **not** shown on the page. When a referenced rule or a **[Config]** value changes, update this file in the same commit (`ER-23`).

Version: 1.0 · Effective: 2026-12-10

---

## Tiếng Việt

# Điều khoản sử dụng và mua vé

Cập nhật: 10/12/2026

### 1. Giới thiệu

CineBot là website đặt vé của rạp **CineBot Lumière** (123 Đường Demo, Quận 1, TP.HCM · Hotline 028 0000 0000). Đây là **dự án demo phục vụ portfolio**: rạp, địa chỉ và số điện thoại là hư cấu, mọi giao dịch đều là **thanh toán thử nghiệm** (VNPay sandbox hoặc Demo Pay) và không trừ tiền thật. Khi đánh dấu "Đồng ý với điều khoản" ở bước thanh toán, bạn xác nhận đã đọc và đồng ý với các điều khoản dưới đây.

### 2. Đặt vé và giữ ghế

- Mỗi đơn có từ 1 đến 8 ghế; một ghế đôi tính là 1 ghế. [BR-05]
- Hệ thống không cho phép chọn ghế để lại **một ghế trống lẻ** ở đầu dãy, cuối dãy hoặc giữa hai ghế đã chọn/đã bán. [BR-08]
- Ghế và bắp nước được giữ khi bạn bấm **"Đặt vé"**. Thời gian giữ là **10 phút**, đếm ngược trên trang thanh toán. Hết thời gian mà chưa thanh toán, ghế được trả lại và đơn không thể thanh toán nữa. [BR-09, BR-11]
- Mỗi tài khoản hoặc trình duyệt chỉ giữ được một đơn tại một thời điểm; đặt đơn mới sẽ hủy giữ ghế của đơn cũ. Quay lại trang chọn ghế từ trang thanh toán cũng trả lại ghế đang giữ. [BR-10]
- Bán vé trực tuyến cho một suất chiếu đóng lúc suất chiếu bắt đầu. [BR-24]

### 3. Giá vé

- Giá vé người lớn theo loại ngày của suất chiếu (ngày ưu đãi, ngày thường, cuối tuần); giá vé HSSV-U22 cố định mọi ngày; ghế đôi dành cho 2 người và luôn tính theo giá ghế đôi. [BR-01…BR-03]
- Giá hiển thị khi bạn bấm "Đặt vé" là giá cuối cùng của đơn; thay đổi bảng giá sau đó không ảnh hưởng đến đơn đã đặt. [BR-04]
- Giá do hệ thống tính; mọi số tiền tính bằng VND. [ER-03]

### 4. Thanh toán

- Đơn chỉ được xác nhận khi cổng thanh toán báo thanh toán thành công cho hệ thống. Việc trình duyệt quay về trang kết quả không tự xác nhận đơn. [BR-13]
- Nếu thanh toán thất bại, bạn có thể thử lại khi thời gian giữ ghế vẫn còn. [BR-13]
- Trong trường hợp hiếm gặp thanh toán thành công nhưng ghế không còn, đơn sẽ không xuất vé và được rạp hoàn tiền thủ công. [BR-14]

### 5. Đổi, hủy và hoàn tiền

- Vé đã thanh toán **không thể hủy, đổi hoặc hoàn tiền** theo yêu cầu của khách hàng. [BR-15]
- Rạp chỉ hoàn tiền trong trường hợp đặc biệt, ví dụ rạp hủy suất chiếu hoặc lỗi hệ thống nêu ở mục 4. Khi hoàn tiền, vé bị vô hiệu và điểm thành viên của đơn bị thu hồi. [BR-15, BR-17]

### 6. Phân loại độ tuổi

- **P:** phim được phổ biến đến mọi lứa tuổi.
- **K:** phim dành cho khán giả dưới 13 tuổi, cần xem cùng cha mẹ hoặc người giám hộ.
- **T13 / T16 / T18:** phim dành cho khán giả từ đủ 13 / 16 / 18 tuổi trở lên.
- Khi đánh dấu "Đảm bảo mua vé đúng số tuổi quy định", bạn xác nhận mọi người xem trong đơn đáp ứng phân loại độ tuổi của phim. [BR-20a]
- Với phim T16 và T18, rạp có thể yêu cầu xuất trình giấy tờ tùy thân và **từ chối cho vào** người xem chưa đủ tuổi; trường hợp này không thuộc diện hoàn tiền (mục 5). [BR-28, BR-15]

### 7. Vé và vào rạp

- Sau khi thanh toán, bạn nhận mã đặt vé, mã QR và email xác nhận. Khách không đăng nhập có thể tra cứu vé bằng mã đặt vé kèm email hoặc số điện thoại đã dùng. [FR-PAY-05, BR-21]
- Vé HSSV-U22 yêu cầu xuất trình thẻ học sinh, sinh viên hoặc giấy tờ chứng minh dưới 22 tuổi tại cửa soát vé. [BR-01, BR-27]
- Một vé ghế đôi dùng cho 2 người. [D-019]

### 8. Thành viên, điểm và VIP

- Chỉ đơn đặt khi đã đăng nhập mới được tích điểm: **5% giá trị vé** (không tính bắp nước); đơn đặt khi chưa đăng nhập không được cộng điểm sau. [BR-16]
- Điểm hết hạn sau 12 tháng kể từ ngày tích. [BR-17]
- Đạt **50.000 điểm** còn hiệu lực trong 12 tháng, bạn được lên hạng **VIP** trong 12 tháng và được **giảm 15% bắp nước** (làm tròn xuống đến 1.000 đ). [BR-18, BR-19]

### 9. Dữ liệu cá nhân

- Rạp thu thập họ tên, số điện thoại và email chỉ để xử lý đơn, gửi vé và hỗ trợ tra cứu. [BR-20]
- Số điện thoại được che một phần khi hiển thị; dữ liệu cá nhân không được ghi vào nhật ký hệ thống. [ER-15]
- Vì là bản demo, các đơn đặt vé cũ hơn 7 ngày được xóa tự động mỗi đêm. [BR-26]

### 10. Liên hệ

CineBot Lumière · 123 Đường Demo, Quận 1, TP.HCM · Hotline 028 0000 0000 (thông tin demo).

---

## English

# Terms of Use and Ticket Purchase

Updated: 10 December 2026

### 1. About

CineBot is the booking website of **CineBot Lumière** (123 Đường Demo, District 1, Ho Chi Minh City · Hotline 028 0000 0000). It is a **portfolio demo**: the cinema, address and phone number are fictional, and every transaction is a **test payment** (VNPay sandbox or Demo Pay) that charges no real money. By ticking "I agree to the terms" at checkout, you confirm that you have read and accept these terms.

### 2. Booking and seat holds

- A booking contains 1 to 8 seats; a couple seat counts as one seat. [BR-05]
- You cannot choose seats that leave **a single empty seat** at the start or end of a row or between taken seats. [BR-08]
- Seats and snacks are held when you click **"Book"**. The hold lasts **10 minutes**, counted down on the checkout page. If you have not paid when it ends, the seats are released and the booking can no longer be paid. [BR-09, BR-11]
- Each account or browser can hold one booking at a time; a new booking releases the previous hold. Going back from checkout to the booking page also releases the held seats. [BR-10]
- Online sales for a showtime close when the showtime starts. [BR-24]

### 3. Prices

- Adult prices depend on the showtime's day type (discount day, weekday, weekend); the HSSV-U22 student price is the same every day; couple seats are for two people and always use the couple-seat price. [BR-01…BR-03]
- The price shown when you click "Book" is final for that booking; later price changes do not affect it. [BR-04]
- Prices are calculated by our system; all amounts are in VND. [ER-03]

### 4. Payment

- A booking is confirmed only when the payment gateway reports a successful payment to our system. Returning to the result page in your browser does not confirm it by itself. [BR-13]
- If a payment fails, you can try again while the hold is still valid. [BR-13]
- In the rare case that a payment succeeds after the seats were no longer available, no tickets are issued and the cinema refunds the booking manually. [BR-14]

### 5. Changes, cancellations and refunds

- Paid tickets **cannot be cancelled, changed or refunded** at the customer's request. [BR-15]
- The cinema refunds only in exceptional cases, such as a cancelled showtime or the system issue in section 4. A refund voids the tickets and removes the membership points earned by the booking. [BR-15, BR-17]

### 6. Age ratings

- **P:** suitable for all ages.
- **K:** for viewers under 13, who must watch with a parent or guardian.
- **T13 / T16 / T18:** for viewers aged 13 / 16 / 18 and over.
- By ticking "I confirm the viewers meet the age rating", you confirm that every viewer in the booking meets the movie's age rating. [BR-20a]
- For T16 and T18 movies, the cinema may ask for an ID and **refuse entry** to underage viewers; this is not a refund case (section 5). [BR-28, BR-15]

### 7. Tickets and entry

- After payment you receive a booking code, a QR code and a confirmation email. Guests can find their tickets with the booking code plus the email or phone number used. [FR-PAY-05, BR-21]
- HSSV-U22 tickets require a student card or an ID proving age under 22 at the entrance. [BR-01, BR-27]
- One couple-seat ticket admits two people. [D-019]

### 8. Membership, points and VIP

- Only bookings made while signed in earn points: **5% of the ticket amount** (snacks excluded); guest bookings cannot earn points later. [BR-16]
- Points expire 12 months after they are earned. [BR-17]
- With **50,000 points** earned in the last 12 months, you become **VIP** for 12 months and get **15% off snacks** (rounded down to the nearest 1,000 VND). [BR-18, BR-19]

### 9. Personal data

- We collect your name, phone number and email only to process your booking, send your tickets and let you find them. [BR-20]
- Phone numbers are partly masked when displayed, and personal data is never written to system logs. [ER-15]
- Because this is a demo, bookings older than 7 days are deleted automatically every night. [BR-26]

### 10. Contact

CineBot Lumière · 123 Đường Demo, District 1, Ho Chi Minh City · Hotline 028 0000 0000 (demo details).
