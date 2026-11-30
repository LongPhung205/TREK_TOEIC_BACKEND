# Thiết kế: Chẩn đoán lỗi và lộ trình TOEIC thích ứng

## Ý định

Biến thẻ “Chẩn Đoán Lỗ Hổng Từ AI” trên kết quả thi thành báo cáo có số liệu kiểm chứng được và điểm bắt đầu cho lộ trình học cá nhân. Học viên chọn dùng đề vừa làm làm baseline, nhập số ngày muốn ôn; lộ trình ưu tiên Part và dạng câu sai, lấy câu luyện từ thư viện câu hỏi, có full test mỗi ngày thứ 7.

## Mục tiêu

- Hiển thị số câu đã làm, số câu sai và tỉ lệ sai theo từng Part, kèm các dạng câu sai có tên/nhãn rõ ràng.
- Không lấy nội dung lỗi hay số liệu mẫu cố định làm chẩn đoán. Số liệu xuất phát từ đáp án đã lưu của đề baseline và các buổi luyện sau đó.
- Lập lịch theo số ngày học viên nhập. Sáu ngày học dạng yếu; ngày thứ bảy làm full test. Lặp chu kỳ nếu lộ trình dài hơn bảy ngày.
- Mỗi buổi có bài kiểm tra riêng từ thư viện câu hỏi. Đạt ít nhất 70% thì đánh dấu dạng đó đã đạt và chuyển ưu tiên sang dạng yếu tiếp theo; chưa đạt thì giữ dạng đó cho buổi học kế tiếp.
- Dùng lần full test ngày thứ bảy để cập nhật lại điểm yếu và sắp xếp ưu tiên các ngày còn lại.
- Lưu tiến độ để học viên tiếp tục lộ trình và xem kết quả từng ngày.

## Ngoài phạm vi

- Không để AI tự tạo câu hỏi hoặc đáp án. Câu trong bài luyện và full test phải lấy từ thư viện câu hỏi đã có.
- Không thay đổi cách chấm điểm TOEIC của bài thi hiện tại.
- Không xem số câu bỏ trống là lỗi kiến thức; báo riêng số câu bỏ trống và chỉ dùng câu đã trả lời để tính tỉ lệ sai dạng.

## Cách tiếp cận đã chọn

1. **Luật cố định theo Part**: dễ triển khai nhưng không chỉ ra lỗi ở dạng câu cụ thể; không đáp ứng mục tiêu cá nhân hóa theo lỗi.
2. **AI tự phân loại và tạo cả lộ trình**: linh hoạt nhưng số liệu, nhãn lỗi và câu hỏi dễ thiếu ổn định; AI không nên tự chọn hoặc sinh đáp án.
3. **Kết hợp số liệu thật, taxonomy thư viện và AI hỗ trợ diễn giải — chọn**: backend tính tỉ lệ từ đáp án; nhóm câu dựa trên `partNumber`, `questionType`, `topicTag`; AI có thể viết mô tả/khuyến nghị dựa trên nhóm lỗi đã tính, nhưng không quyết định điểm số hoặc sinh câu. Nếu câu thiếu nhãn dạng, hiển thị nhóm “Chưa phân loại” theo Part và không giả định một dạng cụ thể.

## Luồng người dùng

1. Học viên hoàn tất bài thi và mở kết quả.
2. Thẻ chẩn đoán hiển thị các Part/dạng sai được xếp từ tỉ lệ sai cao xuống thấp. Mỗi dòng có số câu đã trả lời, số sai, tỉ lệ sai; câu bỏ trống được thống kê riêng.
3. Học viên chọn **“Dùng đề này làm điểm hiện tại của bạn”**.
4. Hệ thống mở bước nhập số ngày ôn luyện mục tiêu. Chỉ cho tiếp tục với số ngày hợp lệ; không ghi lộ trình trước khi học viên xác nhận tạo.
5. Hệ thống tạo lịch từ các dạng sai của đề baseline, xếp dạng sai nhiều ở Part yếu lên trước, đồng thời chọn câu luyện cùng Part và dạng từ ngân hàng câu hỏi.
6. Ngày 1–6 học một hoặc nhiều mục tiêu yếu theo thời lượng đã định; cuối mỗi buổi làm bài kiểm tra riêng 10 câu. Từ 7/10 câu đúng trở lên thì đánh dấu đạt và chuyển ưu tiên sang dạng yếu tiếp theo. Dưới ngưỡng thì lặp lại dạng đó với câu khác trong buổi học kế tiếp.
7. Ngày 7 làm full test từ thư viện đề đã xuất bản. Kết quả cập nhật baseline năng lực và thứ tự ưu tiên cho chu kỳ tiếp theo; giữ nguyên các mốc full test mỗi ngày thứ bảy của lộ trình.
8. Nếu thư viện không còn đủ câu chưa dùng cho một dạng, hệ thống báo số lượng thực có và dùng câu phù hợp còn lại; không thay thế bằng câu sai dạng khác mà không thông báo.

## Định nghĩa số liệu và tiến độ

