# Kịch Bản Nghiệm Thu Người Dùng (UAT) & Phiếu Đánh Giá – ZenflowYOGA

**Mục tiêu:** Đánh giá trải nghiệm thực tế của Hội viên, Nhân viên phòng tập và Huấn luyện viên trước khi đưa hệ thống vào vận hành chính thức toàn trung tâm.  
**Đối tượng tham gia dự kiến:** Tối thiểu 10 người dùng (6–8 Hội viên, 2 Nhân viên lễ tân/tư vấn, 1–2 Huấn luyện viên), thực hiện tối thiểu 30 lượt đăng ký/tương tác thực tế.

---

## Phần 1. Kịch Bản Dùng Thử Theo Vai Trò

### A. Nhóm Hội viên (Web & Điện thoại)
| Mã | Tình huống thực hiện | Kết quả mong đợi | Đạt / Chưa đạt |
|---|---|---|---|
| **UAT-HV-01** | Đăng ký tài khoản mới, đăng nhập và cập nhật hồ sơ cá nhân trên điện thoại | Đăng nhập mượt, không vỡ bố cục, lưu hồ sơ thành công | ☐ |
| **UAT-HV-02** | Tìm kiếm lớp Yoga theo loại hình, trình độ, HLV; xem số chỗ trống thực tế | Hiển thị đúng sĩ số hiện tại và chi tiết lịch khai giảng | ☐ |
| **UAT-HV-03** | Đăng ký tham gia 1 lớp trực tiếp và thanh toán trực tuyến | Nhận mã đơn, sĩ số lớp tăng đúng 1, nhận thông báo & email xác nhận | ☐ |
| **UAT-HV-04** | Hỏi Trợ lý AI về lịch học tuần này, học phí và mã ưu đãi | Bot phản hồi tiếng Việt rõ ràng, số liệu khớp đúng lịch & giá trên web | ☐ |
| **UAT-HV-05** | Hỏi tình huống nhạy cảm (chấn thương / đau cột sống) trên Website, Messenger hoặc Zalo OA | Bot lịch sự chuyển tiếp nhân viên tư vấn hỗ trợ trực tiếp | ☐ |
| **UAT-HV-06** | Xem gói tập đang dùng, số buổi còn lại và lịch lớp đã đăng ký trong trang Cá nhân | Hiển thị chính xác số buổi còn lại, hạn sử dụng và trạng thái đơn | ☐ |

### B. Nhóm Nhân viên Lễ tân & Tư vấn viên
| Mã | Tình huống thực hiện | Kết quả mong đợi | Đạt / Chưa đạt |
|---|---|---|---|
| **UAT-NV-01** | Tiếp nhận tin nhắn từ Facebook Messenger / Zalo OA trong **Trợ lý AI & Đa kênh** và trả lời khách | Hội thoại hiển thị đúng kênh, phản hồi được lưu và gửi ra ngoài | ☐ |
| **UAT-NV-02** | Đăng ký lớp cho khách ngay từ hội thoại Messenger/Zalo và kiểm tra lại sĩ số trên trang Lịch học | Sĩ số đồng bộ ngay lập tức giữa bảng quản trị, Website và Trợ lý AI | ☐ |
| **UAT-NV-03** | Lọc danh sách đăng ký theo lớp/HLV/kênh; thực hiện **Xác nhận**, **Đổi lớp** và **Hủy đăng ký** | Sĩ số cả lớp cũ và lớp mới cập nhật chính xác; email thông báo được ghi nhận | ☐ |
| **UAT-NV-04** | Tải tệp mẫu Excel/CSV, kiểm tra trước (Preview) tệp có 1 dòng sai & 1 dòng đúng rồi nhập hệ thống | Báo rõ dòng lỗi ở bước kiểm tra; dòng hợp lệ được nạp chính xác | ☐ |
| **UAT-NV-05** | Xem tab **Gói tập, Cảnh báo & Email**, kiểm tra gói sắp hết hạn/sắp hết buổi, lớp ≥ 80% & gửi nhắc lịch | Cảnh báo hiển thị rõ ràng; gửi nhắc lịch không bị trùng lặp | ☐ |

### C. Nhóm Huấn luyện viên & Quản lý
| Mã | Tình huống thực hiện | Kết quả mong đợi | Đạt / Chưa đạt |
|---|---|---|---|
| **UAT-QL-01** | Kiểm tra báo cáo doanh thu tách biệt đơn hoàn tất và đơn hủy/hoàn tiền | Số liệu minh bạch, xuất được tệp CSV mở tốt trên Excel | ☐ |
| **UAT-QL-02** | Đăng bài viết / tải video hướng dẫn Yoga trong mục Blog & Video | Video phát mượt trên cả máy tính và điện thoại | ☐ |

---

## Phần 2. Phiếu Đánh Giá Trải Nghiệm Người Dùng

- **Họ và tên người tham gia:** ..................................................................  
- **Vai trò:** ☐ Hội viên   ☐ Lễ tân / Tư vấn   ☐ Huấn luyện viên   ☐ Quản lý  
- **Thiết bị sử dụng:** ☐ Điện thoại (iOS/Android)   ☐ Máy tính  

Đánh giá theo thang điểm **1 (Rất chưa hài lòng) → 5 (Rất hài lòng)**:
1. Giao diện dễ nhìn, dễ thao tác trên điện thoại và máy tính: `1  2  3  4  5`
2. Tốc độ tải trang và đăng ký lớp nhanh, rõ ràng: `1  2  3  4  5`
3. Trợ lý AI trả lời đúng thông tin lớp học, lịch tập, ưu đãi: `1  2  3  4  5`
4. Thông báo trạng thái đăng ký, đổi/hủy lớp và nhắc lịch đầy đủ: `1  2  3  4  5`
5. Góp ý cải thiện thêm (nếu có): ..........................................................................................................

---

## Phần 3. Mẫu Thư Mời Hội Viên Tham Gia Dùng Thử Tại Phòng Tập

> **Tiêu đề:** Mời trải nghiệm hệ thống đăng ký lớp Yoga & Trợ lý AI mới của ZenflowYOGA  
>
> Kính gửi Anh/Chị Hội viên thân mến,  
> Nhằm giúp việc tra cứu lịch tập, đặt chỗ lớp học và nhận tư vấn nhanh chóng hơn qua Website, Facebook Messenger và Zalo OA, ZenflowYOGA trân trọng mời Anh/Chị tham gia buổi trải nghiệm thực tế hệ thống mới tại phòng tập.  
> - **Thời gian:** ........................................................  
> - **Địa điểm:** Cơ sở ZenflowYOGA Quận 1 – Phòng Sen  
> - **Nội dung:** Dùng thử đặt lớp trực tiếp trên điện thoại, hỏi đáp với Trợ lý AI và đóng góp ý kiến hoàn thiện dịch vụ.  
>
> Mọi ý kiến đóng góp của Anh/Chị là nguồn động lực quý báu để ZenflowYOGA phục vụ tốt hơn mỗi ngày.  
> Trân trọng,  
> **Đội ngũ ZenflowYOGA**
