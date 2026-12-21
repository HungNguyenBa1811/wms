# WMS - Warehouse Management System

Backend quản lý kho viết bằng Spring Boot. Project tập trung vào business logic nhập hàng, tính nhất quán của tồn kho, transaction và xử lý concurrency, không chỉ dừng ở CRUD.

## Tính năng

- CRUD Category, Product, Warehouse, Supplier (DELETE là xóa mềm, chặn xóa khi còn được dùng)
- Purchase Order: tạo đơn, thêm item, nhận hàng (receive)
- Purchasing điều phối nhận hàng. Inventory ghi phiếu, tồn, lô và biến động trong một giao dịch, mỗi PO chỉ cộng kho một lần.
- Quản lý theo lô: số lô và hạn sử dụng nhập lúc nhận hàng, xem tồn theo lô sắp xếp FEFO (hết hạn trước lên trước)
- Khóa dòng (`SELECT ... FOR UPDATE`) để tránh lost update khi nhiều request cùng cập nhật tồn kho
- Xem tồn kho theo kho / sản phẩm / lô
- Xem lịch sử biến động kho (audit trail)
- Xử lý exception tập trung, trả về HTTP status đúng ngữ nghĩa
- Bean Validation cho mọi request body và query param
- Đăng ký / đăng nhập bằng JWT, phân quyền 2 role: `ADMIN` ghi dữ liệu nền, `STAFF` chỉ đọc và chạy luồng nhập hàng
- Swagger UI tại `/swagger-ui.html`

## Công nghệ

- Java 17
- Spring Boot 4.1.1 (Web, Data JPA, Security, Validation)
- JWT (jjwt 0.12)
- springdoc-openapi (Swagger UI)
- MySQL
- Lombok
- ModelMapper
- Maven (có sẵn Maven Wrapper)

## Quy ước cấu hình Spring

- Mỗi service đặt cấu hình Spring, bảo mật, ModelMapper và các record `@ConfigurationProperties` trong `<package gốc>.common.config`. Package gốc là nơi chứa lớp `*ServiceApplication`.
- Đăng ký các record mà service cần trong `PropertiesConfig`, rồi truyền qua constructor. Các record dùng chung như `JwtProperties` và `ReceiptProperties` nằm trong `libs/common-web`.

## Yêu cầu

- JDK 17 trở lên
- MySQL 8 đang chạy ở local, hoặc Docker để chạy MySQL bằng `infra/docker-compose.yml` kèm theo

## Cài đặt và chạy

Gateway giữ nguyên URL của client trong suốt quá trình tách dịch vụ theo Strangler Fig. Cả bốn nhóm nghiệp vụ đã chạy độc lập. Hệ thống gồm 5 tiến trình.

| Tiến trình | Module | Cổng | Database (schema) | Việc |
|---|---|---|---|---|
| API Gateway | `api-gateway/` | 8080 | - | Cổng vào duy nhất, kiểm tra JWT (401 sớm), chuyển request theo path |
| Identity service | `services/identity-service/` | 8081 | `wms_identity` | User, đăng ký, đăng nhập, ký JWT |
| Catalog service | `services/catalog-service/` | 8082 | `wms_catalog` | Category, Product, kiểm tra sản phẩm cho PO |
| Inventory service | `services/inventory-service/` | 8083 | `wms_inventory` | Kho, tồn, lô, biến động và phiếu nhận |
| Purchasing service | `services/purchasing-service/` | 8084 | `wms_purchasing` | Nhà cung cấp, đơn mua hàng và điều phối nhận hàng |

Client gọi Gateway tại `http://localhost:8080`. Gateway chuyển `/api/auth/**` sang Identity, `/api/categories/**` và `/api/products/**` sang Catalog. Inventory nhận `/api/warehouses/**`, `/api/inventory/**`, `/api/inventory-lots/**` và `/api/stock-movements/**`. Purchasing nhận `/api/suppliers/**` và `/api/purchase-orders/**`.

[Sơ đồ bốn schema](docs/db/schema-moc4.dbml) · [Cách xử lý khi nhận hàng bị gián đoạn](docs/receive-po.md)

Mốc 5 · [Kiểm thử liên service](docs/moc5-test.md) · [Hiệu năng truy vấn và chi phí ghi](docs/moc5-query.md) · [Rà soát tham số Java](docs/moc5-code.md)

Nếu nâng cấp từ Mốc 3, chuyển cấu hình local sang `services/purchasing-service/src/main/resources/application-uat.yaml` và đổi URL JDBC theo file mẫu. Nếu có cấu hình ghi đè, thay `wms.services.monolith-url` bằng `wms.services.purchasing-url` trên Gateway, Catalog và Inventory.

### Kiểm tra dữ liệu giữa các ứng dụng

