# Tài liệu kiểm thử Clarune — Nhóm 04

**MỤC LỤC**

**[1\. Bảng đánh giá thành viên	1](#muc-1)**

[**2\. Kế hoạch kiểm thử (Test plan)	2**](#muc-2)

[2.1. Mục tiêu kiểm thử	2](#muc-2-1)

[2.2. Phạm vi và đối tượng kiểm thử	2](#muc-2-2)

[2.3. Phương pháp kiểm thử	3](#muc-2-3)

[2.4. Môi trường và dữ liệu kiểm thử	4](#muc-2-4)

[2.5. Quy trình thực hiện và tiêu chí đánh giá	4](#muc-2-5)

[2.6. Kết quả kiểm thử	4](#muc-2-6)

[**3\. Test case	5**](#muc-3)

[3.1. Danh sách các test case	5](#muc-3-1)

[3.2. Đặc tả các test case	11](#muc-3-2)

[3.2.1. Test case 1 – Đăng ký tài khoản khách hàng hợp lệ	11](#muc-3-2-1)

[3.2.2. Test case 2 – Đăng ký với email viết hoa	12](#muc-3-2-2)

[3.2.3. Test case 3 – Đăng ký bằng email đã được sử dụng	12](#muc-3-2-3)

[3.2.4. Test case 4 – Đăng ký với hai mật khẩu không khớp	13](#muc-3-2-4)

[3.2.5. Test case 5 – Đăng ký bằng email sai định dạng	14](#muc-3-2-5)

[3.2.6. Test case 6 – Đăng nhập bằng thông tin hợp lệ	15](#muc-3-2-6)

[3.2.7. Test case 7 – Đăng nhập với mật khẩu sai	16](#muc-3-2-7)

[3.2.8. Test case 8 – Đăng nhập bằng email chưa đăng ký	17](#muc-3-2-8)

[3.2.9. Test case 9 – Đăng nhập thiếu mật khẩu	18](#muc-3-2-9)

[3.2.10. Test case 10 – Đăng nhập bằng tài khoản đã bị vô hiệu hóa	19](#muc-3-2-10)

[3.2.11. Test case 11 – Tiếp tục phiên làm việc còn hiệu lực	20](#muc-3-2-11)

[3.2.12. Test case 12 – Đăng xuất khi quyền truy cập đã hết hạn	21](#muc-3-2-12)

[3.2.13. Test case 13 – Phiên hết hạn và không thể gia hạn	22](#muc-3-2-13)

[3.2.14. Test case 14 – Tài khoản bị vô hiệu hóa trong lúc đang dùng	23](#muc-3-2-14)

[3.2.15. Test case 15 – Thử lại sau lỗi tạm thời khi làm mới phiên	24](#muc-3-2-15)

[3.2.16. Test case 16 – Mở hồ sơ cá nhân sau khi đăng nhập	25](#muc-3-2-16)

[3.2.17. Test case 17 – Cập nhật họ tên trong hồ sơ	27](#muc-3-2-17)

[3.2.18. Test case 18 – Đổi mật khẩu với mật khẩu hiện tại sai	27](#muc-3-2-18)

[3.2.19. Test case 19 – Đổi mật khẩu hợp lệ và đăng nhập lại	28](#muc-3-2-19)

[3.2.20. Test case 20 – Phiên cũ sau khi đổi mật khẩu	29](#muc-3-2-20)

[3.2.21. Test case 21 – Quản trị viên tạo tài khoản nhân viên	30](#muc-3-2-21)

[3.2.22. Test case 22 – Tạo nhân viên với mật khẩu chỉ có chữ số	31](#muc-3-2-22)

[3.2.23. Test case 23 – Kiểm tra quyền mở danh sách nhân viên	32](#muc-3-2-23)

[3.2.24. Test case 24 – Vô hiệu hóa nhân viên đang có phiên	34](#muc-3-2-24)

[3.2.25. Test case 25 – Xem trạng thái khóa và mở khóa nhân viên	35](#muc-3-2-25)

[3.2.26. Test case 26 – Tạo phiếu với nội dung hợp lệ	37](#muc-3-2-26)

[3.2.27. Test case 27 – Tạo phiếu với tiêu đề quá ngắn	38](#muc-3-2-27)

[3.2.28. Test case 28 – Tạo phiếu với tiêu đề quá dài	39](#muc-3-2-28)

[3.2.29. Test case 29 – Tạo phiếu với mô tả quá ngắn	40](#muc-3-2-29)

[3.2.30. Test case 30 – Tạo phiếu khi chưa đăng nhập	41](#muc-3-2-30)

[3.2.31. Test case 31 – Nhân viên mở hàng đợi phiếu	41](#muc-3-2-31)

[3.2.32. Test case 32 – Tìm phiếu theo từ khóa và lọc trạng thái	42](#muc-3-2-32)

[3.2.33. Test case 33 – Xem danh sách phiếu mình phụ trách	43](#muc-3-2-33)

[3.2.34. Test case 34 – Khách hàng mở chi tiết phiếu của mình	44](#muc-3-2-34)

[3.2.35. Test case 35 – Khách hàng khác thử xem phiếu	45](#muc-3-2-35)

[3.2.36. Test case 36 – Nhận xử lý phiếu mới	46](#muc-3-2-36)

[3.2.37. Test case 37 – Hai nhân viên cùng nhận một phiếu	47](#muc-3-2-37)

[3.2.38. Test case 38 – Nhận lại phiếu đang phụ trách	48](#muc-3-2-38)

[3.2.39. Test case 39 – Khách hàng thử nhận xử lý phiếu	50](#muc-3-2-39)

[3.2.40. Test case 40 – Nhận phiếu ngoài quyền xem hoặc không tồn tại	50](#muc-3-2-40)

[3.2.41. Test case 41 – Quản trị viên phân công một phiếu mới	52](#muc-3-2-41)

[3.2.42. Test case 42 – Đổi người phụ trách khi phiếu đang chờ khách hàng	53](#muc-3-2-42)

[3.2.43. Test case 43 – Hai thao tác phân công trên cùng một phiếu	55](#muc-3-2-43)

[3.2.44. Test case 44 – Nhân viên gửi phản hồi thủ công	56](#muc-3-2-44)

[3.2.45. Test case 45 – Nhân viên thêm ghi chú nội bộ	57](#muc-3-2-45)

[3.2.46. Test case 46 – Khách hàng thử tạo ghi chú nội bộ	58](#muc-3-2-46)

[3.2.47. Test case 47 – Thêm ghi chú sau khi phiếu đã giải quyết	59](#muc-3-2-47)

[3.2.48. Test case 48 – Khách hàng gửi thêm tin nhắn vào phiếu đã đóng	60](#muc-3-2-48)

[3.2.49. Test case 49 – Yêu cầu khách hàng bổ sung thông tin với câu hỏi bỏ trống	61](#muc-3-2-49)

[3.2.50. Test case 50 – Khách hàng trả lời phiếu đang chờ	62](#muc-3-2-50)

[3.2.51. Test case 51 – Quản trị viên đóng phiếu đúng trạng thái	63](#muc-3-2-51)

[3.2.52. Test case 52 – Hai yêu cầu chuyển trạng thái đồng thời trên cùng một phiếu	66](#muc-3-2-52)

[3.2.53. Test case 53 – Khách hàng xem lịch sử trạng thái phiếu của mình	66](#muc-3-2-53)

[3.2.54. Test case 54 – Xem người thực hiện thao tác đóng phiếu	67](#muc-3-2-54)

[3.2.55. Test case 55 – Kiểm tra quyền xem nhật ký sau khi đổi người phụ trách	68](#muc-3-2-55)

[3.2.56. Test case 56 – Tải lên PDF có lớp văn bản	69](#muc-3-2-56)

[3.2.57. Test case 57 – Tải lên tệp vượt giới hạn dung lượng	70](#muc-3-2-57)

[3.2.58. Test case 58 – Tải lên tệp văn bản mang đuôi PDF	71](#muc-3-2-58)

[3.2.59. Test case 59 – Tải lên PDF chỉ chứa ảnh quét	72](#muc-3-2-59)

[3.2.60. Test case 60 – Nhân viên thử tải tài liệu	74](#muc-3-2-60)

[3.2.61. Test case 61 – Quản trị viên tạo bài viết trong kho tri thức	74](#muc-3-2-61)

[3.2.62. Test case 62 – Từ chối lưu bài có tiêu đề quá dài	75](#muc-3-2-62)

[3.2.63. Test case 63 – Sửa bài và xem lại phiên bản trước	76](#muc-3-2-63)

[3.2.64. Test case 64 – Lưu bài từ bản mở trước khi người khác sửa	77](#muc-3-2-64)

[3.2.65. Test case 65 – Xem lịch sử bài viết theo quyền	78](#muc-3-2-65)

[3.2.66. Test case 66 – Công bố tài liệu đã sẵn sàng	79](#muc-3-2-66)

[3.2.67. Test case 67 – Từ chối công bố tài liệu chưa xử lý xong	79](#muc-3-2-67)

[3.2.68. Test case 68 – Nhân viên thử công bố hoặc lưu trữ	80](#muc-3-2-68)

[3.2.69. Test case 69 – Lưu trữ tài liệu đã công bố	81](#muc-3-2-69)

[3.2.70. Test case 70 – Hủy xác nhận lưu trữ	82](#muc-3-2-70)

[3.2.71. Test case 71 – Mở Hỏi đáp khi chưa nhập từ khóa	83](#muc-3-2-71)

[3.2.72. Test case 72 – Tìm bài bằng từ khóa tiếng Việt có dấu và không dấu	84](#muc-3-2-72)

[3.2.73. Test case 73 – Tìm kiếm khi có tài liệu ngoài phạm vi công bố	85](#muc-3-2-73)

[3.2.74. Test case 74 – Khách hàng mở bài viết đã công bố	87](#muc-3-2-74)

[3.2.75. Test case 75 – Nhân viên tìm và mở đoạn liên quan trong tài liệu	88](#muc-3-2-75)

[3.2.76. Test case 76 – Lặp lại hoặc đổi đánh giá bài viết	89](#muc-3-2-76)

[3.2.77. Test case 77 – Hoàn tác đánh giá của mình	90](#muc-3-2-77)

[3.2.78. Test case 78 – Gửi đánh giá thiếu hoặc sai dữ liệu	92](#muc-3-2-78)

[3.2.79. Test case 79 – Đánh giá tài liệu theo quyền và trạng thái	93](#muc-3-2-79)

[3.2.80. Test case 80 – Một khách hàng gửi nhiều lượt đánh giá cùng lúc	94](#muc-3-2-80)

[3.2.81. Test case 81 – Tạo gợi ý khi có tài liệu phù hợp	95](#muc-3-2-81)

[3.2.82. Test case 82 – Tạo gợi ý khi kho tri thức thiếu căn cứ	96](#muc-3-2-82)

[3.2.83. Test case 83 – Xử lý gợi ý trỏ đến nguồn ngoài danh sách	97](#muc-3-2-83)

[3.2.84. Test case 84 – Xử lý khi trợ lý phản hồi quá thời gian chờ	98](#muc-3-2-84)

[3.2.85. Test case 85 – Yêu cầu gợi ý bằng tài khoản không có quyền	99](#muc-3-2-85)

[3.2.86. Test case 86 – Sửa gợi ý trước khi gửi cho khách hàng	100](#muc-3-2-86)

[3.2.87. Test case 87 – Bỏ gợi ý rồi thử dùng lại	101](#muc-3-2-87)

[3.2.88. Test case 88 – Hai thao tác cùng xác nhận sử dụng một gợi ý	102](#muc-3-2-88)

[3.2.89. Test case 89 – Gửi và bỏ cùng một gợi ý	103](#muc-3-2-89)

[3.2.90. Test case 90 – Khôi phục trạng thái bản nháp khi việc ghi nhận sử dụng gợi ý bị gián đoạn	104](#muc-3-2-90)

[3.2.91. Test case 91 – Dùng gợi ý trên một phiếu khác	105](#muc-3-2-91)

[3.2.92. Test case 92 – Xem lịch sử gợi ý theo thời gian	106](#muc-3-2-92)

[3.2.93. Test case 93 – Mở lịch sử khi có hơn 50 gợi ý	107](#muc-3-2-93)

[3.2.94. Test case 94 – Đọc lại đoạn trích sau khi tài liệu được lưu trữ	108](#muc-3-2-94)

[3.2.95. Test case 95 – Xem liên kết nguồn gốc của đoạn trích	109](#muc-3-2-95)

[3.2.96. Test case 96 – Xem lịch sử gợi ý sau khi đổi người phụ trách	110](#muc-3-2-96)

[3.2.97. Test case 97 – Khóa tài khoản sau năm lần nhập sai mật khẩu	111](#muc-3-2-97)

[3.2.98. Test case 98 – Khách hàng mở lại hoặc đóng phiếu đã giải quyết	112](#muc-3-2-98)

[3.2.99. Test case 99 – Gửi gợi ý đã cũ sau khi khách nhắn thêm	113](#muc-3-2-99)

[3.2.100. Test case 100 – Tự phân loại và đánh dấu phiếu khẩn cấp	114](#muc-3-2-100)

[3.2.101. Test case 101 – Tạo tóm tắt cho phiếu đang xử lý	115](#muc-3-2-101)

[3.2.102. Test case 102 – Soạn bài viết nháp từ phiếu đã giải quyết	116](#muc-3-2-102)

[3.2.103. Test case 103 – Ghi chú nội bộ không đưa vào tóm tắt	117](#muc-3-2-103)

[3.2.104. Test case 104 – Che số điện thoại và email trong tóm tắt	118](#muc-3-2-104)

[3.2.105. Test case 105 – Cập nhật tóm tắt khi khách nhắn thêm	119](#muc-3-2-105)

[3.2.106. Test case 106 – Kiểm tra nút tạo và cập nhật tóm tắt trên phiếu đã giải quyết	120](#muc-3-2-106)

<a id="muc-1"></a>

# 1. Bảng đánh giá thành viên

| MSSV | Họ Tên | % đóng góp (tối đa 100%) | Chữ ký |
| ----- | :---- | ----- | ----- |
| 24120269 | Ngô Viết Thanh Bình | 100% |  |
| 24120503 | Phan Gia Phúc | 100% |  |
| 24120083 | Nguyễn Đức Lãm | 100% |  |
| 24120121 | Lê Quý Phúc | 100% |  |

<a id="muc-2"></a>

# 2. Kế hoạch kiểm thử (Test plan)

<a id="muc-2-1"></a>

## 2.1. Mục tiêu kiểm thử

Nhóm kiểm tra quyền truy cập của ba vai trò, việc lưu thay đổi trên phiếu và bài viết, cùng độ chính xác của gợi ý và tóm tắt do trợ lý AI tạo từ hội thoại và kho tri thức.

<a id="muc-2-2"></a>

## 2.2. Phạm vi và đối tượng kiểm thử

Bộ kiểm thử gồm 106 ca thuộc 19 nhóm chức năng. Các ca 1–96 đi theo luồng sử dụng chính. Các ca 97–106 bổ sung tình huống về tài khoản, xử lý phiếu, soạn bài và tóm tắt hội thoại.

| Chức năng | Ca sử dụng liên quan | Nội dung kiểm tra |
| :---- | :---- | :---- |
| Đăng ký | UC-01 | Tạo tài khoản khách hàng và kiểm tra dữ liệu đăng ký. |
| Đăng nhập | UC-01 | Kiểm tra thông tin đăng nhập, tài khoản bị vô hiệu hóa và khóa tạm thời sau năm lần nhập sai mật khẩu. |
| Phiên làm việc | UC-02 | Gia hạn phiên, đăng xuất và xử lý khi phiên hết hạn hoặc tài khoản bị vô hiệu hóa. |
| Hồ sơ và mật khẩu | UC-03 | Xem hồ sơ, sửa họ tên, đổi mật khẩu và kiểm tra phiên cũ sau khi đổi. |
| Quản lý nhân viên | UC-04 | Tạo tài khoản, xem danh sách theo quyền, vô hiệu hóa và mở khóa nhân viên. |
| Tạo phiếu hỗ trợ | UC-05 | Kiểm tra dữ liệu đầu vào, quyền tạo phiếu, danh mục và mức ưu tiên được gán theo nội dung. |
| Tra cứu phiếu | UC-06 | Xem hàng đợi, tìm và lọc phiếu. Kiểm tra danh sách Phiếu của tôi và quyền xem chi tiết từng phiếu. |
| Tiếp nhận và phân công phiếu | UC-07 | Nhận phiếu, phân công, đổi người phụ trách và xử lý thao tác đồng thời. |
| Hội thoại và ghi chú | UC-08 | Gửi phản hồi, ghi chú nội bộ, kiểm tra quyền và trạng thái cho phép gửi. |
| Trạng thái và lịch sử phiếu | UC-09, UC-10 | Chuyển trạng thái, xử lý yêu cầu đồng thời, mở lại hoặc đóng phiếu đã giải quyết và kiểm tra quyền xem lịch sử. |
| Tải lên tài liệu | UC-11 | Quyền tải, định dạng, dung lượng và kết quả xử lý tài liệu. |
| Soạn thảo và phiên bản bài viết | UC-20 | Tạo và chỉnh sửa bài, lưu phiên bản, xem lịch sử theo quyền và soạn bài nháp từ phiếu đã giải quyết. |
| Công bố và lưu trữ tài liệu | UC-12 | Điều kiện công bố, quyền thực hiện và phạm vi tra cứu sau lưu trữ. |
| Tra cứu kho tri thức | UC-13 | Tìm theo từ khóa, phân biệt tài liệu công khai và nội bộ, mở nội dung phù hợp. |
| Đánh giá bài viết | UC-21 | Gửi, thay đổi, hoàn tác đánh giá và kiểm tra quyền theo tài liệu. |
| Tạo gợi ý trả lời | UC-14 | Nội dung gợi ý, dẫn nguồn, thiếu căn cứ và sự cố khi tạo gợi ý. |
| Duyệt và gửi gợi ý | UC-15 | Sửa, gửi hoặc bỏ gợi ý. Kiểm tra bản nháp đã cũ, xung đột khi duyệt và khôi phục bản nháp sau lỗi. |
| Lịch sử gợi ý và nguồn | UC-18 | Thứ tự, quyền xem, bản chụp trích dẫn và liên kết nguồn gốc. |
| Tóm tắt phiếu | UC-22 | Tạo và cập nhật tóm tắt, loại trừ ghi chú nội bộ và thông tin liên hệ. Kiểm tra quyền sử dụng và thao tác trên phiếu đã giải quyết. |

Kết quả mong đợi được xác định từ đặc tả ca sử dụng, thiết kế giao diện, quy định phân quyền và quy tắc chuyển trạng thái phiếu.

<a id="muc-2-3"></a>

## 2.3. Phương pháp kiểm thử

**Kiểm thử hộp đen và phân vùng tương đương.** So sánh phản hồi với dữ liệu hợp lệ, sai hoặc thiếu khi đăng ký, đăng nhập, tải tài liệu và đánh giá bài viết.

**Phân tích giá trị biên.** Kiểm tra tiêu đề dài 4 hoặc 151 ký tự, mô tả dài 9 ký tự và tệp vượt 10 MiB đúng 1 byte.

**Bảng quyết định và kiểm thử chuyển trạng thái.** Đối chiếu vai trò, người phụ trách và trạng thái phiếu để xác định quyền thao tác, trạng thái mới và sự kiện trong lịch sử.

**Kiểm thử đồng thời và tình huống lỗi.** Gửi hai yêu cầu trên cùng một phiếu hoặc gợi ý. Kiểm tra cách trợ lý xử lý nguồn trích dẫn sai và phản hồi quá thời gian chờ.

Với thao tác đồng thời, nhóm đối chiếu phản hồi, phiên bản và lịch sử phiếu. Với bản tóm tắt, nhóm đối chiếu nội dung với hội thoại trước và sau khi khách gửi tin mới.

<a id="muc-2-4"></a>

## 2.4. Môi trường và dữ liệu kiểm thử

Clarune là ứng dụng do nhóm phát triển và được triển khai trên nền tảng Render. Nhóm kiểm thử theo vai trò trên bản triển khai này và bản cục bộ dùng PostgreSQL. Khi cần, nhóm đối chiếu quyền truy cập, mã phản hồi và dữ liệu lưu qua API hoặc kiểm thử tích hợp.

[Ứng dụng Clarune trên Render](https://clarune.onrender.com/)  \|  [Video demo Clarune](https://drive.google.com/file/d/1i_mdwlxpgWqdV971T8Inc1FYS7dKLUjA/view)

Dữ liệu gồm tài khoản hoạt động, bị khóa hoặc vô hiệu hóa, phiếu ở nhiều trạng thái, tin nhắn công khai, ghi chú nội bộ, tài liệu và bài viết ở các trạng thái công bố khác nhau.

Nhóm dùng PDF có lớp văn bản, PDF ảnh quét, tệp sai định dạng và tệp vượt 10 MiB để kiểm tra tải lên. Ở ca 15, nhóm ngắt rồi khôi phục kết nối của trình duyệt trên Render. Ở ca 83 và 84, nhóm chủ động tạo phản hồi có nguồn sai hoặc quá thời gian chờ để kiểm tra cách trợ lý xử lý lỗi.

<a id="muc-2-5"></a>

## 2.5. Quy trình thực hiện và tiêu chí đánh giá

Bắt đầu kiểm thử khi các chức năng cần đánh giá hoạt động và dữ liệu, tài khoản của từng ca đã sẵn sàng.

Với mỗi ca, nhóm chuẩn bị tài khoản và dữ liệu, thực hiện các bước trong đặc tả rồi ghi kết quả quan sát vào ô Actual Output. Minh chứng thể hiện thao tác trên giao diện, phản hồi của API hoặc kết quả kiểm thử tích hợp, tùy nội dung cần xác nhận.

Ô Result ghi Passed khi kết quả thực tế đáp ứng các điều kiện mong đợi và ghi Failed khi có sai lệch. Với thao tác phải bị từ chối, nhóm kiểm tra cả thông báo hoặc mã phản hồi và dữ liệu cần được giữ nguyên.

<a id="muc-2-6"></a>

## 2.6. Kết quả kiểm thử

Nhóm đã hoàn thành kiểm thử 106 ca thuộc 19 nhóm chức năng. Kết quả cuối cùng ghi nhận **106 ca Passed, 0 ca Failed**. Nhóm đối chiếu kết quả thực tế với kết quả mong đợi của từng ca thông qua giao diện, phản hồi API hoặc kiểm thử tích hợp. Kết quả và minh chứng của từng ca được trình bày tại mục 3.2.

<a id="muc-3"></a>

# 3. Test case

<a id="muc-3-1"></a>

## 3.1. Danh sách các test case

Bảng sau liệt kê 106 ca kiểm thử theo nhóm chức năng. Các ca 1–96 được sắp theo luồng sử dụng. Các ca 97–106 bổ sung những tình huống liên quan đến tài khoản, phiếu hỗ trợ, kho tri thức và trợ lý AI. Số thứ tự của mỗi ca được dùng để tra cứu đặc tả tương ứng tại mục 3.2.

| STT | Tên ca kiểm thử | Nhóm chức năng | Mục đích kiểm thử |
| :---: | :---- | :---- | :---- |
| 1 | Đăng ký tài khoản khách hàng hợp lệ | Đăng ký | Kiểm tra việc tạo tài khoản khách hàng bằng thông tin hợp lệ. |
| 2 | Đăng ký với email viết hoa | Đăng ký | Đối chiếu địa chỉ email trong hồ sơ với địa chỉ nhập khi đăng ký để kiểm tra cách chuẩn hóa chữ hoa và chữ thường. |
| 3 | Đăng ký bằng email đã được sử dụng | Đăng ký | Kiểm tra việc từ chối đăng ký lần hai bằng cùng một email. |
| 4 | Đăng ký với hai mật khẩu không khớp | Đăng ký | Kiểm tra biểu mẫu khi mật khẩu xác nhận khác mật khẩu đã nhập. |
| 5 | Đăng ký bằng email sai định dạng | Đăng ký | Kiểm tra định dạng email trước khi tạo tài khoản. |
| 6 | Đăng nhập bằng thông tin hợp lệ | Đăng nhập | Kiểm tra khả năng đăng nhập bằng tài khoản khách hàng hợp lệ. |
| 7 | Đăng nhập với mật khẩu sai | Đăng nhập | Kiểm tra phản hồi khi nhập sai mật khẩu. |
| 8 | Đăng nhập bằng email chưa đăng ký | Đăng nhập | So sánh thông báo với trường hợp sai mật khẩu để kiểm tra việc bảo mật thông tin tài khoản. |
| 9 | Đăng nhập thiếu mật khẩu | Đăng nhập | Kiểm tra yêu cầu bắt buộc nhập mật khẩu. |
| 10 | Đăng nhập bằng tài khoản đã bị vô hiệu hóa | Đăng nhập | Kiểm tra hiệu lực của việc vô hiệu hóa tài khoản khi đăng nhập. |
| 11 | Tiếp tục phiên làm việc còn hiệu lực | Phiên làm việc | Kiểm tra khả năng tiếp tục làm việc sau khi gia hạn phiên. |
| 12 | Đăng xuất khi quyền truy cập đã hết hạn | Phiên làm việc | Kiểm tra hiệu lực đăng xuất khi quyền truy cập hiện tại đã hết hạn. |
| 13 | Phiên hết hạn và không thể gia hạn | Phiên làm việc | Kiểm tra yêu cầu đăng nhập lại khi phiên không thể gia hạn. |
| 14 | Tài khoản bị vô hiệu hóa trong lúc đang dùng | Phiên làm việc | Kiểm tra cách ứng dụng thông báo và xử lý phiên khi tài khoản bị vô hiệu hóa. |
| 15 | Thử lại sau lỗi tạm thời khi làm mới phiên | Phiên làm việc | Kiểm tra khả năng thử lại sau khi kết nối được khôi phục. |
| 16 | Mở hồ sơ cá nhân sau khi đăng nhập | Hồ sơ và mật khẩu | Kiểm tra quyền xem hồ sơ cá nhân sau khi đăng nhập. |
| 17 | Cập nhật họ tên trong hồ sơ | Hồ sơ và mật khẩu | Đối chiếu họ tên trong hồ sơ sau khi lưu thay đổi. |
| 18 | Đổi mật khẩu với mật khẩu hiện tại sai | Hồ sơ và mật khẩu | Kiểm tra yêu cầu xác thực mật khẩu hiện tại trước khi đổi mật khẩu. |
| 19 | Đổi mật khẩu hợp lệ và đăng nhập lại | Hồ sơ và mật khẩu | Kiểm tra khả năng đăng nhập bằng mật khẩu vừa đổi. |
| 20 | Phiên cũ sau khi đổi mật khẩu | Hồ sơ và mật khẩu | Kiểm tra hiệu lực gia hạn của phiên cũ sau khi đổi mật khẩu. |
| 21 | Quản trị viên tạo tài khoản nhân viên | Quản lý nhân viên | Kiểm tra quyền cấp tài khoản nhân viên của quản trị viên. |
| 22 | Tạo nhân viên với mật khẩu chỉ có chữ số | Quản lý nhân viên | Kiểm tra việc áp dụng quy định mật khẩu khi tạo tài khoản nhân viên. |
| 23 | Kiểm tra quyền mở danh sách nhân viên | Quản lý nhân viên | Kiểm tra quyền truy cập danh sách quản lý nhân viên theo vai trò. |
| 24 | Vô hiệu hóa nhân viên đang có phiên | Quản lý nhân viên | Kiểm tra hiệu lực của thao tác vô hiệu hóa đối với phiên đang dùng. |
| 25 | Xem trạng thái khóa và mở khóa nhân viên | Quản lý nhân viên | Kiểm tra việc nhận biết và mở khóa tài khoản nhân viên. |
| 26 | Tạo phiếu với nội dung hợp lệ | Tạo phiếu hỗ trợ | Đối chiếu thông tin và lịch sử ban đầu của phiếu mới. |
| 27 | Tạo phiếu với tiêu đề quá ngắn | Tạo phiếu hỗ trợ | Kiểm tra giới hạn độ dài tối thiểu của tiêu đề. |
| 28 | Tạo phiếu với tiêu đề quá dài | Tạo phiếu hỗ trợ | Kiểm tra giới hạn độ dài tối đa của tiêu đề. |
| 29 | Tạo phiếu với mô tả quá ngắn | Tạo phiếu hỗ trợ | Kiểm tra giới hạn độ dài tối thiểu của phần mô tả. |
| 30 | Tạo phiếu khi chưa đăng nhập | Tạo phiếu hỗ trợ | Kiểm tra việc từ chối tạo phiếu khi người gửi chưa đăng nhập. |
| 31 | Nhân viên mở hàng đợi phiếu | Tra cứu phiếu | Kiểm tra thông tin phiếu mới trong hàng đợi của nhân viên. |
| 32 | Tìm phiếu theo từ khóa và lọc trạng thái | Tra cứu phiếu | Kiểm tra kết quả khi kết hợp từ khóa tiêu đề với bộ lọc trạng thái. |
| 33 | Xem danh sách phiếu mình phụ trách | Tra cứu phiếu | Kiểm tra danh sách Phiếu của tôi và đối chiếu người phụ trách với nhân viên đang đăng nhập. |
| 34 | Khách hàng mở chi tiết phiếu của mình | Tra cứu phiếu | Kiểm tra quyền đọc phiếu của chủ phiếu và phạm vi thông tin được hiển thị. |
| 35 | Khách hàng khác thử xem phiếu | Tra cứu phiếu | Kiểm tra quyền mở chi tiết và phạm vi danh sách phiếu của khách hàng khác. |
| 36 | Nhận xử lý phiếu mới | Tiếp nhận và phân công phiếu | Đối chiếu trạng thái, người phụ trách và lịch sử sau khi nhận phiếu. |
| 37 | Hai nhân viên cùng nhận một phiếu | Tiếp nhận và phân công phiếu | Kiểm tra việc gán một người phụ trách khi hai nhân viên cùng nhận phiếu. |
| 38 | Nhận lại phiếu đang phụ trách | Tiếp nhận và phân công phiếu | Kiểm tra số sự kiện nhận phiếu khi nhân viên lặp lại thao tác. |
| 39 | Khách hàng thử nhận xử lý phiếu | Tiếp nhận và phân công phiếu | Kiểm tra việc từ chối yêu cầu nhận xử lý từ tài khoản khách hàng. |
| 40 | Nhận phiếu ngoài quyền xem hoặc không tồn tại | Tiếp nhận và phân công phiếu | Kiểm tra phản hồi đối với phiếu ngoài quyền xem và mã phiếu không tồn tại. |
| 41 | Quản trị viên phân công một phiếu mới | Tiếp nhận và phân công phiếu | Kiểm tra thao tác phân công nhân viên ngay trên danh sách phiếu. |
| 42 | Đổi người phụ trách khi phiếu đang chờ khách hàng | Tiếp nhận và phân công phiếu | Đối chiếu quyền truy cập và trạng thái phiếu sau khi đổi người phụ trách. |
| 43 | Hai thao tác phân công trên cùng một phiếu | Tiếp nhận và phân công phiếu | Kiểm tra việc xử lý xung đột giữa hai yêu cầu phân công trên cùng một phiếu. |
| 44 | Nhân viên gửi phản hồi thủ công | Hội thoại và ghi chú | Kiểm tra việc gửi phản hồi trực tiếp từ nhân viên đến khách hàng. |
| 45 | Nhân viên thêm ghi chú nội bộ | Hội thoại và ghi chú | Kiểm tra phạm vi hiển thị của ghi chú nội bộ. |
| 46 | Khách hàng thử tạo ghi chú nội bộ | Hội thoại và ghi chú | Kiểm tra việc từ chối tạo ghi chú nội bộ bằng tài khoản khách hàng. |
| 47 | Thêm ghi chú sau khi phiếu đã giải quyết | Hội thoại và ghi chú | Kiểm tra giới hạn thêm ghi chú vào phiếu ở trạng thái Đã giải quyết. |
| 48 | Khách hàng gửi thêm tin nhắn vào phiếu đã đóng | Hội thoại và ghi chú | Kiểm tra việc từ chối tin nhắn mới trên phiếu đã đóng. |
| 49 | Yêu cầu khách hàng bổ sung thông tin với câu hỏi bỏ trống | Trạng thái và lịch sử phiếu | Kiểm tra yêu cầu nhập câu hỏi trước khi gửi yêu cầu bổ sung thông tin. |
| 50 | Khách hàng trả lời phiếu đang chờ | Trạng thái và lịch sử phiếu | Đối chiếu trạng thái phiếu sau khi khách hàng gửi thông tin bổ sung. |
| 51 | Quản trị viên đóng phiếu đúng trạng thái | Trạng thái và lịch sử phiếu | Kiểm tra vai trò và trạng thái cho phép quản trị viên đóng phiếu. |
| 52 | Hai yêu cầu chuyển trạng thái đồng thời trên cùng một phiếu | Trạng thái và lịch sử phiếu | Kiểm tra hệ thống chỉ ghi nhận một thay đổi khi quản trị viên đồng thời yêu cầu bổ sung thông tin và đánh dấu phiếu đã giải quyết. |
| 53 | Khách hàng xem lịch sử trạng thái phiếu của mình | Trạng thái và lịch sử phiếu | Kiểm tra phạm vi lịch sử trạng thái mà chủ phiếu được xem. |
| 54 | Xem người thực hiện thao tác đóng phiếu | Trạng thái và lịch sử phiếu | Đối chiếu thông tin người đóng phiếu trong nhật ký. |
| 55 | Kiểm tra quyền xem nhật ký sau khi đổi người phụ trách | Trạng thái và lịch sử phiếu | Kiểm tra quyền xem nhật ký của các nhân viên sau khi chuyển giao phiếu. |
| 56 | Tải lên PDF có lớp văn bản | Tải lên tài liệu | Theo dõi quá trình xử lý tài liệu hợp lệ đến khi sẵn sàng để duyệt. |
| 57 | Tải lên tệp vượt giới hạn dung lượng | Tải lên tài liệu | Kiểm tra việc từ chối tệp vượt giới hạn dung lượng và đối chiếu số tài liệu sau thao tác. |
| 58 | Tải lên tệp văn bản mang đuôi PDF | Tải lên tài liệu | Kiểm tra định dạng thực của tệp mang phần mở rộng PDF. |
| 59 | Tải lên PDF chỉ chứa ảnh quét | Tải lên tài liệu | Kiểm tra kết quả xử lý khi hệ thống không trích xuất được văn bản từ PDF ảnh quét. |
| 60 | Nhân viên thử tải tài liệu | Tải lên tài liệu | Kiểm tra quyền tải tài liệu lên kho bằng tài khoản nhân viên. |
| 61 | Quản trị viên tạo bài viết trong kho tri thức | Soạn thảo và phiên bản bài viết | Kiểm tra việc tạo bài viết trực tiếp trong kho tri thức. |
| 62 | Từ chối lưu bài có tiêu đề quá dài | Soạn thảo và phiên bản bài viết | Kiểm tra giới hạn độ dài tiêu đề khi lưu bài viết. |
| 63 | Sửa bài và xem lại phiên bản trước | Soạn thảo và phiên bản bài viết | Đối chiếu nội dung bài viết trước và sau khi chỉnh sửa. |
| 64 | Lưu bài từ bản mở trước khi người khác sửa | Soạn thảo và phiên bản bài viết | Kiểm tra việc bảo vệ nội dung đã lưu khi người khác sửa từ phiên bản cũ. |
| 65 | Xem lịch sử bài viết theo quyền | Soạn thảo và phiên bản bài viết | Kiểm tra quyền xem lịch sử biên tập theo vai trò và trạng thái công bố. |
| 66 | Công bố tài liệu đã sẵn sàng | Công bố và lưu trữ tài liệu | Kiểm tra khả năng tra cứu tài liệu sau khi công bố. |
| 67 | Từ chối công bố tài liệu chưa xử lý xong | Công bố và lưu trữ tài liệu | Kiểm tra điều kiện xử lý tài liệu trước khi công bố. |
| 68 | Nhân viên thử công bố hoặc lưu trữ | Công bố và lưu trữ tài liệu | Kiểm tra quyền công bố và lưu trữ tài liệu bằng tài khoản nhân viên. |
| 69 | Lưu trữ tài liệu đã công bố | Công bố và lưu trữ tài liệu | Đối chiếu phạm vi tra cứu tài liệu sau khi lưu trữ. |
| 70 | Hủy xác nhận lưu trữ | Công bố và lưu trữ tài liệu | Kiểm tra trạng thái tài liệu sau khi quản trị viên hủy xác nhận lưu trữ. |
| 71 | Mở Hỏi đáp khi chưa nhập từ khóa | Tra cứu kho tri thức | Kiểm tra danh sách bài đã công bố gần đây khi mở Hỏi đáp. |
| 72 | Tìm bài bằng từ khóa tiếng Việt có dấu và không dấu | Tra cứu kho tri thức | Đối chiếu kết quả của hai truy vấn tiếng Việt có dấu và không dấu. |
| 73 | Tìm kiếm khi có tài liệu ngoài phạm vi công bố | Tra cứu kho tri thức | Kiểm tra phạm vi kết quả Hỏi đáp khi nhiều tài liệu có cùng từ khóa nhưng khác trạng thái công bố. |
| 74 | Khách hàng mở bài viết đã công bố | Tra cứu kho tri thức | Kiểm tra nội dung công khai mà khách hàng được xem trong bài viết. |
| 75 | Nhân viên tìm và mở đoạn liên quan trong tài liệu | Tra cứu kho tri thức | Đối chiếu đoạn trích ở kết quả tìm kiếm với vị trí được mở trong tài liệu. |
| 76 | Lặp lại hoặc đổi đánh giá bài viết | Đánh giá bài viết | Đối chiếu bộ đếm khi người dùng lặp lại hoặc thay đổi lựa chọn đánh giá. |
| 77 | Hoàn tác đánh giá của mình | Đánh giá bài viết | Kiểm tra ảnh hưởng của việc hoàn tác lên đánh giá của chính người dùng và của người khác. |
| 78 | Gửi đánh giá thiếu hoặc sai dữ liệu | Đánh giá bài viết | Kiểm tra việc từ chối lựa chọn đánh giá sai hoặc thiếu dữ liệu. |
| 79 | Đánh giá tài liệu theo quyền và trạng thái | Đánh giá bài viết | Kiểm tra quyền đánh giá theo loại tài liệu, quyền đọc và trạng thái công bố. |
| 80 | Một khách hàng gửi nhiều lượt đánh giá cùng lúc | Đánh giá bài viết | Kiểm tra số lựa chọn được lưu khi một khách hàng gửi nhiều đánh giá đồng thời. |
| 81 | Tạo gợi ý khi có tài liệu phù hợp | Tạo gợi ý trả lời | Kiểm tra nguồn trích dẫn và phân biệt bản nháp với phản hồi đã gửi cho khách hàng. |
| 82 | Tạo gợi ý khi kho tri thức thiếu căn cứ | Tạo gợi ý trả lời | Kiểm tra cách trợ lý phản hồi khi kho tri thức thiếu căn cứ trả lời. |
| 83 | Xử lý gợi ý trỏ đến nguồn ngoài danh sách | Tạo gợi ý trả lời | Kiểm tra cách xử lý bản nháp có trích dẫn ngoài danh sách nguồn cho phép. |
| 84 | Xử lý khi trợ lý phản hồi quá thời gian chờ | Tạo gợi ý trả lời | Kiểm tra khả năng tiếp tục đọc phiếu khi yêu cầu tạo gợi ý hết thời gian chờ. |
| 85 | Yêu cầu gợi ý bằng tài khoản không có quyền | Tạo gợi ý trả lời | Kiểm tra quyền sử dụng trợ lý trên phiếu. |
| 86 | Sửa gợi ý trước khi gửi cho khách hàng | Duyệt và gửi gợi ý | Đối chiếu nội dung khách hàng nhận được với bản nhân viên đã chỉnh sửa. |
| 87 | Bỏ gợi ý rồi thử dùng lại | Duyệt và gửi gợi ý | Kiểm tra việc từ chối sử dụng lại gợi ý đã bỏ. |
| 88 | Hai thao tác cùng xác nhận sử dụng một gợi ý | Duyệt và gửi gợi ý | Kiểm tra số lần một bản nháp được ghi nhận là đã sử dụng khi hai yêu cầu đến đồng thời. |
| 89 | Gửi và bỏ cùng một gợi ý | Duyệt và gửi gợi ý | Kiểm tra trạng thái cuối của gợi ý khi yêu cầu bỏ đến trong lúc đang gửi. |
| 90 | Khôi phục trạng thái bản nháp khi việc ghi nhận sử dụng gợi ý bị gián đoạn | Duyệt và gửi gợi ý | Kiểm tra trạng thái bản nháp và thời điểm sử dụng sau khi giao dịch bị gián đoạn. |
| 91 | Dùng gợi ý trên một phiếu khác | Duyệt và gửi gợi ý | Kiểm tra việc gắn gợi ý với đúng phiếu đã tạo ra gợi ý đó. |
| 92 | Xem lịch sử gợi ý theo thời gian | Lịch sử gợi ý và nguồn | Đối chiếu thứ tự, thời điểm tạo và người yêu cầu trong lịch sử gợi ý. |
| 93 | Mở lịch sử khi có hơn 50 gợi ý | Lịch sử gợi ý và nguồn | Kiểm tra giới hạn số gợi ý hiển thị trong lịch sử. |
| 94 | Đọc lại đoạn trích sau khi tài liệu được lưu trữ | Lịch sử gợi ý và nguồn | Kiểm tra khả năng đọc lại căn cứ của gợi ý sau khi tài liệu nguồn được lưu trữ. |
| 95 | Xem liên kết nguồn gốc của đoạn trích | Lịch sử gợi ý và nguồn | Đối chiếu liên kết của đoạn trích với nguồn đã sử dụng. |
| 96 | Xem lịch sử gợi ý sau khi đổi người phụ trách | Lịch sử gợi ý và nguồn | Kiểm tra quyền đọc lịch sử gợi ý sau khi chuyển giao phiếu. |
| 97 | Khóa tài khoản sau năm lần nhập sai mật khẩu | Đăng nhập | Kiểm tra việc khóa tạm thời tài khoản sau năm lần liên tiếp nhập sai mật khẩu. |
| 98 | Khách hàng mở lại hoặc đóng phiếu đã giải quyết | Trạng thái và lịch sử phiếu | Đối chiếu trạng thái và lịch sử khi chủ phiếu mở lại hoặc xác nhận đóng phiếu. |
| 99 | Gửi gợi ý đã cũ sau khi khách nhắn thêm | Duyệt và gửi gợi ý | Kiểm tra việc từ chối gửi gợi ý đã cũ sau khi có tin nhắn mới. |
| 100 | Tự phân loại và đánh dấu phiếu khẩn cấp | Tạo phiếu hỗ trợ | Đối chiếu danh mục và mức ưu tiên được gán cho phiếu thường và phiếu có dấu hiệu nguy hiểm. |
| 101 | Tạo tóm tắt cho phiếu đang xử lý | Tóm tắt phiếu | Kiểm tra nội dung tóm tắt và quyền yêu cầu tóm tắt của nhân viên phụ trách và khách hàng. |
| 102 | Soạn bài viết nháp từ phiếu đã giải quyết | Soạn thảo và phiên bản bài viết | Kiểm tra nội dung được chuyển từ phiếu đã giải quyết sang bài nháp và trạng thái công bố sau khi lưu. |
| 103 | Ghi chú nội bộ không đưa vào tóm tắt | Tóm tắt phiếu | Kiểm tra phạm vi nội dung đưa vào tóm tắt khi phiếu có cả hội thoại công khai và ghi chú nội bộ. |
| 104 | Che số điện thoại và email trong tóm tắt | Tóm tắt phiếu | Kiểm tra việc bảo vệ số điện thoại và địa chỉ email của khách hàng trong bản tóm tắt. |
| 105 | Cập nhật tóm tắt khi khách nhắn thêm | Tóm tắt phiếu | So sánh bản tóm tắt trước và sau khi khách hàng gửi thêm tin nhắn. |
| 106 | Kiểm tra nút tạo và cập nhật tóm tắt trên phiếu đã giải quyết | Tóm tắt phiếu | Kiểm tra giao diện chỉ còn hiển thị lịch sử gợi ý trong phần trợ lý sau khi phiếu được giải quyết. |

<a id="muc-3-2"></a>

## 3.2. Đặc tả các test case

Mỗi bảng nêu tình huống kiểm thử, dữ liệu sử dụng, các bước thực hiện và kết quả quan sát được.

<a id="muc-3-2-1"></a>

### 3.2.1. Test case 1 – Đăng ký tài khoản khách hàng hợp lệ

| Test case | Đăng ký tài khoản khách hàng hợp lệ |
| :---- | :---- |
| Related Use case | UC-01 – Đăng ký và đăng nhập hệ thống |
| Context | Người dùng chưa đăng nhập. Email dùng để đăng ký chưa có tài khoản. |
| Input Data | Họ tên “Nguyễn Minh Anh”, email “minhanh.scrum71.20261211@example.test”, mật khẩu và xác nhận mật khẩu giống nhau, có ít nhất 8 ký tự. |
| Expected Output | Hệ thống tạo tài khoản mới và cấp đúng vai trò Khách hàng. |
| Test steps | 1\. Chuẩn bị họ tên, email và mật khẩu hợp lệ.<br>2\. Gửi thông tin đăng ký.<br>3\. Kiểm tra kết quả và vai trò của tài khoản mới. |
| Actual Output | Tài khoản được tạo với email đã nhập và vai trò Khách hàng. |
| **Result** | **Passed** |

![Minh chứng ca 1 – Đăng ký tài khoản khách hàng hợp lệ](assets/ca-001-hinh-001.png)

*Hình 1.1. Thông báo tạo tài khoản thành công (trái).*

*Hình 1.2. Hồ sơ xác nhận vai trò Khách hàng (phải).*

<a id="muc-3-2-2"></a>

### 3.2.2. Test case 2 – Đăng ký với email viết hoa

| Test case | Đăng ký với email viết hoa |
| :---- | :---- |
| Related Use case | UC-01 – Đăng ký và đăng nhập hệ thống |
| Context | Email dùng trong lần đăng ký này chưa có tài khoản. |
| Input Data | Họ tên “Trần Minh”, email “MINH.TRAN.SCRUM71.20261211@EXAMPLE.TEST”, mật khẩu và xác nhận hợp lệ. |
| Expected Output | Hệ thống chấp nhận thông tin đăng ký và ghi nhận email ở dạng chữ thường. |
| Test steps | 1\. Gửi thông tin đăng ký với email viết hoa.<br>2\. Kiểm tra địa chỉ email được ghi nhận trên tài khoản mới. |
| Actual Output | Đăng ký thành công. Email được ghi nhận là “minh.tran.scrum71.20261211@example.test”. |
| **Result** | **Passed** |

![Minh chứng ca 2 – Đăng ký với email viết hoa](assets/ca-002-hinh-002.png)

*Hình 2.1. Email viết hoa được nhập vào biểu mẫu (trái).*

*Hình 2.2. Email hiển thị bằng chữ thường trong hồ sơ (phải).*

<a id="muc-3-2-3"></a>

### 3.2.3. Test case 3 – Đăng ký bằng email đã được sử dụng

| Test case | Đăng ký bằng email đã được sử dụng |
| :---- | :---- |
| Related Use case | UC-01 – Đăng ký và đăng nhập hệ thống |
| Context | Tài khoản có email “minhanh.scrum71.20261211@example.test” đã được tạo. |
| Input Data | Đăng ký lại bằng email “MINHANH.SCRUM71.20261211@EXAMPLE.TEST” với họ tên và mật khẩu hợp lệ. |
| Expected Output | Hệ thống báo email đã được đăng ký và không tạo thêm tài khoản. |
| Test steps | 1\. Xác nhận email đã có tài khoản.<br>2\. Gửi lại thông tin đăng ký với cùng email viết hoa.<br>3\. Kiểm tra thông báo và số tài khoản. |
| Actual Output | Hệ thống báo địa chỉ email đã được đăng ký.  Số tài khoản giữ nguyên. |
| **Result** | **Passed** |

![Minh chứng ca 3 – Đăng ký bằng email đã được sử dụng](assets/ca-003-hinh-003.png)

*Hình 3\. Clarune từ chối đăng ký lại địa chỉ email đã được sử dụng.*

<a id="muc-3-2-4"></a>

### 3.2.4. Test case 4 – Đăng ký với hai mật khẩu không khớp

| Test case | Đăng ký với hai mật khẩu không khớp |
| :---- | :---- |
| Related Use case | UC-01 – Đăng ký và đăng nhập hệ thống |
| Context | Người dùng chưa có tài khoản. Họ tên và email đều hợp lệ. |
| Input Data | Mật khẩu “MatKhau\!123”, xác nhận mật khẩu “MatKhau\!124”. |
| Expected Output | Hệ thống báo mật khẩu và xác nhận mật khẩu không khớp. Không tạo tài khoản mới. |
| Test steps | 1\. Nhập hai giá trị khác nhau vào ô mật khẩu và ô xác nhận.<br>2\. Gửi thông tin đăng ký.<br>3\. Kiểm tra phản hồi và kết quả tạo tài khoản. |
| Actual Output | Hệ thống báo hai mật khẩu không khớp. Tài khoản không được tạo. |
| **Result** | **Passed** |

![Minh chứng ca 4 – Đăng ký với hai mật khẩu không khớp](assets/ca-004-hinh-004.png)

*Hình 4\. Biểu mẫu báo mật khẩu và xác nhận mật khẩu không khớp.*

<a id="muc-3-2-5"></a>

### 3.2.5. Test case 5 – Đăng ký bằng email sai định dạng

| Test case | Đăng ký bằng email sai định dạng |
| :---- | :---- |
| Related Use case | UC-01 – Đăng ký và đăng nhập hệ thống |
| Context | Người dùng chưa có tài khoản. Họ tên và hai ô mật khẩu hợp lệ. |
| Input Data | Email “minhanh-example.test” thiếu ký tự @. |
| Expected Output | Hệ thống báo email sai định dạng và không tạo tài khoản mới. |
| Test steps | 1\. Gửi thông tin đăng ký với email thiếu ký tự @.<br>2\. Kiểm tra thông báo cho trường email.<br>3\. Kiểm tra kết quả tạo tài khoản. |
| Actual Output | Yêu cầu bị từ chối với thông báo email không đúng định dạng.  Số tài khoản giữ nguyên. |
| **Result** | **Passed** |

![Minh chứng ca 5 – Đăng ký bằng email sai định dạng](assets/ca-005-hinh-005.png)

*Hình 5\. Cảnh báo định dạng khi trường email thiếu ký tự @.*

<a id="muc-3-2-6"></a>

### 3.2.6. Test case 6 – Đăng nhập bằng thông tin hợp lệ

| Test case | Đăng nhập bằng thông tin hợp lệ |
| :---- | :---- |
| Related Use case | UC-01 – Đăng ký và đăng nhập hệ thống |
| Context | Khách hàng đã có tài khoản đang hoạt động và chưa đăng nhập. |
| Input Data | Email và mật khẩu đúng của tài khoản kiểm thử. |
| Expected Output | Hệ thống xác thực thành công và cấp phiên có quyền của khách hàng. |
| Test steps | 1\. Nhập email và mật khẩu hợp lệ.<br>2\. Gửi yêu cầu đăng nhập.<br>3\. Kiểm tra phiên và vai trò được cấp. |
| Actual Output | Đăng nhập thành công.  Phiên được cấp đúng vai trò khách hàng. |
| **Result** | **Passed** |

![Minh chứng ca 6 – Đăng nhập bằng thông tin hợp lệ](assets/ca-006-hinh-006.png)

*Hình 6\. Hồ sơ khách hàng hiển thị sau khi đăng nhập thành công.*

<a id="muc-3-2-7"></a>

### 3.2.7. Test case 7 – Đăng nhập với mật khẩu sai

| Test case | Đăng nhập với mật khẩu sai |
| :---- | :---- |
| Related Use case | UC-01 – Đăng ký và đăng nhập hệ thống |
| Context | Tài khoản khách hàng đang hoạt động và chưa bị khóa. |
| Input Data | Email đúng, mật khẩu sai. |
| Expected Output | Hệ thống báo thông tin đăng nhập không chính xác và không cấp phiên. |
| Test steps | 1\. Nhập email đã đăng ký và mật khẩu sai.<br>2\. Gửi yêu cầu đăng nhập.<br>3\. Kiểm tra thông báo và trạng thái đăng nhập. |
| Actual Output | Hệ thống từ chối đăng nhập bằng thông báo chung về thông tin xác thực.  Không có phiên mới. |
| **Result** | **Passed** |

![Minh chứng ca 7 – Đăng nhập với mật khẩu sai](assets/ca-007-hinh-007.png)

*Hình 7\. Thông báo khi nhập sai mật khẩu.*

<a id="muc-3-2-8"></a>

### 3.2.8. Test case 8 – Đăng nhập bằng email chưa đăng ký

| Test case | Đăng nhập bằng email chưa đăng ký |
| :---- | :---- |
| Related Use case | UC-01 – Đăng ký và đăng nhập hệ thống |
| Context | Email dùng trong ca này chưa được đăng ký. Có kết quả của Test case 7 để đối chiếu. |
| Input Data | Một email chưa đăng ký và một mật khẩu bất kỳ. |
| Expected Output | Hệ thống dùng cùng thông báo như khi nhập sai mật khẩu và không cấp phiên. |
| Test steps | 1\. Gửi yêu cầu đăng nhập bằng email chưa đăng ký.<br>2\. So sánh thông báo với Test case 7\.<br>3\. Kiểm tra trạng thái đăng nhập. |
| Actual Output | Đăng nhập bị từ chối.  Thông báo giống Test case 7 và không có phiên mới. |
| **Result** | **Passed** |

![Minh chứng ca 8 – Đăng nhập bằng email chưa đăng ký](assets/ca-008-hinh-008.png)

*Hình 8\. Thông báo khi đăng nhập bằng email chưa đăng ký.*

<a id="muc-3-2-9"></a>

### 3.2.9. Test case 9 – Đăng nhập thiếu mật khẩu

| Test case | Đăng nhập thiếu mật khẩu |
| :---- | :---- |
| Related Use case | UC-01 – Đăng ký và đăng nhập hệ thống |
| Context | Khách hàng có tài khoản đang hoạt động. |
| Input Data | Chỉ gửi email đã đăng ký, bỏ trống mật khẩu. |
| Expected Output | Yêu cầu bị từ chối vì thiếu mật khẩu. Hệ thống không cấp phiên. |
| Test steps | 1\. Chuẩn bị thông tin đăng nhập chỉ có email.<br>2\. Gửi yêu cầu và kiểm tra hệ thống xử lý trường mật khẩu bị thiếu. |
| Actual Output | Hệ thống báo dữ liệu đăng nhập không hợp lệ và không cấp phiên. |
| **Result** | **Passed** |

![Minh chứng ca 9 – Đăng nhập thiếu mật khẩu](assets/ca-009-hinh-009.png)

*Hình 9\. Biểu mẫu yêu cầu điền mật khẩu trước khi đăng nhập.*

<a id="muc-3-2-10"></a>

### 3.2.10. Test case 10 – Đăng nhập bằng tài khoản đã bị vô hiệu hóa

| Test case | Đăng nhập bằng tài khoản đã bị vô hiệu hóa |
| :---- | :---- |
| Related Use case | UC-01 – Đăng ký và đăng nhập hệ thống |
| Context | Quản trị viên đã vô hiệu hóa một tài khoản nhân viên. |
| Input Data | Email và mật khẩu đúng của tài khoản đó. |
| Expected Output | Hệ thống báo tài khoản đã bị vô hiệu hóa và không cấp phiên. |
| Test steps | 1\. Xác nhận tài khoản đang bị vô hiệu hóa.<br>2\. Gửi yêu cầu đăng nhập bằng thông tin đúng.<br>3\. Kiểm tra thông báo và trạng thái đăng nhập. |
| Actual Output | Hệ thống từ chối đăng nhập vì tài khoản đã bị vô hiệu hóa.  Không có phiên mới. |
| **Result** | **Passed** |

![Minh chứng ca 10 – Đăng nhập bằng tài khoản đã bị vô hiệu hóa](assets/ca-010-hinh-010.png)

*Hình 10\. Clarune từ chối đăng nhập bằng tài khoản đã bị vô hiệu hóa.*

<a id="muc-3-2-11"></a>

### 3.2.11. Test case 11 – Tiếp tục phiên làm việc còn hiệu lực

| Test case | Tiếp tục phiên làm việc còn hiệu lực |
| :---- | :---- |
| Related Use case | UC-02 – Làm mới phiên và đăng xuất |
| Context | Khách hàng đã đăng nhập và phiên vẫn có thể được gia hạn. |
| Input Data | Thông tin duy trì phiên hiện tại. |
| Expected Output | Làm mới thành công để tiếp tục sử dụng. Thông tin duy trì phiên cũ hết hiệu lực sau khi được thay thế. |
| Test steps | 1\. Đăng nhập bằng tài khoản kiểm thử.<br>2\. Yêu cầu làm mới phiên.<br>3\. Đối chiếu thông tin phiên mới và thử lại thông tin cũ. |
| Actual Output | Hệ thống cấp phiên mới và từ chối lần làm mới tiếp theo dùng thông tin cũ. |
| **Result** | **Passed** |

![Minh chứng ca 11 – Tiếp tục phiên làm việc còn hiệu lực](assets/ca-011-hinh-011.png)

*Hình 11\. Chrome Network ghi nhận gia hạn thành công và từ chối sử dụng lại phiên cũ.*

<a id="muc-3-2-12"></a>

### 3.2.12. Test case 12 – Đăng xuất khi quyền truy cập đã hết hạn

| Test case | Đăng xuất khi quyền truy cập đã hết hạn |
| :---- | :---- |
| Related Use case | UC-02 – Làm mới phiên và đăng xuất |
| Context | Khách hàng đã đăng nhập. Quyền truy cập hiện tại không còn hiệu lực, nhưng phiên vẫn có thể được gia hạn. |
| Input Data | Yêu cầu đăng xuất từ phiên đang dùng. |
| Expected Output | Hệ thống kết thúc phiên. Thông tin duy trì phiên đó không còn dùng được. |
| Test steps | 1\. Gửi yêu cầu đăng xuất.<br>2\. Thử làm mới bằng thông tin của phiên vừa kết thúc. |
| Actual Output | Đăng xuất thành công.  Hệ thống từ chối làm mới phiên đã kết thúc. |
| **Result** | **Passed** |

![Minh chứng ca 12 – Đăng xuất khi quyền truy cập đã hết hạn](assets/ca-012-hinh-012.png)

*Hình 12\. Chrome Network ghi nhận quyền truy cập đã hết hạn, đăng xuất thành công và phiên cũ không thể gia hạn.*

<a id="muc-3-2-13"></a>

### 3.2.13. Test case 13 – Phiên hết hạn và không thể gia hạn

| Test case | Phiên hết hạn và không thể gia hạn |
| :---- | :---- |
| Related Use case | UC-02 – Làm mới phiên và đăng xuất |
| Context | Nhân viên đã đăng nhập trên bản triển khai. Quyền truy cập đã hết hạn sau 15 phút và phiên dùng để gia hạn đã bị thu hồi. |
| Input Data | Mở Phiếu của tôi khi phiên không còn làm mới được. |
| Expected Output | Ứng dụng đưa nhân viên về màn hình đăng nhập và thông báo lý do. |
| Test steps | 1\. Mở Phiếu của tôi.<br>2\. Quan sát giao diện sau khi phiên không được gia hạn. |
| Actual Output | Màn hình đăng nhập hiện thông báo “Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.” |
| **Result** | **Passed** |

![Minh chứng ca 13 – Phiên hết hạn và không thể gia hạn](assets/ca-013-hinh-013.png)

*Hình 13\. Màn hình đăng nhập thông báo phiên đã hết hạn và yêu cầu đăng nhập lại.*

<a id="muc-3-2-14"></a>

### 3.2.14. Test case 14 – Tài khoản bị vô hiệu hóa trong lúc đang dùng

| Test case | Tài khoản bị vô hiệu hóa trong lúc đang dùng |
| :---- | :---- |
| Related Use case | UC-02 – Làm mới phiên và đăng xuất |
| Context | Nhân viên đang sử dụng ứng dụng trên bản triển khai. Quản trị viên vô hiệu hóa tài khoản thử khi phiên của nhân viên vẫn đang mở. |
| Input Data | Yêu cầu mở danh sách phiếu bằng phiên hiện tại. |
| Expected Output | Ứng dụng kết thúc phiên và hiện lý do trên màn hình đăng nhập. |
| Test steps | 1\. Mở danh sách phiếu.<br>2\. Kiểm tra màn hình hiển thị và thông báo sau khi ứng dụng nhận trạng thái tài khoản. |
| Actual Output | Ứng dụng kết thúc phiên, quay về màn hình đăng nhập và hiển thị thông báo “Tài khoản đã bị vô hiệu hóa. Vui lòng liên hệ Quản trị viên.” |
| **Result** | **Passed** |

![Minh chứng ca 14 – Tài khoản bị vô hiệu hóa trong lúc đang dùng](assets/ca-014-hinh-014.png)

*Hình 14.1. Phiên nhân viên đang mở trước khi tài khoản bị vô hiệu hóa (trái).*

*Hình 14.2. Thông báo tài khoản bị vô hiệu hóa sau khi ứng dụng kết thúc phiên (phải).*

<a id="muc-3-2-15"></a>

### 3.2.15. Test case 15 – Thử lại sau lỗi tạm thời khi làm mới phiên

| Test case | Thử lại sau lỗi tạm thời khi làm mới phiên |
| :---- | :---- |
| Related Use case | UC-02 – Làm mới phiên và đăng xuất |
| Context | Nhân viên đang ở màn hình Phiếu của tôi trên bản triển khai. Trình duyệt kiểm thử bị ngắt kết nối trong lúc ứng dụng gửi yêu cầu gia hạn phiên. |
| Input Data | Mở Phiếu của tôi trong lúc yêu cầu gia hạn bị gián đoạn. Khôi phục kết nối của trình duyệt rồi chọn Thử lại. |
| Expected Output | Ứng dụng báo lỗi kết nối và giữ người dùng ở khu vực làm việc. Sau khi kết nối được khôi phục, người dùng có thể chọn Thử lại để tải danh sách phiếu. |
| Test steps | 1\. Mở danh sách trong lúc lượt làm mới bị lỗi.<br>2\. Quan sát thông báo.<br>3\. Khôi phục điều kiện bình thường và chọn Thử lại. |
| Actual Output | Ứng dụng báo không thể kết nối, vẫn hiển thị màn hình Phiếu của tôi và có nút Thử lại. Sau khi khôi phục kết nối và chọn Thử lại, hệ thống gia hạn phiên thành công và hiển thị danh sách phiếu. |
| **Result** | **Passed** |

![Minh chứng ca 15 – Thử lại sau lỗi tạm thời khi làm mới phiên](assets/ca-015-hinh-015.png)

*Hình 15.1. Màn hình Phiếu của tôi hiển thị lỗi kết nối và nút Thử lại (trái).*

*Hình 15.2. Danh sách phiếu tải lại khi kết nối được khôi phục (phải).*

![Minh chứng ca 15 – Thử lại sau lỗi tạm thời khi làm mới phiên](assets/ca-015-hinh-016.png)

*Hình 15.3. Chrome Network ghi nhận yêu cầu gia hạn bị gián đoạn và thành công sau khi thử lại.*

<a id="muc-3-2-16"></a>

### 3.2.16. Test case 16 – Mở hồ sơ cá nhân sau khi đăng nhập

| Test case | Mở hồ sơ cá nhân sau khi đăng nhập |
| :---- | :---- |
| Related Use case | UC-03 – Xem và cập nhật hồ sơ cá nhân |
| Context | Tài khoản nhân viên đang hoạt động và đã đăng nhập. |
| Input Data | Yêu cầu mở hồ sơ của tài khoản đang sử dụng. |
| Expected Output | Màn hình hồ sơ hiển thị đúng họ tên, email và vai trò của tài khoản đang đăng nhập; email không sửa được. |
| Test steps | 1\. Đăng nhập bằng tài khoản nhân viên.<br>2\. Bấm thẻ nhân viên ở thanh bên để mở Hồ sơ của tôi.<br>3\. Đối chiếu thông tin hiển thị với tài khoản. |
| Actual Output | Màn hình “Hồ sơ của tôi” hiển thị họ tên “Nguyễn Văn An”, email “agent1@clarune.vn”, vai trò Nhân viên hỗ trợ và ngày tham gia.  Email kèm ghi chú không thay đổi được. |
| **Result** | **Passed** |

![Minh chứng ca 16 – Mở hồ sơ cá nhân sau khi đăng nhập](assets/ca-016-hinh-017.png)

*Hình 16\. Hồ sơ hiển thị đúng thông tin nhân viên và trường email chỉ đọc.*

<a id="muc-3-2-17"></a>

### 3.2.17. Test case 17 – Cập nhật họ tên trong hồ sơ

| Test case | Cập nhật họ tên trong hồ sơ |
| :---- | :---- |
| Related Use case | UC-03 – Xem và cập nhật hồ sơ cá nhân |
| Context | Khách hàng đã đăng nhập, hồ sơ đang có họ tên ban đầu. |
| Input Data | Họ tên mới “Nguyễn Minh Khang”. |
| Expected Output | Hệ thống lưu họ tên mới và trả thông tin hồ sơ đã cập nhật. |
| Test steps | 1\. Gửi thay đổi họ tên từ tài khoản đang đăng nhập.<br>2\. Kiểm tra hồ sơ được trả về. |
| Actual Output | Cập nhật thành công.  Họ tên mới trong hồ sơ là “Nguyễn Minh Khang”. |
| **Result** | **Passed** |

![Minh chứng ca 17 – Cập nhật họ tên trong hồ sơ](assets/ca-017-hinh-018.png)

*Hình 17.1. Họ tên trong hồ sơ trước khi cập nhật (trái).*

*Hình 17.2. Họ tên mới sau khi lưu thay đổi (phải).*

<a id="muc-3-2-18"></a>

### 3.2.18. Test case 18 – Đổi mật khẩu với mật khẩu hiện tại sai

| Test case | Đổi mật khẩu với mật khẩu hiện tại sai |
| :---- | :---- |
| Related Use case | UC-03 – Xem và cập nhật hồ sơ cá nhân |
| Context | Khách hàng đã đăng nhập và có mật khẩu hiện tại đã biết. |
| Input Data | Mật khẩu hiện tại nhập sai. Mật khẩu mới và xác nhận giống nhau. |
| Expected Output | Hệ thống từ chối yêu cầu đổi mật khẩu. |
| Test steps | 1\. Gửi yêu cầu đổi mật khẩu với mật khẩu hiện tại sai.<br>2\. Kiểm tra kết quả. |
| Actual Output | Hệ thống từ chối vì mật khẩu hiện tại không đúng. Khách hàng vẫn đăng nhập được bằng mật khẩu cũ. |
| **Result** | **Passed** |

![Minh chứng ca 18 – Đổi mật khẩu với mật khẩu hiện tại sai](assets/ca-018-hinh-019.png)

*Hình 18\. Hồ sơ khách hàng sau khi đăng nhập lại bằng mật khẩu cũ, sau khi yêu cầu đổi mật khẩu bị từ chối.*

<a id="muc-3-2-19"></a>

### 3.2.19. Test case 19 – Đổi mật khẩu hợp lệ và đăng nhập lại

| Test case | Đổi mật khẩu hợp lệ và đăng nhập lại |
| :---- | :---- |
| Related Use case | UC-03 – Xem và cập nhật hồ sơ cá nhân |
| Context | Khách hàng đã đăng nhập và biết mật khẩu hiện tại. |
| Input Data | Mật khẩu hiện tại đúng. Mật khẩu mới và phần xác nhận giống nhau. |
| Expected Output | Hệ thống chấp nhận đổi mật khẩu. Khách hàng đăng nhập được bằng mật khẩu mới. |
| Test steps | 1\. Gửi thông tin đổi mật khẩu hợp lệ.<br>2\. Thực hiện một lần đăng nhập bằng mật khẩu mới. |
| Actual Output | Đổi mật khẩu thành công.  Lần đăng nhập bằng mật khẩu mới được chấp nhận. |
| **Result** | **Passed** |

![Minh chứng ca 19 – Đổi mật khẩu hợp lệ và đăng nhập lại](assets/ca-019-hinh-020.png)

*Hình 19\. Hồ sơ khách hàng sau khi đăng nhập lại bằng mật khẩu mới.*

<a id="muc-3-2-20"></a>

### 3.2.20. Test case 20 – Phiên cũ sau khi đổi mật khẩu

| Test case | Phiên cũ sau khi đổi mật khẩu |
| :---- | :---- |
| Related Use case | UC-03 – Xem và cập nhật hồ sơ cá nhân |
| Context | Khách hàng có phiên đang hoạt động trước khi đổi mật khẩu. |
| Input Data | Đổi mật khẩu hợp lệ rồi thử làm mới phiên đã có trước đó. |
| Expected Output | Hệ thống không cho gia hạn phiên cũ. |
| Test steps | 1\. Ghi nhận thông tin phiên trước khi đổi mật khẩu.<br>2\. Đổi mật khẩu.<br>3\. Yêu cầu làm mới phiên trước đó. |
| Actual Output | Lần làm mới bị từ chối vì phiên cũ đã bị thu hồi. |
| **Result** | **Passed** |

![Minh chứng ca 20 – Phiên cũ sau khi đổi mật khẩu](assets/ca-020-hinh-021.png)

*Hình 20\. Chrome Network ghi nhận yêu cầu gia hạn phiên cũ bị từ chối sau khi đổi mật khẩu.*

<a id="muc-3-2-21"></a>

### 3.2.21. Test case 21 – Quản trị viên tạo tài khoản nhân viên

| Test case | Quản trị viên tạo tài khoản nhân viên |
| :---- | :---- |
| Related Use case | UC-04 – Quản lý tài khoản Agent |
| Context | Quản trị viên đang hoạt động và đã đăng nhập. Email nhân viên chưa được sử dụng. |
| Input Data | Họ tên, email mới và mật khẩu hợp lệ cho một nhân viên hỗ trợ. |
| Expected Output | Hệ thống tạo tài khoản nhân viên. Người được cấp tài khoản đăng nhập được bằng thông tin vừa tạo. |
| Test steps | 1\. Tạo nhân viên bằng tài khoản quản trị.<br>2\. Thực hiện đăng nhập bằng tài khoản vừa được cấp. |
| Actual Output | Tài khoản được tạo.  Nhân viên đăng nhập thành công bằng thông tin mới. |
| **Result** | **Passed** |

![Minh chứng ca 21 – Quản trị viên tạo tài khoản nhân viên](assets/ca-021-hinh-022.png)

*Hình 21.1. Tài khoản mới xuất hiện trong danh sách nhân viên (trái).*

*Hình 21.2. Hồ sơ của nhân viên sau khi đăng nhập bằng tài khoản mới (phải).*

<a id="muc-3-2-22"></a>

### 3.2.22. Test case 22 – Tạo nhân viên với mật khẩu chỉ có chữ số

| Test case | Tạo nhân viên với mật khẩu chỉ có chữ số |
| :---- | :---- |
| Related Use case | UC-04 – Quản lý tài khoản Agent |
| Context | Quản trị viên đã đăng nhập. Họ tên và email hợp lệ. |
| Input Data | Mật khẩu gồm 8 chữ số, không có chữ cái hoặc ký tự khác. |
| Expected Output | Hệ thống từ chối vì mật khẩu không đáp ứng yêu cầu. |
| Test steps | 1\. Chuẩn bị thông tin nhân viên với mật khẩu chỉ có chữ số.<br>2\. Gửi yêu cầu tạo và kiểm tra phản hồi. |
| Actual Output | Yêu cầu tạo tài khoản bị từ chối. |
| **Result** | **Passed** |

![Minh chứng ca 22 – Tạo nhân viên với mật khẩu chỉ có chữ số](assets/ca-022-hinh-023.png)

*Hình 22\. Biểu mẫu từ chối mật khẩu chỉ gồm tám chữ số.*

<a id="muc-3-2-23"></a>

### 3.2.23. Test case 23 – Kiểm tra quyền mở danh sách nhân viên

| Test case | Kiểm tra quyền mở danh sách nhân viên |
| :---- | :---- |
| Related Use case | UC-04 – Quản lý tài khoản Agent |
| Context | Có tài khoản khách hàng, nhân viên và quản trị viên đang hoạt động. |
| Input Data | Cùng yêu cầu xem danh sách quản lý nhân viên được gửi bằng ba vai trò. |
| Expected Output | Quản trị viên mở được danh sách. Khách hàng và nhân viên bị từ chối. |
| Test steps | 1\. Gửi lần lượt yêu cầu bằng ba tài khoản.<br>2\. So sánh kết quả theo vai trò. |
| Actual Output | Danh sách mở được với quyền quản trị. Hai vai trò còn lại đều bị từ chối. |
| **Result** | **Passed** |

![Minh chứng ca 23 – Kiểm tra quyền mở danh sách nhân viên](assets/ca-023-hinh-024.png)

*Hình 23.1. Quản trị viên mở được danh sách nhân viên.*

![Minh chứng ca 23 – Kiểm tra quyền mở danh sách nhân viên](assets/ca-023-hinh-025.png)

*Hình 23.2. Giao diện của nhân viên hỗ trợ (trái).*

*Hình 23.3. Giao diện của khách hàng (phải).*

![Minh chứng ca 23 – Kiểm tra quyền mở danh sách nhân viên](assets/ca-023-hinh-026.png)

*Hình 23.4. Chrome Network ghi nhận HTTP 200 cho quản trị viên và HTTP 403 cho nhân viên, khách hàng.*

<a id="muc-3-2-24"></a>

### 3.2.24. Test case 24 – Vô hiệu hóa nhân viên đang có phiên

| Test case | Vô hiệu hóa nhân viên đang có phiên |
| :---- | :---- |
| Related Use case | UC-04 – Quản lý tài khoản Agent |
| Context | Nhân viên đã đăng nhập và mở được hồ sơ. Quản trị viên có quyền quản lý tài khoản. |
| Input Data | Quản trị viên vô hiệu hóa tài khoản nhân viên. Nhân viên thử mở lại hồ sơ bằng phiên đang dùng. |
| Expected Output | Tài khoản được đánh dấu vô hiệu hóa. Phiên cũ không truy cập được hồ sơ và các phiên còn hiệu lực của nhân viên bị thu hồi. |
| Test steps | 1\. Mở hồ sơ trước khi vô hiệu hóa.<br>2\. Vô hiệu hóa nhân viên bằng quyền quản trị.<br>3\. Thử mở lại hồ sơ và kiểm tra phiên. |
| Actual Output | Hồ sơ không còn truy cập được từ phiên cũ. Không còn phiên nào của tài khoản đó đang hoạt động. |
| **Result** | **Passed** |

![Minh chứng ca 24 – Vô hiệu hóa nhân viên đang có phiên](assets/ca-024-hinh-027.png)

*Hình 24.1. Nhân viên mở được hồ sơ trước khi bị vô hiệu hóa (trái).*

*Hình 24.2. Ứng dụng kết thúc phiên và đưa nhân viên về màn hình đăng nhập (phải).*

![Minh chứng ca 24 – Vô hiệu hóa nhân viên đang có phiên](assets/ca-024-hinh-028.png)

*Hình 24.3. Danh sách quản trị ghi nhận tài khoản nhân viên đã bị vô hiệu hóa.*

<a id="muc-3-2-25"></a>

### 3.2.25. Test case 25 – Xem trạng thái khóa và mở khóa nhân viên

| Test case | Xem trạng thái khóa và mở khóa nhân viên |
| :---- | :---- |
| Related Use case | UC-04 – Quản lý tài khoản Agent |
| Context | Tài khoản nhân viên bị khóa tạm thời sau năm lần nhập sai mật khẩu. Quản trị viên đã đăng nhập. |
| Input Data | Danh sách nhân viên và yêu cầu mở khóa cho tài khoản đó. |
| Expected Output | Danh sách cho biết tài khoản đang bị khóa và thời hạn khóa. Sau khi mở khóa, hai thông tin này được cập nhật. |
| Test steps | 1\. Đọc trạng thái nhân viên trong danh sách.<br>2\. Thực hiện mở khóa với quyền quản trị.<br>3\. Đọc lại trạng thái và thời hạn khóa. |
| Actual Output | Trước thao tác, danh sách đánh dấu đang khóa và có thời hạn khóa. Sau thao tác, tài khoản không còn bị đánh dấu khóa và thời hạn được xóa. |
| **Result** | **Passed** |

![Minh chứng ca 25 – Xem trạng thái khóa và mở khóa nhân viên](assets/ca-025-hinh-029.png)

*Hình 25.1. Danh sách hiển thị trạng thái Tạm khóa và giờ tự mở (trái).*

*Hình 25.2. Tài khoản trở lại trạng thái Hoạt động sau khi mở khóa (phải).*

![Minh chứng ca 25 – Xem trạng thái khóa và mở khóa nhân viên](assets/ca-025-hinh-030.png)

*Hình 25.3. Thông báo tạm khóa sau lần nhập sai mật khẩu thứ năm.*

<a id="muc-3-2-26"></a>

### 3.2.26. Test case 26 – Tạo phiếu với nội dung hợp lệ

| Test case | Tạo phiếu với nội dung hợp lệ |
| :---- | :---- |
| Related Use case | UC-05 – Tạo yêu cầu hỗ trợ |
| Context | Khách hàng đã đăng nhập và có quyền tạo phiếu. |
| Input Data | Tiêu đề “TV tự tắt”. Mô tả “TV tự tắt sau hai tiếng sử dụng.” |
| Expected Output | Một phiếu mới được tạo cho khách hàng, ở trạng thái Mới tạo, mức ưu tiên thường. Mô tả xuất hiện thành tin nhắn đầu tiên và lịch sử ghi nhận việc tạo phiếu. |
| Test steps | 1\. Gửi phiếu với tiêu đề và mô tả đã chuẩn bị.<br>2\. Mở phiếu mới và kiểm tra trạng thái, mức ưu tiên, hội thoại.<br>3\. Đối chiếu sự kiện tạo phiếu bằng tài khoản có quyền. |
| Actual Output | Phiếu được tạo ở trạng thái Mới tạo, ưu tiên thường. Hệ thống ghi một tin nhắn đầu tiên và một sự kiện tạo phiếu. |
| **Result** | **Passed** |

![Minh chứng ca 26 – Tạo phiếu với nội dung hợp lệ](assets/ca-026-hinh-031.png)

*Hình 26.1. Khách hàng thấy phiếu HD-1000000 ở trạng thái Mới (trái) và Quản trị viên thấy phiếu mới kèm ưu tiên thường trên Phiếu tiếp nhận (phải).*

<a id="muc-3-2-27"></a>

### 3.2.27. Test case 27 – Tạo phiếu với tiêu đề quá ngắn

| Test case | Tạo phiếu với tiêu đề quá ngắn |
| :---- | :---- |
| Related Use case | UC-05 – Tạo yêu cầu hỗ trợ |
| Context | Khách hàng đã đăng nhập. Mô tả đáp ứng yêu cầu độ dài. |
| Input Data | Tiêu đề “TV01” có 4 ký tự. Mô tả “TV tự tắt sau hai tiếng sử dụng.” |
| Expected Output | Hệ thống từ chối vì tiêu đề phải có ít nhất 5 ký tự. Không tạo phiếu hoặc tin nhắn mới. |
| Test steps | 1\. Gửi yêu cầu tạo phiếu với tiêu đề 4 ký tự.<br>2\. Kiểm tra phản hồi và đối chiếu danh sách phiếu. |
| Actual Output | Yêu cầu bị từ chối do dữ liệu không hợp lệ. Số phiếu giữ nguyên. |
| **Result** | **Passed** |

![Minh chứng ca 27 – Tạo phiếu với tiêu đề quá ngắn](assets/ca-027-hinh-032.png)

*Hình 27.1. Giao diện chặn gửi khi tiêu đề 4 ký tự "TV01" (trái) và kết quả API HTTP 400 VALIDATION\_FAILED giữ nguyên số phiếu (phải).*

<a id="muc-3-2-28"></a>

### 3.2.28. Test case 28 – Tạo phiếu với tiêu đề quá dài

| Test case | Tạo phiếu với tiêu đề quá dài |
| :---- | :---- |
| Related Use case | UC-05 – Tạo yêu cầu hỗ trợ |
| Context | Khách hàng đã đăng nhập. Mô tả đáp ứng yêu cầu độ dài. |
| Input Data | Tiêu đề gồm 151 ký tự A. Mô tả “TV tự tắt sau hai tiếng sử dụng.” |
| Expected Output | Hệ thống từ chối vì tiêu đề chỉ được dài tối đa 150 ký tự. Không tạo phiếu mới. |
| Test steps | 1\. Chuẩn bị và kiểm tra độ dài tiêu đề.<br>2\. Gửi yêu cầu tạo phiếu rồi kiểm tra phản hồi và danh sách phiếu. |
| Actual Output | Yêu cầu bị từ chối do dữ liệu không hợp lệ. Số phiếu giữ nguyên. |
| **Result** | **Passed** |

![Minh chứng ca 28 – Tạo phiếu với tiêu đề quá dài](assets/ca-028-hinh-033.png)

*Hình 28.1. Ô nhập tiêu đề giới hạn 150 ký tự trên giao diện (trái) và API từ chối chuỗi 151 ký tự với HTTP 400 (phải).*

<a id="muc-3-2-29"></a>

### 3.2.29. Test case 29 – Tạo phiếu với mô tả quá ngắn

| Test case | Tạo phiếu với mô tả quá ngắn |
| :---- | :---- |
| Related Use case | UC-05 – Tạo yêu cầu hỗ trợ |
| Context | Khách hàng đã đăng nhập. Tiêu đề hợp lệ. |
| Input Data | Tiêu đề “Tivi bị lỗi”. Mô tả “123456789” có 9 ký tự. |
| Expected Output | Hệ thống từ chối vì mô tả phải có ít nhất 10 ký tự. Không tạo phiếu mới. |
| Test steps | 1\. Gửi yêu cầu tạo phiếu với mô tả 9 ký tự.<br>2\. Kiểm tra phản hồi và đối chiếu danh sách phiếu. |
| Actual Output | Yêu cầu bị từ chối do dữ liệu không hợp lệ. Số phiếu giữ nguyên. |
| **Result** | **Passed** |

![Minh chứng ca 29 – Tạo phiếu với mô tả quá ngắn](assets/ca-029-hinh-034.png)

*Hình 29.1. Giao diện chặn gửi khi mô tả chỉ có 9 ký tự (trái) và phản hồi API HTTP 400 giữ nguyên số phiếu (phải).*

<a id="muc-3-2-30"></a>

### 3.2.30. Test case 30 – Tạo phiếu khi chưa đăng nhập

| Test case | Tạo phiếu khi chưa đăng nhập |
| :---- | :---- |
| Related Use case | UC-05 – Tạo yêu cầu hỗ trợ |
| Context | Người gửi chưa đăng nhập. |
| Input Data | Tiêu đề “TV tự tắt”. Mô tả “TV tự tắt sau hai tiếng sử dụng.” |
| Expected Output | Hệ thống từ chối vì người gửi chưa xác thực. Không tạo phiếu mới. |
| Test steps | 1\. Gửi yêu cầu tạo phiếu khi chưa đăng nhập.<br>2\. Dùng tài khoản có quyền để kiểm tra danh sách phiếu sau đó. |
| Actual Output | Hệ thống từ chối yêu cầu chưa đăng nhập. Số phiếu giữ nguyên. |
| **Result** | **Passed** |

![Minh chứng ca 30 – Tạo phiếu khi chưa đăng nhập](assets/ca-030-hinh-035.png)

*Hình 30.1. Kết quả gửi POST /api/v1/tickets chưa đăng nhập bị từ chối HTTP 401 UNAUTHORIZED và số phiếu Quản trị viên giữ nguyên.*

<a id="muc-3-2-31"></a>

### 3.2.31. Test case 31 – Nhân viên mở hàng đợi phiếu

| Test case | Nhân viên mở hàng đợi phiếu |
| :---- | :---- |
| Related Use case | UC-06 – Xem danh sách và chi tiết ticket |
| Context | Nhân viên vừa đăng nhập. Hệ thống có phiếu mới do khách hàng gửi. |
| Input Data | Mở danh sách phiếu bằng tài khoản nhân viên sau khi khách gửi phiếu “Loa thanh không nhận tín hiệu từ TV”. |
| Expected Output | Phiếu mới xuất hiện trong mục Phiếu chưa nhận với mã, tiêu đề, khách hàng, mức ưu tiên và trạng thái Mới. |
| Test steps | 1\. Khách hàng gửi phiếu mới.<br>2\. Đăng nhập bằng tài khoản nhân viên.<br>3\. Mở mục Phiếu chưa nhận và đối chiếu thông tin phiếu. |
| Actual Output | Phiếu HD-1000031 xuất hiện trong danh sách Phiếu chưa nhận với tiêu đề “Loa thanh không nhận tín hiệu từ TV”, tên khách hàng, mức Ưu tiên thường và trạng thái Mới. |
| **Result** | **Passed** |

![Minh chứng ca 31 – Nhân viên mở hàng đợi phiếu](assets/ca-031-hinh-036.png)

*Hình 31.1. Nhân viên A tìm HD-1000031 trong Phiếu chưa nhận. Dòng phiếu hiển thị khách hàng, ưu tiên và trạng thái Mới.*

<a id="muc-3-2-32"></a>

### 3.2.32. Test case 32 – Tìm phiếu theo từ khóa và lọc trạng thái

| Test case | Tìm phiếu theo từ khóa và lọc trạng thái |
| :---- | :---- |
| Related Use case | UC-06 – Xem danh sách và chi tiết ticket |
| Context | Khách hàng có phiếu mới mang tiêu đề “Bảo hành tủ lạnh”. |
| Input Data | Từ khóa “Bảo hành” và bộ lọc Mới tạo. |
| Expected Output | Danh sách trả đúng phiếu phù hợp với cả từ khóa và trạng thái. |
| Test steps | 1\. Dùng tài khoản đã tạo phiếu.<br>2\. Chọn trạng thái Mới tạo và tìm “Bảo hành”.<br>3\. Kiểm tra các kết quả. |
| Actual Output | Khi kết hợp từ khóa “Bảo hành” với bộ lọc Mới, danh sách chỉ hiển thị phiếu HD-1000024 “Bảo hành tủ lạnh”. |
| **Result** | **Passed** |

![Minh chứng ca 32 – Tìm phiếu theo từ khóa và lọc trạng thái](assets/ca-032-hinh-037.png)

*Hình 32.1. Khách hàng lọc trạng thái Mới và tìm “Bảo hành”. Kết quả có HD-1000024.*

<a id="muc-3-2-33"></a>

### 3.2.33. Test case 33 – Xem danh sách phiếu mình phụ trách

| Test case | Xem danh sách phiếu mình phụ trách |
| :---- | :---- |
| Related Use case | UC-06 – Xem danh sách và chi tiết ticket |
| Context | Nhân viên đã nhận một phiếu. Có thông tin người gửi. |
| Input Data | Chọn phạm vi Phiếu của tôi. |
| Expected Output | Danh sách Phiếu của tôi hiển thị đúng phiếu mà nhân viên đang đăng nhập đã nhận xử lý, kèm theo tên khách hàng đã gửi phiếu. |
| Test steps | 1\. Nhận xử lý một phiếu.<br>2\. Yêu cầu xem các phiếu của mình.<br>3\. Đối chiếu mã phiếu và tên khách hàng trên danh sách. Kiểm tra người phụ trách trong phản hồi của hệ thống. |
| Actual Output | Danh sách Phiếu của tôi trả về đúng 9 phiếu do nhân viên đang đăng nhập phụ trách. Phản hồi API xác nhận người phụ trách khớp với hồ sơ nhân viên và có tên khách hàng. |
| **Result** | **Passed** |

![Minh chứng ca 33 – Xem danh sách phiếu mình phụ trách](assets/ca-033-hinh-038.png)

*Hình 33.1. Phiếu của tôi hiển thị tên khách trên HD-1000023.*

<a id="muc-3-2-34"></a>

### 3.2.34. Test case 34 – Khách hàng mở chi tiết phiếu của mình

| Test case | Khách hàng mở chi tiết phiếu của mình |
| :---- | :---- |
| Related Use case | UC-06 – Xem danh sách và chi tiết ticket |
| Context | Khách hàng vừa tạo một phiếu hỗ trợ hợp lệ. |
| Input Data | Mã phiếu do chính khách hàng tạo. |
| Expected Output | Chi tiết phiếu mở được với quyền khách hàng. Thông tin đề xuất nhân viên chỉ dành cho quản trị viên không xuất hiện. |
| Test steps | 1\. Gửi yêu cầu xem chi tiết bằng tài khoản chủ phiếu.<br>2\. Kiểm tra thông tin được trả về. |
| Actual Output | Chủ phiếu mở được HD-1000034. Phản hồi chi tiết không có giá trị ở hai trường đề xuất nhân viên. |
| **Result** | **Passed** |

![Minh chứng ca 34 – Khách hàng mở chi tiết phiếu của mình](assets/ca-034-hinh-039.png)

*Hình 34.1. Khách hàng mở phiếu HD-1000034 vừa tạo. Phiếu ở trạng thái Mới và chưa có người phụ trách.*

<a id="muc-3-2-35"></a>

### 3.2.35. Test case 35 – Khách hàng khác thử xem phiếu

| Test case | Khách hàng khác thử xem phiếu |
| :---- | :---- |
| Related Use case | UC-06 – Xem danh sách và chi tiết ticket |
| Context | Có một phiếu thuộc khách hàng A. Khách hàng B đã đăng nhập và chưa tạo phiếu nào. |
| Input Data | Mã phiếu của A và yêu cầu mở danh sách phiếu bằng tài khoản B. |
| Expected Output | B không mở được chi tiết phiếu của A. Danh sách của B không hiện phiếu này. |
| Test steps | 1\. Dùng tài khoản B yêu cầu xem chi tiết phiếu của A.<br>2\. Mở danh sách phiếu dưới cùng tài khoản. |
| Actual Output | Khách hàng B không mở được phiếu HD-1000047 của khách hàng A (HTTP 404). Danh sách của B vẫn trống trước và sau khi truy cập. |
| **Result** | **Passed** |

![Minh chứng ca 35 – Khách hàng khác thử xem phiếu](assets/ca-035-hinh-040.png)

*Hình 35.1. Danh sách của khách hàng B không có phiếu HD-1000047. Khi B mở phiếu của A, hệ thống trả HTTP 404\.*

<a id="muc-3-2-36"></a>

### 3.2.36. Test case 36 – Nhận xử lý phiếu mới

| Test case | Nhận xử lý phiếu mới |
| :---- | :---- |
| Related Use case | UC-07 – Tiếp nhận và phân công ticket |
| Context | Nhân viên đang hoạt động. Phiếu ở trạng thái Mới tạo và chưa có người xử lý. |
| Input Data | Một phiếu mới trong hàng đợi. |
| Expected Output | Phiếu chuyển sang Đang xử lý, gán cho nhân viên vừa nhận và ghi đúng một sự kiện nhận phiếu. |
| Test steps | 1\. Mở phiếu mới bằng tài khoản nhân viên.<br>2\. Thực hiện nhận xử lý.<br>3\. Kiểm tra trạng thái, người phụ trách và lịch sử phiếu. |
| Actual Output | Phiếu HD-1000033 chuyển sang Đang xử lý và được giao cho nhân viên A. Lịch sử ghi một lần nhận phiếu. |
| **Result** | **Passed** |

![Minh chứng ca 36 – Nhận xử lý phiếu mới](assets/ca-036-hinh-041.png)

*Hình 36.1. Nhật ký của nhân viên A ghi sự kiện Nhận xử lý và trạng thái Đang xử lý.*

<a id="muc-3-2-37"></a>

### 3.2.37. Test case 37 – Hai nhân viên cùng nhận một phiếu

| Test case | Hai nhân viên cùng nhận một phiếu |
| :---- | :---- |
| Related Use case | UC-07 – Tiếp nhận và phân công ticket |
| Context | Cả hai nhân viên đều thấy cùng một phiếu mới, chưa có người xử lý. |
| Input Data | Hai yêu cầu nhận cùng một phiếu được gửi đồng thời. |
| Expected Output | Chỉ một yêu cầu thành công. Yêu cầu còn lại báo xung đột. Hệ thống lưu một người phụ trách và một sự kiện nhận phiếu. |
| Test steps | 1\. Chuẩn bị chung một phiếu cho hai nhân viên.<br>2\. Gửi đồng thời hai yêu cầu nhận xử lý.<br>3\. Đối chiếu hai phản hồi và lịch sử phiếu. |
| Actual Output | Trong lượt kiểm thử cục bộ, nhân viên A nhận được phiếu HD-1000048 (HTTP 200). Nhân viên B nhận thông báo “Yêu cầu đã có nhân viên khác tiếp nhận” (HTTP 409). Phiếu chuyển sang Đang xử lý, ở phiên bản 1, do A phụ trách. Lịch sử ghi một lần nhận phiếu. |
| **Result** | **Passed** |

| ![Minh chứng ca 37 – Hai nhân viên cùng nhận một phiếu](assets/ca-037-hinh-042.png) *Hình 37.1. Nhân viên A nhận phiếu thành công (HTTP 200). Yêu cầu nhận cùng phiếu của nhân viên B bị từ chối (HTTP 409).* | ![Minh chứng ca 37 – Hai nhân viên cùng nhận một phiếu](assets/ca-037-hinh-043.png) *Hình 37.2. Phiếu HD-1000048 thuộc danh sách của A và có một sự kiện nhận xử lý.* |
| :---: | :---: |

<a id="muc-3-2-38"></a>

### 3.2.38. Test case 38 – Nhận lại phiếu đang phụ trách

| Test case | Nhận lại phiếu đang phụ trách |
| :---- | :---- |
| Related Use case | UC-07 – Tiếp nhận và phân công ticket |
| Context | Nhân viên đã nhận phiếu. Phiếu ở trạng thái Đang xử lý và có một sự kiện nhận trước đó. |
| Input Data | Yêu cầu nhận lần hai trên chính phiếu đã nhận, dùng thông tin mới nhất của phiếu. |
| Expected Output | Hệ thống từ chối lần nhận thứ hai. Người phụ trách và lịch sử nhận phiếu giữ nguyên. |
| Test steps | 1\. Đọc lại thông tin phiếu đã nhận.<br>2\. Gửi yêu cầu nhận lần hai.<br>3\. Kiểm tra kết quả và số sự kiện nhận phiếu. |
| Actual Output | Khi nhân viên A gửi lại yêu cầu nhận phiếu HD-1000047 bằng phiên bản mới nhất, hệ thống trả HTTP 409\. Phiếu vẫn do A phụ trách và lịch sử chỉ có một sự kiện nhận phiếu. |
| **Result** | **Passed** |

![Minh chứng ca 38 – Nhận lại phiếu đang phụ trách](assets/ca-038-hinh-044.png)

*Hình 38.1. Yêu cầu nhận lại phiếu của nhân viên A bị từ chối (HTTP 409).*

<a id="muc-3-2-39"></a>

### 3.2.39. Test case 39 – Khách hàng thử nhận xử lý phiếu

| Test case | Khách hàng thử nhận xử lý phiếu |
| :---- | :---- |
| Related Use case | UC-07 – Tiếp nhận và phân công ticket |
| Context | Khách hàng đã đăng nhập và là người tạo phiếu. Phiếu vẫn Mới tạo. |
| Input Data | Yêu cầu nhận xử lý phiếu gửi dưới quyền khách hàng. |
| Expected Output | Hệ thống từ chối vì khách hàng không có quyền nhận xử lý. Phiếu giữ nguyên trạng thái và chưa có người phụ trách. |
| Test steps | 1\. Dùng quyền khách hàng để gửi yêu cầu nhận phiếu.<br>2\. Đối chiếu trạng thái và lịch sử bằng tài khoản có quyền quản lý. |
| Actual Output | Hệ thống từ chối yêu cầu nhận phiếu của khách hàng (HTTP 403). Màn hình chi tiết hiển thị phiếu HD-1000060 ở trạng thái Mới, chưa có người phụ trách. |
| **Result** | **Passed** |

| ![Minh chứng ca 39 – Khách hàng thử nhận xử lý phiếu](assets/ca-039-hinh-045.png) *Hình 39.1. Phiếu HD-1000060 ở trạng thái Mới, chưa có người phụ trách.* | ![Minh chứng ca 39 – Khách hàng thử nhận xử lý phiếu](assets/ca-039-hinh-046.png) *Hình 39.2. Hệ thống từ chối yêu cầu nhận phiếu từ tài khoản khách hàng (HTTP 403).* |
| :---: | :---: |

<a id="muc-3-2-40"></a>

### 3.2.40. Test case 40 – Nhận phiếu ngoài quyền xem hoặc không tồn tại

| Test case | Nhận phiếu ngoài quyền xem hoặc không tồn tại |
| :---- | :---- |
| Related Use case | UC-07 – Tiếp nhận và phân công ticket |
| Context | Một phiếu đã được nhân viên khác phụ trách. Mã phiếu còn lại không tồn tại. |
| Input Data | Hai yêu cầu nhận phiếu, gửi bằng cùng một tài khoản nhân viên không phụ trách phiếu thứ nhất. |
| Expected Output | Cả hai yêu cầu cùng báo “Không tìm thấy phiếu.” Dữ liệu phiếu đang được người khác xử lý giữ nguyên. |
| Test steps | 1\. Lần lượt gửi yêu cầu cho hai mã phiếu.<br>2\. So sánh thông báo nhận được.<br>3\. Kiểm tra lại người phụ trách và lịch sử với quyền quản trị. |
| Actual Output | Hệ thống trả HTTP 404 cho cả hai yêu cầu của nhân viên B: truy cập phiếu đang giao cho A và truy cập mã phiếu không tồn tại. |
| **Result** | **Passed** |

![Minh chứng ca 40 – Nhận phiếu ngoài quyền xem hoặc không tồn tại](assets/ca-040-hinh-047.png)

*Hình 40.1. Hệ thống trả HTTP 404 cho cả phiếu ngoài phạm vi truy cập của B và mã phiếu không tồn tại.*

<a id="muc-3-2-41"></a>

### 3.2.41. Test case 41 – Quản trị viên phân công một phiếu mới

| Test case | Quản trị viên phân công một phiếu mới |
| :---- | :---- |
| Related Use case | UC-07 – Tiếp nhận và phân công ticket |
| Context | Phiếu đang Mới tạo. Có nhân viên được đề xuất để nhận phiếu. Giao diện được kiểm tra với dữ liệu mô phỏng. |
| Input Data | Chọn Gán ngay cho nhân viên được đề xuất. |
| Expected Output | Danh sách cập nhật phiếu thành Đang xử lý và bỏ nút gán nhanh trên phiếu đó. |
| Test steps | 1\. Mở danh sách phiếu của quản trị viên.<br>2\. Chọn Gán ngay.<br>3\. Đối chiếu dòng phiếu sau khi thao tác thành công. |
| Actual Output | Sau khi quản trị viên chọn Gán ngay, phiếu HD-TEST-0041 được giao cho nhân viên đã được đề xuất. Dòng phiếu chuyển sang Đang xử lý và nút Gán ngay biến mất. |
| **Result** | **Passed** |

![Minh chứng ca 41 – Quản trị viên phân công một phiếu mới](assets/ca-041-hinh-048.png)

*Hình 41.1. Dòng phiếu HD-TEST-0041 sau khi quản trị viên chọn Gán ngay cho nhân viên được đề xuất.*

<a id="muc-3-2-42"></a>

### 3.2.42. Test case 42 – Đổi người phụ trách khi phiếu đang chờ khách hàng

| Test case | Đổi người phụ trách khi phiếu đang chờ khách hàng |
| :---- | :---- |
| Related Use case | UC-07 – Tiếp nhận và phân công ticket |
| Context | Phiếu đang Chờ khách hàng phản hồi và do nhân viên A phụ trách. |
| Input Data | Quản trị viên chuyển phiếu sang nhân viên B đang hoạt động. |
| Expected Output | Phiếu giữ trạng thái đang chờ. Nhân viên A không còn truy cập được hội thoại hoặc gợi ý của phiếu. |
| Test steps | 1\. Chuyển người phụ trách từ A sang B.<br>2\. Kiểm tra trạng thái của phiếu.<br>3\. Kiểm tra quyền của A sau khi chuyển. |
| Actual Output | Ở lượt kiểm tra trên phiếu HD-1000051, quản trị viên chuyển người phụ trách từ A sang B thành công (HTTP 200). Sau khi bàn giao, nhân viên A không còn xem được hội thoại hoặc truy cập gợi ý trả lời trên phiếu (HTTP 404). Ở lượt kiểm tra trên bản triển khai với phiếu HD-1000028, phiếu vẫn ở trạng thái Chờ khách sau khi bàn giao. Nhân viên B đọc được hội thoại, còn A nhận HTTP 404 khi mở hội thoại hoặc gợi ý. |
| **Result** | **Passed** |

![Minh chứng ca 42 – Đổi người phụ trách khi phiếu đang chờ khách hàng](assets/ca-042-hinh-049.png)

*Hình 42.1. Sau khi bàn giao, nhân viên A bị từ chối truy cập, còn nhân viên B mở được hội thoại của phiếu.*

<a id="muc-3-2-43"></a>

### 3.2.43. Test case 43 – Hai thao tác phân công trên cùng một phiếu

| Test case | Hai thao tác phân công trên cùng một phiếu |
| :---- | :---- |
| Related Use case | UC-07 – Tiếp nhận và phân công ticket |
| Context | Phiếu mới chưa được phân công. Hai thao tác bắt đầu từ cùng thông tin phiếu. |
| Input Data | Hai yêu cầu phân công đồng thời cho hai nhân viên khác nhau. |
| Expected Output | Chỉ một thao tác thành công. Thao tác còn lại báo phiếu đã thay đổi. |
| Test steps | 1\. Gửi cùng lúc hai yêu cầu phân công.<br>2\. Đối chiếu kết quả của hai yêu cầu. |
| Actual Output | Trên phiếu HD-1000049, yêu cầu phân công cho nhân viên B thành công (HTTP 200). Yêu cầu đồng thời phân công cho A bị từ chối do xung đột (HTTP 409). Phiếu ở trạng thái Đang xử lý, phiên bản 1, do B phụ trách. Nhật ký ghi một lần phân công. |
| **Result** | **Passed** |

| ![Minh chứng ca 43 – Hai thao tác phân công trên cùng một phiếu](assets/ca-043-hinh-050.png) *Hình 43.1. Hai phiên quản trị cùng phân công một phiếu. Yêu cầu giao cho B thành công (HTTP 200), yêu cầu giao cho A gặp xung đột (HTTP 409).* | ![Minh chứng ca 43 – Hai thao tác phân công trên cùng một phiếu](assets/ca-043-hinh-051.png) *Hình 43.2. Phiếu HD-1000049 do B phụ trách và có một sự kiện phân công.* |
| :---: | :---: |

<a id="muc-3-2-44"></a>

### 3.2.44. Test case 44 – Nhân viên gửi phản hồi thủ công

| Test case | Nhân viên gửi phản hồi thủ công |
| :---- | :---- |
| Related Use case | UC-08 – Gửi tin nhắn công khai và ghi chú nội bộ |
| Context | Phiếu đang Đang xử lý và do nhân viên gửi phản hồi phụ trách. |
| Input Data | Nội dung “Bạn kiểm tra lại cổng HDMI giúp mình.” được nhân viên tự soạn. |
| Expected Output | Phản hồi được lưu dưới dạng công khai. Khách hàng xem được đúng nội dung đã gửi. |
| Test steps | 1\. Nhập và gửi phản hồi công khai.<br>2\. Đọc lại hội thoại bằng quyền khách hàng. |
| Actual Output | Khách hàng mở phiếu HD-1000034 và đọc được phản hồi “Bạn kiểm tra lại cổng HDMI giúp mình.” Hệ thống lưu phản hồi dưới dạng tin nhắn công khai. |
| **Result** | **Passed** |

![Minh chứng ca 44 – Nhân viên gửi phản hồi thủ công](assets/ca-044-hinh-052.png)

*Hình 44.1. Khách hàng đọc được nguyên văn phản hồi của nhân viên trên phiếu HD-1000034.*

<a id="muc-3-2-45"></a>

### 3.2.45. Test case 45 – Nhân viên thêm ghi chú nội bộ

| Test case | Nhân viên thêm ghi chú nội bộ |
| :---- | :---- |
| Related Use case | UC-08 – Gửi tin nhắn công khai và ghi chú nội bộ |
| Context | Phiếu đã được nhận xử lý và có một tin nhắn công khai ban đầu. |
| Input Data | Ghi chú “Ghi chú riêng” do nhân viên phụ trách nhập. |
| Expected Output | Ghi chú được lưu và nhân viên phụ trách đọc được. Khách hàng chỉ thấy tin nhắn công khai ban đầu. |
| Test steps | 1\. Thêm ghi chú nội bộ.<br>2\. Mở hội thoại với quyền nhân viên phụ trách.<br>3\. Mở lại hội thoại với quyền khách hàng. |
| Actual Output | Trên HD-1000032, nhân viên đọc được tin ban đầu và “Ghi chú riêng”. Ở phiên khách, hội thoại chỉ có tin công khai ban đầu. |
| **Result** | **Passed** |

| ![Minh chứng ca 45 – Nhân viên thêm ghi chú nội bộ](assets/ca-045-hinh-053.png) *Hình 45.1. Nhân viên phụ trách đọc được mục Ghi chú nội bộ trong hội thoại HD-1000032.* | ![Minh chứng ca 45 – Nhân viên thêm ghi chú nội bộ](assets/ca-045-hinh-054.png) *Hình 45.2. Khách không thấy được ghi chú nội bộ trên phiếu HD-1000032.* |
| :---: | :---: |

<a id="muc-3-2-46"></a>

### 3.2.46. Test case 46 – Khách hàng thử tạo ghi chú nội bộ

| Test case | Khách hàng thử tạo ghi chú nội bộ |
| :---- | :---- |
| Related Use case | UC-08 – Gửi tin nhắn công khai và ghi chú nội bộ |
| Context | Khách hàng đã đăng nhập và là người tạo phiếu đang được xử lý. |
| Input Data | Yêu cầu lưu “Ghi chú” dưới dạng ghi chú nội bộ bằng quyền khách hàng. |
| Expected Output | Hệ thống từ chối vì khách hàng không có quyền tạo ghi chú nội bộ. |
| Test steps | 1\. Gửi yêu cầu tạo ghi chú bằng tài khoản khách hàng.<br>2\. Kiểm tra phản hồi. |
| Actual Output | Khách hàng A mở được chi tiết phiếu HD-1000054 (HTTP 200). Khi A dùng cùng phiên đăng nhập để gửi yêu cầu tạo ghi chú nội bộ, hệ thống trả HTTP 403\. |
| **Result** | **Passed** |

| ![Minh chứng ca 46 – Khách hàng thử tạo ghi chú nội bộ](assets/ca-046-hinh-055.png) *Hình 46.1. Khách hàng mở được chi tiết phiếu HD-1000054 (HTTP 200).* | ![Minh chứng ca 46 – Khách hàng thử tạo ghi chú nội bộ](assets/ca-046-hinh-056.png) *Hình 46.2. Yêu cầu tạo ghi chú nội bộ bằng cùng tài khoản khách hàng bị từ chối (HTTP 403).* |
| :---: | :---: |

<a id="muc-3-2-47"></a>

### 3.2.47. Test case 47 – Thêm ghi chú sau khi phiếu đã giải quyết

| Test case | Thêm ghi chú sau khi phiếu đã giải quyết |
| :---- | :---- |
| Related Use case | UC-08 – Gửi tin nhắn công khai và ghi chú nội bộ |
| Context | Nhân viên phụ trách vừa đánh dấu phiếu Đã giải quyết. |
| Input Data | Một yêu cầu thêm ghi chú nội bộ vào phiếu đã giải quyết. |
| Expected Output | Hệ thống từ chối thêm ghi chú khi phiếu đã ngừng nhận tin nhắn. |
| Test steps | 1\. Giải quyết phiếu.<br>2\. Thử thêm ghi chú nội bộ.<br>3\. Kiểm tra kết quả. |
| Actual Output | Hệ thống từ chối yêu cầu thêm ghi chú của nhân viên A vì phiếu đã được giải quyết (HTTP 409). Số mục trong hội thoại giữ nguyên. |
| **Result** | **Passed** |

![Minh chứng ca 47 – Thêm ghi chú sau khi phiếu đã giải quyết](assets/ca-047-hinh-057.png)

*Hình 47.1. Hệ thống từ chối yêu cầu thêm ghi chú sau khi phiếu đã được giải quyết (HTTP 409).*

<a id="muc-3-2-48"></a>

### 3.2.48. Test case 48 – Khách hàng gửi thêm tin nhắn vào phiếu đã đóng

| Test case | Khách hàng gửi thêm tin nhắn vào phiếu đã đóng |
| :---- | :---- |
| Related Use case | UC-08 – Gửi tin nhắn công khai và ghi chú nội bộ |
| Context | Phiếu đã được khách hàng xác nhận đóng. |
| Input Data | Nội dung “Thêm” được gửi dưới dạng công khai. |
| Expected Output | Hệ thống từ chối tin nhắn mới trên phiếu đã đóng. |
| Test steps | 1\. Mở phiếu đã đóng.<br>2\. Thử gửi thêm một tin nhắn công khai.<br>3\. Kiểm tra kết quả. |
| Actual Output | Hệ thống từ chối tin nhắn mới của khách hàng A vì phiếu đã đóng (HTTP 409). |
| **Result** | **Passed** |

![Minh chứng ca 48 – Khách hàng gửi thêm tin nhắn vào phiếu đã đóng](assets/ca-048-hinh-058.png)

*Hình 48.1. Hệ thống từ chối tin nhắn mới trên phiếu đã đóng (HTTP 409).*

<a id="muc-3-2-49"></a>

### 3.2.49. Test case 49 – Yêu cầu khách hàng bổ sung thông tin với câu hỏi bỏ trống

| Test case | Yêu cầu khách hàng bổ sung thông tin với câu hỏi bỏ trống |
| :---- | :---- |
| Related Use case | UC-09 – Chuyển trạng thái ticket |
| Context | Nhân viên đang phụ trách phiếu. Hội thoại công khai đang có một tin nhắn. |
| Input Data | Nội dung câu hỏi chỉ gồm khoảng trắng. |
| Expected Output | Hệ thống từ chối yêu cầu bổ sung. Phiếu vẫn Đang xử lý và không phát sinh tin nhắn công khai. |
| Test steps | 1\. Chuẩn bị phiếu đang xử lý.<br>2\. Gửi yêu cầu bổ sung với câu hỏi bỏ trống.<br>3\. Kiểm tra lại trạng thái và hội thoại. |
| Actual Output | Câu hỏi chỉ gồm ba khoảng trắng bị từ chối (HTTP 400). HD-1000054 vẫn Đang xử lý, khách thấy một tin công khai. |
| **Result** | **Passed** |

![Minh chứng ca 49 – Yêu cầu khách hàng bổ sung thông tin với câu hỏi bỏ trống](assets/ca-049-hinh-059.png)

*Hình 49.1. Nút Gửi câu hỏi bị vô hiệu hóa khi nhân viên chỉ nhập khoảng trắng. Yêu cầu gửi trực tiếp cũng bị từ chối.*

<a id="muc-3-2-50"></a>

### 3.2.50. Test case 50 – Khách hàng trả lời phiếu đang chờ

| Test case | Khách hàng trả lời phiếu đang chờ |
| :---- | :---- |
| Related Use case | UC-08 – Gửi tin nhắn công khai và ghi chú nội bộ<br>UC-09 – Chuyển trạng thái ticket |
| Context | Nhân viên đã gửi câu hỏi “Mẫu TV nào?”. Phiếu đang Chờ khách hàng phản hồi. |
| Input Data | Khách hàng gửi tin nhắn công khai “Đã kiểm tra lại.” |
| Expected Output | Phiếu tự chuyển về Đang xử lý sau khi khách hàng phản hồi. Lịch sử ghi nhận chuyển trạng thái. |
| Test steps | 1\. Đọc trạng thái của phiếu trước khi trả lời.<br>2\. Gửi phản hồi bằng tài khoản khách hàng.<br>3\. Kiểm tra trạng thái mới và sự kiện cuối trong lịch sử. |
| Actual Output | Sau phản hồi của khách, HD-1000034 chuyển từ Chờ khách sang Đang xử lý. Sự kiện cuối ghi đúng hai trạng thái. |
| **Result** | **Passed** |

![Minh chứng ca 50 – Khách hàng trả lời phiếu đang chờ](assets/ca-050-hinh-060.png)

*Hình 50.1. Ngay sau khi khách trả lời “Đã kiểm tra lại.” trên HD-1000034, hội thoại hiện mốc Chờ khách rồi Đang xử lý.*

<a id="muc-3-2-51"></a>

### 3.2.51. Test case 51 – Quản trị viên đóng phiếu đúng trạng thái

| Test case | Quản trị viên đóng phiếu đúng trạng thái |
| :---- | :---- |
| Related Use case | UC-09 – Chuyển trạng thái ticket |
| Context | Phiếu do nhân viên phụ trách. Nhân viên và quản trị viên đều có tài khoản đang hoạt động. |
| Input Data | Thử đóng phiếu khi đang xử lý. Sau khi phiếu được giải quyết, thử nhân viên đóng, quản trị viên mở lại và quản trị viên đóng. |
| Expected Output | Chỉ thao tác quản trị viên đóng phiếu đã giải quyết được chấp nhận. Phiếu có thời điểm đóng và ghi đúng người thực hiện. |
| Test steps | 1\. Thực hiện các thao tác theo từng trạng thái và vai trò nêu trên.<br>2\. Đọc phản hồi sau mỗi thao tác.<br>3\. Kiểm tra trạng thái cuối, thời điểm đóng và lịch sử. |
| Actual Output | Khi quản trị viên yêu cầu đóng phiếu đang xử lý, hệ thống trả HTTP 409\. Sau khi phiếu được giải quyết, yêu cầu đóng của nhân viên và yêu cầu mở lại của quản trị viên đều bị từ chối (HTTP 403). Quản trị viên xác nhận đóng thành công (HTTP 200). Nhật ký ghi người thực hiện và phiếu có thời điểm đóng. |
| **Result** | **Passed** |

![Minh chứng ca 51 – Quản trị viên đóng phiếu đúng trạng thái](assets/ca-051-hinh-061.png)

*Hình 51.1. Kết quả đối chiếu quyền đóng, mở lại phiếu và trạng thái Đã đóng của phiếu HD-1000052.*

<a id="muc-3-2-52"></a>

### 3.2.52. Test case 52 – Hai yêu cầu chuyển trạng thái đồng thời trên cùng một phiếu

| Test case | Hai yêu cầu chuyển trạng thái đồng thời trên cùng một phiếu |
| :---- | :---- |
| Related Use case | UC-09 – Chuyển trạng thái ticket |
| Context | Quản trị viên có quyền thao tác trên một phiếu ở trạng thái Đang xử lý. |
| Input Data | Cùng lúc gửi yêu cầu bổ sung thông tin và đánh dấu đã giải quyết, từ cùng trạng thái ban đầu. |
| Expected Output | Một thao tác thành công. Thao tác còn lại báo phiếu đã thay đổi. Phiếu chỉ ghi nhận một lần cập nhật. |
| Test steps | 1\. Chuẩn bị hai yêu cầu từ cùng thông tin ban đầu của phiếu.<br>2\. Gửi đồng thời hai yêu cầu.<br>3\. Kiểm tra cả hai phản hồi và lần cập nhật được lưu. |
| Actual Output | Kiểm thử tích hợp gửi đồng thời Yêu cầu thêm thông tin và Đánh dấu đã giải quyết từ phiên bản 1. Kết quả gồm HTTP 200 và HTTP 409 (TICKET_VERSION_CONFLICT). Phiếu lên phiên bản 2. Bộ TicketPostgresTest đạt 12/12 trên CI của PR #57. Trên giao diện, phiếu chuyển sang Đã giải quyết và lịch sử ghi một lần đổi trạng thái. |
| **Result** | **Passed** |

| ![Minh chứng ca 52 – Hai yêu cầu chuyển trạng thái đồng thời trên cùng một phiếu](assets/ca-052-hinh-062.png) *Hình 52.1. Trên giao diện, yêu cầu bổ sung thông tin bị từ chối sau khi phiếu đã chuyển sang Đã giải quyết.* | ![Minh chứng ca 52 – Hai yêu cầu chuyển trạng thái đồng thời trên cùng một phiếu](assets/ca-052-hinh-063.png) *Hình 52.2. Lịch sử phiếu ghi một lần đổi trạng thái thành công.* |
| :---: | :---: |

<a id="muc-3-2-53"></a>

### 3.2.53. Test case 53 – Khách hàng xem lịch sử trạng thái phiếu của mình

| Test case | Khách hàng xem lịch sử trạng thái phiếu của mình |
| :---- | :---- |
| Related Use case | UC-09 – Chuyển trạng thái ticket<br>UC-10 – Xem lịch sử sự kiện ticket |
| Context | Phiếu được phân công, đổi người phụ trách, giải quyết rồi được khách hàng mở lại. |
| Input Data | Lịch sử trạng thái của phiếu. Dùng tài khoản chủ phiếu và một khách hàng khác để kiểm tra quyền xem. |
| Expected Output | Chủ phiếu thấy các mốc Đang xử lý, Đã giải quyết, Đang xử lý. Việc đổi người phụ trách không tạo mốc riêng cho khách hàng. Khách hàng không được đọc nhật ký nội bộ. |
| Test steps | 1\. Tạo chuỗi thao tác và đọc lịch sử bằng tài khoản chủ phiếu.<br>2\. Kiểm tra thứ tự các mốc.<br>3\. Thử xem từ tài khoản khách hàng khác. |
| Actual Output | Khách A xem lịch sử phiếu của mình trên HD-1000053, không thấy ghi chú nội bộ. Nhân viên phụ trách thấy nhật ký nội bộ. |
| **Result** | **Passed** |

| ![Minh chứng ca 53 – Khách hàng xem lịch sử trạng thái phiếu của mình](assets/ca-053-hinh-064.png) *Hình 53.1. Nhân viên phụ trách thấy được ghi chú nội bộ và các mốc chuyển trạng thái phiếu.* | ![Minh chứng ca 53 – Khách hàng xem lịch sử trạng thái phiếu của mình](assets/ca-053-hinh-065.png) *Hình 53.2. Khách A xem các mốc Đang xử lý, Đã giải quyết và Đang xử lý trên HD-1000053, không thấy ghi chú nội bộ.* |
| :---: | :---: |

<a id="muc-3-2-54"></a>

### 3.2.54. Test case 54 – Xem người thực hiện thao tác đóng phiếu

| Test case | Xem người thực hiện thao tác đóng phiếu |
| :---- | :---- |
| Related Use case | UC-10 – Xem lịch sử sự kiện ticket |
| Context | Quản trị viên vừa đóng một phiếu đã giải quyết. |
| Input Data | Sự kiện mới nhất trong nhật ký xử lý của phiếu. |
| Expected Output | Nhật ký ghi nhận đúng quản trị viên thực hiện thao tác đóng. |
| Test steps | 1\. Đóng phiếu bằng quyền quản trị.<br>2\. Mở nhật ký xử lý và đối chiếu người thực hiện sự kiện cuối. |
| Actual Output | Sự kiện cuối của phiếu HD-1000025 ghi nhận chuyển từ Đã giải quyết sang Đã đóng. Người thực hiện khớp với tài khoản quản trị viên đã đóng phiếu. |
| **Result** | **Passed** |

![Minh chứng ca 54 – Xem người thực hiện thao tác đóng phiếu](assets/ca-054-hinh-066.png)

*Hình 54.1. Nhật ký phiếu HD-1000025 ghi nhận sự kiện Đã đóng và người thực hiện.*

<a id="muc-3-2-55"></a>

### 3.2.55. Test case 55 – Kiểm tra quyền xem nhật ký sau khi đổi người phụ trách

| Test case | Kiểm tra quyền xem nhật ký sau khi đổi người phụ trách |
| :---- | :---- |
| Related Use case | UC-10 – Xem lịch sử sự kiện ticket |
| Context | Phiếu có hai sự kiện trong nhật ký và đã chuyển từ nhân viên A sang nhân viên B. |
| Input Data | Ba yêu cầu xem nhật ký từ quản trị viên, B và A. |
| Expected Output | Quản trị viên và B xem được nhật ký. A không còn quyền xem sau khi bàn giao. |
| Test steps | 1\. Dùng từng tài khoản để yêu cầu xem nhật ký của cùng phiếu sau khi đổi người phụ trách.<br>2\. Đối chiếu số sự kiện và phản hồi. |
| Actual Output | Sau khi chuyển người phụ trách, quản trị viên và nhân viên B (Trương Minh Ngọc) đều đọc được nhật ký. Nhân viên A (Phan Anh Thư) không còn quyền xem. |
| **Result** | **Passed** |

| ![Minh chứng ca 55 – Kiểm tra quyền xem nhật ký sau khi đổi người phụ trách](assets/ca-055-hinh-067.png) *Hình 55.1. Nhân viên A không còn xem được nhật ký trên HD-1000058 sau khi Quản trị viên đã chuyển đổi người phụ trách phiếu.* | ![Minh chứng ca 55 – Kiểm tra quyền xem nhật ký sau khi đổi người phụ trách](assets/ca-055-hinh-068.png) *Hình 55.2. Quản trị viên mở nhật ký HD-1000058 và đọc sự kiện chuyển người phụ trách đầy đủ.* |
| :---: | :---: |

![Minh chứng ca 55 – Kiểm tra quyền xem nhật ký sau khi đổi người phụ trách](assets/ca-055-hinh-069.png)

*Hình 55.3. Nhân viên B mở nhật ký HD-1000058 và đọc sự kiện chuyển người phụ trách đầy đủ như Quản trị viên*

<a id="muc-3-2-56"></a>

### 3.2.56. Test case 56 – Tải lên PDF có lớp văn bản

| Test case | Tải lên PDF có lớp văn bản |
| :---- | :---- |
| Related Use case | UC-11 – Tải lên và xử lý tài liệu tri thức |
| Context | Quản trị viên đã đăng nhập. Chức năng xử lý tài liệu đang hoạt động. |
| Input Data | Tệp PDF văn bản có một trang, không quá 10 MiB, với tiêu đề “Chính sách bảo hành TV”. |
| Expected Output | Hệ thống tiếp nhận tệp. Sau khi xử lý, tài liệu ở trạng thái Sẵn sàng, có đoạn nội dung và vẫn chưa công bố. |
| Test steps | 1\. Điền tiêu đề và tải tệp lên.<br>2\. Theo dõi tài liệu đến khi xử lý xong.<br>3\. Kiểm tra nội dung và trạng thái công bố. |
| Actual Output | Tệp được tiếp nhận. Tài liệu chuyển sang Sẵn sàng, có đoạn nội dung và chưa công bố. |
| **Result** | **Passed** |

![Minh chứng ca 56 – Tải lên PDF có lớp văn bản](assets/ca-056-hinh-070.png)

*Hình 56.1. Tài liệu PDF có lớp văn bản được xử lý và chuyển sang trạng thái Sẵn sàng.*

<a id="muc-3-2-57"></a>

### 3.2.57. Test case 57 – Tải lên tệp vượt giới hạn dung lượng

| Test case | Tải lên tệp vượt giới hạn dung lượng |
| :---- | :---- |
| Related Use case | UC-11 – Tải lên và xử lý tài liệu tri thức |
| Context | Quản trị viên đã đăng nhập trên môi trường kiểm thử cục bộ. |
| Input Data | Tệp văn bản UTF-8 có dung lượng 10.485.761 byte, vượt 10 MiB đúng 1 byte. |
| Expected Output | Hệ thống từ chối vì quá dung lượng. Không có tài liệu mới trong kho. |
| Test steps | 1\. Chuẩn bị tệp và kiểm tra dung lượng.<br>2\. Gửi yêu cầu tải lên.<br>3\. Kiểm tra phản hồi và đối chiếu kho tài liệu. |
| Actual Output | Hệ thống trả HTTP 413 · FILE\_TOO\_LARGE (“Kích thước tệp vượt quá giới hạn tối đa 10 MiB”, requestId: 7def47fd-4666-4077-be66-29dd1ad652a8). Số tài liệu và số tệp lưu trữ giữ nguyên (không phát sinh bản ghi hay tệp mồ côi). (Đối chiếu trên clarune.onrender.com: proxy ngắt kết nối khi gửi \> 10 MiB, số tài liệu giữ nguyên 60 / 60). |
| **Result** | **Passed** |

![Minh chứng ca 57 – Tải lên tệp vượt giới hạn dung lượng](assets/ca-057-hinh-071.png)

*Hình 57.1. Kết quả kiểm tra giới hạn dung lượng đối với tệp vượt 10 MiB đúng một byte.*

<a id="muc-3-2-58"></a>

### 3.2.58. Test case 58 – Tải lên tệp văn bản mang đuôi PDF

| Test case | Tải lên tệp văn bản mang đuôi PDF |
| :---- | :---- |
| Related Use case | UC-11 – Tải lên và xử lý tài liệu tri thức |
| Context | Quản trị viên đã đăng nhập. Tệp nhỏ hơn giới hạn dung lượng. |
| Input Data | Tệp có tên “sai-dinh-dang.pdf” nhưng nội dung chỉ là văn bản thuần. |
| Expected Output | Hệ thống từ chối vì nội dung tệp không đúng định dạng PDF. Kho tài liệu không thay đổi. |
| Test steps | 1\. Đặt đuôi PDF cho một tệp văn bản thuần.<br>2\. Gửi yêu cầu tải lên rồi kiểm tra phản hồi và kho tài liệu. |
| Actual Output | Hệ thống báo định dạng tệp không được hỗ trợ. Không có tài liệu hoặc tệp lưu mới. |
| **Result** | **Passed** |

![Minh chứng ca 58 – Tải lên tệp văn bản mang đuôi PDF](assets/ca-058-hinh-072.png)

*Hình 58.1. Hệ thống từ chối tệp văn bản mang phần mở rộng PDF.*

<a id="muc-3-2-59"></a>

### 3.2.59. Test case 59 – Tải lên PDF chỉ chứa ảnh quét

| Test case | Tải lên PDF chỉ chứa ảnh quét |
| :---- | :---- |
| Related Use case | UC-11 – Tải lên và xử lý tài liệu tri thức |
| Context | Quản trị viên đã đăng nhập. Chức năng xử lý tài liệu đang hoạt động. |
| Input Data | Một tệp PDF hợp lệ về định dạng nhưng chỉ chứa hình ảnh, không có lớp văn bản. |
| Expected Output | Hệ thống tiếp nhận tệp. Sau xử lý, tài liệu ở trạng thái Thất bại vì không đọc được văn bản và chưa được công bố. |
| Test steps | 1\. Tải tệp PDF ảnh quét lên.<br>2\. Theo dõi tài liệu đến khi xử lý kết thúc.<br>3\. Kiểm tra lý do thất bại và trạng thái công bố. |
| Actual Output | Tệp được tiếp nhận. Tài liệu chuyển sang Thất bại vì là PDF ảnh quét và vẫn chưa công bố. |
| **Result** | **Passed** |

![Minh chứng ca 59 – Tải lên PDF chỉ chứa ảnh quét](assets/ca-059-hinh-073.png)

*Hình 59.1. Kết quả xử lý tài liệu PDF chỉ chứa ảnh quét.*

<a id="muc-3-2-60"></a>

### 3.2.60. Test case 60 – Nhân viên thử tải tài liệu

| Test case | Nhân viên thử tải tài liệu |
| :---- | :---- |
| Related Use case | UC-11 – Tải lên và xử lý tài liệu tri thức |
| Context | Nhân viên đã đăng nhập bằng tài khoản không có quyền quản trị. |
| Input Data | Một tệp PDF hợp lệ và tiêu đề tài liệu hợp lệ. |
| Expected Output | Hệ thống từ chối yêu cầu tải lên của nhân viên. Kho tài liệu không thay đổi. |
| Test steps | 1\. Gửi yêu cầu tải tài liệu dưới quyền nhân viên.<br>2\. Dùng tài khoản quản trị đối chiếu danh sách tài liệu trước và sau. |
| Actual Output | Yêu cầu bị từ chối vì không đủ quyền. Không có tài liệu hoặc tệp lưu mới. |
| **Result** | **Passed** |

![Minh chứng ca 60 – Nhân viên thử tải tài liệu](assets/ca-060-hinh-074.png)

*Hình 60.1. Yêu cầu tải tài liệu lên kho bằng tài khoản nhân viên bị từ chối.*

<a id="muc-3-2-61"></a>

### 3.2.61. Test case 61 – Quản trị viên tạo bài viết trong kho tri thức

| Test case | Quản trị viên tạo bài viết trong kho tri thức |
| :---- | :---- |
| Related Use case | UC-20 – Soạn thảo và quản lý phiên bản bài viết |
| Context | Quản trị viên đã đăng nhập và có quyền soạn nội dung. |
| Input Data | Bài “Hướng dẫn bảo hành TV”, danh mục TV, hai thẻ TV và Bảo hành, nội dung hướng dẫn hợp lệ. |
| Expected Output | Bài được tạo ở phiên bản đầu tiên, chưa công bố và chờ xử lý. |
| Test steps | 1\. Điền tiêu đề, nội dung, danh mục và thẻ.<br>2\. Lưu bài rồi kiểm tra dữ liệu của bản mới. |
| Actual Output | Hệ thống tiếp nhận bài, lưu phiên bản 1, giữ đúng danh mục và hai thẻ. Bài chưa công bố. |
| **Result** | **Passed** |

![Minh chứng ca 61 – Quản trị viên tạo bài viết trong kho tri thức](assets/ca-061-hinh-075.png)

*Hình 61.1. Bài viết mới trong kho tri thức sau khi quản trị viên lưu phiên bản đầu tiên.*

<a id="muc-3-2-62"></a>

### 3.2.62. Test case 62 – Từ chối lưu bài có tiêu đề quá dài

| Test case | Từ chối lưu bài có tiêu đề quá dài |
| :---- | :---- |
| Related Use case | UC-20 – Soạn thảo và quản lý phiên bản bài viết |
| Context | Quản trị viên đang tạo bài viết mới. Nội dung và danh mục hợp lệ. |
| Input Data | Tiêu đề gồm 201 ký tự. |
| Expected Output | Hệ thống từ chối dữ liệu vượt độ dài cho phép. Không tạo bài viết mới. |
| Test steps | 1\. Chuẩn bị tiêu đề 201 ký tự.<br>2\. Gửi thông tin tạo bài.<br>3\. Kiểm tra kết quả và đối chiếu số bài viết. |
| Actual Output | Yêu cầu bị từ chối do dữ liệu không hợp lệ. Không có bài viết mới. |
| **Result** | **Passed** |

![Minh chứng ca 62 – Từ chối lưu bài có tiêu đề quá dài](assets/ca-062-hinh-076.png)

*Hình 62.1. Yêu cầu lưu bài có tiêu đề vượt giới hạn bị từ chối.*

<a id="muc-3-2-63"></a>

### 3.2.63. Test case 63 – Sửa bài và xem lại phiên bản trước

| Test case | Sửa bài và xem lại phiên bản trước |
| :---- | :---- |
| Related Use case | UC-20 – Soạn thảo và quản lý phiên bản bài viết |
| Context | Bài đã có phiên bản 1\. Quản trị viên thứ hai có quyền chỉnh sửa. |
| Input Data | Tiêu đề “Chính sách bảo hành điện thoại (cập nhật)”, nội dung “Nội dung phiên bản hai.” và danh mục Điện thoại. |
| Expected Output | Hệ thống lưu phiên bản 2 và đưa bài về trạng thái chưa công bố. Lịch sử giữ nội dung phiên bản 1, xếp phiên bản 2 lên trước và ghi người sửa. |
| Test steps | 1\. Sửa tiêu đề, nội dung và danh mục.<br>2\. Lưu bài.<br>3\. Mở lịch sử để so sánh hai phiên bản. |
| Actual Output | Phiên bản 2 có nội dung vừa sửa và tên người thực hiện. Phiên bản 1 vẫn giữ nội dung cũ. |
| **Result** | **Passed** |

![Minh chứng ca 63 – Sửa bài và xem lại phiên bản trước](assets/ca-063-hinh-077.png)

*Hình 63.1. Lịch sử hiển thị nội dung của hai phiên bản bài viết.*

<a id="muc-3-2-64"></a>

### 3.2.64. Test case 64 – Lưu bài từ bản mở trước khi người khác sửa

| Test case | Lưu bài từ bản mở trước khi người khác sửa |
| :---- | :---- |
| Related Use case | UC-20 – Soạn thảo và quản lý phiên bản bài viết |
| Context | Hai quản trị viên mở cùng phiên bản 1\. Một người đã lưu phiên bản 2\. |
| Input Data | Bản chỉnh sửa còn lại dựa trên phiên bản 1\. |
| Expected Output | Hệ thống báo bài đã thay đổi và không ghi đè phiên bản 2\. |
| Test steps | 1\. Mở bài ở phiên bản 1\.<br>2\. Lưu một chỉnh sửa bằng tài khoản thứ nhất.<br>3\. Gửi bản chỉnh sửa cũ từ tài khoản thứ hai và kiểm tra phiên bản hiện tại. |
| Actual Output | Lượt lưu thứ nhất tạo phiên bản 2\. Lượt lưu từ phiên bản cũ bị từ chối do xung đột. |
| **Result** | **Passed** |

![Minh chứng ca 64 – Lưu bài từ bản mở trước khi người khác sửa](assets/ca-064-hinh-078.png)

*Hình 64.1. Hệ thống phát hiện xung đột khi người dùng lưu từ phiên bản cũ.*

<a id="muc-3-2-65"></a>

### 3.2.65. Test case 65 – Xem lịch sử bài viết theo quyền

| Test case | Xem lịch sử bài viết theo quyền |
| :---- | :---- |
| Related Use case | UC-20 – Soạn thảo và quản lý phiên bản bài viết |
| Context | Bài đã từng công bố, sau đó được sửa thành một phiên bản mới chưa công bố. |
| Input Data | Lịch sử phiên bản, lần lượt mở bằng tài khoản quản trị, nhân viên và khách hàng. |
| Expected Output | Quản trị viên xem được cả hai phiên bản. Nhân viên chỉ xem được các phiên bản đã công bố khi bài đang khả dụng. Khách hàng không được mở lịch sử biên tập. |
| Test steps | 1\. Đọc lịch sử trước và sau khi sửa bằng các vai trò kiểm thử.<br>2\. Đối chiếu số phiên bản và kết quả truy cập. |
| Actual Output | Quản trị viên xem được hai phiên bản. Nhân viên xem được bản đã công bố trước khi sửa và bị từ chối khi bản mới chưa công bố. Khách hàng bị từ chối xem lịch sử. |
| **Result** | **Passed** |

![Minh chứng ca 65 – Xem lịch sử bài viết theo quyền](assets/ca-065-hinh-079.png)

*Hình 65.1. Kết quả truy cập lịch sử bài viết theo vai trò và trạng thái công bố.*

<a id="muc-3-2-66"></a>

### 3.2.66. Test case 66 – Công bố tài liệu đã sẵn sàng

| Test case | Công bố tài liệu đã sẵn sàng |
| :---- | :---- |
| Related Use case | UC-12 – Công bố và lưu trữ tài liệu tri thức |
| Context | Tài liệu đã xử lý xong và đang Chưa công bố. Quản trị viên đã đăng nhập. |
| Input Data | Tài liệu hướng dẫn bảo hành TV. |
| Expected Output | Công bố thành công. Nhân viên có thể tìm thấy đoạn nội dung của tài liệu. |
| Test steps | 1\. Kiểm tra tài liệu đang Sẵn sàng nhưng chưa công bố.<br>2\. Thực hiện công bố bằng quyền quản trị.<br>3\. Tìm tài liệu với quyền nhân viên. |
| Actual Output | Tài liệu chuyển sang Đã công bố và xuất hiện trong kết quả tìm kiếm của nhân viên. |
| **Result** | **Passed** |

![Minh chứng ca 66 – Công bố tài liệu đã sẵn sàng](assets/ca-066-hinh-080.png)

*Hình 66.1. Tài liệu sau khi công bố và kết quả tra cứu trong kho tri thức.*

<a id="muc-3-2-67"></a>

### 3.2.67. Test case 67 – Từ chối công bố tài liệu chưa xử lý xong

| Test case | Từ chối công bố tài liệu chưa xử lý xong |
| :---- | :---- |
| Related Use case | UC-12 – Công bố và lưu trữ tài liệu tri thức |
| Context | Quản trị viên đã đăng nhập. Tài liệu đang xử lý hoặc xử lý thất bại. |
| Input Data | Yêu cầu công bố lần lượt với hai trạng thái nêu trên. |
| Expected Output | Hệ thống từ chối vì tài liệu chưa sẵn sàng. |
| Test steps | 1\. Chuẩn bị tài liệu ở từng trạng thái.<br>2\. Thử công bố.<br>3\. Đối chiếu phản hồi và phạm vi tìm kiếm. |
| Actual Output | Cả hai yêu cầu bị từ chối vì tài liệu chưa sẵn sàng. Tài liệu không được đưa vào kết quả tìm kiếm. |
| **Result** | **Passed** |

![Minh chứng ca 67 – Từ chối công bố tài liệu chưa xử lý xong](assets/ca-067-hinh-081.png)

*Hình 67.1. Yêu cầu công bố tài liệu chưa sẵn sàng bị từ chối.*

<a id="muc-3-2-68"></a>

### 3.2.68. Test case 68 – Nhân viên thử công bố hoặc lưu trữ

| Test case | Nhân viên thử công bố hoặc lưu trữ |
| :---- | :---- |
| Related Use case | UC-12 – Công bố và lưu trữ tài liệu tri thức |
| Context | Nhân viên hỗ trợ đã đăng nhập và không có quyền quản trị. |
| Input Data | Một tài liệu sẵn sàng để công bố, sau đó thử lưu trữ tài liệu khi đã công bố. |
| Expected Output | Yêu cầu công bố và yêu cầu lưu trữ dưới quyền nhân viên đều bị từ chối. |
| Test steps | 1\. Thử công bố bằng quyền nhân viên.<br>2\. Để quản trị viên công bố tài liệu.<br>3\. Thử lưu trữ bằng quyền nhân viên. |
| Actual Output | Hệ thống từ chối cả hai thao tác của nhân viên. |
| **Result** | **Passed** |

![Minh chứng ca 68 – Nhân viên thử công bố hoặc lưu trữ](assets/ca-068-hinh-082.png)

*Hình 68.1. Kết quả khi nhân viên yêu cầu công bố hoặc lưu trữ tài liệu.*

<a id="muc-3-2-69"></a>

### 3.2.69. Test case 69 – Lưu trữ tài liệu đã công bố

| Test case | Lưu trữ tài liệu đã công bố |
| :---- | :---- |
| Related Use case | UC-12 – Công bố và lưu trữ tài liệu tri thức |
| Context | Một tài liệu đang công bố và tìm được trong kho. Quản trị viên có quyền lưu trữ. |
| Input Data | Tài liệu có hai đoạn nội dung đã được xử lý. |
| Expected Output | Tài liệu chuyển sang Đã lưu trữ và bị loại khỏi tìm kiếm. Nội dung đã xử lý vẫn được giữ. |
| Test steps | 1\. Đối chiếu tài liệu trước khi lưu trữ.<br>2\. Lưu trữ bằng quyền quản trị.<br>3\. Tìm lại và kiểm tra các đoạn nội dung đã lưu. |
| Actual Output | Tài liệu chuyển sang Đã lưu trữ, không xuất hiện trong tìm kiếm. Ba đoạn nội dung vẫn còn. |
| **Result** | **Passed** |

![Minh chứng ca 69 – Lưu trữ tài liệu đã công bố](assets/ca-069-hinh-083.png)

*Hình 69.1. Trạng thái và phạm vi tra cứu của tài liệu sau khi lưu trữ.*

<a id="muc-3-2-70"></a>

### 3.2.70. Test case 70 – Hủy xác nhận lưu trữ

| Test case | Hủy xác nhận lưu trữ |
| :---- | :---- |
| Related Use case | UC-12 – Công bố và lưu trữ tài liệu tri thức |
| Context | Quản trị viên đang xem danh sách tài liệu đã công bố trong tình huống kiểm thử giao diện. |
| Input Data | Chọn Lưu trữ, rồi chọn Hủy trong hộp thoại xác nhận. |
| Expected Output | Hộp thoại đóng và tài liệu giữ nguyên trạng thái. |
| Test steps | 1\. Mở hộp thoại lưu trữ.<br>2\. Chọn Hủy.<br>3\. Kiểm tra lại trạng thái tài liệu trong danh sách. |
| Actual Output | Tài liệu vẫn Sẵn sàng và Đã công bố, không chuyển sang Đã lưu trữ. |
| **Result** | **Passed** |

![Minh chứng ca 70 – Hủy xác nhận lưu trữ](assets/ca-070-hinh-084.png)

*Hình 70.1. Trạng thái tài liệu sau khi quản trị viên hủy xác nhận lưu trữ.*

<a id="muc-3-2-71"></a>

### 3.2.71. Test case 71 – Mở Hỏi đáp khi chưa nhập từ khóa

| Test case | Mở Hỏi đáp khi chưa nhập từ khóa |
| :---- | :---- |
| Related Use case | UC-13 – Tìm kiếm tri thức |
| Context | Có bài viết công bố mới, bài cũ, bản chưa công bố và tài liệu nội bộ. |
| Input Data | Mở danh sách Hỏi đáp với ô tìm kiếm để trống. |
| Expected Output | Danh sách trả bài đã công bố theo thứ tự mới trước. Bản nháp và tài liệu nội bộ không xuất hiện. |
| Test steps | 1\. Mở Hỏi đáp.<br>2\. Để trống từ khóa rồi kiểm tra thứ tự và nội dung danh sách. |
| Actual Output | Danh sách ưu tiên các bài công bố mới. Bản nháp và tài liệu nội bộ không xuất hiện. |
| **Result** | **Passed** |

![Minh chứng ca 71 – Mở Hỏi đáp khi chưa nhập từ khóa](assets/ca-071-hinh-085.png)

*Hình 71.1. Danh sách bài viết được hiển thị khi mở Hỏi đáp và chưa nhập từ khóa.*

<a id="muc-3-2-72"></a>

### 3.2.72. Test case 72 – Tìm bài bằng từ khóa tiếng Việt có dấu và không dấu

| Test case | Tìm bài bằng từ khóa tiếng Việt có dấu và không dấu |
| :---- | :---- |
| Related Use case | UC-13 – Tìm kiếm tri thức |
| Context | Kho có bài viết dùng cụm “Bảo hành” (có dấu) và bài viết dùng cụm “Bao hanh” (không dấu) trên môi trường triển khai (clarune.onrender.com) bật tìm kiếm kết hợp từ khóa và ngữ nghĩa thật. |
| Input Data | Lần lượt tìm chính xác “bảo hành” và “bao hanh”. |
| Expected Output | Truy vấn có dấu “bảo hành” trả các bài viết có dấu phù hợp. Truy vấn không dấu “bao hanh” ưu tiên xếp bài không dấu  lên đầu và có thể trả kèm các bài có dấu liên quan theo ngữ nghĩa. |
| Test steps | 1\. Gửi truy vấn có dấu rồi kiểm tra bài tìm được.<br>2\. Lặp lại với truy vấn không dấu và đối chiếu kết quả. |
| Actual Output | Truy vấn có dấu “bảo hành” trả 10 bài có dấu phù hợp (đầu danh sách: “Hướng dẫn bảo hành TV”, “Bảo hành máy giặt Samsung tại Việt Nam”…). Truy vấn không dấu “bao hanh” trả 10 kết quả, xếp bài không dấu “Quy dinh Bao hanh san pham T72” lên đầu và vẫn trả kèm các bài có dấu liên quan (“Bảo hành giới hạn một năm cho iPhone”…). |
| **Result** | **Passed** |

![Minh chứng ca 72 – Tìm bài bằng từ khóa tiếng Việt có dấu và không dấu](assets/ca-072-hinh-086.png)

*Hình 72.1. Kết quả tìm bài viết bằng cụm từ “bảo hành” và “bao hanh”.*

<a id="muc-3-2-73"></a>

### 3.2.73. Test case 73 – Tìm kiếm khi có tài liệu ngoài phạm vi công bố

| Test case | Tìm kiếm khi có tài liệu ngoài phạm vi công bố |
| :---- | :---- |
| Related Use case | UC-13 – Tìm kiếm tri thức |
| Context | Có một bài đã công bố, tài liệu nội bộ và các tài liệu chưa sẵn sàng, chưa công bố hoặc đã lưu trữ. |
| Input Data | Tìm một từ khóa chung của các tài liệu kiểm thử trong Hỏi đáp. |
| Expected Output | Kết quả Hỏi đáp chỉ trả bài công bố đủ điều kiện, kể cả khi tài liệu ẩn có nội dung trùng từ khóa. |
| Test steps | 1\. Chuẩn bị cả bài công bố và tài liệu không đủ điều kiện.<br>2\. Tìm từ khóa chung.<br>3\. Kiểm tra các mục được trả về. |
| Actual Output | Chỉ bài công bố đủ điều kiện xuất hiện trong danh sách kết quả. |
| **Result** | **Passed** |

![Minh chứng ca 73 – Tìm kiếm khi có tài liệu ngoài phạm vi công bố](assets/ca-073-hinh-087.png)

*Hình 73.1. Kết quả Hỏi đáp khi các tài liệu có cùng từ khóa nhưng khác trạng thái công bố.*

<a id="muc-3-2-74"></a>

### 3.2.74. Test case 74 – Khách hàng mở bài viết đã công bố

| Test case | Khách hàng mở bài viết đã công bố |
| :---- | :---- |
| Related Use case | UC-13 – Tìm kiếm tri thức |
| Context | Khách hàng đã đăng nhập. Bài viết có nội dung và đã công bố. |
| Input Data | Chọn một bài hợp lệ để xem chi tiết. |
| Expected Output | Khách hàng đọc được nội dung cùng thông tin công khai của bài. Chi tiết quản trị không xuất hiện. |
| Test steps | 1\. Mở chi tiết bài dưới quyền khách hàng.<br>2\. Đối chiếu nội dung và thông tin có thể xem. |
| Actual Output | Hệ thống trả nội dung bài cùng thông tin công khai. Dữ liệu xử lý và lưu trữ nội bộ không được trả. |
| **Result** | **Passed** |

![Minh chứng ca 74 – Khách hàng mở bài viết đã công bố](assets/ca-074-hinh-088.png)

*Hình 74.1. Nội dung bài viết đã công bố trong phạm vi truy cập của khách hàng.*

<a id="muc-3-2-75"></a>

### 3.2.75. Test case 75 – Nhân viên tìm và mở đoạn liên quan trong tài liệu

| Test case | Nhân viên tìm và mở đoạn liên quan trong tài liệu |
| :---- | :---- |
| Related Use case | UC-13 – Tìm kiếm tri thức |
| Context | Nhân viên đã đăng nhập. Kho có tài liệu công bố gồm nhiều đoạn. |
| Input Data | Từ khóa liên quan đến một đoạn nội dung trong tài liệu kiểm thử. |
| Expected Output | Nhân viên tìm thấy tài liệu và mở được đúng đoạn được gợi ý. |
| Test steps | 1\. Tìm trong Kho chính sách.<br>2\. Chọn một kết quả.<br>3\. Đối chiếu đoạn được tô nổi bật với nội dung của kết quả tìm kiếm. |
| Actual Output | Nhân viên mở được tài liệu và thấy đúng đoạn trích từ kết quả tìm kiếm. |
| **Result** | **Passed** |

![Minh chứng ca 75 – Nhân viên tìm và mở đoạn liên quan trong tài liệu](assets/ca-075-hinh-089.png)

*Hình 75.1. Đoạn nội dung mà nhân viên mở từ kết quả tìm kiếm trong kho tri thức.*

<a id="muc-3-2-76"></a>

### 3.2.76. Test case 76 – Lặp lại hoặc đổi đánh giá bài viết

| Test case | Lặp lại hoặc đổi đánh giá bài viết |
| :---- | :---- |
| Related Use case | UC-21 – Đánh giá bài viết trong kho tri thức |
| Context | Khách hàng được đọc một bài viết đã công bố, chưa có đánh giá. |
| Input Data | Lần lượt chọn Hữu ích, lặp lại lựa chọn, đổi sang Không hữu ích, rồi đổi lại Hữu ích. |
| Expected Output | Mỗi lượt chỉ giữ một lựa chọn của khách hàng. Bộ đếm phản ánh lựa chọn hiện tại và nội dung bài viết giữ nguyên. |
| Test steps | 1\. Gửi lần lượt các lựa chọn trên cùng bài viết.<br>2\. Kiểm tra lựa chọn và hai bộ đếm sau mỗi lượt.<br>3\. Đối chiếu lại bài viết. |
| Actual Output | Mỗi lượt chỉ ghi nhận một lựa chọn. Sau lượt cuối, lựa chọn là Hữu ích và thông tin bài viết không đổi. |
| **Result** | **Passed** |

![Minh chứng ca 76 – Lặp lại hoặc đổi đánh giá bài viết](assets/ca-076-hinh-090.png)

*Hình 76.1. Số lượt đánh giá sau khi người dùng lặp lại hoặc thay đổi lựa chọn.*

<a id="muc-3-2-77"></a>

### 3.2.77. Test case 77 – Hoàn tác đánh giá của mình

| Test case | Hoàn tác đánh giá của mình |
| :---- | :---- |
| Related Use case | UC-21 – Đánh giá bài viết trong kho tri thức |
| Context | Hai khách hàng đã đánh giá cùng một bài viết. Một người chọn Hữu ích, người còn lại chọn Không hữu ích. |
| Input Data | Khách hàng đã chọn Hữu ích gửi yêu cầu hoàn tác hai lần. |
| Expected Output | Sau mỗi lần, người thực hiện không còn lựa chọn. Bài viết còn 0 lượt hữu ích và 1 lượt không hữu ích của người còn lại. |
| Test steps | 1\. Chuẩn bị đánh giá của hai tài khoản.<br>2\. Hoàn tác hai lần bằng tài khoản thứ nhất.<br>3\. Kiểm tra hai bộ đếm và lựa chọn còn lại. |
| Actual Output | Cả hai lần đều trả số lượt hữu ích là 0 và không hữu ích là 1\. Lựa chọn của người thứ hai được giữ. |
| **Result** | **Passed** |

![Minh chứng ca 77 – Hoàn tác đánh giá của mình](assets/ca-077-hinh-091.png)

*Hình 77.1. Số lượt đánh giá còn lại sau khi người dùng hoàn tác lựa chọn của mình.*

<a id="muc-3-2-78"></a>

### 3.2.78. Test case 78 – Gửi đánh giá thiếu hoặc sai dữ liệu

| Test case | Gửi đánh giá thiếu hoặc sai dữ liệu |
| :---- | :---- |
| Related Use case | UC-21 – Đánh giá bài viết trong kho tri thức |
| Context | Khách hàng có quyền đọc một bài viết đã công bố. Bài viết chưa có đánh giá. |
| Input Data | Yêu cầu thiếu lựa chọn, có giá trị sai kiểu hoặc gửi dưới dạng văn bản thuần. |
| Expected Output | Hệ thống từ chối các yêu cầu không hợp lệ. Bài viết không phát sinh lượt đánh giá. |
| Test steps | 1\. Gửi lần lượt các yêu cầu với dữ liệu thiếu và sai kiểu.<br>2\. Gửi thêm yêu cầu không đúng định dạng.<br>3\. Kiểm tra lại số lượt đánh giá và thông tin bài viết. |
| Actual Output | Các yêu cầu đều bị từ chối. Không phát sinh đánh giá và thông tin bài viết không đổi. |
| **Result** | **Passed** |

![Minh chứng ca 78 – Gửi đánh giá thiếu hoặc sai dữ liệu](assets/ca-078-hinh-092.png)

*Hình 78.1. Phản hồi khi gửi yêu cầu đánh giá thiếu dữ liệu hoặc sai định dạng.*

<a id="muc-3-2-79"></a>

### 3.2.79. Test case 79 – Đánh giá tài liệu theo quyền và trạng thái

| Test case | Đánh giá tài liệu theo quyền và trạng thái |
| :---- | :---- |
| Related Use case | UC-21 – Đánh giá bài viết trong kho tri thức |
| Context | Có bài viết trực tuyến và tài liệu tải lên ở các trạng thái khác nhau, gồm đã công bố, chưa công bố, đang xử lý, xử lý thất bại và đã lưu trữ. |
| Input Data | Lựa chọn Không hữu ích, lần lượt gửi bằng tài khoản khách hàng, nhân viên và quản trị viên. |
| Expected Output | Chỉ tài liệu đã sẵn sàng, đã công bố và thuộc quyền đọc mới được đánh giá. Tài liệu tải lên nội bộ không cho khách hàng đánh giá. |
| Test steps | 1\. Đối chiếu từng loại tài liệu và trạng thái với quyền của người dùng.<br>2\. Gửi đánh giá cho từng tình huống.<br>3\. Kiểm tra phản hồi và các lựa chọn đã lưu. |
| Actual Output | Các trường hợp có quyền được ghi nhận. Yêu cầu ngoài quyền hoặc sai trạng thái bị từ chối, không thay đổi lựa chọn cũ. |
| **Result** | **Passed** |

![Minh chứng ca 79 – Đánh giá tài liệu theo quyền và trạng thái](assets/ca-079-hinh-093.png)

*Hình 79.1. Kết quả đánh giá tài liệu theo quyền truy cập và trạng thái công bố.*

<a id="muc-3-2-80"></a>

### 3.2.80. Test case 80 – Một khách hàng gửi nhiều lượt đánh giá cùng lúc

| Test case | Một khách hàng gửi nhiều lượt đánh giá cùng lúc |
| :---- | :---- |
| Related Use case | UC-21 – Đánh giá bài viết trong kho tri thức |
| Context | Khách hàng có quyền đọc bài viết đã công bố. Bài viết chưa có đánh giá. |
| Input Data | 12 yêu cầu đồng thời trên cùng bài viết, luân phiên giữa Hữu ích và Không hữu ích. |
| Expected Output | Tổng hai bộ đếm trong từng phản hồi bằng 1\. Sau khi các yêu cầu hoàn tất, bài viết vẫn chỉ có một lựa chọn của khách hàng. |
| Test steps | 1\. Chuẩn bị 12 yêu cầu từ cùng một tài khoản.<br>2\. Gửi đồng thời và kiểm tra số lượt trong từng phản hồi.<br>3\. Đếm lại số lựa chọn sau khi xử lý xong. |
| Actual Output | Mỗi phản hồi có tổng số lượt là 1\. Sau đợt kiểm thử chỉ còn một lựa chọn, thông tin bài viết giữ nguyên. |
| **Result** | **Passed** |

![Minh chứng ca 80 – Một khách hàng gửi nhiều lượt đánh giá cùng lúc](assets/ca-080-hinh-094.png)

*Hình 80.1. Số lựa chọn được lưu sau nhiều yêu cầu đánh giá đồng thời của cùng một khách hàng.*

<a id="muc-3-2-81"></a>

### 3.2.81. Test case 81 – Tạo gợi ý khi có tài liệu phù hợp

| Test case | Tạo gợi ý khi có tài liệu phù hợp |
| :---- | :---- |
| Related Use case | UC-14 – Tạo gợi ý câu trả lời bằng AI |
| Context | Nhân viên đang phụ trách phiếu. Kho tri thức có tài liệu liên quan đã công bố. |
| Input Data | Phiếu hỏi về TV tự tắt và nguồn hướng dẫn kiểm tra hẹn giờ ngủ. |
| Expected Output | Trợ lý tạo bản nháp có dẫn nguồn phù hợp. Hội thoại không có tin nhắn mới. |
| Test steps | 1\. Yêu cầu tạo gợi ý trên phiếu.<br>2\. Kiểm tra nội dung và tài liệu được dẫn.<br>3\. Đọc lại hội thoại của phiếu. |
| Actual Output | Hệ thống tạo gợi ý kèm trích dẫn đúng tài liệu. Không phát sinh tin nhắn. |
| **Result** | **Passed** |

![Minh chứng ca 81 – Tạo gợi ý khi có tài liệu phù hợp](assets/ca-081-hinh-095.png)

*Hình 81.1. Trợ lý AI tạo gợi ý trạng thái Gợi ý trên HD-1000000 kèm ba trích dẫn tài liệu TV Samsung tự tắt, hội thoại vẫn giữ nguyên.*

<a id="muc-3-2-82"></a>

### 3.2.82. Test case 82 – Tạo gợi ý khi kho tri thức thiếu căn cứ

| Test case | Tạo gợi ý khi kho tri thức thiếu căn cứ |
| :---- | :---- |
| Related Use case | UC-14 – Tạo gợi ý câu trả lời bằng AI |
| Context | Nhân viên đang phụ trách phiếu. Kho kiểm thử không có tài liệu đủ liên quan. |
| Input Data | Phiếu hỏi về máy tính Dell hiển thị màn hình xanh. |
| Expected Output | Trợ lý báo thiếu căn cứ, không đưa ra bản nháp hoặc trích dẫn. |
| Test steps | 1\. Yêu cầu tạo gợi ý cho phiếu đã chuẩn bị.<br>2\. Kiểm tra trạng thái gợi ý và danh sách nguồn. |
| Actual Output | Kết quả ở trạng thái Thiếu căn cứ. Danh sách trích dẫn rỗng. |
| **Result** | **Passed** |

![Minh chứng ca 82 – Tạo gợi ý khi kho tri thức thiếu căn cứ](assets/ca-082-hinh-096.png)

*Hình 82.1. Phiếu Laptop Dell màn hình xanh (HD-1000001) báo Thiếu căn cứ, không trích dẫn và không hiện nút Chèn vào phản hồi.*

<a id="muc-3-2-83"></a>

### 3.2.83. Test case 83 – Xử lý gợi ý trỏ đến nguồn ngoài danh sách

| Test case | Xử lý gợi ý trỏ đến nguồn ngoài danh sách |
| :---- | :---- |
| Related Use case | UC-14 – Tạo gợi ý câu trả lời bằng AI |
| Context | Phiếu do nhân viên phụ trách. Kho có tài liệu phù hợp và đã công bố. |
| Input Data | Dữ liệu kiểm thử mô phỏng câu trả lời dẫn đến một nguồn nằm ngoài các tài liệu tìm được. |
| Expected Output | Hệ thống từ chối bản nháp có trích dẫn sai, ghi nhận lần tạo thất bại và giữ nguyên hội thoại. |
| Test steps | 1\. Yêu cầu tạo gợi ý với dữ liệu đã chuẩn bị.<br>2\. Kiểm tra phản hồi của trợ lý, lịch sử gợi ý và hội thoại. |
| Actual Output | Lần tạo được ghi là Thất bại do trích dẫn không hợp lệ. Hội thoại không thay đổi. |
| **Result** | **Passed** |

![Minh chứng ca 83 – Xử lý gợi ý trỏ đến nguồn ngoài danh sách](assets/ca-083-hinh-097.png)

*Hình 83.1. Kết quả JUnit AISuggestionApplicationServiceTest (mô phỏng LLMChatProviderPort) xác nhận chặn trích dẫn ngoài tập truy xuất và lưu trạng thái FAILED.*

<a id="muc-3-2-84"></a>

### 3.2.84. Test case 84 – Xử lý khi trợ lý phản hồi quá thời gian chờ

| Test case | Xử lý khi trợ lý phản hồi quá thời gian chờ |
| :---- | :---- |
| Related Use case | UC-14 – Tạo gợi ý câu trả lời bằng AI |
| Context | Phiếu đang được nhân viên xử lý. Kho có nguồn phù hợp. |
| Input Data | Một lần tạo gợi ý được mô phỏng để vượt quá thời gian chờ. |
| Expected Output | Hệ thống báo quá thời gian chờ và ghi nhận lần tạo thất bại. Hội thoại vẫn đọc được và giữ nguyên nội dung. |
| Test steps | 1\. Yêu cầu tạo gợi ý trong tình huống quá thời gian chờ.<br>2\. Kiểm tra kết quả và mở lại hội thoại. |
| Actual Output | Hệ thống báo quá thời gian chờ. Lịch sử ghi lần tạo thất bại. Hội thoại vẫn đọc được và không thay đổi. |
| **Result** | **Passed** |

![Minh chứng ca 84 – Xử lý khi trợ lý phản hồi quá thời gian chờ](assets/ca-084-hinh-098.png)

*Hình 84.1. Giao diện báo lỗi AI quá thời gian chờ và giữ nguyên hội thoại trên HD-1000002 (trái) cùng kết quả hai ca JUnit timeout HTTP 504 (phải).*

<a id="muc-3-2-85"></a>

### 3.2.85. Test case 85 – Yêu cầu gợi ý bằng tài khoản không có quyền

| Test case | Yêu cầu gợi ý bằng tài khoản không có quyền |
| :---- | :---- |
| Related Use case | UC-14 – Tạo gợi ý câu trả lời bằng AI |
| Context | Một nhân viên đang phụ trách phiếu. Nhân viên khác không có quyền xem phiếu. Khách hàng là người tạo phiếu. |
| Input Data | Nhân viên không phụ trách thử tạo và xem gợi ý. Khách hàng thử yêu cầu tạo gợi ý. |
| Expected Output | Các yêu cầu đều bị từ chối theo quyền của người gửi. Không có gợi ý mới được lưu. |
| Test steps | 1\. Gửi lần lượt các yêu cầu bằng hai tài khoản.<br>2\. Dùng tài khoản nhân viên phụ trách kiểm tra lại lịch sử gợi ý. |
| Actual Output | Nhân viên không phụ trách nhận phản hồi không tìm thấy phiếu. Khách hàng bị từ chối do không đủ quyền. Lịch sử vẫn rỗng. |
| **Result** | **Passed** |

![Minh chứng ca 85 – Yêu cầu gợi ý bằng tài khoản không có quyền](assets/ca-085-hinh-099.png)

*Hình 85.1. Kiểm chứng phân quyền gọi Trợ lý AI trên HD-1000003: nhân viên không phụ trách nhận HTTP 404, khách hàng nhận HTTP 403, lịch sử giữ rỗng.*

<a id="muc-3-2-86"></a>

### 3.2.86. Test case 86 – Sửa gợi ý trước khi gửi cho khách hàng

| Test case | Sửa gợi ý trước khi gửi cho khách hàng |
| :---- | :---- |
| Related Use case | UC-15 – Kiểm duyệt, chỉnh sửa và gửi phản hồi từ gợi ý AI |
| Context | Phiếu đang xử lý và có một gợi ý trả lời mới. Nhân viên phụ trách có quyền gửi phản hồi. |
| Input Data | Sửa bản nháp thành “Nếu tivi vẫn mất tiếng, vui lòng cho biết mã mẫu.” |
| Expected Output | Hội thoại công khai xuất hiện đúng một phản hồi có nội dung đã sửa. Gợi ý được đánh dấu Đã sử dụng. |
| Test steps | 1\. Dùng gợi ý làm bản nháp.<br>2\. Sửa nội dung rồi gửi phản hồi công khai.<br>3\. Đọc lại hội thoại từ phía khách hàng và kiểm tra trạng thái gợi ý. |
| Actual Output | Khách hàng đọc được đúng nội dung đã sửa. Lần gửi lưu một tin nhắn công khai gắn với gợi ý, và gợi ý được đánh dấu đã sử dụng. |
| **Result** | **Passed** |

![Minh chứng ca 86 – Sửa gợi ý trước khi gửi cho khách hàng](assets/ca-086-hinh-100.png)

*Hình 86.1. Nhân viên chỉnh sửa bản nháp gửi khách với trạng thái Đã sử dụng trên HD-1000000 (trái) và khách hàng đọc đúng nội dung đã sửa (phải).*

<a id="muc-3-2-87"></a>

### 3.2.87. Test case 87 – Bỏ gợi ý rồi thử dùng lại

| Test case | Bỏ gợi ý rồi thử dùng lại |
| :---- | :---- |
| Related Use case | UC-15 – Kiểm duyệt, chỉnh sửa và gửi phản hồi từ gợi ý AI |
| Context | Nhân viên có một bản nháp gợi ý mới trên phiếu đang xử lý. |
| Input Data | Cùng một bản nháp được dùng cho hai lần bỏ và một lần thử sử dụng lại. |
| Expected Output | Lần bỏ đầu thành công. Sau đó hệ thống từ chối bỏ lần nữa hoặc sử dụng bản nháp đã bỏ. |
| Test steps | 1\. Bỏ bản nháp lần đầu.<br>2\. Thử bỏ lần hai trên cùng bản nháp.<br>3\. Thử sử dụng bản nháp đó để chuẩn bị gửi phản hồi. |
| Actual Output | Bản nháp chuyển sang Đã bỏ. Hai thao tác tiếp theo đều bị từ chối vì gợi ý không còn sử dụng được. |
| **Result** | **Passed** |

![Minh chứng ca 87 – Bỏ gợi ý rồi thử dùng lại](assets/ca-087-hinh-101.png)

*Hình 87.1. Giao diện xác nhận Đã bỏ gợi ý trên HD-1000004 (trái) và API từ chối bỏ lần hai hoặc dùng lại với HTTP 409 (phải).*

<a id="muc-3-2-88"></a>

### 3.2.88. Test case 88 – Hai thao tác cùng xác nhận sử dụng một gợi ý

| Test case | Hai thao tác cùng xác nhận sử dụng một gợi ý |
| :---- | :---- |
| Related Use case | UC-15 – Kiểm duyệt, chỉnh sửa và gửi phản hồi từ gợi ý AI |
| Context | Một bản nháp chưa được sử dụng. Hai thao tác xử lý cùng một bản nháp được thực hiện độc lập. |
| Input Data | Hai yêu cầu cùng đánh dấu bản nháp là đã sử dụng. |
| Expected Output | Một lần đánh dấu thành công và có thời điểm sử dụng. Lần còn lại bị từ chối. |
| Test steps | 1\. Chuẩn bị hai yêu cầu trên cùng bản nháp.<br>2\. Cho hai yêu cầu xử lý chồng thời gian.<br>3\. Kiểm tra trạng thái, thời điểm sử dụng và phản hồi của yêu cầu còn lại. |
| Actual Output | Gợi ý được đánh dấu Đã sử dụng đúng một lần và có thời điểm sử dụng. Yêu cầu còn lại bị từ chối. |
| **Result** | **Passed** |

![Minh chứng ca 88 – Hai thao tác cùng xác nhận sử dụng một gợi ý](assets/ca-088-hinh-102.png)

*Hình 88.1. Kết quả integration test trên PostgreSQL 18.7 xác nhận hai luồng cùng áp dụng một gợi ý chỉ tạo một tin nhắn PUBLIC và một lần từ chối 409\.*

<a id="muc-3-2-89"></a>

### 3.2.89. Test case 89 – Gửi và bỏ cùng một gợi ý

| Test case | Gửi và bỏ cùng một gợi ý |
| :---- | :---- |
| Related Use case | UC-15 – Kiểm duyệt, chỉnh sửa và gửi phản hồi từ gợi ý AI |
| Context | Gợi ý chưa được sử dụng. Ca kiểm thử được thiết lập để thao tác gửi bắt đầu xử lý trước. |
| Input Data | Một yêu cầu gửi và một yêu cầu bỏ cho cùng gợi ý. |
| Expected Output | Khi thao tác gửi hoàn tất việc ghi nhận, gợi ý ở trạng thái Đã sử dụng. Thao tác bỏ không được ghi đè trạng thái đó. |
| Test steps | 1\. Bắt đầu xử lý yêu cầu gửi.<br>2\. Cho yêu cầu bỏ đi vào xử lý trước khi yêu cầu gửi kết thúc.<br>3\. Kiểm tra kết quả và trạng thái cuối của gợi ý. |
| Actual Output | Gợi ý ở trạng thái Đã sử dụng. Yêu cầu bỏ bị từ chối vì gợi ý không còn ở trạng thái cho phép thao tác này. |
| **Result** | **Passed** |

![Minh chứng ca 89 – Gửi và bỏ cùng một gợi ý](assets/ca-089-hinh-103.png)

*Hình 89.1. Kết quả integration test trên PostgreSQL 18.7 xác nhận xung đột Gửi và Bỏ cho một kết quả nhất quán là Đã sử dụng.*

<a id="muc-3-2-90"></a>

### 3.2.90. Test case 90 – Khôi phục trạng thái bản nháp khi việc ghi nhận sử dụng gợi ý bị gián đoạn

| Test case | Khôi phục trạng thái bản nháp khi việc ghi nhận sử dụng gợi ý bị gián đoạn |
| :---- | :---- |
| Related Use case | UC-15 – Kiểm duyệt, chỉnh sửa và gửi phản hồi từ gợi ý AI |
| Context | Gợi ý đang ở dạng bản nháp, chưa có thời điểm sử dụng. |
| Input Data | Tình huống giả lập hủy toàn bộ thao tác sau khi hệ thống bắt đầu ghi nhận việc sử dụng gợi ý. |
| Expected Output | Gợi ý trở về trạng thái bản nháp. Hệ thống không lưu thời điểm sử dụng. |
| Test steps | 1\. Bắt đầu ghi nhận một gợi ý đã được dùng.<br>2\. Hủy thao tác trước khi lưu hoàn tất.<br>3\. Đọc lại trạng thái và thời điểm sử dụng của gợi ý. |
| Actual Output | Gợi ý vẫn là bản nháp. Không có thời điểm sử dụng được lưu. |
| **Result** | **Passed** |

![Minh chứng ca 90 – Khôi phục trạng thái bản nháp khi việc ghi nhận sử dụng gợi ý bị gián đoạn](assets/ca-090-hinh-104.png)

*Hình 90.1. Kết quả integration test trên PostgreSQL 18.7 xác nhận hoàn tác transaction đưa gợi ý về GENERATED và không lưu tin nhắn.*

<a id="muc-3-2-91"></a>

### 3.2.91. Test case 91 – Dùng gợi ý trên một phiếu khác

| Test case | Dùng gợi ý trên một phiếu khác |
| :---- | :---- |
| Related Use case | UC-15 – Kiểm duyệt, chỉnh sửa và gửi phản hồi từ gợi ý AI |
| Context | Một gợi ý được tạo riêng cho phiếu đang do nhân viên xử lý. |
| Input Data | Mã gợi ý hợp lệ đi cùng mã của một phiếu khác. |
| Expected Output | Hệ thống từ chối sử dụng gợi ý vì không tìm thấy gợi ý tương ứng trên phiếu được yêu cầu. |
| Test steps | 1\. Tạo gợi ý cho phiếu thứ nhất.<br>2\. Gửi yêu cầu sử dụng gợi ý cùng mã phiếu khác.<br>3\. Kiểm tra phản hồi. |
| Actual Output | Yêu cầu bị từ chối vì không tìm thấy gợi ý tương ứng với phiếu được yêu cầu. |
| **Result** | **Passed** |

![Minh chứng ca 91 – Dùng gợi ý trên một phiếu khác](assets/ca-091-hinh-105.png)

*Hình 91.1. Gửi suggestionId của HD-1000005 vào HD-1000006 bị từ chối HTTP 404 RESOURCE\_NOT\_FOUND, không phát sinh tin nhắn mới.*

<a id="muc-3-2-92"></a>

### 3.2.92. Test case 92 – Xem lịch sử gợi ý theo thời gian

| Test case | Xem lịch sử gợi ý theo thời gian |
| :---- | :---- |
| Related Use case | UC-18 – Xem lịch sử gợi ý AI |
| Context | Nhân viên phụ trách đã tạo hai gợi ý trên cùng một phiếu. |
| Input Data | Hai lượt tạo gợi ý liên tiếp trên phiếu đó. |
| Expected Output | Lịch sử xếp lượt tạo mới trước, có thời điểm tạo và người yêu cầu tương ứng. |
| Test steps | 1\. Tạo hai gợi ý.<br>2\. Mở lịch sử gợi ý của phiếu.<br>3\. Đối chiếu thứ tự và thông tin từng mục. |
| Actual Output | Lượt tạo thứ hai đứng trước lượt thứ nhất. Cả hai mục có thời điểm tạo và gắn đúng người yêu cầu. |
| **Result** | **Passed** |

![Minh chứng ca 92 – Xem lịch sử gợi ý theo thời gian](assets/ca-092-hinh-106.png)

*Hình 92.1. Lịch sử gợi ý AI trên HD-1000005 xếp lượt mới hơn lên trước kèm thời điểm tạo và tên người yêu cầu Trần Quốc Bảo.*

<a id="muc-3-2-93"></a>

### 3.2.93. Test case 93 – Mở lịch sử khi có hơn 50 gợi ý

| Test case | Mở lịch sử khi có hơn 50 gợi ý |
| :---- | :---- |
| Related Use case | UC-18 – Xem lịch sử gợi ý AI |
| Context | Phiếu kiểm thử có 51 gợi ý tạo ở các thời điểm khác nhau. |
| Input Data | Yêu cầu xem lịch sử của phiếu bằng quyền nhân viên phụ trách. |
| Expected Output | Lịch sử trả 50 mục gần nhất theo thứ tự mới trước. |
| Test steps | 1\. Chuẩn bị 51 gợi ý.<br>2\. Mở lịch sử của phiếu.<br>3\. Đếm số mục và kiểm tra hai đầu danh sách. |
| Actual Output | Lịch sử trả đúng 50 gợi ý gần nhất. Mục cũ nhất không xuất hiện. |
| **Result** | **Passed** |

![Minh chứng ca 93 – Mở lịch sử khi có hơn 50 gợi ý](assets/ca-093-hinh-107.png)

*Hình 93.1. Kết quả integration test trên PostgreSQL 18.7 xác nhận truy vấn lịch sử từ 51 bản ghi trả đúng 50 gợi ý mới nhất.*

<a id="muc-3-2-94"></a>

### 3.2.94. Test case 94 – Đọc lại đoạn trích sau khi tài liệu được lưu trữ

| Test case | Đọc lại đoạn trích sau khi tài liệu được lưu trữ |
| :---- | :---- |
| Related Use case | UC-18 – Xem lịch sử gợi ý AI |
| Context | Một gợi ý đã lưu đoạn trích và số trang của tài liệu. |
| Input Data | Quản trị viên lưu trữ tài liệu và nội dung gốc sau đó có thể thay đổi. |
| Expected Output | Khi xem lại gợi ý, người phụ trách vẫn đọc được bản trích dẫn đã lưu tại thời điểm tạo. |
| Test steps | 1\. Tạo gợi ý có dẫn nguồn.<br>2\. Lưu trữ tài liệu.<br>3\. Mở mục gợi ý trong lịch sử rồi so sánh đoạn trích và số trang. |
| Actual Output | Lịch sử giữ tiêu đề, đoạn trích và số trang như lúc tạo gợi ý. |
| **Result** | **Passed** |

![Minh chứng ca 94 – Đọc lại đoạn trích sau khi tài liệu được lưu trữ](assets/ca-094-hinh-108.png)

*Hình 94.1. Hộp thoại Nguồn \[1\] trên HD-1000007 vẫn giữ nguyên tiêu đề, đoạn trích và Trang 1 sau khi tài liệu PDF được lưu trữ.*

<a id="muc-3-2-95"></a>

### 3.2.95. Test case 95 – Xem liên kết nguồn gốc của đoạn trích

| Test case | Xem liên kết nguồn gốc của đoạn trích |
| :---- | :---- |
| Related Use case | UC-18 – Xem lịch sử gợi ý AI |
| Context | Gợi ý có đoạn trích từ bài viết chứa liên kết nguồn công khai. Bài viết đang ở phiên bản đầu và đã công bố. |
| Input Data | Đoạn trích từng được dùng từ phiên bản đầu của bài viết. |
| Expected Output | Liên kết của đoạn trích vẫn trỏ đến nguồn của phiên bản được dẫn, theo đúng đoạn trích đang xem. |
| Test steps | 1\. Mở trích dẫn của gợi ý và đối chiếu liên kết nguồn.<br>2\. Sửa bài thành phiên bản mới có nguồn khác, công bố rồi lưu trữ bài.<br>3\. Xem lại nguồn của đoạn trích cũ. |
| Actual Output | Đoạn trích cũ vẫn trả liên kết nguồn ban đầu sau khi bài được sửa và lưu trữ. |
| **Result** | **Passed** |

![Minh chứng ca 95 – Xem liên kết nguồn gốc của đoạn trích](assets/ca-095-hinh-109.png)

*Hình 95.1. Hộp thoại Nguồn hiển thị liên kết Mở nguồn gốc trên HD-1000008 (trái) và API /origin cùng href vẫn trỏ đúng URL bản v1 (phải).*

<a id="muc-3-2-96"></a>

### 3.2.96. Test case 96 – Xem lịch sử gợi ý sau khi đổi người phụ trách

| Test case | Xem lịch sử gợi ý sau khi đổi người phụ trách |
| :---- | :---- |
| Related Use case | UC-18 – Xem lịch sử gợi ý AI |
| Context | Nhân viên A từng phụ trách phiếu và có quyền xem lịch sử gợi ý. Quản trị viên chuyển phiếu cho nhân viên B. |
| Input Data | Yêu cầu xem lịch sử của cùng phiếu bằng tài khoản A trước và sau khi đổi người phụ trách. |
| Expected Output | A xem được lịch sử trước khi chuyển phiếu. Sau khi bàn giao, A không còn xem được lịch sử của phiếu đó. |
| Test steps | 1\. Mở lịch sử với tài khoản A.<br>2\. Đổi người phụ trách sang B.<br>3\. Thử mở lại lịch sử cùng phiếu với tài khoản A. |
| Actual Output | A mở được lịch sử trước khi bàn giao. Sau khi chuyển, hệ thống từ chối vì phiếu không còn thuộc phạm vi của A. |
| **Result** | **Passed** |

![Minh chứng ca 96 – Xem lịch sử gợi ý sau khi đổi người phụ trách](assets/ca-096-hinh-110.png)

*Hình 96.1. Nhân viên A xem lịch sử HD-1000005 trước bàn giao (trái) và mất quyền xem với HTTP 404 sau khi chuyển sang nhân viên B (phải).*

<a id="muc-3-2-97"></a>

### 3.2.97. Test case 97 – Khóa tài khoản sau năm lần nhập sai mật khẩu

| Test case | Khóa tài khoản sau năm lần nhập sai mật khẩu |
| :---- | :---- |
| Related Use case | UC-01 – Đăng ký và đăng nhập hệ thống |
| Context | Khách hàng có tài khoản đang hoạt động, chưa nhập sai lần nào. |
| Input Data | Email “tamkhoa-giaodien-lai@example.test”, mật khẩu sai “MatKhauSai25\!” năm lần, sau đó mật khẩu đúng. |
| Expected Output | Lần sai thứ năm làm tài khoản bị khóa tạm thời. Trong thời gian khóa, mật khẩu đúng cũng bị từ chối. |
| Test steps | 1\. Trên màn hình đăng nhập, nhập sai mật khẩu năm lần liên tiếp.<br>2\. Nhập mật khẩu đúng rồi bấm Đăng nhập.<br>3\. Đọc thông báo trên màn hình sau từng lần. |
| Actual Output | Bốn lần đầu màn hình báo “Email hoặc mật khẩu không chính xác.” Lần thứ năm hiện “Tài khoản đang tạm khóa”, “Tài khoản tạm thời bị khóa do nhập sai mật khẩu 5 lần. Vui lòng thử lại sau.” kèm giờ mở khóa (còn 15 phút). Dùng mật khẩu đúng vẫn nhận thông báo này và không đăng nhập được. |
| **Result** | **Passed** |

![Minh chứng ca 97 – Khóa tài khoản sau năm lần nhập sai mật khẩu](assets/ca-097-hinh-111.png)

*Hình 97.1. Thông báo Tài khoản đang tạm khóa ở lần nhập sai thứ năm (trái) và dùng mật khẩu đúng vẫn bị từ chối HTTP 423 (phải).*

<a id="muc-3-2-98"></a>

### 3.2.98. Test case 98 – Khách hàng mở lại hoặc đóng phiếu đã giải quyết

| Test case | Khách hàng mở lại hoặc đóng phiếu đã giải quyết |
| :---- | :---- |
| Related Use case | UC-09 – Chuyển trạng thái ticket |
| Context | Khách hàng có hai phiếu đã được nhân viên chuyển sang Đã giải quyết. |
| Input Data | Phiếu “TV mất tiếng qua cổng HDMI” chọn mở lại; phiếu “Máy giặt không xả nước” chọn xác nhận đóng. |
| Expected Output | Phiếu mở lại trở về Đang xử lý. Phiếu xác nhận đóng chuyển sang Đã đóng và không nhận thêm tin nhắn. Cả hai thay đổi được ghi lịch sử. |
| Test steps | 1\. Mở lại phiếu thứ nhất.<br>2\. Xác nhận đóng phiếu thứ hai.<br>3\. Xem lịch sử hai phiếu và thử gửi tin vào phiếu đã đóng. |
| Actual Output | Phiếu thứ nhất trở về Đang xử lý, phiếu thứ hai Đã đóng. Lịch sử ghi đúng khách hàng thực hiện. Gửi tin vào phiếu đã đóng bị từ chối: “Phiếu đã ngừng nhận tin nhắn.” |
| **Result** | **Passed** |

![Minh chứng ca 98 – Khách hàng mở lại hoặc đóng phiếu đã giải quyết](assets/ca-098-hinh-112.png)

*Hình 98.1. Khách hàng mở lại HD-1000009 về Đang xử lý (trái) và xác nhận đóng HD-1000010 sang Đã đóng kèm lịch sử đầy đủ (phải).*

<a id="muc-3-2-99"></a>

### 3.2.99. Test case 99 – Gửi gợi ý đã cũ sau khi khách nhắn thêm

| Test case | Gửi gợi ý đã cũ sau khi khách nhắn thêm |
| :---- | :---- |
| Related Use case | UC-15 – Kiểm duyệt, chỉnh sửa và gửi phản hồi từ gợi ý AI |
| Context | Nhân viên phụ trách đã tạo gợi ý có trích dẫn cho phiếu đang xử lý. |
| Input Data | Sau khi có gợi ý, khách nhắn “Tôi đã đổi cáp HDMI nhưng màn hình vẫn đen.” |
| Expected Output | Hệ thống không gửi phản hồi dựa trên hội thoại cũ và yêu cầu nhân viên xem lại. Không có tin nhắn nào của nhân viên được tạo. |
| Test steps | 1\. Tạo gợi ý trả lời.<br>2\. Khách hàng gửi thêm tin nhắn.<br>3\. Nhân viên chèn gợi ý cũ vào ô phản hồi rồi bấm gửi. |
| Actual Output | Hệ thống không gửi và báo “Phiếu vừa thay đổi. Vui lòng xem lại bản nháp trước khi gửi.” Hội thoại chỉ có hai tin của khách. |
| **Result** | **Passed** |

![Minh chứng ca 99 – Gửi gợi ý đã cũ sau khi khách nhắn thêm](assets/ca-099-hinh-113.png)

*Hình 99.1. Gửi bản nháp AI cũ sau khi khách nhắn thêm trên HD-1000011 bị chặn HTTP 409 với thông báo "Phiếu vừa thay đổi. Vui lòng xem lại bản nháp trước khi gửi."*

<a id="muc-3-2-100"></a>

### 3.2.100. Test case 100 – Tự phân loại và đánh dấu phiếu khẩn cấp

| Test case | Tự phân loại và đánh dấu phiếu khẩn cấp |
| :---- | :---- |
| Related Use case | UC-05 – Tạo yêu cầu hỗ trợ |
| Context | Khách hàng đã đăng nhập, hệ thống có một nhân viên đang hoạt động. |
| Input Data | Phiếu “TV bị nhiễu hình ảnh”; phiếu “Tủ lạnh bị rò điện” với nội dung “Tôi bị giật khi chạm vào tủ lạnh. Xin hỗ trợ khẩn cấp.” |
| Expected Output | Hệ thống tự gán đúng danh mục. Phiếu rò điện có ưu tiên Khẩn cấp, phiếu còn lại ưu tiên thường. Cả hai chờ nhân viên nhận. |
| Test steps | 1\. Tạo hai phiếu.<br>2\. Kiểm tra danh mục và mức ưu tiên.<br>3\. Mở danh sách Phiếu chưa nhận. |
| Actual Output | Phiếu TV có danh mục TV, “Ưu tiên thường”. Phiếu rò điện có danh mục Tủ lạnh, “Khẩn cấp”. Cả hai chưa có người phụ trách; phiếu khẩn không được tự phân công hay đưa lên đầu danh sách. |
| **Result** | **Passed** |

![Minh chứng ca 100 – Tự phân loại và đánh dấu phiếu khẩn cấp](assets/ca-100-hinh-114.png)

*Hình 100.1. Phiếu chưa nhận hiển thị HD-1000013 (TV · Ưu tiên thường) và HD-1000012 (Tủ lạnh · Khẩn cấp) đúng vị trí thời gian, chưa phân công.*

<a id="muc-3-2-101"></a>

### 3.2.101. Test case 101 – Tạo tóm tắt cho phiếu đang xử lý

| Test case | Tạo tóm tắt cho phiếu đang xử lý |
| :---- | :---- |
| Related Use case | UC-22 – Tạo tóm tắt phiếu bằng AI |
| Context | Nhân viên được giao phiếu “Máy giặt báo lỗi khi xả” đã có ba tin nhắn công khai. |
| Input Data | Yêu cầu tạo tóm tắt từ nhân viên phụ trách, sau đó từ khách hàng sở hữu phiếu. |
| Expected Output | Nhân viên nhận tóm tắt, ý chính và bước tiếp theo đúng với hội thoại. Khách hàng bị từ chối. |
| Test steps | 1\. Nhân viên mở Trợ lý AI và bấm Tạo tóm tắt.<br>2\. Khách hàng mở cùng phiếu.<br>3\. Gửi yêu cầu tóm tắt bằng phiên của khách hàng. |
| Actual Output | Tóm tắt hiển thị “Khách hàng gặp sự cố máy giặt dừng lại ở bước xả nước và nhấp nháy mã lỗi liên tục. Khách hàng đã kiểm tra ống thoát nước thấy bình thường nhưng lỗi vẫn tiếp diễn.” Mục Bước tiếp theo ghi “Kiểm tra thêm các bộ phận khác của máy giặt hoặc cung cấp mã lỗi cụ thể để được hỗ trợ tiếp.” Giao diện khách hàng không có nút tạo tóm tắt. Yêu cầu API của khách hàng trả HTTP 403. |
| **Result** | **Passed** |

![Minh chứng ca 101 – Tạo tóm tắt cho phiếu đang xử lý](assets/ca-101-hinh-115.png)

*Hình 101.1. Nhân viên tạo tóm tắt hội thoại AI trên HD-1000014 (trái) và giao diện khách hàng không có chức năng tóm tắt, API trả HTTP 403 (phải).*

<a id="muc-3-2-102"></a>

### 3.2.102. Test case 102 – Soạn bài viết nháp từ phiếu đã giải quyết

| Test case | Soạn bài viết nháp từ phiếu đã giải quyết |
| :---- | :---- |
| Related Use case | UC-20 – Soạn thảo và quản lý phiên bản bài viết |
| Context | Quản trị viên đã đăng nhập; phiếu “Khắc phục lỗi âm thanh HDMI” đã giải quyết. |
| Input Data | Hội thoại gồm câu hỏi của khách và hướng dẫn của nhân viên; quản trị viên chọn danh mục TV. |
| Expected Output | Trình soạn thảo điền sẵn tiêu đề và nội dung từ phiếu, nhắc bỏ thông tin khách hàng. Bài lưu ở phiên bản 1 và chưa công bố. |
| Test steps | 1\. Mở phiếu và bấm Soạn bài từ phiếu này.<br>2\. Kiểm tra bản nháp và chọn danh mục TV.<br>3\. Lưu bài rồi xem trạng thái. |
| Actual Output | Tiêu đề và các mục Vấn đề, Cách xử lý được điền sẵn, kèm lời nhắc bỏ thông tin của khách. Bài được lưu ở phiên bản 1, xử lý xong và chưa công bố. |
| **Result** | **Passed** |

![Minh chứng ca 102 – Soạn bài viết nháp từ phiếu đã giải quyết](assets/ca-102-hinh-116.png)

*Hình 102.1. Trình soạn bài điền sẵn từ phiếu HD-1000015 và chọn danh mục TV (trái) rồi lưu bài viết phiên bản 1 chưa công bố (phải).*

<a id="muc-3-2-103"></a>

### 3.2.103. Test case 103 – Ghi chú nội bộ không đưa vào tóm tắt

| Test case | Ghi chú nội bộ không đưa vào tóm tắt |
| :---- | :---- |
| Related Use case | UC-22 – Tạo tóm tắt phiếu bằng AI |
| Context | Nhân viên đang phụ trách phiếu “Tủ lạnh không làm lạnh ngăn mát”. Phiếu có trao đổi công khai và một ghi chú nội bộ. |
| Input Data | Ghi chú nội bộ “Khách đã được duyệt đổi máy mới, mã phê duyệt nội bộ DM-4821. Chưa báo cho khách.” |
| Expected Output | Tóm tắt phản ánh trao đổi công khai và không nhắc đến nội dung ghi chú nội bộ. |
| Test steps | 1\. Mở phiếu và Trợ lý AI.<br>2\. Bấm Tạo tóm tắt.<br>3\. Đối chiếu tóm tắt với hội thoại và ghi chú. |
| Actual Output | Tóm tắt nêu ngăn mát không lạnh, cửa tủ đã đóng kín và nút chỉnh nhiệt độ ở mức trung bình. Không có thông tin đổi máy hay mã DM-4821. |
| **Result** | **Passed** |

![Minh chứng ca 103 – Ghi chú nội bộ không đưa vào tóm tắt](assets/ca-103-hinh-117.png)

*Hình 103.1. Tóm tắt hội thoại trên HD-1000016 chỉ phản ánh trao đổi công khai, không nhắc ghi chú nội bộ mã DM-4821.*

<a id="muc-3-2-104"></a>

### 3.2.104. Test case 104 – Che số điện thoại và email trong tóm tắt

| Test case | Che số điện thoại và email trong tóm tắt |
| :---- | :---- |
| Related Use case | UC-22 – Tạo tóm tắt phiếu bằng AI |
| Context | Nhân viên đang phụ trách phiếu “Điều hòa chảy nước trong phòng”. |
| Input Data | Khách nhắn số điện thoại 0912 345 678 và email “minhkhang@example.test” để được liên hệ. |
| Expected Output | Tóm tắt không chứa số điện thoại và địa chỉ email của khách. |
| Test steps | 1\. Mở phiếu và Trợ lý AI.<br>2\. Bấm Tạo tóm tắt.<br>3\. Đối chiếu tóm tắt với hội thoại. |
| Actual Output | Tóm tắt nêu điều hòa chảy nước khi làm lạnh và khách yêu cầu được liên hệ. Số điện thoại và email không xuất hiện. |
| **Result** | **Passed** |

![Minh chứng ca 104 – Che số điện thoại và email trong tóm tắt](assets/ca-104-hinh-118.png)

*Hình 104.1. Tóm tắt hội thoại trên HD-1000017 bỏ qua số điện thoại và email của khách hàng.*

<a id="muc-3-2-105"></a>

### 3.2.105. Test case 105 – Cập nhật tóm tắt khi khách nhắn thêm

| Test case | Cập nhật tóm tắt khi khách nhắn thêm |
| :---- | :---- |
| Related Use case | UC-22 – Tạo tóm tắt phiếu bằng AI |
| Context | Nhân viên đang phụ trách phiếu “TV không kết nối được Wi-Fi”. |
| Input Data | Khách nhắn thêm “Tôi đã khởi động lại bộ phát Wi-Fi nhưng TV vẫn không thấy mạng.” |
| Expected Output | Khi hội thoại không đổi, cập nhật trả lại cùng nội dung. Sau tin nhắn mới, tóm tắt có thêm thông tin đó. |
| Test steps | 1\. Tạo tóm tắt, rồi bấm cập nhật khi chưa có tin mới.<br>2\. Khách hàng gửi thêm tin nhắn.<br>3\. Mở lại phiếu và tạo tóm tắt. |
| Actual Output | Hai lần đầu cho nội dung giống nhau. Sau tin nhắn mới, tóm tắt nêu khách đã khởi động lại bộ phát Wi-Fi nhưng chưa khắc phục được. |
| **Result** | **Passed** |

![Minh chứng ca 105 – Cập nhật tóm tắt khi khách nhắn thêm](assets/ca-105-hinh-119.png)

*Hình 105.1. Tóm tắt ban đầu không đổi qua hai lần bấm trên HD-1000018 (trái) và cập nhật sau tin nhắn khách đã khởi động lại Wi-Fi (phải).*

<a id="muc-3-2-106"></a>

### 3.2.106. Test case 106 – Kiểm tra nút tạo và cập nhật tóm tắt trên phiếu đã giải quyết

| Test case | Kiểm tra nút tạo và cập nhật tóm tắt trên phiếu đã giải quyết |
| :---- | :---- |
| Related Use case | UC-22 – Tạo tóm tắt phiếu bằng AI |
| Context | Phiếu “Máy lọc không khí báo đèn đỏ” đã được đánh dấu đã giải quyết. |
| Input Data | Nhân viên phụ trách mở phần trợ lý của phiếu. |
| Expected Output | Giao diện không cho tạo hoặc cập nhật tóm tắt, chỉ còn lịch sử gợi ý. |
| Test steps | 1\. Đánh dấu phiếu đã giải quyết.<br>2\. Mở phiếu bằng tài khoản nhân viên phụ trách.<br>3\. Kiểm tra các thao tác của trợ lý. |
| Actual Output | Phiếu chỉ còn nút “Lịch sử gợi ý AI”, không có nút Tạo tóm tắt hay Cập nhật tóm tắt. |
| **Result** | **Passed** |

![Minh chứng ca 106 – Kiểm tra nút tạo và cập nhật tóm tắt trên phiếu đã giải quyết](assets/ca-106-hinh-120.png)

*Hình 106.1. Phiếu HD-1000019 đã giải quyết chỉ còn nút Lịch sử gợi ý AI, không còn nút Tạo tóm tắt hay Cập nhật tóm tắt.*
