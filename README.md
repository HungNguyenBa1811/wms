# WMS - Warehouse Management System

Hệ thống quản lý kho gồm backend Spring Boot và giao diện web React. Project tập trung vào business logic nhập hàng, tính nhất quán của tồn kho, transaction và xử lý concurrency, không chỉ dừng ở CRUD.

## Tính năng

- CRUD Category, Product, Warehouse, Supplier (DELETE là xóa mềm, chặn xóa khi còn được dùng)
- Purchase Order: tạo đơn, thêm item, nhận hàng (receive)
- Purchasing điều phối nhận hàng. Inventory ghi phiếu, tồn theo lô và biến động trong một giao dịch, mỗi PO chỉ cộng kho một lần.
- Quản lý theo lô: số lô và hạn sử dụng nhập lúc nhận hàng, xem tồn theo lô sắp xếp FEFO (hết hạn trước lên trước)
- Upsert nguyên tử theo kho, sản phẩm và số lô khi nhiều PO nhập đồng thời
- Xem tồn kho theo kho / sản phẩm / lô
- Xem lịch sử biến động kho (audit trail), xuất CSV
- Purchasing và Inventory trao đổi phiếu nhận qua RabbitMQ với outbox và inbox, `ADMIN` hoặc `MANAGER` đối soát khi quá hạn
- Báo cáo nhập kho, tồn theo kho, tồn theo hạn sử dụng và nhà cung cấp
- Message của API, tiêu đề CSV và giao diện web có tiếng Anh (mặc định) và tiếng Việt
- Xử lý exception tập trung, trả về HTTP status đúng ngữ nghĩa
- Bean Validation cho mọi request body và query param
- Đăng nhập bằng JWT, 4 role cố định cho quản trị, quản lý, thu mua và kho
- Swagger UI tại `/swagger-ui.html`

## Công nghệ

- Java 17
- Spring Boot 4.1.1 (Web, Data JPA, Security, Validation)
- Spring Cloud Gateway, Eureka và LoadBalancer
- RabbitMQ (Spring AMQP)
- Quartz (báo cáo hằng ngày, gửi message còn trong outbox)
- JWT (jjwt 0.12)
- springdoc-openapi (Swagger UI)
- MySQL
- Lombok
- ModelMapper
- Maven (có sẵn Maven Wrapper)
- Frontend dùng React, TypeScript, Vite và Tailwind CSS, xem [frontend/README.md](frontend/README.md)

## Quy ước cấu hình Spring

- Mỗi service đặt cấu hình Spring, bảo mật, ModelMapper và các record `@ConfigurationProperties` trong `<package gốc>.common.config`. Package gốc là nơi chứa lớp `*ServiceApplication`.
- Đăng ký các record mà service cần trong `PropertiesConfig`, rồi truyền qua constructor. Record dùng chung như `JwtProperties` nằm trong `libs/common-web`.

## Yêu cầu

- JDK 17 trở lên
- MySQL 8 và RabbitMQ 4 đang chạy ở local, hoặc Docker để chạy cả hai bằng `infra/docker-compose.yml` kèm theo