- Khi tạo PO, Purchasing kiểm tra kho qua Inventory và gửi danh sách sản phẩm tới Catalog. Chỉ ID được lưu bên ngoài schema sở hữu dữ liệu. ID thiếu hoặc đã xóa trả 404.
- Khi xóa sản phẩm, Catalog khóa sản phẩm rồi hỏi Purchasing về các đơn đang mở. Nếu không có đơn đang mở, Catalog hỏi Inventory về tồn kho. Thứ tự này đảm bảo đơn đã nhận có tồn kho được ghi trước khi kiểm tra. Khi xóa kho, Inventory khóa kho, kiểm tra tồn và hỏi Purchasing về đơn đang mở.
- Trong phạm vi **một instance Purchasing**, `OrderReferences` đếm các giao dịch tạo PO hoặc thêm item theo ID từ trước lúc kiểm tra đến khi commit hoặc rollback. Nếu thao tác xóa đã kiểm tra trước, truy vấn có khóa đọc bên Catalog hoặc Inventory sẽ chờ xóa xong. Cần cơ chế điều phối dùng chung trước khi chạy nhiều instance Purchasing.
- API nội bộ chỉ nhận JWT hợp lệ và không có route trên Gateway. Các endpoint kiểm tra sử dụng để xóa yêu cầu ADMIN. Lệnh nhập hàng cần thêm khóa riêng. Các URL nằm trong `wms.services`. Timeout kết nối là 1 giây, timeout đọc là 3 giây. Gateway chờ đọc tối đa 6 giây.

### Chạy trên máy local

1. Clone project

   ```bash
   git clone https://github.com/HungNguyenBa1811/wms.git
   cd wms
   ```

2. MySQL

   Bốn service dùng chung một MySQL và tự tạo schema riêng nếu tài khoản có quyền (`createDatabaseIfNotExist=true`). Có thể tạo sẵn các schema trong bảng trên và cấp quyền cho từng tài khoản tương ứng.

   Với Docker, dùng tài khoản local `wms` / `wms`. [Script khởi tạo](infra/init.sql) cấp quyền trên bốn schema và ba schema test khi volume còn trống. Với volume đã tồn tại, chạy script bằng tài khoản quản trị trên MySQL local.

   ```bash
   docker compose -f infra/docker-compose.yml up -d
   ```

3. Tạo file cấu hình local cho từng module

   Copy file `application-uat.example.yaml` thành `application-uat.yaml` trong 5 thư mục sau rồi điền username / password MySQL và khóa ký JWT:

   - `services/purchasing-service/src/main/resources/`
   - `services/identity-service/src/main/resources/`
   - `services/catalog-service/src/main/resources/`
   - `services/inventory-service/src/main/resources/`
   - `api-gateway/src/main/resources/` (chỉ có `jwt.secret`)

   **`jwt.secret` phải giống nhau ở cả 5 file** (HS512, khóa dùng chung): identity ký token, gateway, catalog, inventory và Purchasing chỉ verify. Tạo khóa bằng `openssl rand -base64 64`. Các file `application-uat.yaml` đã nằm trong `.gitignore`. Thời hạn token đặt ở `jwt.expiration` trong `application.yaml` của identity (mặc định `10d`).

   **`wms.receipt-key` phải giống nhau trong Purchasing và Inventory**. Dùng `openssl rand -hex 32` để tạo một khóa mới, độc lập với JWT. Nếu đã có cấu hình local từ trước, thêm mục này vào cả hai file `application-uat.yaml`. Không đưa khóa vào Postman hoặc Git.

   File mẫu của Purchasing và Inventory còn có `spring.datasource.hikari.data-source-properties.rewriteBatchedStatements: true`: driver MySQL gộp 1 JDBC batch thành 1 câu INSERT nhiều dòng. Nên giữ, thiếu cờ này thì batch của Hibernate vẫn chạy nhưng driver gửi từng câu một.

   Cấu hình chung trong `services/purchasing-service/src/main/resources/application.yaml`:

   - `spring.jpa.open-in-view: false`: mọi query chạy trong transaction của service, không lazy load ở tầng controller / JSON
   - `hibernate.jdbc.batch_size: 50`, `order_inserts`, `order_updates`: INSERT / UPDATE được gom thành JDBC batch khi flush (dùng ở tạo PO và receive)

4. Build và chạy

   ```bash
   # Build mọi module từ root (gồm test)
   ./mvnw clean verify
   # Cài thư viện nội bộ vào Maven local trước khi chạy riêng từng module
   ./mvnw install -pl libs/common-web,libs/common-jpa -am -DskipTests

   # Mỗi lệnh 1 terminal (Windows: mvnw.cmd)
   ./mvnw spring-boot:run -pl services/identity-service
   ./mvnw spring-boot:run -pl services/catalog-service
   ./mvnw spring-boot:run -pl services/inventory-service
   ./mvnw spring-boot:run -pl services/purchasing-service
   ./mvnw spring-boot:run -pl api-gateway
   ```

   Hoặc chạy 5 class `InventoryServiceApplication`, `IdentityServiceApplication`, `CatalogServiceApplication`, `PurchasingServiceApplication`, `ApiGatewayApplication` trong IntelliJ. Thứ tự không bắt buộc; service nào chưa lên thì request tới nó qua gateway bị lỗi.

### Lưu ý về dữ liệu