- Tỉ lệ sai Part = số câu sai / số câu đã trả lời của Part. Câu bỏ trống hiển thị riêng, không nằm trong mẫu số.
- Tỉ lệ sai dạng = số câu sai có cùng Part + `questionType`/`topicTag` / số câu đã trả lời thuộc cùng nhóm.
- Nếu một câu có cả `questionType` và `topicTag`, taxonomy chuẩn hóa phải xác định một khóa dạng ổn định để tránh đếm trùng. Chưa có nhãn thì xếp vào nhóm chưa phân loại của Part.
- Bài kiểm tra cuối buổi gồm 10 câu cùng mục tiêu dạng; đạt từ 70% trở lên là điều kiện chuyển dạng. Nếu thư viện có dưới 10 câu phù hợp, hiển thị số câu thực tế và dùng ngưỡng 70% trên toàn bộ bài kiểm tra đó.
- Ngày thứ bảy luôn là full test, bất kể trạng thái đạt dạng; nếu ngày thứ bảy là ngày cuối, vẫn làm full test.
- Nếu mọi dạng đã đạt trước khi hết lộ trình, các buổi học còn lại chuyển sang ôn tập hỗn hợp, lấy câu theo tỉ trọng Part/dạng yếu mới nhất; không tạo mục tiêu lỗi giả.
- Một full test chưa hoàn tất không được ghi nhận như lần cập nhật baseline.

## Các phần cần thay đổi

- **Frontend kết quả thi** (`tt04-exam-result`): thay các mô tả AI cố định bằng thống kê thật; thêm thao tác dùng đề làm baseline, nhập số ngày và trạng thái gửi/tạo lộ trình.
- **Backend exam/analytics**: cung cấp phân tích câu trả lời từ attempt đã hoàn thành, có xác thực chủ sở hữu; nhóm theo Part và dạng, trả về count/rate/nhãn cùng nguồn dữ liệu.
- **Backend question bank / practice**: chọn câu cho từng mục tiêu từ câu đã xuất bản, đúng Part và taxonomy; tránh lặp câu baseline/buổi gần nhất nếu còn câu phù hợp. Tạo attempt luyện theo nhiều câu hỏi phù hợp thay vì yêu cầu tất cả câu thuộc một đề `testId` duy nhất.
- **Backend learning plan**: lưu kế hoạch, ngày/buổi, mục tiêu dạng, attempt kiểm tra, điểm đạt và trạng thái; cập nhật tuần tự sau khi nộp bài; sinh full-test session ở ngày thứ bảy.
- **AI**: chỉ hỗ trợ viết giải thích/khuyến nghị dựa trên nhóm và số liệu backend đã tính. Nội dung UI phải gắn số liệu với attempt/baseline để truy vết.

## Ràng buộc và bảo vệ dữ liệu

- Chỉ học viên sở hữu attempt được tạo baseline và đọc/sửa tiến độ kế hoạch đó.
- Chỉ dùng attempt đã hoàn tất làm baseline.
- Không đưa dữ liệu nhạy cảm ngoài câu hỏi/đáp án cần thiết sang dịch vụ AI.
- Không tuyên bố một lỗi cụ thể nếu dữ liệu nhãn không hỗ trợ; hiển thị “chưa phân loại” thay vì suy đoán.
- Không sửa hoặc xóa kết quả bài thi gốc khi cập nhật tiến độ học.

## Tiêu chí chấp nhận

- Các số liệu theo Part khớp với đáp án đã lưu và tính riêng câu bỏ trống.
- Các dạng lỗi chỉ xuất hiện khi có câu sai thuộc dạng đó; thiếu nhãn không tạo ra mô tả suy đoán.
- Học viên có thể tạo lộ trình bằng một attempt đã hoàn tất và số ngày hợp lệ.
- Câu luyện lấy từ thư viện đúng Part/dạng và bài nộp cập nhật được ngưỡng 70%.
- Chưa đạt thì tiếp tục dạng hiện tại; đạt thì chuyển dạng theo thứ tự ưu tiên.
- Mỗi ngày thứ bảy là một full test; kết quả full test cập nhật ưu tiên học.
- Người dùng khác không thể xem hoặc cập nhật lộ trình của học viên.

## Các quyết định mặc định cần xác nhận khi duyệt

- Bài kiểm tra riêng cuối mỗi buổi: tối đa 10 câu; nếu nguồn có ít hơn thì dùng số câu sẵn có và tính ngưỡng 70% trên số đó.
- Xếp ưu tiên theo tỉ lệ sai trước, rồi số câu sai, sau đó Part.
- Metadata thiếu thì không dùng AI đoán loại câu; nhóm vào “Chưa phân loại” để báo cáo Part vẫn hữu ích.
- Bỏ qua việc lặp lại ID câu trong baseline/buổi gần nhất khi thư viện còn câu thay thế.
- Chưa có đủ đề full test đã xuất bản thì buổi ngày thứ bảy báo thiếu đề và không giả lập một full test bằng câu luyện lẻ.
