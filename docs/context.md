# WMS - Kiến trúc và quá trình tách dịch vụ

*Cập nhật ngày 27/12/2026.*

WMS chạy bốn service nghiệp vụ sau API Gateway. [Sơ đồ hiện tại](db/schema-current.dbml) thể hiện quyền sở hữu dữ liệu. [Hướng dẫn chạy dự án](../README.md) có các cổng và cấu hình local.

## Bổ sung ngày 26-27/12

- **Dữ liệu khi khởi động lại.** Mặc định giữ nguyên, chỉ profile `seed` tạo lại bảng.
- **Đối soát.** Purchasing gửi cả phiếu sang Inventory để so toàn bộ nội dung, nên một phiếu cũ đến muộn không thể xác nhận nhầm lô khác.
- **Báo cáo.** Nhập kho, tồn theo kho, tồn theo hạn và nhà cung cấp được tính khi gọi. Biến động kho xuất được ra CSV.
- **Tài khoản nhân viên.** `ADMIN` khóa, mở khóa và đặt lại mật khẩu.
- **Frontend.** Giao diện React gọi API qua Gateway, dùng được cho dữ liệu nền, tài khoản, đơn mua hàng, nhận hàng, tồn kho và báo cáo.
- **Ngôn ngữ.** Mỗi service tự dịch message theo header `Accept-Language`, có tiếng Anh và tiếng Việt. `lastError` của PO được lưu dưới dạng key và tham số để mỗi người đọc nhận đúng ngôn ngữ của mình.

## Bổ sung ngày 24-25/12

- **Eureka và LoadBalancer.** Gateway và client nội bộ gọi service theo tên. Catalog, Inventory và Purchasing chạy được nhiều instance.
- **Quartz.** Inventory tạo báo cáo nhập kho hằng ngày, Purchasing tự gửi lại phiếu chưa được xác nhận. Lịch nằm trong MySQL nên các instance chia việc với nhau.
- **PO quá hạn.** Sau 5 lần gửi lại, `ADMIN` đối soát với Inventory để đưa đơn về `RECEIVED` hoặc `PENDING`.
- **Số lô.** Được viết hoa, bỏ khoảng trắng hai đầu và so sánh chính xác từng ký tự.
- **Tài khoản.** Chỉ `ADMIN` tạo được tài khoản, người dùng tự đổi mật khẩu.

Chi tiết và cách chạy nằm trong [README](../README.md).

## Sau review ngày 22/12

Trong schema Inventory, `inventory` lưu một dòng cho mỗi bộ kho, sản phẩm và số lô. API tổng gom theo kho và sản phẩm, API lô đọc trực tiếp từ cùng bảng. Kiểm tra tồn khi xóa dựa trên lô có số lượng dương. Phiếu nhận giữ vai trò chống ghi trùng. Hai phiếu khác nhau cùng lô được tuần tự hóa bởi lệnh upsert trên khóa duy nhất của lô.