**Chỉ dùng cấu hình UAT với dữ liệu thử nghiệm.** Dữ liệu cũ trong `wms` không được tự động chuyển sang các schema mới, kể cả `wms_purchasing`. Sao lưu dữ liệu cần giữ trước khi chạy.

Cấu hình hiện tại dùng `spring.jpa.hibernate.ddl-auto: create`, nghĩa là **mỗi lần khởi động, các bảng do ứng dụng quản lý bị xóa và tạo lại**. `data.sql` nạp dữ liệu mẫu với ID cố định tương ứng giữa các service. Khi cần thử lại phiếu chờ xác nhận, giữ nguyên cơ sở dữ liệu cả hai bên. Khởi động lại với `ddl-auto: create` sẽ xóa cả lịch sử chống cộng trùng. Nếu schema đã được khởi tạo và cần giữ dữ liệu khi khởi động lại, dùng `--spring.jpa.hibernate.ddl-auto=validate --spring.sql.init.mode=never` cho từng ứng dụng có DB.

Hai tài khoản có sẵn để thử:

| Username | Password | Role |
|---|---|---|
| `admin` | `admin` | `ADMIN` |
| `staff` | `staff` | `STAFF` |

## Chạy test

```bash
./mvnw test
```

- Chạy test của mọi module: `common-web` (verify JWT), `purchasing-service`, `catalog-service`, `inventory-service`, `identity-service` (auth, ký token), `api-gateway` (route + chặn 401, dùng 4 service giả bằng JDK `HttpServer`)
- Mặc định dùng profile `test` (H2 in-memory, MySQL mode), không cần MySQL và không cần `application-uat.yaml`
- Test concurrency gắn `@Tag("mysql")` chạy riêng trên MySQL. Cần cấu hình UAT của Purchasing, Catalog và Inventory. Bảng trong schema test được tạo lại mỗi lần chạy. Mặc định dùng `wms_purchasing_test`, `wms_catalog_test` và `wms_inventory_test`. Các bộ test mô phỏng lời gọi REST sang service khác.

```bash
./mvnw test -pl services/purchasing-service,services/catalog-service,services/inventory-service -am -Pmysql-tests
```

## Kiểm thử API bằng Postman

Import file `postman/wms.postman_collection.json` vào Postman. `baseUrl` là gateway (`http://localhost:8080`), cần chạy cả 5 tiến trình. Collection gồm:

- Product API: các case thành công và edge case (trùng code, category không tồn tại, ...)
- Category API: CRUD, filter / phân trang, trùng tên 409, xóa category còn product 409
- Auth: register, login, token sai / thiếu / sửa chữ ký -> 401, login kèm token hỏng vẫn 200, `STAFF` ghi dữ liệu nền -> 403, password quá 72 byte -> 400
- Folder `JWT expiry`: chạy riêng khi server dùng token ngắn hạn, ví dụ `mvnw.cmd spring-boot:run -pl services/identity-service -Dspring-boot.run.arguments=--jwt.expiration=10s`; token hết hạn -> 401. Với `jwt.expiration: 10d` mặc định thì test này được skip
- Purchase order flow: tạo PO, thêm item, các lỗi receive (không body, thiếu lô, product ngoài PO, hạn đã qua, trùng product), receive, receive lần hai, kiểm tra inventory, lô (FEFO, `expiryBefore`, tổng lô = tồn kho), stock movement có lô, PO thứ hai cùng số lô khác hạn (409) rồi cùng hạn (cộng vào lô)
- Collection giả định DB mới khởi động (`ddl-auto: create`): chạy lại lần hai trên cùng DB thì folder Category fail vì tên `Toys` đã tồn tại

## Xác thực và phân quyền

Mọi endpoint ngoài `/api/auth/**` và Swagger đều cần header `Authorization: Bearer <accessToken>`. Thiếu hoặc sai token trả 401, đúng token nhưng không đủ quyền trả 403. Cả hai trả body `ErrorResponse` giống các lỗi khác (do `SecurityErrorHandler` ghi, vì lỗi sinh ra trong security filter chain nên `GlobalExceptionHandler` không bắt được).

Token được kiểm tra 2 lớp: gateway verify chữ ký và hạn, sai thì trả 401 ngay, không chuyển request đi; service nhận request (Purchasing, catalog, inventory, identity) verify lại và tự kiểm tra role. Gọi thẳng cổng 8084 / 8083 / 8082 / 8081 không có token vẫn bị 401. Gateway chỉ xác thực, không kiểm tra role.

| Method | Endpoint | Mô tả |
|---|---|---|
| POST | `/auth/register` | Tạo tài khoản, role luôn là `STAFF` (server không nhận `role` từ client). Username 3 đến 50 ký tự, password 8 ký tự trở lên và tối đa 72 byte UTF-8 |
| POST | `/auth/login` | Trả `{ accessToken, tokenType: "Bearer" }` |

Có 2 role, lưu trong cột `role` của bảng `users` (schema `wms_identity`, chỉ identity-service đọc / ghi):