Nếu chỉ cần chạy cả hệ thống để xem hoặc demo thì chỉ cần Docker, xem [Chạy bằng Docker](#chạy-bằng-docker).

## Cài đặt và chạy

Gateway giữ nguyên URL của client trong suốt quá trình tách dịch vụ theo Strangler Fig. Cả bốn nhóm nghiệp vụ đã chạy độc lập. Hệ thống gồm 6 tiến trình.

| Tiến trình | Module | Cổng | Database (schema) | Việc |
|---|---|---|---|---|
| Eureka | `discovery-server/` | 8761 | - | Danh bạ service, xem tại `http://localhost:8761` |
| API Gateway | `api-gateway/` | 8080 | - | Cổng vào duy nhất, kiểm tra JWT (401 sớm), chuyển request theo path |
| Identity service | `services/identity-service/` | 8081 | `wms_identity` | User, tạo tài khoản, đăng nhập, ký JWT |
| Catalog service | `services/catalog-service/` | 8082 | `wms_catalog` | Category, Product, kiểm tra sản phẩm cho PO |
| Inventory service | `services/inventory-service/` | 8083 | `wms_inventory` | Kho, tồn, lô, biến động và phiếu nhận |
| Purchasing service | `services/purchasing-service/` | 8084 | `wms_purchasing` | Nhà cung cấp, đơn mua hàng và điều phối nhận hàng |

Client gọi Gateway tại `http://localhost:8080`. Gateway chuyển `/api/auth/**` sang Identity, `/api/categories/**` và `/api/products/**` sang Catalog. Inventory nhận `/api/warehouses/**`, `/api/inventory/**`, `/api/inventory-lots/**`, `/api/stock-movements/**` và `/api/reports/**`. Purchasing nhận `/api/suppliers/**` và `/api/purchase-orders/**`.

Tài liệu chi tiết nằm trong `docs/`:

- [Kiến trúc](docs/architecture.md): các service, cách gọi nhau và nơi xử lý lỗi
- [Nhận hàng](docs/receive-po.md): message đi qua RabbitMQ thế nào, chống cộng trùng và đối soát
- [Chống trùng](docs/duplicate-requests.md): khi request bị gửi lại hoặc đến cùng lúc
- [Kiểm thử](docs/testing.md) và [hiệu năng truy vấn](docs/performance.md)
- [Hạn chế và việc còn lại](docs/known-issues.md)
- [Sơ đồ DB](docs/db/schema-current.dbml)

Nếu nâng cấp từ Mốc 3, chuyển cấu hình local sang `services/purchasing-service/src/main/resources/application-uat.yaml` và đổi URL JDBC theo file mẫu. Nếu có cấu hình ghi đè, thay `wms.services.monolith-url` bằng `wms.services.purchasing-url` trên Gateway, Catalog và Inventory.

### Eureka và cân bằng tải

- Gateway và bốn service đăng ký vào Eureka theo `spring.application.name`. Cấu hình client dùng chung nằm ở [eureka-client.yaml](libs/common-web/src/main/resources/eureka-client.yaml).
- URL trong `wms.services` có hai dạng. `lb://catalog-service` lấy một instance từ Eureka cho mỗi lần gọi. `http://localhost:8082` gọi thẳng một địa chỉ, dùng khi cần chèn proxy để thử lỗi.
- Khi một instance dừng bình thường, nó tự rút khỏi danh bạ. Khi bị tắt đột ngột, các request rơi vào nó trả 503 cho đến khi Eureka loại nó. Đo ngày 24/12 trên máy local, lần dừng có rút đăng ký còn lỗi khoảng 2 giây, lần tắt đột ngột khoảng 26 giây. Gateway và client nội bộ không tự gọi lại request lỗi. Phiếu nhận hàng đi qua RabbitMQ nên không bị ảnh hưởng.
- Catalog, Inventory và Purchasing đều chạy được hai instance dùng chung schema.

Chạy Catalog thứ hai sau khi Catalog đầu đã khởi động xong. Không kèm profile `seed` để giữ dữ liệu đang có.

```bash
java -jar services/catalog-service/target/catalog-service-0.0.1-SNAPSHOT.jar --server.port=8092
```

### Báo cáo nhập kho hằng ngày

Quartz trong Inventory chạy lúc 1 giờ sáng, cộng các biến động `IN` của hôm trước theo kho và sản phẩm rồi ghi vào `daily_inbound_reports`. Đổi giờ bằng `wms.report.daily-inbound-cron`.

| API | Quyền | Việc |
|---|---|---|
| `GET /api/reports/daily-inbound?from=2026-12-01&to=2026-12-24` | Đã đăng nhập | Xem báo cáo, `from` và `to` tính cả hai đầu và có thể bỏ trống. Lọc thêm được `warehouseId`, `productId` |
| `POST /api/reports/daily-inbound?date=2026-12-24` | ADMIN, MANAGER | Tạo lại báo cáo của một ngày |

- Mỗi lần chạy thay toàn bộ dòng của ngày đó nên chạy lại không bị cộng trùng.
- Nếu mọi instance Inventory đều tắt lúc 1 giờ, lượt đó bị bỏ qua và cần gọi API tạo lại.

Dữ liệu mẫu có sẵn báo cáo đến hết hôm qua. Báo cáo hôm nay chỉ có sau 1 giờ sáng mai, hoặc khi `ADMIN` hay `MANAGER` bấm **Generate report** trên trang Daily inbound. Hàng nhận thêm sau lúc tạo chỉ được tính khi tạo lại.

Muốn xem job chạy ngay, khởi động Inventory với `"--wms.report.daily-inbound-cron=0/30 * * * * ?"`.

### Báo cáo tính khi gọi

Các báo cáo dưới đây đọc thẳng dữ liệu hiện tại, mọi tài khoản đã đăng nhập đều xem được. `from` và `to` tính cả hai đầu. Riêng báo cáo nhập kho và nhà cung cấp bắt buộc có cả hai, tối đa 366 ngày.

| API | Service | Kết quả |
|---|---|---|
| `GET /api/reports/inbound?from&to&groupBy=DAY` | Inventory | Tổng nhập theo `DAY`, `WAREHOUSE` hoặc `PRODUCT`, có thể lọc `warehouseId`, `productId`. Hai cách nhóm sau trả 20 dòng lớn nhất |
| `GET /api/reports/stock-summary?productId` | Inventory | Tồn, số sản phẩm và số lô theo kho |
| `GET /api/reports/expiry?warehouseId` | Inventory | Tồn đã hết hạn, còn 0-30, 31-60, 61-90, trên 90 ngày và không có hạn |
| `GET /api/stock-movements/export` | Inventory | CSV các biến động, cùng bộ lọc với danh sách, tối đa 10.000 dòng. File có mã kho và ID sản phẩm, chưa có tên sản phẩm vì tên nằm ở Catalog |
| `GET /api/purchase-orders/reports/suppliers?from&to` | Purchasing | Số đơn, số đơn đã nhận, giá trị và thời gian trung bình từ lúc tạo đến lúc nhận, tính trên đơn tạo trong kỳ |

### Tài khoản nhân viên

| API (chỉ ADMIN) | Việc |
|---|---|
| `GET /api/auth/staff` | Danh sách nhân viên có phân trang, lọc bằng `?role=MANAGER` |
| `PUT /api/auth/staff/{id}/role` | Đổi vai trò bằng `{"role":"PURCHASING_STAFF"}`. Không cấp ADMIN |
| `PUT /api/auth/staff/{id}/lock` | Khóa hoặc mở khóa bằng `{"locked": true}` |
| `PUT /api/auth/staff/{id}/password` | Đặt lại mật khẩu bằng `{"newPassword": "..."}` |

- Tài khoản bị khóa nhận 403 khi đăng nhập đúng mật khẩu. Token đã cấp vẫn dùng được đến khi hết hạn, vì các service chỉ kiểm tra chữ ký.
- Tài khoản `ADMIN` không đổi được qua các API này, kết quả là 404.

DB đang giữ dữ liệu cần thêm cột trước khi chạy bản này.

```sql
ALTER TABLE wms_identity.users ADD COLUMN is_locked BIT(1) NOT NULL DEFAULT 0;
```

### Gửi lại request tạo mới

`POST /api/purchase-orders` và `POST /api/suppliers` nhận header `Idempotency-Key` là một UUID do bên gọi cấp. Giao diện sinh khóa khi mở biểu mẫu và giữ nguyên khi bấm lưu lại.

- Cùng khóa và cùng nội dung: trả lại bản ghi đã tạo, không tạo thêm.
- Cùng khóa nhưng khác nội dung: 409 với `code` là `REQUEST_KEY_REUSED`.
- Request đầu bị từ chối thì khóa dùng lại được. Không gửi khóa thì mỗi lần gọi tạo một bản ghi mới.
- Cách hoạt động nằm trong [Chống trùng khi request bị gửi lại](docs/duplicate-requests.md).

DB đang giữ dữ liệu cần thêm bảng trước khi chạy bản này, nếu không Purchasing không khởi động được.

```sql
CREATE TABLE wms_purchasing.create_requests (
    id VARCHAR(255) NOT NULL PRIMARY KEY,
    payload LONGTEXT NOT NULL,
    resource_id VARCHAR(255) NULL
);
```

### Nhận hàng qua RabbitMQ

`POST /api/purchase-orders/{id}/receive` trả 202 với đơn ở `RECEIVING`. Purchasing gửi phiếu cho Inventory qua RabbitMQ, và đơn tự chuyển sang `RECEIVED` khi có câu trả lời, thường trong khoảng một giây. RabbitMQ hoặc Inventory tắt thì phiếu chờ và tự đi tiếp khi chạy lại.

- Response của đơn có `receiptOverdue` và `lastError`. `receiptOverdue` là `true` khi quá 5 phút chưa có câu trả lời, hoặc khi Inventory thử nhiều lần vẫn lỗi.
- Với đơn quá hạn, người nhận ban đầu gửi lại được, hoặc quản lý (`ADMIN`, `MANAGER`) đối soát với Inventory. Đã ghi kho thì đơn thành `RECEIVED`, chưa ghi thì về `PENDING`.
- Lô bị từ chối vì khác hạn thì đơn về `PENDING`, `lastError` ghi lý do.
- Các bước, bảng dữ liệu và cách xem message nằm trong [Nhận hàng](docs/receive-po.md).

DB đang giữ dữ liệu cần chạy [add-messaging.sql](docs/db/add-messaging.sql) một lần bằng tài khoản có quyền tạo bảng trước khi chạy bản này, nếu không Purchasing và Inventory không khởi động được. Nên chạy khi không còn đơn nào ở `RECEIVING`.

Số lô nay được viết hoa, bỏ khoảng trắng hai đầu và so sánh chính xác từng ký tự. DB đang giữ dữ liệu cần chạy thêm lệnh dưới khi không còn PO nào ở `RECEIVING`. Lệnh `UPDATE` báo trùng khóa nghĩa là có hai lô chỉ khác khoảng trắng, cần gộp bằng tay trước.

```sql
UPDATE wms_inventory.inventory SET lot_number = UPPER(TRIM(lot_number));
ALTER TABLE wms_inventory.inventory
    MODIFY lot_number VARCHAR(100) COLLATE utf8mb4_0900_bin NOT NULL;
```

### Quartz khi chạy nhiều instance

Lịch của Inventory và Purchasing nằm trong các bảng `QRTZ_*` của schema từng service. Các instance dùng chung schema tự chia việc, mỗi lượt chỉ một instance chạy. Khi một instance chết, instance còn lại nhận tiếp, đo ngày 25/12 trên máy local khoảng 18 giây.

- Thêm instance chỉ cần đổi cổng, không bật profile `seed`. Không cần thêm service hay cấu hình Quartz.
- Đồng hồ các máy phải lệch nhau dưới một giây.
- Cấu hình chung là [quartz-cluster.yaml](libs/common-jpa/src/main/resources/quartz-cluster.yaml). Script tạo bảng là bản riêng, vì script mặc định của Quartz xóa bảng mỗi lần khởi động.

### Frontend

The [React frontend](frontend/README.md) supports a dashboard, sign-in, password changes, staff accounts, master data, purchase orders, inventory lots and reports, in English and Vietnamese. Every public operation of the API is available there. Start the backend first, then run these commands with Node.js 22.12 or later.

```bash
cd frontend
npm ci
npm run dev
```

Open the URL printed by Vite, normally `http://localhost:5173`. The dev server proxies `/api` to the gateway on port 8080. See the [frontend handoff](frontend/HANDOFF.md) and [API plan](frontend/API_PLAN.md) for current coverage and next steps.

### Kiểm tra dữ liệu giữa các ứng dụng

- Khi tạo PO, Purchasing kiểm tra kho qua Inventory và gửi danh sách sản phẩm tới Catalog. Chỉ ID được lưu bên ngoài schema sở hữu dữ liệu. ID thiếu hoặc đã xóa trả 404.
- Khi xóa sản phẩm, Catalog khóa sản phẩm rồi hỏi Purchasing về các đơn đang mở. Nếu không có đơn đang mở, Catalog hỏi Inventory về tồn kho. Thứ tự này đảm bảo đơn đã nhận có tồn kho được ghi trước khi kiểm tra. Khi xóa kho, Inventory khóa kho, kiểm tra tồn và hỏi Purchasing về đơn đang mở.
- Trước khi kiểm tra, `OrderReferenceService` ghi các ID đang dùng vào bảng `order_references` và xóa sau khi giao dịch tạo PO hoặc thêm item kết thúc. Mọi instance Purchasing đều đọc bảng này. Dòng còn sót do service chết giữa chừng hết hiệu lực sau 5 phút. Nếu thao tác xóa đã kiểm tra trước, truy vấn có khóa đọc bên Catalog hoặc Inventory sẽ chờ xóa xong.
- API nội bộ không có route trên Gateway và yêu cầu JWT hợp lệ. Các endpoint kiểm tra sử dụng để xóa và `GET /internal/receipts/{orderId}` để đối soát yêu cầu ADMIN hoặc MANAGER. Lệnh nhập hàng không đi qua REST mà qua RabbitMQ. Các URL nằm trong `wms.services`. Timeout kết nối là 1 giây, timeout đọc là 3 giây. Gateway chờ đọc tối đa 6 giây.

### Chạy trên máy local

1. Clone project

   ```bash
   git clone https://github.com/HungNguyenBa1811/wms.git
   cd wms
   ```

2. MySQL và RabbitMQ

   Bốn service dùng chung một MySQL và tự tạo schema riêng nếu tài khoản có quyền (`createDatabaseIfNotExist=true`). Có thể tạo sẵn các schema trong bảng trên và cấp quyền cho từng tài khoản tương ứng.

   Với Docker, dùng tài khoản local `wms` / `wms`. [Script khởi tạo](infra/init.sql) cấp quyền trên bốn schema và bốn schema test khi volume còn trống. Với volume đã tồn tại, chạy script bằng tài khoản quản trị trên MySQL local.

   ```bash
   docker compose -f infra/docker-compose.yml up -d
   ```

   Lệnh này chạy cả RabbitMQ ở cổng 5672 với tài khoản mặc định `guest` / `guest`, không cần cấu hình thêm. Nếu đã có MySQL riêng thì chỉ chạy `up -d rabbitmq`. Dùng RabbitMQ khác thì đặt `spring.rabbitmq.*` trong `application-uat.yaml` của Purchasing và Inventory.

3. Tạo file cấu hình local cho từng module

   Copy file `application-uat.example.yaml` thành `application-uat.yaml` trong 5 thư mục sau rồi điền username / password MySQL và khóa ký JWT:

   - `services/purchasing-service/src/main/resources/`
   - `services/identity-service/src/main/resources/`
   - `services/catalog-service/src/main/resources/`
   - `services/inventory-service/src/main/resources/`
   - `api-gateway/src/main/resources/` (chỉ có `jwt.secret`)

   **`jwt.secret` phải giống nhau ở cả 5 file** (HS512, khóa dùng chung): identity ký token, gateway, catalog, inventory và Purchasing chỉ verify. Tạo khóa bằng `openssl rand -base64 64`. Các file `application-uat.yaml` đã nằm trong `.gitignore`. Thời hạn token đặt ở `jwt.expiration` trong `application.yaml` của identity (mặc định `10d`).

   File mẫu của Purchasing và Inventory còn có `spring.datasource.hikari.data-source-properties.rewriteBatchedStatements: true`: driver MySQL gộp 1 JDBC batch thành 1 câu INSERT nhiều dòng. Nên giữ, thiếu cờ này thì batch của Hibernate vẫn chạy nhưng driver gửi từng câu một.

   Cấu hình chung trong `services/purchasing-service/src/main/resources/application.yaml`:

   - `spring.jpa.open-in-view: false`: mọi query chạy trong transaction của service, không lazy load ở tầng controller / JSON
   - `hibernate.jdbc.batch_size: 50`, `order_inserts`, `order_updates`: INSERT / UPDATE được gom thành JDBC batch khi flush (dùng ở tạo PO và receive)

4. Build và chạy

   ```bash
   # Build mọi module từ root (gồm test)
   ./mvnw clean verify
   # Cài thư viện nội bộ vào Maven local trước khi chạy riêng từng module
   ./mvnw install -pl libs/common-web,libs/common-jpa,libs/common-messaging -am -DskipTests

   # Mỗi lệnh 1 terminal (Windows: mvnw.cmd)
   ./mvnw spring-boot:run -pl discovery-server
   # Lần đầu, bốn service có DB cần thêm "-Dspring-boot.run.profiles=uat,seed" để tạo bảng và nạp dữ liệu mẫu
   ./mvnw spring-boot:run -pl services/identity-service
   ./mvnw spring-boot:run -pl services/catalog-service
   ./mvnw spring-boot:run -pl services/inventory-service
   ./mvnw spring-boot:run -pl services/purchasing-service
   ./mvnw spring-boot:run -pl api-gateway
   ```

   Hoặc chạy 6 class `DiscoveryServerApplication`, `InventoryServiceApplication`, `IdentityServiceApplication`, `CatalogServiceApplication`, `PurchasingServiceApplication`, `ApiGatewayApplication` trong IntelliJ. Nên chạy Eureka trước. Service lên trước sẽ tự đăng ký lại sau vài giây. Request tới service chưa đăng ký trả 503.

### Chạy bằng Docker

[compose.yaml](compose.yaml) dựng cả hệ thống trên một máy: MySQL, RabbitMQ, Eureka, bốn service, Gateway và frontend. Không cần cài JDK, Node.js hay MySQL. Cần khoảng 3 GB RAM trống và 8 GB ổ đĩa. Nó không đụng tới MySQL và các tiến trình đang chạy ở local.

1. Tạo file `.env` ở thư mục gốc, chạy một lần trong Git Bash. File này đã nằm trong `.gitignore`. `tr` bỏ ký tự xuống dòng mà `openssl` trên Windows chèn vào, thiếu bước này các service không đọc được khóa.

   ```bash
   {
     echo "JWT_SECRET=$(openssl rand -base64 64 | tr -d '\r\n')"
     echo "RABBITMQ_PASSWORD=$(openssl rand -hex 16 | tr -d '\r\n')"
     echo "DB_PASSWORD=$(openssl rand -hex 16 | tr -d '\r\n')"
   } > .env
   ```

   Giữ nguyên `DB_PASSWORD` và `RABBITMQ_PASSWORD` sau lần chạy đầu, vì MySQL và RabbitMQ chỉ nhận mật khẩu lúc tạo volume. File `.env` từ bản trước thiếu `RABBITMQ_PASSWORD` thì thêm riêng dòng đó.

2. Nạp dữ liệu mẫu. Lệnh build image, tạo bảng rồi tự kết thúc khi cả bốn service báo `exited with code 0`. Lần đầu mất vài phút để tải và build.

   ```bash
   docker compose -f compose.yaml -f compose.seed.yaml up --build identity-service catalog-service inventory-service purchasing-service
   ```

   **Mỗi lần chạy lệnh này, mọi dữ liệu trong Docker bị xóa và nạp lại từ đầu.**

3. Chạy hệ thống, rồi mở `http://localhost:8088` và đăng nhập bằng [tài khoản mẫu](#lưu-ý-về-dữ-liệu).

   ```bash
   docker compose up -d --build --wait
   ```

| Việc | Lệnh |
|---|---|
| Dừng, giữ dữ liệu | `docker compose down` |
| Cập nhật sau khi sửa code | `docker compose up -d --build --wait` |
| Xem log một service | `docker compose logs -f purchasing-service` |
| Chạy hai instance Catalog | `docker compose up -d --wait --scale catalog-service=2` |
| Xóa cả dữ liệu | `docker compose down -v` |

- Chỉ cổng 8088 và giao diện RabbitMQ ở cổng 15672 được mở, và chỉ máy này truy cập được. Frontend và API dùng chung cổng đó, nên Postman đặt `baseUrl` là `http://localhost:8088`. Swagger UI và Eureka dashboard không mở ra ngoài.
- Bảng được đối chiếu với entity như khi chạy local. Sau khi thêm cột, chạy lệnh SQL đi kèm hoặc nạp lại dữ liệu mẫu.

  ```bash
  docker compose exec mysql sh -c 'mysql -uwms -p$MYSQL_PASSWORD'
  ```

- [.dockerignore](.dockerignore) loại các file `application-*.yaml`, nên cấu hình riêng ở local không nằm trong image.

### Lưu ý về dữ liệu

Dữ liệu cũ trong `wms` không được tự động chuyển sang các schema mới, kể cả `wms_purchasing`. Sao lưu dữ liệu cần giữ trước khi chạy.

Mặc định, khởi động lại **giữ nguyên dữ liệu**: Hibernate chỉ đối chiếu bảng với entity (`ddl-auto: validate`) và không chạy `data.sql`. Thiếu bảng hoặc cột thì service dừng ngay khi khởi động. Cấu hình chung nằm ở [database.yaml](libs/common-web/src/main/resources/database.yaml).

| Profile | Khi khởi động | Dùng khi |
|---|---|---|
| `uat` (mặc định) | Giữ dữ liệu, chỉ đối chiếu bảng | Chạy lại, thêm instance, thử khôi phục |
| `uat,seed` | **Xóa và tạo lại mọi bảng**, nạp dữ liệu mẫu có ID cố định | Lần đầu, hoặc muốn làm mới dữ liệu thử |

Với file JAR, thêm `"--spring.profiles.active=uat,seed"`. Bật `seed` cho cả bốn service cùng lúc, vì dữ liệu mẫu tham chiếu ID của nhau. Làm mới riêng Inventory sẽ xóa cả lịch sử chống cộng trùng.

**File `application-uat.yaml` tạo từ trước vẫn đè lên mặc định này.** Xóa `spring.sql.init.mode`, `spring.jpa.defer-datasource-initialization` và `spring.jpa.hibernate.ddl-auto` trong cả bốn file, nếu không bảng vẫn bị tạo lại mỗi lần chạy.

Dự án chưa có công cụ migration. Trên DB cần giữ dữ liệu, thay đổi entity phải đi kèm lệnh SQL chạy tay trước khi khởi động bản mới. DB thật mới tạo có thể dựng bảng bằng một lần chạy với `--spring.jpa.hibernate.ddl-auto=update`, rồi thêm tài khoản `ADMIN` đầu tiên bằng SQL. Không dùng `seed` ở đó vì mật khẩu mẫu là công khai.

Dữ liệu mẫu có 17 sản phẩm, 3 kho, 5 nhà cung cấp và 52 đơn trong khoảng hai tháng gần nhất, tính từ lúc nạp. Có lô đã hết hạn và sắp hết hạn, và một đơn `RECEIVING` chờ `ADMIN` hoặc `MANAGER` đối soát.

Các tài khoản có sẵn để thử (chỉ dùng cho môi trường dev):

| Username | Password | Role |
|---|---|---|
| `admin` | `12345678` | `ADMIN` |
| `string` | `stringst` | `ADMIN` |
| `manager` | `staff` | `MANAGER` |
| `purchasing`, `lan` | `staff` | `PURCHASING_STAFF` |
| `warehouse`, `staff`, `minh` | `staff` | `WAREHOUSE_STAFF` |
| `former` | `staff` | `WAREHOUSE_STAFF`, đang bị khóa |

## Chạy test

```bash
./mvnw test
```

- Chạy test của mọi module: `common-web` (verify JWT, chọn ngôn ngữ), `purchasing-service`, `catalog-service`, `inventory-service`, `identity-service` (auth, ký token), `api-gateway` (route + chặn 401, dùng 4 service giả bằng JDK `HttpServer`)
- Mặc định dùng profile `test` (H2 in-memory, MySQL mode), không cần MySQL và không cần `application-uat.yaml`
- Test concurrency gắn `@Tag("mysql")` chạy riêng trên MySQL. Cần cấu hình UAT của Purchasing, Catalog và Inventory. Test tự bật `seed`, bảng trong schema test được tạo lại mỗi lần chạy. Mặc định dùng `wms_purchasing_test`, `wms_catalog_test` và `wms_inventory_test`. Các bộ test mô phỏng lời gọi REST sang service khác.

```bash
./mvnw test -pl services/purchasing-service,services/catalog-service,services/inventory-service -am -Pmysql-tests
```

- [Kịch bản lỗi khi nhận hàng](docs/testing.md#thử-lỗi-luồng-nhận-hàng-trên-docker) chạy cả hệ thống trên Docker: tắt RabbitMQ, tắt Inventory, dừng cưỡng bức giữa chừng, message trùng, message lỗi

## Kiểm thử API bằng Postman

Import file `postman/wms.postman_collection.json` vào Postman. `baseUrl` là gateway (`http://localhost:8080`), cần chạy cả 6 tiến trình. Collection gồm:

- Product API: các case thành công và edge case (trùng code, category không tồn tại, ...)
- Category API: CRUD, filter / phân trang, trùng tên 409, xóa category còn product 409
- Auth: register bằng `ADMIN` (không token -> 401, nhân viên -> 403), login, đổi mật khẩu, token sai / thiếu / sửa chữ ký -> 401, login kèm token hỏng vẫn 200, nhân viên kho sửa sản phẩm -> 403, password quá 72 byte -> 400
- Folder `JWT expiry`: chạy riêng khi server dùng token ngắn hạn, ví dụ `mvnw.cmd spring-boot:run -pl services/identity-service -Dspring-boot.run.arguments=--jwt.expiration=10s`; token hết hạn -> 401. Với `jwt.expiration: 10d` mặc định thì test này được skip
- Purchase order flow: tạo PO, thêm item, các lỗi receive (không body, thiếu lô, product ngoài PO, hạn đã qua, trùng product), receive, receive lần hai, kiểm tra inventory, lô (FEFO, `expiryBefore`, tổng lô = tồn kho), stock movement có lô, PO thứ hai cùng số lô khác hạn (về `PENDING` kèm lý do) rồi cùng hạn (cộng vào lô)
- Collection chưa có request cho báo cáo, xuất CSV và message tiếng Việt
- Collection giả định DB vừa được làm mới bằng profile `seed`: chạy lại lần hai trên cùng DB thì folder Category fail vì tên `Toys` đã tồn tại

## Xác thực và phân quyền

Mọi endpoint ngoài `/api/auth/login` và Swagger đều cần header `Authorization: Bearer <accessToken>`. Thiếu hoặc sai token trả 401, đúng token nhưng không đủ quyền trả 403. Cả hai trả body `ErrorResponse` giống các lỗi khác (do `SecurityErrorHandler` ghi, vì lỗi sinh ra trong security filter chain nên `GlobalExceptionHandler` không bắt được).

Token được kiểm tra 2 lớp: gateway verify chữ ký và hạn, sai thì trả 401 ngay, không chuyển request đi; service nhận request (Purchasing, catalog, inventory, identity) verify lại và tự kiểm tra role. Gọi thẳng cổng 8084 / 8083 / 8082 / 8081 không có token vẫn bị 401. Gateway chỉ xác thực, không kiểm tra role.

| Method | Endpoint | Mô tả |
|---|---|---|
| POST | `/auth/register` | Chỉ `ADMIN`: tạo tài khoản cho nhân viên, người ngoài không tự đăng ký được. Truyền `role` là một trong ba role ngoài ADMIN. Bỏ qua trường này sẽ tạo WAREHOUSE_STAFF. Username 3 đến 50 ký tự, password 8 ký tự trở lên và tối đa 72 byte UTF-8 |
| POST | `/auth/login` | Trả `{ accessToken, tokenType: "Bearer" }` |
| PUT | `/auth/password` | User đang đăng nhập đổi mật khẩu của chính mình: `{ currentPassword, newPassword }`, trả 204. Sai mật khẩu cũ trả 400. Mật khẩu mới theo quy tắc của register |

Các API quản lý nhân viên nằm ở mục [Tài khoản nhân viên](#tài-khoản-nhân-viên).

Mỗi tài khoản có một role cố định trong `wms_identity.users`. Tất cả đều xem được dữ liệu nghiệp vụ của mọi kho.

| Thao tác | ADMIN | MANAGER | PURCHASING_STAFF | WAREHOUSE_STAFF |
|---|:---:|:---:|:---:|:---:|
| Quản lý tài khoản nhân viên | x | – | – | – |
| Quản lý danh mục, sản phẩm và kho | x | x | – | – |
| Thêm, sửa nhà cung cấp | x | x | x | – |
| Xóa nhà cung cấp | x | x | – | – |
| Tạo đơn, thêm sản phẩm vào đơn | x | x | x | – |
| Nhận hàng và gửi lại phiếu của chính mình | x | x | – | x |
| Đối soát đơn quá hạn, tạo lại báo cáo ngày | x | x | – | – |

Mỗi service kiểm tra quyền trong `WebSecurityConfig`, kể cả khi gọi nội bộ. Quyền nhận hàng được kiểm tra trước khi lưu yêu cầu. Đổi role sau đó không hủy phiếu đang chờ. Nếu người nhận mất quyền gửi lại, Manager hoặc Admin có thể đối soát đơn quá hạn.

**Nâng cấp từ hai role**. Sao lưu DB, dừng Identity, chạy [expand-roles.sql](docs/db/expand-roles.sql) một lần rồi khởi động bản mới. Tất cả `STAFF` cũ chuyển thành `WAREHOUSE_STAFF`. Admin phân công lại người phụ trách thu mua và quản lý. Script giữ tài khoản cũ và không tạo tài khoản mẫu. Đăng xuất và đăng nhập lại sau khi nâng cấp. Token `STAFF` cũ bị từ chối ở các API nghiệp vụ.

User nằm trong token: khi login, identity ghi username (`sub`), role (claim `role`) và id user (claim `uid`) vào JWT. Mỗi request, `JwtAuthenticationFilter` (trong `common-web`, dùng chung cho gateway và các service) chỉ verify chữ ký + hạn của token rồi lấy user từ đó, **không query bảng `users`**. Đánh đổi:

- Đổi role chỉ có hiệu lực khi user đăng nhập lại để lấy token mới. Token cũ vẫn mang role cũ cho tới khi hết hạn (`jwt.expiration`, mặc định 10 ngày)
- Đổi mật khẩu không thu hồi token đã phát, token cũ vẫn dùng được tới khi hết hạn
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
- `search` (danh mục): một ô tìm chung. Khớp **tiền tố** mã hoặc khớp "chứa" với các cột: product `name`, warehouse `name`/`location`, supplier `name`/`phone`/`email`, category `name`/`description`
- `from`, `to`: tính cả hai đầu, có thể chỉ gửi một đầu
- Các filter text còn lại (`name`, `description`, `location`, `phone`, `email`, `address`): tìm "chứa"
- Không phân biệt hoa thường và không phân biệt dấu (`ha noi` khớp `Hà Nội`): dựa vào collation mặc định của MySQL `utf8mb4_0900_ai_ci`, không dùng `lower()`
- Ký tự `%` và `_` trong giá trị filter được hiểu đúng nghĩa đen, không phải wildcard

| Endpoint | Filter | Sort mặc định |
|---|---|---|
| `/categories` | `search`, `name`, `description` | `createdAt,desc` |
| `/products` | `search`, `name`, `productCode`, `categoryId`, `priceFrom`, `priceTo` | `createdAt,desc` |
| `/warehouses` | `search`, `warehouseCode`, `name`, `location` | `createdAt,desc` |
| `/suppliers` | `search`, `name`, `phone`, `email`, `address` | `createdAt,desc` |
| `/purchase-orders` | `status` (`PENDING`, `RECEIVING`, `RECEIVED`), `supplierId`, `warehouseId`, `from`, `to` (ngày tạo đơn) | `createdAt,desc` |
| `/inventory` | `warehouseId`, `productId` | `updatedAt,desc` |
| `/inventory-lots` | `warehouseId`, `productId`, `lotNumber` (tiền tố), `expiryBefore` | `expiryDate,asc` rồi `id,asc` (lô không có hạn xếp cuối) |
| `/stock-movements` | `warehouseId`, `productId`, `lotId`, `movementType` (`IN`, `OUT`), `from`, `to` | `createdAt,desc` |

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
| GET | `/purchase-orders?status=&supplierId=&warehouseId=&from=&to=` | Danh sách đơn nhập, có phân trang |
| GET | `/purchase-orders/{id}` | Chi tiết đơn nhập |
| POST | `/purchase-orders` | Tạo đơn nhập (có thể kèm items) |
| POST | `/purchase-orders/{id}/items` | Thêm item vào đơn |
| POST | `/purchase-orders/{id}/receive` | Nhận hàng vào lô. Trả 202, tồn kho cập nhật ngay sau đó |
| POST | `/purchase-orders/{id}/receive/retry` | Người nhận ban đầu gửi lại phiếu quá hạn. Trả 202, không cần body |
| POST | `/purchase-orders/{id}/receive/reconcile` | `ADMIN` hoặc `MANAGER` đối soát PO quá hạn với Inventory. Không cần body |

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
- Hợp lệ thì trả 202 với đơn ở `RECEIVING`. Đọc lại `GET /api/purchase-orders/{id}` tới khi đơn thành `RECEIVED`, hoặc `PENDING` kèm `lastError`
- Người nhận (`receivedBy`) là user đang đăng nhập, lấy từ token, client không tự gửi được
- Giới hạn: 1 item nhận vào đúng 1 lô, chưa hỗ trợ tách 1 item thành nhiều lô

`items` trong response giữ đúng thứ tự lúc nhập, item thêm sau nằm cuối. DB đang giữ dữ liệu cần thêm cột trước khi chạy bản này. Item đã có từ trước được xếp theo thời điểm tạo, item tạo cùng lúc thì không xác định được thứ tự nhập.

```sql
ALTER TABLE wms_purchasing.purchase_order_items ADD COLUMN line_number INT NOT NULL DEFAULT 0;
```

### Inventory

| Method | Endpoint | Mô tả |
|---|---|---|
| GET | `/inventory?warehouseId=&productId=` | Xem tồn kho, có phân trang, cả hai tham số đều không bắt buộc |

Tồn tổng là kết quả chỉ đọc từ `SUM(quantity) GROUP BY warehouse_id, product_id`. Mỗi trang đếm cặp kho và sản phẩm. Khi trùng tiêu chí sắp xếp, API dùng thêm `id` để giữ thứ tự ổn định. ID tổng chuyển từ UUID của dòng tổng cũ sang chuỗi `warehouseId:productId`. Client lưu ID tổng cần tải lại danh sách. `createdAt` và `createdBy` lấy từ lô tạo đầu tiên (phân định bằng ID khi trùng giờ), `updatedAt` là lần cập nhật lô gần nhất.

### Inventory lot

| Method | Endpoint | Mô tả |
|---|---|---|
| GET | `/inventory-lots?warehouseId=&productId=&lotNumber=&expiryBefore=` | Tồn kho theo lô, có phân trang, mặc định FEFO |
| GET | `/inventory-lots/{id}` | Chi tiết một lô |

- Lô xác định bởi `(warehouse, product, lotNumber)`, unique key `uk_inventory_lot_warehouse_product_lot`. Cùng số lô ở 2 product khác nhau là 2 lô khác nhau
- Số lô được bỏ khoảng trắng hai đầu và viết hoa khi nhận và khi tìm: ` lot001 ` và `LOT001` là một lô. Khác dấu là lô khác
- Receive vào lô đã có: cùng hạn thì cộng số lượng vào lô đó; khác hạn (kể cả 1 bên `null`) thì cả lần receive bị rollback, đơn về `PENDING` và `lastError` ghi hạn đang có trong kho
- Mỗi dòng `inventory` lưu số lượng một lô. ID lô được giữ khi chuyển schema.
- Sort mặc định `expiryDate,asc` với `NULLS LAST`: lô hết hạn sớm nhất lên đầu, lô không có hạn xếp cuối (MySQL mặc định để NULL lên đầu khi ASC)

### Stock Movement

| Method | Endpoint | Mô tả |
|---|---|---|
| GET | `/stock-movements?warehouseId=&productId=&lotId=&movementType=&from=&to=` | Lịch sử biến động, có phân trang, mới nhất trước |
| GET | `/stock-movements/export` | Xuất CSV với cùng bộ lọc, quá 10.000 dòng trả 400 |
| GET | `/stock-movements/{id}` | Chi tiết một biến động |

`stock_movements.inventory_id` tham chiếu `inventory.id`. Khi ghi, service lấy cả `product_id` và `warehouse_id` từ lô để lọc lịch sử trực tiếp. Mỗi stock movement gắn với lô đã nhận (`lotId`, `lotNumber`, `expiryDate` trong response).

Inventory, inventory lot và Stock Movement **không có API ghi**. Đây là dữ liệu phát sinh từ nghiệp vụ (receive PO). Nếu cho phép client tự tạo stock movement thì client có thể tự tăng tồn kho tùy ý.

### Base entity và người tạo / thời gian tạo

Mọi entity kế thừa `BaseEntity` (`@MappedSuperclass`): `id` (UUID), `createdAt`, `createdBy`, `updatedAt`, `updatedBy`. Dữ liệu nền xóa mềm (Category / Product / Warehouse / Supplier) kế thừa thêm `SoftDeleteEntity` (`isDeleted`).

Các cột audit được điền tự động bằng Spring Data JPA Auditing (`@EnableJpaAuditing` trong `JpaAuditingConfig`, `AuditingEntityListener` trên `BaseEntity`):

- `createdAt` / `updatedAt`: thời điểm insert / update
- `createdBy` / `updatedBy`: **username** của người đang đăng nhập (`SecurityAuditorAware` đọc từ `SecurityContext`, chính là `sub` của JWT). Lưu username (String) thay vì FK tới `users`: không cần JOIN, và hợp với hướng tách service sau này (service khác không có bảng `users`)
- Không có người đăng nhập (`data.sql`, test gọi thẳng service) -> `createdBy` = `null`. Không dùng giá trị giả như `"system"` để không trùng với username thật

Response của category, product, warehouse, supplier, purchase order (và item), inventory, stock movement đều có `createdAt` và `createdBy`. `StockMovement.performedBy` (id user) vẫn giữ vì là dữ liệu nghiệp vụ của API; `PurchaseOrder.receivedBy` (`{ id, username }`) / `receivedAt` khác nghĩa với `createdBy` (người tạo PO khác người nhận hàng). Cả hai là cột thường, không có FK: bảng `users` nằm ở schema `wms_identity`, id và username được chép từ token lúc receive.

## Business rules

### Vòng đời Purchase Order

1. `PENDING` cho phép thêm item. Khi nhận, Purchasing khóa PO, kiểm tra lô, lấy số lượng từ đơn và lưu phiếu vào `pending_receipt` cùng trạng thái `RECEIVING`. Message cho Inventory được ghi vào `outbox_messages` trong cùng giao dịch này.
2. Inventory dùng ID đơn làm mã phiếu vì mỗi PO chỉ nhận một lần. Khóa chính của `inventory_receipts` ngăn hai giao dịch cùng xử lý một mã. Ghi phiếu, cộng tổng, cộng lô và ghi biến động nằm trong cùng một giao dịch MySQL. Đơn đã có phiếu thì không cộng nữa, Inventory trả lời bằng phiếu đã ghi.
3. Khi nhận `receipt.posted`, Purchasing khóa lại đơn, ghi `RECEIVED`, người nhận, thời điểm xác nhận và xóa phiếu tạm. Nếu Inventory từ chối vì lô cùng số có hạn khác, toàn bộ giao dịch kho rollback và PO về `PENDING` để sửa.
4. Trong lúc chờ, đơn giữ `RECEIVING` và chặn sửa item. Quá 5 phút chưa có câu trả lời thì người nhận ban đầu gửi lại được, hoặc quản lý (`ADMIN`, `MANAGER`) đối soát. Xem [Nhận hàng qua RabbitMQ](#nhận-hàng-qua-rabbitmq).

- PO đã `RECEIVED` không thể thêm item hay receive lại (409).
- PO phải có ít nhất một item mới được receive (400).
- Receive phải chỉ rõ lô cho từng item; số lô đã có với hạn khác thì đơn về `PENDING` kèm lý do (xem Inventory lot).
- `quantity` phải lớn hơn 0, `unitCost` không được âm (400).
- Mỗi product chỉ có 1 item trong PO (400): trùng ngay trong request tạo PO bị chặn ở controller bằng constraint `@UniqueProductIds` (`detail`: `items: Each product can appear only once in a purchase order`); thêm item trùng với item đã lưu trong PO thì service kiểm tra (cần dữ liệu DB), message `Product already exists in this purchase order`.
- Nguyên tắc: controller (Bean Validation) kiểm tra input thuần, service chỉ kiểm tra nghiệp vụ cần dữ liệu DB (404, 409, trạng thái PO, trùng với dữ liệu đã lưu).
- Purchasing kiểm tra `supplierId` cục bộ, `warehouseId` qua Inventory và `productId` qua Catalog. ID không tồn tại trả 404.
- `receivedBy` không nhận từ client: lấy theo username trong token của người gọi receive.

### Transaction và concurrency

Hai lần khóa PO chỉ bao quanh các thay đổi cục bộ. Nhiều yêu cầu nhận cùng một PO phải chờ nhau ở dòng PO, chỉ yêu cầu đầu tiên tạo message. Các yêu cầu cùng nội dung nhận lại đơn hiện tại, khác nội dung nhận 409.

Inventory ghi phiếu, upsert các lô và lưu biến động trong cùng giao dịch. `InventoryLotRepositoryCustomImpl.addLotQuantities` sắp xếp theo sản phẩm rồi số lô trước khi gửi một câu lệnh MySQL 8.0.19+.

```sql
INSERT INTO inventory (id, warehouse_id, product_id, lot_number, expiry_date, quantity,
                       created_at, created_by, updated_at, updated_by)
VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) AS incoming
ON DUPLICATE KEY UPDATE quantity = inventory.quantity + incoming.quantity,
                        updated_at = incoming.updated_at, updated_by = incoming.updated_by
```

Hai PO cùng kho và sản phẩm có thể ghi hai lô độc lập. Khi cùng lô, unique key khiến lượt sau chờ giao dịch trước. Lệnh upsert giữ hạn cũ và khóa dòng đến khi kết thúc giao dịch. Service đọc lại các lô vừa ghi, đối chiếu hạn và rollback toàn bộ khi có xung đột, rồi trả lời từ chối cho Purchasing. Kiểm tra tồn để xóa kho hoặc sản phẩm dùng `EXISTS` trên lô có số lượng dương.

### Chuyển dữ liệu từ hai bảng tồn

Với DB mới dùng cấu hình tạo bảng và seed ở trên. Với DB cần giữ dữ liệu, dừng các tiến trình ghi, sao lưu và chạy [merge-inventory.sql](docs/db/merge-inventory.sql) trong schema Inventory bằng MySQL client. Tài khoản cần quyền tạo routine và sửa bảng. Khởi động lại không kèm profile `seed`.

Script đối chiếu tổng, lô và lịch sử trước khi đổi tên. Nếu có sai lệch, xử lý dữ liệu rồi chạy lại. Bảng tổng cũ được giữ dưới tên `inventory_totals_backup` để đối chiếu. Trước khi mở ghi, kiểm tra số lô, tổng theo kho và sản phẩm, cùng số biến động nối được với lô. MySQL tự commit DDL. Có thể chạy lại script khi bị gián đoạn hoặc khôi phục bản sao lưu cùng bản ứng dụng cũ trước khi mở ghi.

## Xử lý lỗi

Mọi lỗi nghiệp vụ là `AppException` (mang `HttpStatus`, key của message, tham số và `data` tùy chọn). `GlobalExceptionHandler` có **1 handler** cho `AppException`: status lấy từ exception, ghi ra response thống nhất:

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
- `data`: chỉ có khi exception mang dữ liệu (hiện tại: 409 khi thêm item / receive PO không còn `PENDING` trả status hiện tại), không có thì field này không xuất hiện trong JSON
- 5 exception bên dưới là lớp con mỏng của `AppException`, chỉ cố định status, nên service viết `throw new ResourceNotFoundException("product.notFound", id)`. Case mới cùng status không cần class mới: `throw new AppException(HttpStatus.XXX, "key", tham số...)`

| Exception | Status | Khi nào |
|---|---|---|
| `ResourceNotFoundException` | 404 | Resource được tham chiếu không tồn tại (kể cả sản phẩm hoặc kho đã xóa mềm) |
| `BadRequestException` | 400 | Dữ liệu đúng định dạng nhưng sai quy tắc cần dữ liệu DB (vd receive PO rỗng, receive thiếu lô cho 1 item) |
| `InvalidStateException` | 409 | Trạng thái hiện tại không cho phép thao tác: PO không còn `PENDING` (`data` có status), phiếu nhận chưa quá hạn mà đã gửi lại hoặc đối soát |
| `ResourceDuplicateException` | 409 | Trùng dữ liệu unique (ví dụ `warehouseCode`, `name` của category) |
| `AppException` | 503 | Không liên lạc được với service cần thiết |
| `ResourceInUseException` | 409 | Xóa resource đang được dùng (category còn product, product / warehouse còn tồn kho, supplier / product trong PO `PENDING`) |
| `BadCredentialsException` | 401 | Login sai username hoặc password, message luôn là `Invalid username or password` |
| Thiếu / sai token | 401 | Trả bởi `SecurityErrorHandler` trước khi vào controller, message `Authentication is required` |
| Tài khoản bị khóa | 403 | Đăng nhập đúng mật khẩu nhưng tài khoản đã bị `ADMIN` khóa |
| Không đủ quyền | 403 | `MANAGER` gọi endpoint chỉ dành cho `ADMIN`, message `You do not have permission to access this resource` |
| `AccessDeniedException` | 403 | Bị từ chối bên trong controller / service (vd `@PreAuthorize` sau này), cùng message như trên thay vì rơi vào 500 |
| Lỗi khác | 500 | Lỗi không lường trước, có ghi log |

### Ngôn ngữ của message

API trả message theo header `Accept-Language`, hỗ trợ `en` (mặc định) và `vi`. Không gửi header hoặc gửi ngôn ngữ khác thì nhận tiếng Anh.

```bash
curl -H "Accept-Language: vi" http://localhost:8080/api/products
# "message": "Bạn cần đăng nhập"
```

- Giao diện web gửi header này theo ngôn ngữ chọn trong **Settings**. Cách thêm chữ cho giao diện nằm trong [frontend/README.md](frontend/README.md#add-or-change-a-text).
- Được dịch: `message`, `detail`, `lastError` của PO và tiêu đề cột của file CSV. Tên field, `error`, `code`, enum và dữ liệu đã lưu (gồm cột `reason` của biến động kho) giữ nguyên.
- Mỗi service có `i18n/messages.properties` và `i18n/messages_vi.properties`. Message dùng chung nằm ở `i18n/common*.properties` trong `libs/common-web`.
- Thêm message mới: thêm key vào cả hai file, rồi dùng `throw new BadRequestException("key", tham số...)` hoặc `@NotBlank(message = "{key}")`. `MessageFilesTest` báo lỗi khi hai file lệch key hoặc tham số.
- Message có tham số `{0}` phải viết dấu nháy đơn thành `''`.
- DB lưu `lastError` dưới dạng key và tham số. Câu tiếng Anh lưu từ bản cũ được trả nguyên văn.

## Cấu trúc project

Build toàn bộ 9 module từ thư mục gốc bằng `./mvnw clean verify`.

```text
pom.xml                    Parent + aggregator: version Spring Boot / Spring Cloud / thư viện, danh sách module
frontend/                  Giao diện web, cổng 5173 khi chạy dev
libs/common-web/           JWT, xử lý lỗi, ngôn ngữ, phân trang và REST client
|   `-- com/hung/wms/common/
|       |-- dto/response/  ErrorResponse, PageResponse
|       |-- exception/     AppException và các lớp con
|       |   `-- handler/   GlobalExceptionHandler, SecurityErrorHandler 401/403
|       |-- validation/    OnCreate, MaxBytes
|       `-- security/      AuthenticatedUser, JwtAuthenticationFilter, JwtService (verify), auditor
libs/common-jpa/           BaseEntity, repository cơ sở, specification, JPA auditing, ModelMapper
libs/common-messaging/     Outbox, inbox, hàng đợi RabbitMQ và job gửi message, dùng cho mọi service
discovery-server/          Eureka, cổng 8761
api-gateway/               Spring Cloud Gateway Server Web MVC, cổng 8080, route qua Eureka + kiểm tra JWT
services/
|-- identity-service/      Cổng 8081, schema wms_identity: auth/, user/, ký JWT (JwtIssuer)
|-- catalog-service/       Cổng 8082, schema wms_catalog, quản lý category/ và product/
|-- inventory-service/     Cổng 8083, schema wms_inventory, quản lý warehouse/, inventory/, stockmovement/ và báo cáo ngày
`-- purchasing-service/    Cổng 8084, schema wms_purchasing, quản lý supplier/ và purchaseorder/
infra/docker-compose.yml   MySQL và RabbitMQ cho local
compose.yaml, Dockerfile   Chạy cả hệ thống bằng Docker
docs/                      Kiến trúc, nhận hàng, chống trùng, kiểm thử, hiệu năng, sơ đồ DB
compose.test.yaml          Hệ thống thứ hai để thử lỗi, xem docs/testing.md
postman/                   Collection chạy qua gateway và script thử lỗi luồng nhận hàng
```

Bên trong Purchasing:

```text
services/purchasing-service/src/main/java/com/hung/wms/
|-- PurchasingServiceApplication.java
|-- supplier/
|-- purchaseorder/    PO, item, receive, validation trùng product, listener/ nhận câu trả lời của Inventory
`-- common/
    `-- config/       WebSecurityConfig (phân quyền theo role), OpenAPI, các record cấu hình

services/purchasing-service/src/main/java/com/hung/wms/<feature>/
|-- controller/
|-- service/            Chỉ có interface
|   `-- impl/           Class hiện thực
|-- repository/
|   |-- specification/  Khi feature có search
|   `-- custom/         Khi feature có native SQL
|-- entity/
|-- dto/
|   |-- request/
|   |-- response/
|   `-- internal/       Dữ liệu dùng giữa các lớp hoặc giữa các service
|-- mapper/             Mapper và cấu hình ModelMapper của feature
`-- client/, listener/, enums/, job/, validation/ khi feature sử dụng
```

Luồng xử lý: `Controller -> Service -> Repository -> Entity`. Business rule nằm ở Service, Controller nhận request và trả response. Mỗi feature chỉ truy cập repository của mình; feature khác gọi qua service. Các service tra cứu và kiểm tra sử dụng được tách khỏi service CRUD để tránh vòng phụ thuộc bean.

ModelMapper giữ cấu hình STRICT và skip null; từng feature đăng ký mapping riêng qua `ModelMapperCustomizer`. Catalog, Inventory và Purchasing dùng chung các lớp cơ sở trong `common-jpa`. Entity nghiệp vụ và repository cụ thể thuộc từng ứng dụng.

## Chưa có

- Đổi role và xóa user qua API
- Nhận hàng từng phần, một item chia nhiều lô, hàng hỏng hoặc bị từ chối
- Thông báo khi PO quá hạn, hiện chỉ có log và trường trong API
- Swagger gộp qua gateway
- Integration test chạy không cần MySQL (test concurrency hiện vẫn cần MySQL thật)