`stock_movements.inventory_id` tham chiếu dòng lô. Mapper chép kho và sản phẩm từ chính dòng đó để lọc lịch sử. Hai ID này phải bất biến trong suốt vòng đời của lô. [Cách chuyển dữ liệu cũ](../README.md#chuyển-dữ-liệu-từ-hai-bảng-tồn).

## Điểm xuất phát

Trước Mốc 2, WMS là một ứng dụng Spring Boot chạy ở cổng `8080`, dùng chung schema MySQL `wms`. Mã nguồn đã chia theo nghiệp vụ. Mỗi nhóm có controller, service, repository, entity, DTO và mapper riêng. Tuy vậy, PO vẫn tham chiếu trực tiếp đến kho, sản phẩm và người nhận qua JPA. Khi nhận hàng, một giao dịch duy nhất cập nhật trạng thái PO, cộng tổng tồn, cộng tồn theo lô và ghi lịch sử biến động.

Cách chuyển đổi được chọn là tách lần lượt từng nhóm nghiệp vụ theo Strangler Pattern. Sau mỗi lần tách, Gateway chuyển các đường dẫn tương ứng sang service mới. Client tiếp tục dùng các URL cũ. Bộ Postman được chạy lại sau từng bước để kiểm tra các luồng nghiệp vụ từ phía người dùng.

## Mốc 2 - Tổ chức lại dự án, tách Identity và đưa API qua Gateway

**Hoàn thành ngày 15/12/2026.** Mục tiêu kiểm chứng của mốc này là người dùng có thể đăng nhập ở Identity rồi dùng token đó gọi API của monolith qua cùng một cổng.

### 1. Chuyển sang Maven multi-module

Đầu tiên, chuyển ứng dụng cũ vào `monolith/` và đổi cổng sang `8090` để dành `8080` cho Gateway. Chuyển `docker-compose.yml` vào `infra/` và cấu hình Git bỏ qua các file chứa thông tin kết nối local ở từng module. Tại thư mục gốc, [pom.xml](../pom.xml) trở thành POM cha kiêm nơi khai báo danh sách module và quản lý phiên bản thư viện. Mỗi ứng dụng có POM riêng, có thể chạy độc lập và vẫn được kiểm tra trong một lần build từ thư mục gốc.

Tiếp theo, tách [common-web](../libs/common-web/) để dùng chung `ErrorResponse`, `PageResponse`, các lớp exception, `GlobalExceptionHandler`, validation và phần xác thực JWT. Thư viện này giúp các ứng dụng trả lỗi và phân trang nhất quán. Entity và repository nghiệp vụ ở lại ứng dụng sở hữu dữ liệu.

### 2. Tách tài khoản và xác thực sang Identity Service

Chuyển phần quản lý người dùng, đăng ký, đăng nhập, kiểm tra mật khẩu, cấp JWT và các bài test liên quan sang [identity-service](../services/identity-service/). Identity chạy ở cổng `8081`, sở hữu bảng `users` trong schema `wms_identity` và có dữ liệu mẫu riêng cho hai vai trò `ADMIN` và `STAFF`.

Để bỏ liên kết JPA tới `UserEntity`, Identity bổ sung ID người dùng vào claim `uid` bên cạnh tên đăng nhập `sub` và vai trò `role`. Khi nhận hàng, monolith đọc danh tính đã xác thực từ JWT, lưu ID và tên đăng nhập vào `purchase_orders.received_by_id` và `received_by_username`. Lịch sử kho lưu ID vào `stock_movements.performed_by`. Trường `receivedBy` trong phản hồi PO được rút gọn còn `{ id, username }`. Nhờ vậy, việc đọc đơn cũ và ghi nhận người thực hiện không cần truy vấn bảng người dùng của Identity.

### 3. Thiết lập API Gateway và phân quyền

Dùng Spring Cloud Gateway Server WebMVC với định tuyến tĩnh. Ở cuối Mốc 2, `/api/auth/**` đi tới Identity, các API nghiệp vụ còn lại đi tới monolith. Gateway từ chối yêu cầu thiếu token hoặc token không hợp lệ bằng HTTP 401 trên các đường dẫn cần đăng nhập. Service nhận yêu cầu tiếp tục xác thực JWT và kiểm tra quyền. Ví dụ, `STAFF` được xem sản phẩm và nhận hàng nhưng không được sửa dữ liệu nền. Gọi trực tiếp monolith mà không có token cũng trả 401.

Đã chạy đồng thời Gateway, Identity và monolith, đăng nhập qua cổng `8080` rồi chạy toàn bộ collection. Mốc này còn hai vấn đề được xử lý tiếp ở Mốc 3. Gateway trả lỗi 500 mặc định khi mất kết nối tới service phía sau và các lời gọi chưa có thời gian chờ rõ ràng.

Có thể đối chiếu các commit `98103ff`, `5944d31`, `abd7d02`, `00a9f93`, `d0847f4`.

## Mốc 3 - Tách Catalog rồi tách Inventory

**Hoàn thành ngày 17/12/2026.** Hai lần tách được thực hiện nối tiếp để kiểm tra riêng ảnh hưởng của việc chuyển sản phẩm và việc chuyển tồn kho.

### 4. Tách danh mục và sản phẩm sang Catalog Service

Trước hết, rà soát các nơi đang dùng `ProductEntity`. Có bốn nhóm dữ liệu cần giữ ID sản phẩm sau khi tách, gồm dòng hàng của PO, tổng tồn kho, lô hàng và biến động kho. Phần hạ tầng dùng lại giữa các ứng dụng được đưa vào [common-jpa](../libs/common-jpa/), gồm lớp cơ sở cho entity và repository, tiện ích viết điều kiện tìm kiếm, JPA auditing và cấu hình ModelMapper.

Sau đó, chuyển toàn bộ Category và Product sang [catalog-service](../services/catalog-service/) ở cổng `8082`. Catalog quản lý `categories` và `products` trong `wms_catalog`. Quan hệ giữa sản phẩm và danh mục vẫn nằm trong Catalog. Ở bốn nhóm dữ liệu bên ngoài, thay quan hệ `@ManyToOne` tới Product bằng trường `String productId`, giữ tên cột `product_id` và cập nhật các truy vấn, bộ lọc, mapper, dữ liệu mẫu và bài test tương ứng.

Khi tạo PO, monolith gom toàn bộ ID sản phẩm và gửi một lần tới `POST /internal/products/active-ids` của Catalog. Sản phẩm thiếu hoặc đã xóa mềm khiến yêu cầu trả 404. Khi thêm dòng hàng, monolith kiểm tra trùng sản phẩm trong đơn trước khi gọi Catalog. Đọc lại đơn dùng ID đã lưu. Gateway chuyển `/api/categories/**` và `/api/products/**` sang Catalog.

Ở thời điểm này, kho và PO vẫn cùng nằm trong monolith. Catalog gọi monolith để kiểm tra cả tồn kho lẫn đơn đang mở trước khi xóa sản phẩm. Đã kiểm tra trạng thái trung gian sau khi tách Catalog với bốn tiến trình, bao gồm 15 lượt tạo PO đồng thời với xóa sản phẩm. Mỗi lượt chỉ một thao tác thành công.

### 5. Chuyển kho, lô và lịch sử biến động sang Inventory Service

Chuyển Warehouse, Inventory, Inventory Lot và Stock Movement sang [inventory-service](../services/inventory-service/) ở cổng `8083`. Inventory tiếp quản dữ liệu mẫu, các truy vấn tồn kho, thứ tự xuất lô hết hạn trước (FEFO), cập nhật số lượng và ghi lịch sử nhập hàng. PO trong monolith chuyển từ tham chiếu `WarehouseEntity` sang cột `warehouse_id`. Khi tạo đơn, monolith kiểm tra nhà cung cấp trong schema của mình, kiểm tra kho qua `GET /internal/warehouses/{id}/active` và kiểm tra sản phẩm qua Catalog.

Sau Mốc 3, hệ thống chạy năm tiến trình với các cổng dưới đây. Mốc 4 thay monolith ở cổng 8090 bằng Purchasing ở cổng 8084.

| Ứng dụng | Cổng | Schema và bảng sở hữu | Đường dẫn công khai |
|---|---:|---|---|
| API Gateway | 8080 | Không lưu dữ liệu nghiệp vụ | Cổng vào của client |
| Identity | 8081 | `wms_identity` - `users` | `/api/auth/**` |
| Catalog | 8082 | `wms_catalog` - `categories`, `products` | `/api/categories/**`, `/api/products/**` |
| Inventory | 8083 | `wms_inventory` - `warehouses`, `inventory`, `stock_movements`, `inventory_receipts` | `/api/warehouses/**`, `/api/inventory/**`, `/api/inventory-lots/**`, `/api/stock-movements/**` |
| Monolith | 8090 | `wms` - `suppliers`, `purchase_orders`, `purchase_order_items` | `/api/suppliers/**`, `/api/purchase-orders/**` |

### 6. Giữ quy tắc xóa mềm khi dữ liệu nằm ở nhiều service

**Xóa sản phẩm.** Catalog khóa dòng sản phẩm, hỏi monolith qua `GET /internal/products/{id}/usage` xem có đơn đang mở hoặc giao dịch đang thêm sản phẩm hay không. Nếu chưa có đơn sử dụng, Catalog mới hỏi Inventory qua `GET /internal/products/{id}/in-stock`. Thứ tự này quan trọng vì PO chỉ chuyển sang `RECEIVED` sau khi Inventory đã ghi tồn kho. Sản phẩm đang được dùng hoặc còn tồn trả 409.

**Xóa kho.** Inventory khóa dòng kho, kiểm tra tồn tại kho rồi hỏi monolith qua `GET /internal/warehouses/{id}/in-use`. Đơn ở cả hai trạng thái `PENDING` và `RECEIVING` đều chặn xóa. Nếu không xác minh được dữ liệu vì mất kết nối, yêu cầu trả 503 và giữ nguyên bản ghi.

**Xử lý hai thao tác đồng thời.** Trước khi tách, một giao dịch MySQL có thể giữ khóa sản phẩm và kho cho tới khi PO được lưu. Sau khi tách, khóa đọc bên Catalog hoặc Inventory được giải phóng ngay khi lời gọi kiểm tra kết thúc. Để bảo vệ khoảng thời gian còn lại, [OrderReferenceService](../services/purchasing-service/src/main/java/com/hung/wms/purchaseorder/service/impl/OrderReferenceServiceImpl.java) ghi nhận các ID đang được sử dụng trước khi gọi REST và bỏ ghi nhận sau khi giao dịch commit hoặc rollback. Nếu thao tác xóa giữ khóa trước, truy vấn kiểm tra của PO chờ xóa xong rồi trả về kết quả mới. Ở mốc này bộ đếm nằm trong bộ nhớ nên chỉ bảo vệ được **một instance monolith**. Từ ngày 24/12, ghi nhận nằm trong bảng `order_references` của Purchasing nên dùng được với nhiều instance.

### 7. Thiết lập giao tiếp nội bộ và xử lý mất kết nối

Các ứng dụng gọi trực tiếp nhau bằng Spring `RestClient` qua [ServiceClient](../libs/common-web/src/main/java/com/hung/wms/common/client/ServiceClient.java), chuyển tiếp JWT của người gọi. Gateway không công khai các đường dẫn `/internal/**`. Lệnh ghi kho yêu cầu header `X-WMS-Receipt-Key`. Từ ngày 24/12, lệnh này không cần JWT và lấy người nhận từ phiếu. Khóa `wms.receipt-key` chỉ được cấu hình ở monolith và Inventory, tách biệt với `jwt.secret`.

Thời gian chờ kết nối là 1 giây. Thời gian chờ đọc phản hồi là 3 giây giữa các service và 6 giây tại Gateway. Đã bổ sung xử lý lỗi kết nối để client nhận HTTP 503 theo cấu trúc `ErrorResponse`. Lỗi nghiệp vụ đã xác định, chẳng hạn lô có hạn sử dụng khác, vẫn trả 409 kèm thông tin cần sửa.

## Phần Mốc 4 đã thực hiện sớm - Nhận hàng và thử lại an toàn

Sau khi tách Inventory, một giao dịch JPA trong monolith chỉ có thể thay đổi dữ liệu của PO. Nếu Inventory đã cộng hàng nhưng phản hồi bị mất, client không thể dựa vào lỗi mạng để kết luận rằng kho chưa nhận hàng. Vì vậy, luồng `POST /api/purchase-orders/{id}/receive` được chia thành ba giao dịch cục bộ.

1. **Monolith chuẩn bị phiếu.** [PurchaseOrderServiceImpl](../services/purchasing-service/src/main/java/com/hung/wms/purchaseorder/service/impl/PurchaseOrderServiceImpl.java) khóa PO, kiểm tra mỗi dòng hàng có đúng một lô, lấy số lượng từ đơn và lấy người nhận từ JWT. Các dòng được sắp theo ID sản phẩm. Monolith lưu nội dung phiếu vào `pending_receipt`, chuyển `PENDING` sang `RECEIVING` và commit trước khi gọi Inventory. Trong thời gian chờ xác nhận, đơn không cho thêm dòng hoặc đổi nội dung phiếu.
2. **Inventory ghi kho.** Purchasing gửi phiếu tới `POST /internal/receipts`. Vì mỗi PO hiện chỉ nhận một lần, [InboundReceiptService](../services/inventory-service/src/main/java/com/hung/wms/inventory/service/impl/InboundReceiptServiceImpl.java) dùng `order_id` làm khóa chính của `inventory_receipts`. Giao dịch đầu tiên ghi phiếu, cộng số lượng vào lô và tạo biến động `IN`. Các thao tác này cùng thành công hoặc cùng rollback. Nếu nhận lại đúng phiếu đã ghi, Inventory xác nhận lại mã đơn và giữ nguyên số lượng. Nếu cùng mã nhưng khác nội dung, Inventory từ chối.
3. **Monolith xác nhận đơn.** Khi nhận đúng mã xác nhận, monolith khóa lại PO, đối chiếu phiếu đang chờ, ghi người nhận và thời điểm xác nhận, chuyển sang `RECEIVED` rồi xóa phiếu tạm. Gọi nhận lại một PO đã hoàn tất trả 409.

Nếu Inventory xác nhận lô trùng số nhưng khác hạn sử dụng, giao dịch kho rollback và PO trở về `PENDING` để người dùng sửa. Nếu timeout hoặc bước lưu xác nhận thất bại, PO giữ `RECEIVING`. Người nhận ban đầu có thể gửi lại cùng nội dung hoặc gọi `POST /api/purchase-orders/{id}/receive/retry` không cần body để sử dụng phiếu đã lưu. Từ ngày 25/12, Purchasing [tự gửi lại](../README.md#tự-gửi-lại-phiếu-nhận-hàng) phiếu này.

## Kết quả kiểm chứng

| Thời điểm | Test Maven mặc định | Test đồng thời trên MySQL | Newman qua Gateway |
|---|---:|---:|---|
| Mốc 2, ngày 15/12 | 140 đạt | 25 đạt | 120 request, 198 assertion, 0 lỗi |
| Sau khi tách Catalog, ngày 17/12 | 149 đạt | 26 đạt | 120 request, 198 assertion, 0 lỗi |
| Sau khi tách Inventory, ngày 17/12 | 153 đạt | 29 đạt | 120 request, 198 assertion, 0 lỗi |
| Sau khi tách Purchasing, ngày 18/12 | 154 đạt | 30 đạt | 120 request, 198 assertion, 0 lỗi |
| Sau khi thêm đa ngôn ngữ, ngày 27/12 | 236 đạt | 37 đạt | Chưa chạy lại |

Ở cuối Mốc 3, `clean verify` thành công trên cả 9 module Maven. Các bài test đồng thời dùng MySQL thật và mô phỏng lời gọi sang service khác. Bộ [Postman](../postman/wms.postman_collection.json) chạy riêng với năm tiến trình thật, Gateway thử nghiệm tại cổng `18080` và các schema tạm. Đã dừng các tiến trình thử nghiệm và dọn các schema này sau khi kiểm tra.

Bốn tình huống dưới đây đã được kiểm tra thêm với các tiến trình thật.

- Tạo PO đồng thời với xóa kho trong 9 lượt. Có 6 lượt tạo đơn thành công và xóa bị chặn, 3 lượt xóa thành công và tạo đơn nhận 404.
- Gửi 6 yêu cầu nhận cùng một PO. Một yêu cầu thành công, 5 yêu cầu nhận 409. Kho chỉ tăng một lần và chỉ có một biến động. Với 6 PO khác nhau, mỗi đơn một đơn vị cùng sản phẩm, kho và lô, tổng tồn và tổng lô cùng tăng 6.
- Giữ khóa kho để gây timeout và thử riêng lỗi ghi trạng thái PO sau khi kho đã commit. Cả hai trường hợp đều thử lại thành công với đúng một lần cộng tồn và một biến động.
- Tắt Inventory rồi xóa sản phẩm chưa được sử dụng. API trả 503 và đọc lại vẫn thấy sản phẩm. Gọi thẳng API nhập kho bằng JWT nhưng thiếu khóa nội bộ trả 403.

## Mốc 4 - Tách Purchasing và hoàn tất chuyển đổi

[Purchasing](../services/purchasing-service/) chạy ở cổng `8084`. Schema `wms_purchasing` sở hữu `suppliers`, `purchase_orders` và `purchase_order_items`. Các quan hệ JPA chỉ nằm trong schema này. Purchasing kiểm tra kho qua Inventory và gửi danh sách ID sản phẩm sang Catalog khi tạo đơn hoặc thêm dòng hàng.

### Vai trò của façade trong Strangler Fig

[API Gateway](../api-gateway/src/main/resources/application.yaml) giữ địa chỉ công khai ở `8080`. Trong Mốc 2 và 3, Gateway chuyển dần từng nhóm đường dẫn sang service mới. Ở Mốc 4, hai nhóm cuối là `/api/suppliers/**` và `/api/purchase-orders/**` chuyển sang Purchasing. Client vẫn dùng cùng URL và JWT. Đã bỏ module monolith và mọi route đến cổng `8090`.

Catalog và Inventory dùng `wms.services.purchasing-url` để kiểm tra sản phẩm hoặc kho còn được đơn sử dụng hay không. Các đường dẫn `/internal/**` chỉ gọi trực tiếp giữa các service. `OrderReferenceService` lưu trong DB của Purchasing nên không còn giới hạn một instance.

Sau khi bỏ monolith, `clean verify` chạy trên 8 module. Bộ MySQL có 2 test Catalog, 11 test Inventory và 17 test Purchasing. [Test rollback khi xác nhận](../services/purchasing-service/src/test/java/com/hung/wms/concurrency/PurchaseOrderConcurrencyTest.java) kiểm tra cả nội dung phiếu gửi lại và việc nhả giao dịch trước khi gọi Inventory.

### Nhận hàng qua Gateway

[So sánh các cách xử lý giao dịch](receive-po.md) giải thích vì sao lưu phiếu trước khi gọi Inventory và cách khôi phục khi mất xác nhận. Bộ Postman đã chạy lại với năm tiến trình thật, Gateway ở `8080` và bốn schema MySQL thử nghiệm. Cả 120 request và 198 assertion đều đạt.

Để kiểm tra riêng việc cộng kho, dùng một sản phẩm mới, cùng kho và cùng lô, mỗi đơn có hai đơn vị.

| Lần thử | Kết quả | Tồn tổng | Tồn lô | Số biến động |
|---|---|---:|---:|---:|
| Gửi đồng thời 6 yêu cầu cho một PO | 1 lần thành công, 5 lần trả 409 | 2 | 2 | 1 |
| Nhận đồng thời 6 PO khác nhau | Cả 6 đều thành công | 14 | 14 | 7 |
| Chặn ghi `RECEIVED` bằng ràng buộc MySQL tạm thời | Inventory đã commit, Purchasing trả 500, PO ở `RECEIVING` | 16 | 16 | 8 |
| Gỡ ràng buộc rồi gọi `/receive/retry` | PO chuyển sang `RECEIVED`, gọi retry lần nữa trả 409 | 16 | 16 | 8 |

**Lưu ý khi chạy lại dự án.** Mặc định, khởi động lại giữ nguyên dữ liệu. Chỉ profile `seed` tạo lại bảng, xóa cả phiếu chờ lẫn lịch sử chống cộng trùng. Dữ liệu cũ chưa được tự động chuyển sang các schema mới. Xem [hướng dẫn cấu hình và chạy thử](../README.md) trước khi dùng cơ sở dữ liệu cần giữ lại.