| Chức năng | `ADMIN` | `STAFF` |
|---|---|---|
| Đọc category / product / warehouse / supplier, inventory, stock movement | x | x |
| Tạo / sửa / xóa category, product, warehouse, supplier | x | - |
| Tạo purchase order, thêm item, receive | x | x |

Quy tắc nằm trong `WebSecurityConfig` của Purchasing, Catalog và Inventory. POST / PUT / DELETE lên 4 nhóm dữ liệu nền yêu cầu `hasRole("ADMIN")`, các request còn lại chỉ cần đăng nhập. Muốn nâng một user lên `ADMIN` thì sửa trực tiếp cột `role` trong DB, chưa có API, rồi user đó phải đăng nhập lại (xem dưới).

User nằm trong token: khi login, identity ghi username (`sub`), role (claim `role`) và id user (claim `uid`) vào JWT. Mỗi request, `JwtAuthenticationFilter` (trong `common-web`, dùng chung cho gateway và các service) chỉ verify chữ ký + hạn của token rồi lấy user từ đó, **không query bảng `users`**. Đánh đổi:

- Đổi role trong DB chỉ có hiệu lực khi user đăng nhập lại để lấy token mới. Token cũ vẫn mang role cũ cho tới khi hết hạn (`jwt.expiration`, mặc định 10 ngày)
- Tương tự, user bị xóa khỏi DB vẫn dùng được token cũ tới khi hết hạn (hiện chưa có API xóa user)
- Token phát ra trước khi có claim `role` / `uid` bị coi là không hợp lệ (401), chỉ cần đăng nhập lại

Swagger UI chưa đi qua gateway, mở trên từng service: Purchasing `http://localhost:8084/swagger-ui.html`, inventory `http://localhost:8083/swagger-ui.html`, catalog `http://localhost:8082/swagger-ui.html`, identity `http://localhost:8081/swagger-ui.html`. Bấm Authorize và dán `accessToken` để gọi thử các endpoint cần token.

## API

Base URL: `http://localhost:8080/api` (gateway)

### Danh sách, filter và phân trang

Mọi endpoint GET danh sách đều trả về `PageResponse`:

```json
{
  "content": [ ... ],
  "page": 0,
  "size": 20,
  "totalPages": 3,
  "totalElements": 45
}
```

Query param chung: `page` (bắt đầu từ 0), `size` (mặc định 20), `sort=field,asc|desc` (có thể lặp nhiều lần). `sort` theo field không tồn tại trả về 400.

Cách so khớp filter:

- Filter theo id, enum, giá: so khớp chính xác / theo khoảng
- `expiryBefore=yyyy-MM-dd` (inventory lot): hạn sử dụng **trước** ngày này (không tính ngày đó), dùng để tìm lô sắp hết hạn. Lô không có hạn sử dụng không bao giờ khớp
- `productCode`, `warehouseCode`: tìm theo **tiền tố** (`productCode=SEED` khớp `SEED-001`, `productCode=001` không khớp). Nhờ vậy MySQL dùng được unique index của cột mã
- Các filter text còn lại (`name`, `description`, `location`, `phone`, `email`, `address`): tìm "chứa"
- Không phân biệt hoa thường và không phân biệt dấu (`ha noi` khớp `Hà Nội`): dựa vào collation mặc định của MySQL `utf8mb4_0900_ai_ci`, không dùng `lower()`
- Ký tự `%` và `_` trong giá trị filter được hiểu đúng nghĩa đen, không phải wildcard

| Endpoint | Filter | Sort mặc định |
|---|---|---|
| `/categories` | `name`, `description` | `createdAt,desc` |
| `/products` | `name`, `productCode`, `categoryId`, `priceFrom`, `priceTo` | `createdAt,desc` |
| `/warehouses` | `warehouseCode`, `name`, `location` | `createdAt,desc` |
| `/suppliers` | `name`, `phone`, `email`, `address` | `createdAt,desc` |
| `/purchase-orders` | `status` (`PENDING`, `RECEIVING`, `RECEIVED`), `supplierId`, `warehouseId` | `createdAt,desc` |
| `/inventory` | `warehouseId`, `productId` | `updatedAt,desc` |
| `/inventory-lots` | `warehouseId`, `productId`, `lotNumber` (tiền tố), `expiryBefore` | `expiryDate,asc` (lô không có hạn xếp cuối) |
| `/stock-movements` | `warehouseId`, `productId`, `movementType` (`IN`, `OUT`) | `createdAt,desc` |

Giá trị enum sai (vd `status=FOO`) trả về 400 với `detail` chỉ ra field.

### Category

| Method | Endpoint | Mô tả |
|---|---|---|
| GET | `/categories` | Danh sách danh mục, có filter và phân trang |
| GET | `/categories/{id}` | Chi tiết danh mục |
| POST | `/categories` | Tạo danh mục, trùng `name` trả về 409 |
| PUT | `/categories/{id}` | Cập nhật danh mục (field null được bỏ qua) |
| DELETE | `/categories/{id}` | Xóa mềm danh mục, trả về 204; còn product (chưa xóa) thuộc danh mục thì 409 |

