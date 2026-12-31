# Mốc 5 · Rà soát tham số Java ngày 18/12/2026

Đã xử lý các khai báo viết tay từ 4 tham số trong mã ứng dụng và test. Ba hàm còn lại ghi đè `ResponseEntityExceptionHandler` của Spring. Đổi chữ ký sẽ làm mất cơ chế xử lý lỗi tương ứng.

## Những chỗ đã sửa

| Vị trí | Trước → sau | Quyết định |
|---|---|---|
| StockMovementService và lớp triển khai | 6 → 2 | `recordInboundMovements(receipt, lotsByProduct)` nhận cả phiếu và các lô đã khóa. Duyệt từng dòng ngay trong giao dịch hiện tại. |
| StockMovementMapper | 7 → 3 | `toInboundMovement(receipt, lot, quantity)` lấy kho và sản phẩm từ lô, người nhận và mã PO từ phiếu, loại giao dịch cố định là IN. Số lượng là phần nhập thêm. Test dùng tồn sau nhập 25 và giao dịch 5. |
| InboundReceiptService | 5 phụ thuộc → 3 | Tách `ReceiptPostingService` có 3 phụ thuộc. Kiểm tra trùng và giữ phiếu ở service ngoài. Bước khóa kho, cộng tồn và ghi biến động yêu cầu cùng giao dịch qua `MANDATORY`. |
| UserPrincipal | 4 → 1 | Constructor lấy thông tin đăng nhập và role từ UserEntity, không giữ tham chiếu entity. |
| GlobalExceptionHandler | Hai hàm 4 tham số → bỏ một, rút một xuống 3 | Dùng chung `ErrorResponse.of`. Chỉ các lỗi validation và JSON mới gắn danh sách chi tiết, lỗi nghiệp vụ vẫn giữ data. |
| SecurityErrorHandler | 4 → 2 | `write(response, errorResponse)` lấy HTTP status từ body đã tạo. |
| ControllerSliceTestSupport ở 4 service | 4 → 3 | Suy ra tên lỗi chuẩn từ mã HTTP. Test vẫn kiểm tra status, error, message, path, timestamp và detail. |
| ConcurrencyTestSupport của Purchasing | 4 → dùng overload 3 có sẵn, 4 → 2 | Tái sử dụng danh sách item. Bỏ cặp giá trị giả null và 0 khi tạo request rỗng. |
| SpecificationUtilsTest | 4 → 3 | Đánh dấu xóa riêng cho sản phẩm cần thử trong transaction của test. |

Các record `InboundReceipt` và `LotReceipt` ở hai service vẫn có 4 thành phần để giữ cấu trúc JSON và khả năng đọc phiếu đang chờ. Constructor chuẩn do Java sinh vẫn có 4 tham số. Purchasing dùng builder tại hai điểm tạo phiếu và dòng phiếu để thể hiện rõ nguồn từng trường. Test còn dùng constructor chuẩn làm dữ liệu mẫu.

## Rút gọn nhóm 3 tham số đã chọn

- [ReceivePurchaseOrderCommand](../../services/purchasing-service/src/main/java/com/hung/wms/purchaseorder/dto/internal/ReceivePurchaseOrderCommand.java) gom ID đơn, danh sách dòng nhận và người nhận. Controller tạo command sau validate, lấy người nhận từ principal đã xác thực. Constructor sao chép danh sách bằng `List.copyOf`, các phần tử vẫn là DTO. Interface, implementation và `prepare` đều nhận 1 command. Controller test xác nhận riêng ID, principal và nội dung phiếu.
- [InventoryReceiptRepository.claim](../../services/inventory-service/src/main/java/com/hung/wms/inventory/repository/InventoryReceiptRepository.java) nhận 1 InventoryReceiptEntity cho lần thử. Constructor nhận mã đơn và payload, tự sinh UUID của lần thử. Spring Data bind ba thuộc tính vào cùng câu upsert. Sau khi khóa và đọc lại, service đối chiếu payload và claim ID để tránh ghi kho trùng. Không thay đổi schema hay JSON lưu trong phiếu.

## Danh sách sau refactor

[Tải bảng đầy đủ](methods.csv) và lọc theo `scope`, `parameters` hoặc `path`. Số liệu lấy từ cây cú pháp Java bằng JDK 17 trước khi chạy annotation processor, đếm từng khai báo method và constructor viết tay, kể cả interface và overload. Không đếm lambda, constructor ngầm định và code Lombok sinh.

| Phạm vi | 0 | 1 | 2 | 3 | 4 | 5 |
|---|---:|---:|---:|---:|---:|---:|
| Ứng dụng | 38 | 197 | 87 | 18 | 2 | 1 |
| Test | 221 | 39 | 18 | 13 | 0 | 0 |

Ba hàm Spring còn lại là `handleMethodArgumentNotValid` (4), `handleHttpMessageNotReadable` (4) và `handleExceptionInternal` (5).

### 18 khai báo có 3 tham số trong ứng dụng

| Nhóm | Số lượng | Đề xuất để người phụ trách quyết định |
|---|---:|---|
| `PurchaseOrderController.receivePurchaseOrder` và constructor `ReceivePurchaseOrderCommand` | 2 | Giữ riêng path, body và principal ở biên HTTP. Constructor kiểm soát danh sách dòng nhận. |
| `InventoryLotRepository.findAllForReceiveForUpdate` | 1 | Giữ 3 tham số bind theo tên. Nếu đổi truy vấn, lưu ý hai tập IN độc lập có thể trả thừa cặp sản phẩm và lô. |
| `InventoryInternalController.receive(receipt, key, user)` | 1 | Giữ tách biệt body, header nội bộ và principal đã xác thực. |
| `StockMovementMapper.toInboundMovement` | 1 | Giữ số lượng nhập riêng với tổng tồn, đã giảm từ 7. |
| `ErrorResponse.of`, `GlobalExceptionHandler.buildResponse`, `buildErrorResponse`, `AppException` | 4 | Giữ các tham số hiện tại. Có thể xem xét tiếp nếu muốn thống nhất luôn cách lấy path ở tầng servlet và MVC. |
| `SpecificationUtils.range` | 1 | Giữ field, cận dưới, cận trên. |
| `securityFilterChain` của 4 service và Gateway | 5 | Tham số do Spring inject. Có thể nghiên cứu dùng chung cấu hình nếu các luật phân quyền trùng nhau. |
| `commence`, `handle`, `doFilterInternal` | 3 | Chữ ký bắt buộc của Spring Security. |

### Các hàm còn lại

13 helper test có 3 tham số gồm 4 matcher lỗi HTTP, 3 helper concurrency của Purchasing, 1 helper sản phẩm Catalog, 3 helper tạo dữ liệu PO, 1 helper lô và 1 helper receive Inventory. Đề xuất giữ để dữ liệu đầu vào của từng ca test dễ đọc.

Các hàm 0–2 tham số đã được liệt kê trong CSV. Chưa đề xuất đổi chữ ký các hàm này. Số lượng tham số không cho biết hàm có quá nhiều trách nhiệm hay có vi phạm ranh giới giao dịch hay không.