Product bắt buộc có `categoryId`; category đã xóa mềm không được gán cho product (404 như không tồn tại).

### Product

| Method | Endpoint | Mô tả |
|---|---|---|
| GET | `/products` | Danh sách sản phẩm, có filter và phân trang (xem mục trên) |
| GET | `/products/{id}` | Chi tiết sản phẩm |
| POST | `/products` | Tạo sản phẩm |
| PUT | `/products/{id}` | Cập nhật sản phẩm (field null được bỏ qua) |
| DELETE | `/products/{id}` | Xóa sản phẩm, trả về 204 |

Product không có ngày nhập / hạn sử dụng: cùng 1 product nhập nhiều lần thì mỗi lần có hạn khác nhau, nên hạn thuộc về **lô** (xem Inventory lot) và được nhập lúc receive PO.

Ví dụ:

```json
POST /api/products
{
  "productCode": "MILK-1L",
  "name": "Sữa 1L",
  "price": 1.20,
  "categoryId": "..."
}
```

Response có thêm `createdAt`, `createdBy`.

### Warehouse

| Method | Endpoint | Mô tả |
|---|---|---|
| GET | `/warehouses` | Danh sách kho, có filter và phân trang |
| GET | `/warehouses/{id}` | Chi tiết kho |
| POST | `/warehouses` | Tạo kho, trùng `warehouseCode` trả về 409 |
| PUT | `/warehouses/{id}` | Cập nhật kho |
| DELETE | `/warehouses/{id}` | Xóa kho, trả về 204 |

### Supplier

| Method | Endpoint | Mô tả |
|---|---|---|
| GET | `/suppliers` | Danh sách nhà cung cấp, có filter và phân trang |
| GET | `/suppliers/{id}` | Chi tiết nhà cung cấp |
| POST | `/suppliers` | Tạo nhà cung cấp |
| PUT | `/suppliers/{id}` | Cập nhật nhà cung cấp |
| DELETE | `/suppliers/{id}` | Xóa nhà cung cấp, trả về 204 |

### Purchase Order

| Method | Endpoint | Mô tả |
|---|---|---|
| GET | `/purchase-orders?status=&supplierId=&warehouseId=` | Danh sách đơn nhập, có phân trang |
| GET | `/purchase-orders/{id}` | Chi tiết đơn nhập |
| POST | `/purchase-orders` | Tạo đơn nhập (có thể kèm items) |
| POST | `/purchase-orders/{id}/items` | Thêm item vào đơn |
| POST | `/purchase-orders/{id}/receive` | Nhận hàng vào lô, cập nhật tồn kho |
| POST | `/purchase-orders/{id}/receive/retry` | Người nhận ban đầu gửi lại phiếu đang `RECEIVING`. Không cần body |

Tạo đơn:

```json
POST /api/purchase-orders
{
  "supplierId": "...",
  "warehouseId": "...",
  "items": [
    { "productId": "...", "quantity": 100, "unitCost": 500 }
  ]
}
```

Thêm item:

```json
POST /api/purchase-orders/{id}/items
{
  "productId": "...",
  "quantity": 100,
  "unitCost": 500
}
```

Nhận hàng:

```json
POST /api/purchase-orders/{id}/receive
{
  "items": [
    { "productId": "...", "lotNumber": "LOT-2026-12-A", "expiryDate": "2027-06-30" },
    { "productId": "...", "lotNumber": "LOT-2026-12-B" }
  ]
}
```

- Mỗi item của PO đúng 1 dòng: số lô (`lotNumber`, bắt buộc, tối đa 100 ký tự) và hạn sử dụng (`expiryDate`, `yyyy-MM-dd`, không bắt buộc, `null` là hàng không hết hạn). Số lượng lấy từ item của PO, không gửi lại
- Thiếu dòng cho 1 item (`Missing lot for product ...`) hoặc gửi product không có trong PO (`Product ... is not in this purchase order`) -> 400
- Thiếu `lotNumber`, hạn đã qua (`Expiry date must not be in the past`), 1 product xuất hiện 2 lần, `items` rỗng hoặc không có body -> 400, chặn ở controller
- Người nhận (`receivedBy`) là user đang đăng nhập, lấy từ token, client không tự gửi được
- Giới hạn: 1 item nhận vào đúng 1 lô, chưa hỗ trợ tách 1 item thành nhiều lô

### Inventory

| Method | Endpoint | Mô tả |
|---|---|---|
| GET | `/inventory?warehouseId=&productId=` | Xem tồn kho, có phân trang, cả hai tham số đều không bắt buộc |

### Inventory lot

| Method | Endpoint | Mô tả |
|---|---|---|
| GET | `/inventory-lots?warehouseId=&productId=&lotNumber=&expiryBefore=` | Tồn kho theo lô, có phân trang, mặc định FEFO |

- Lô xác định bởi `(warehouse, product, lotNumber)`, unique key `uk_inventory_lot_warehouse_product_lot`. Cùng số lô ở 2 product khác nhau là 2 lô khác nhau
- Receive vào lô đã có: cùng hạn thì cộng số lượng vào lô đó; khác hạn (kể cả 1 bên `null`) -> 409, `data` có `productId`, `lotNumber`, `existingExpiryDate`, `receivedExpiryDate`, cả lần receive bị rollback
- Tổng số lượng các lô của `(warehouse, product)` luôn bằng `inventory.quantity`
- Sort mặc định `expiryDate,asc` với `NULLS LAST`: lô hết hạn sớm nhất lên đầu, lô không có hạn xếp cuối (MySQL mặc định để NULL lên đầu khi ASC)

### Stock Movement

| Method | Endpoint | Mô tả |
|---|---|---|
| GET | `/stock-movements?warehouseId=&productId=&movementType=` | Lịch sử biến động, có phân trang, mới nhất trước |
| GET | `/stock-movements/{id}` | Chi tiết một biến động |

Mỗi stock movement gắn với lô đã nhận (`lotId`, `lotNumber`, `expiryDate` trong response).

Inventory, inventory lot và Stock Movement **không có API ghi**. Đây là dữ liệu phát sinh từ nghiệp vụ (receive PO). Nếu cho phép client tự tạo stock movement thì client có thể tự tăng tồn kho tùy ý.

### Base entity và người tạo / thời gian tạo

Mọi entity kế thừa `BaseEntity` (`@MappedSuperclass`): `id` (UUID), `createdAt`, `createdBy`, `updatedAt`, `updatedBy`. Dữ liệu nền xóa mềm (Category / Product / Warehouse / Supplier) kế thừa thêm `SoftDeleteEntity` (`isDeleted`).

Các cột audit được điền tự động bằng Spring Data JPA Auditing (`@EnableJpaAuditing` trong `JpaAuditingConfig`, `AuditingEntityListener` trên `BaseEntity`):

- `createdAt` / `updatedAt`: thời điểm insert / update
- `createdBy` / `updatedBy`: **username** của người đang đăng nhập (`SecurityAuditorAware` đọc từ `SecurityContext`, chính là `sub` của JWT). Lưu username (String) thay vì FK tới `users`: không cần JOIN, và hợp với hướng tách service sau này (service khác không có bảng `users`)
- Không có người đăng nhập (đăng ký tài khoản, `data.sql`, test gọi thẳng service) -> `createdBy` = `null`. Không dùng giá trị giả như `"system"` để không trùng với username thật

Response của category, product, warehouse, supplier, purchase order (và item), inventory, stock movement đều có `createdAt` và `createdBy`. `StockMovement.performedBy` (id user) vẫn giữ vì là dữ liệu nghiệp vụ của API; `PurchaseOrder.receivedBy` (`{ id, username }`) / `receivedAt` khác nghĩa với `createdBy` (người tạo PO khác người nhận hàng). Cả hai là cột thường, không có FK: bảng `users` nằm ở schema `wms_identity`, id và username được chép từ token lúc receive.

## Business rules

### Vòng đời Purchase Order

1. `PENDING` cho phép thêm item. Khi nhận, Purchasing khóa PO, kiểm tra lô, lấy số lượng từ đơn và lưu phiếu vào `pending_receipt` cùng trạng thái `RECEIVING`. Giao dịch này kết thúc trước khi gọi Inventory.
2. Inventory dùng ID đơn làm mã phiếu vì mỗi PO chỉ nhận một lần. Khóa chính của `inventory_receipts` ngăn hai giao dịch cùng xử lý một mã. Ghi phiếu, cộng tổng, cộng lô và ghi biến động nằm trong cùng một giao dịch MySQL. Cùng mã và cùng dữ liệu trả lại xác nhận cũ, khác dữ liệu bị từ chối.
3. Khi nhận đúng mã xác nhận, Purchasing khóa lại đơn, ghi `RECEIVED`, người nhận, thời điểm xác nhận và xóa phiếu tạm. Nếu Inventory từ chối vì lô cùng số có hạn khác, toàn bộ giao dịch kho rollback và PO về `PENDING` để sửa.
4. Nếu mất kết nối hoặc chưa ghi được xác nhận, đơn giữ `RECEIVING` và chặn sửa item. Người nhận ban đầu có thể gửi lại cùng nội dung hoặc gọi `POST /api/purchase-orders/{id}/receive/retry` để dùng phiếu đã lưu. Kiểm tra trạng thái đơn trước khi thử lại. Chưa có tác vụ tự động thử lại.

- PO đã `RECEIVED` không thể thêm item hay receive lại (409).
- PO phải có ít nhất một item mới được receive (400).
- Receive phải chỉ rõ lô cho từng item; số lô đã có với hạn khác -> 409 (xem Inventory lot).
- `quantity` phải lớn hơn 0, `unitCost` không được âm (400).
- Mỗi product chỉ có 1 item trong PO (400): trùng ngay trong request tạo PO bị chặn ở controller bằng constraint `@UniqueProductIds` (`detail`: `items: Each product can appear only once in a purchase order`); thêm item trùng với item đã lưu trong PO thì service kiểm tra (cần dữ liệu DB), message `Product already exists in this purchase order`.
- Nguyên tắc: controller (Bean Validation) kiểm tra input thuần, service chỉ kiểm tra nghiệp vụ cần dữ liệu DB (404, 409, trạng thái PO, trùng với dữ liệu đã lưu).
- Purchasing kiểm tra `supplierId` cục bộ, `warehouseId` qua Inventory và `productId` qua Catalog. ID không tồn tại trả 404.
- `receivedBy` không nhận từ client: lấy theo username trong token của người gọi receive.

### Transaction và concurrency

Hai lần khóa PO chỉ bao quanh các thay đổi cục bộ. Nhiều yêu cầu có thể gửi cùng phiếu sang Inventory, nhưng chỉ một lần cộng kho và một yêu cầu chuyển PO sang `RECEIVED`. Các yêu cầu còn lại nhận 409.

Receive cộng tồn kho cho mọi item của PO bằng **1 câu upsert** (`InventoryRepositoryCustomImpl.addQuantities`):

```sql
INSERT INTO inventory (id, warehouse_id, product_id, quantity, created_at, created_by, updated_at, updated_by)
VALUES (?, ?, ?, ?, ?, ?, ?, ?), ...
AS incoming
ON DUPLICATE KEY UPDATE quantity = inventory.quantity + incoming.quantity,
                        updated_at = incoming.updated_at, updated_by = incoming.updated_by
```

- Dòng inventory `(warehouse_id, product_id)` chưa có thì được tạo, có rồi thì cộng thêm. MySQL tự kiểm tra unique key `uk_inventory_warehouse_product`: transaction đầu INSERT dòng mới, transaction sau gặp trùng key thì chờ lock của dòng đó rồi cộng vào giá trị mới nhất. Không lost update, không trùng dòng, không lỗi 500.
- Cách cũ (`SELECT ... FOR UPDATE` rồi INSERT nếu chưa có) bị race khi dòng inventory chưa tồn tại: không có dòng để lock, hai transaction cùng INSERT và MySQL báo deadlock (gap lock) hoặc trùng unique.
- Các dòng VALUES được sắp theo `product_id`, nên mọi transaction lock theo cùng thứ tự, tránh deadlock khi hai PO nhiều item cùng chạm các product giống nhau.
- Là native SQL nên `id` (UUID) và các cột audit (`created_at` / `created_by` khi tạo dòng mới, `updated_at` / `updated_by`) được gán trong Java, không qua `@GeneratedValue` / JPA Auditing. Cú pháp `AS incoming` cần MySQL 8.0.19 trở lên (`VALUES(col)` đã deprecated).

Lô được cộng theo cùng cách, ngay sau inventory (`InventoryLotRepositoryCustomImpl.addLotQuantities`, unique key `(warehouse_id, product_id, lot_number)`, VALUES sắp theo `product_id` rồi `lot_number`). Thứ tự này quan trọng: dòng inventory của `(warehouse, product)` đã bị lock trước, nên 2 receive cùng product vào cùng kho chạy lần lượt trước khi chạm tới lô, không deadlock ở bảng lô. `ON DUPLICATE KEY UPDATE` chỉ cộng `quantity`, không ghi đè `expiry_date`; sau upsert, service đọc lại các lô (`FOR UPDATE`) và so hạn sử dụng, lệch thì ném 409 và rollback toàn bộ.

Catalog kiểm tra tất cả ID sản phẩm của PO trong một truy vấn có khóa đọc. Purchasing ghi PO và item theo JDBC batch khi commit.

Test concurrency (`./mvnw test -Pmysql-tests`, cần MySQL thật) chạy nhiều thread receive cùng lúc, cả khi inventory đã có lẫn chưa có, và kiểm tra tồn kho = tổng, đúng 1 dòng inventory, đủ stock movement, tổng các lô = tồn kho. Có thêm test nhận song song vào cùng 1 lô mới (đúng 1 dòng lô, số lượng = tổng) và cùng số lô nhưng khác hạn (request sau 409, rollback, PO vẫn `PENDING`).

## Xử lý lỗi

Mọi lỗi nghiệp vụ là `AppException` (mang `HttpStatus`, `message` và `data` tùy chọn). `GlobalExceptionHandler` có **1 handler** cho `AppException`: status lấy từ exception, ghi ra response thống nhất:

```json
{
  "timestamp": "2026-10-20T10:00:00",
  "status": 409,
  "error": "Conflict",
  "message": "Cannot receive: purchase order is not PENDING",
  "path": "/api/purchase-orders/.../receive",
  "detail": [],
  "data": { "purchaseOrderId": "...", "status": "RECEIVED" }
}
```

- `detail`: danh sách lỗi theo field khi validate input thất bại (`field: message`), rỗng với lỗi nghiệp vụ
- `data`: chỉ có khi exception mang dữ liệu (hiện tại: 409 khi thêm item / receive PO không còn `PENDING` trả status hiện tại; 409 khi receive vào lô đã có với hạn khác trả cả 2 hạn), không có thì field này không xuất hiện trong JSON
- 5 exception bên dưới là lớp con mỏng của `AppException`, chỉ cố định status, nên service vẫn viết `throw new ResourceNotFoundException("...")`. Case mới cùng status không cần class mới: `throw new AppException(HttpStatus.XXX, "...", data)`

| `ResourceNotFoundException` | 404 | Resource được tham chiếu không tồn tại (kể cả sản phẩm hoặc kho đã xóa mềm) |
| `BadRequestException` | 400 | Dữ liệu đúng định dạng nhưng sai quy tắc cần dữ liệu DB (vd receive PO rỗng, receive thiếu lô cho 1 item) |
| `InvalidStateException` | 409 | Trạng thái hiện tại không cho phép thao tác: PO không còn `PENDING` (`data` có status), lô đã có với hạn khác (`data` có 2 hạn) |
| `ResourceDuplicateException` | 409 | Trùng dữ liệu unique (ví dụ `warehouseCode`, `name` của category) |
| `AppException` | 503 | Không liên lạc được với service cần thiết hoặc thiếu xác nhận nhập hàng |
| `ResourceInUseException` | 409 | Xóa resource đang được dùng (category còn product, product / warehouse còn tồn kho, supplier / product trong PO `PENDING`) |
| `BadCredentialsException` | 401 | Login sai username hoặc password, message luôn là `Invalid username or password` |
| Thiếu / sai token | 401 | Trả bởi `SecurityErrorHandler` trước khi vào controller, message `Authentication is required` |
| Không đủ quyền | 403 | `STAFF` gọi endpoint chỉ dành cho `ADMIN`, message `You do not have permission to access this resource` |
| `AccessDeniedException` | 403 | Bị từ chối bên trong controller / service (vd `@PreAuthorize` sau này), cùng message như trên thay vì rơi vào 500 |
| Lỗi khác | 500 | Lỗi không lường trước, có ghi log |

## Cấu trúc project

Build toàn bộ 8 module từ thư mục gốc bằng `./mvnw clean verify`.

```text
pom.xml                    Parent + aggregator: version Spring Boot / Spring Cloud / thư viện, danh sách module
libs/common-web/           JWT, xử lý lỗi, phân trang và REST client
|   `-- com/hung/wms/common/
|       |-- dto/response/  ErrorResponse, PageResponse
|       |-- exception/     AppException + 5 lớp con, GlobalExceptionHandler
|       |-- validation/    OnCreate, MaxBytes
|       `-- security/      AuthenticatedUser, JwtAuthenticationFilter, JwtService (verify), SecurityErrorHandler 401/403, auditor
libs/common-jpa/           BaseEntity, repository cơ sở, specification, JPA auditing, ModelMapper
api-gateway/               Spring Cloud Gateway Server Web MVC, cổng 8080, route tĩnh + kiểm tra JWT
services/
|-- identity-service/      Cổng 8081, schema wms_identity: auth/, user/, ký JWT (JwtIssuer)
|-- catalog-service/       Cổng 8082, schema wms_catalog, quản lý category/ và product/
|-- inventory-service/     Cổng 8083, schema wms_inventory, quản lý warehouse/, inventory/ và stockmovement/
`-- purchasing-service/    Cổng 8084, schema wms_purchasing, quản lý supplier/ và purchaseorder/
infra/docker-compose.yml   MySQL cho local
docs/                      Kế hoạch, sơ đồ DB
postman/                   Collection chạy qua gateway
```

Bên trong Purchasing:

```text
services/purchasing-service/src/main/java/com/hung/wms/
|-- PurchasingServiceApplication.java
|-- supplier/
|-- purchaseorder/    PO, item, receive, validation trùng product
`-- common/
    |-- config/       OpenAPI
    `-- security/     WebSecurityConfig (quy tắc ADMIN / STAFF)

services/purchasing-service/src/main/java/com/hung/wms/<feature>/
|-- controller/
|-- service/
|   `-- impl/
|-- repository/
|   |-- specification/  Khi feature có search
|   `-- custom/         Khi feature có native SQL
|-- entity/
|-- dto/
|   |-- request/
|   `-- response/
|-- mapper/
`-- config/, enums/, validation/ khi feature sử dụng
```

Luồng xử lý: `Controller -> Service -> Repository -> Entity`. Business rule nằm ở Service, Controller nhận request và trả response. Mỗi feature chỉ truy cập repository của mình; feature khác gọi qua service. Các service tra cứu và kiểm tra sử dụng được tách khỏi service CRUD để tránh vòng phụ thuộc bean.

ModelMapper giữ cấu hình STRICT và skip null; từng feature đăng ký mapping riêng qua `ModelMapperCustomizer`. Catalog, Inventory và Purchasing dùng chung các lớp cơ sở trong `common-jpa`. Entity nghiệp vụ và repository cụ thể thuộc từng ứng dụng.

## Chưa có

- API quản lý user và đổi role
- Swagger gộp qua gateway
- Integration test chạy không cần MySQL (test concurrency hiện vẫn cần MySQL thật)
