# Order Saga Microservice Demo

Du an nay mo phong `Saga Pattern` theo kieu `orchestration` tren kien truc `microservice`.

Muc tieu cua ban demo:

- co `order-service` dong vai tro orchestrator trung tam
- tach `inventory-service` va `payment-service` thanh hai service doc lap
- moi service co database rieng
- co `compensation flow` ro rang khi buoc sau that bai
- co `sagaTimeline` trong response de de thuyet trinh

## Kien truc

Repo duoc to chuc lai thanh Maven multi-module:

- `order-service`: public API, luu order, dieu phoi saga
- `inventory-service`: quan ly ton kho va reservation
- `payment-service`: mo phong authorize/void payment

Kieu giao tiep hien tai:

- `order-service` nhan request HTTP tu client
- `order-service` goi `inventory-service` va `payment-service` qua HTTP noi bo
- moi service commit transaction trong database cua rieng no

Day la `microservice orchestration demo` theo huong dong bo, de de chay local va de trinh bay. No ro rang hon ban monolith truoc do vi service boundary, database boundary va call chain da tach rieng.

## Luong saga

Luong thanh cong:

1. Client goi `POST /api/orders`
2. `order-service` tao order voi trang thai `PENDING`
3. Orchestrator goi `inventory-service` de reserve ton kho
4. Neu thanh cong, order chuyen sang `INVENTORY_RESERVED`
5. Orchestrator goi `payment-service` de authorize payment
6. Neu thanh cong, order chuyen sang `PAYMENT_AUTHORIZED`
7. Order duoc danh dau `COMPLETED`

Luong that bai:

1. Order da duoc tao
2. Inventory da reserve thanh cong
3. Payment fail
4. Orchestrator goi compensation sang `inventory-service`
5. Reservation duoc release
6. Order duoc danh dau `FAILED`

## Port mac dinh

- `order-service`: `9000`
- `inventory-service`: `9001`
- `payment-service`: `9002`
- `order_db`: `5434`
- `inventory_db`: `5435`
- `payment_db`: `5436`

## Dieu kien chay

Can co san:

- `Java 17+`
- `Maven 3.9+`
- `Docker` va `Docker Compose`

## Cach chay

### 1. Chay ba database

```bash
docker compose up -d
```

### 2. Chay tung service o 3 terminal rieng

Terminal 1:

```bash
mvn -pl inventory-service spring-boot:run
```

Terminal 2:

```bash
mvn -pl payment-service spring-boot:run
```

Terminal 3:

```bash
mvn -pl order-service spring-boot:run
```

Sau khi len day du:

- `http://localhost:9000` la landing page cua orchestrator
- `http://localhost:9000/api/orders` la API cong khai

### 3. Chay test

```bash
mvn test
```

## Cac service va API

### Order Service

Endpoint cong khai:

- `POST /api/orders`
- `GET /api/orders/{orderId}`
- `GET /`

Day la service ban demo chu yeu khi thuyet trinh.

Response cua order tra ve:

- `orderId`
- `status`
- `failureReason`
- `items`
- `sagaTimeline`

`sagaTimeline` la diem nhan cua ban demo, cho thay ro orchestrator da goi service nao, buoc nao thanh cong, buoc nao compensation.

### Inventory Service

Endpoint noi bo:

- `POST /api/inventory/reservations`
- `POST /api/inventory/reservations/{orderId}/release`

Endpoint ho tro demo:

- `GET /api/inventory/products`

Service nay chi quan ly ton kho va reservation, khong biet gi ve toan bo saga ngoai `orderId`.

### Payment Service

Endpoint noi bo:

- `POST /api/payments/authorizations`
- `POST /api/payments/{orderId}/void`

Endpoint ho tro demo:

- `GET /api/payments/orders/{orderId}`

Service nay chi quan ly lich su authorize/void payment.

## Payload mau

### Tao order thanh cong

```json
{
  "customerId": "CUS-001",
  "items": [
    {
      "productCode": "SKU-IPHONE-15",
      "quantity": 1,
      "unitPrice": 19990000
    },
    {
      "productCode": "SKU-AIRPODS-PRO",
      "quantity": 1,
      "unitPrice": 5990000
    }
  ],
  "payment": {
    "method": "CREDIT_CARD",
    "sourceRef": "tok_visa_123"
  }
}
```

Ky vong:

- HTTP `201`
- `status = COMPLETED`
- `sagaTimeline` co du cac buoc tao order, reserve inventory, authorize payment, complete order

### Tao order de mo phong payment fail

Neu `sourceRef` bat dau bang `FAIL`, `payment-service` se mo phong authorize that bai.

```json
{
  "customerId": "CUS-002",
  "items": [
    {
      "productCode": "SKU-IPAD-AIR",
      "quantity": 1,
      "unitPrice": 16990000
    }
  ],
  "payment": {
    "method": "CREDIT_CARD",
    "sourceRef": "FAIL_demo_card"
  }
}
```

Ky vong:

- HTTP `201`
- `status = FAILED`
- `failureReason = "Payment authorization failed"`
- `sagaTimeline` co them cac buoc compensation de release inventory

## Lenh curl nhanh

### Success flow

```bash
curl -X POST http://localhost:9000/api/orders ^
  -H "Content-Type: application/json" ^
  -d "{\"customerId\":\"CUS-001\",\"items\":[{\"productCode\":\"SKU-IPHONE-15\",\"quantity\":1,\"unitPrice\":19990000},{\"productCode\":\"SKU-AIRPODS-PRO\",\"quantity\":1,\"unitPrice\":5990000}],\"payment\":{\"method\":\"CREDIT_CARD\",\"sourceRef\":\"tok_visa_123\"}}"
```

### Fail flow

```bash
curl -X POST http://localhost:9000/api/orders ^
  -H "Content-Type: application/json" ^
  -d "{\"customerId\":\"CUS-002\",\"items\":[{\"productCode\":\"SKU-IPAD-AIR\",\"quantity\":1,\"unitPrice\":16990000}],\"payment\":{\"method\":\"CREDIT_CARD\",\"sourceRef\":\"FAIL_demo_card\"}}"
```

### Kiem tra ton kho

```bash
curl http://localhost:9001/api/inventory/products
```

## Cach demo thuyet trinh

Trinh tu demo gon:

1. Mo `http://localhost:9000/` de gioi thieu vai tro cua `order-service`
2. Chay request `Create Order - Success` trong Postman
3. Chi vao `status = COMPLETED` va `sagaTimeline`
4. Chay request `Create Order - Payment Fail`
5. Chi vao `status = FAILED`
6. Chi tiep cac step `INVENTORY_RELEASE_REQUESTED` va `INVENTORY_RELEASED`
7. Goi `GET /api/inventory/products` de cho thay ton kho da duoc tra lai
8. Goi `GET /api/payments/orders/{orderId}` de cho thay lich su payment

## Kich ban thuyet trinh chi tiet

Phan nay duoc viet de co the dung lam loi thoai khi demo bang Postman.

### 1. Mo dau

Co the mo dau nhu sau:

> Hom nay em trinh bay demo `Saga Pattern` theo huong `orchestration` tren kien truc `microservice`.
> He thong duoc tach thanh 3 service:
> `order-service` la service trung tam de nhan request va dieu phoi saga,
> `inventory-service` chiu trach nhiem reserve va release ton kho,
> `payment-service` chiu trach nhiem authorize va void thanh toan.
> Moi service co database rieng, nen moi buoc nghiep vu la mot transaction cuc bo.
> Neu buoc sau that bai thi he thong se compensation cac buoc truoc de giu tinh nhat quan nghiep vu.

Code nen chi vao khi noi phan nay:

- `order-service/src/main/java/com/ptudpm/ordersaga/order/api/OrderController.java`
- `order-service/src/main/java/com/ptudpm/ordersaga/order/service/OrderSagaOrchestrator.java`
- `inventory-service/src/main/java/com/ptudpm/ordersaga/inventory/api/InventoryController.java`
- `payment-service/src/main/java/com/ptudpm/ordersaga/payment/api/PaymentController.java`

Y nghia:

- `OrderController` la diem vao cong khai cua client
- `OrderSagaOrchestrator` la noi dieu phoi toan bo saga
- `InventoryController` va `PaymentController` la boundary cua hai service phu

### 2. Giai thich luong tong quat truoc khi bam Postman

Co the noi:

> Luong tong quat cua he thong la:
> client goi `POST /api/orders`,
> `order-service` tao order o trang thai `PENDING`,
> sau do orchestrator lan luot goi `inventory-service` va `payment-service`.
> Neu ca hai buoc thanh cong thi order duoc danh dau `COMPLETED`.
> Neu payment loi sau khi inventory da reserve thanh cong thi orchestrator se goi compensation de release inventory, va order ket thuc voi trang thai `FAILED`.

Code lien quan:

- `order-service/src/main/java/com/ptudpm/ordersaga/order/service/OrderApplicationService.java`
- `order-service/src/main/java/com/ptudpm/ordersaga/order/service/OrderLifecycleService.java`
- `order-service/src/main/java/com/ptudpm/ordersaga/order/service/OrderSagaOrchestrator.java`

Y nghia cua tung lop:

- `OrderApplicationService`: ghep 2 buoc lon, tao order truoc roi chay saga sau
- `OrderLifecycleService`: quan ly trang thai don hang nhu `PENDING`, `INVENTORY_RESERVED`, `PAYMENT_AUTHORIZED`, `COMPLETED`, `FAILED`
- `OrderSagaOrchestrator`: quyet dinh buoc tiep theo va compensation khi co loi

### 3. Buoc 1 - Kiem tra ton kho ban dau

Postman:

- Chay `Inventory Service > Get Inventory Products`

Co the noi:

> Dau tien em xem ton kho ban dau trong `inventory-service`.
> Day la moc de minh so sanh truoc va sau khi saga chay.
> Neu luong thanh cong thi so luong ton kho se giam.
> Neu luong compensation chay dung thi so luong se quay ve nhu ban dau.

Code lien quan:

- `inventory-service/src/main/java/com/ptudpm/ordersaga/inventory/api/InventoryController.java`
- `inventory-service/src/main/java/com/ptudpm/ordersaga/inventory/service/InventoryReservationService.java`

Y nghia ky thuat:

- `GET /api/inventory/products` chi doc ton kho hien tai
- Day la cach de chung minh service inventory co trang thai rieng, khong phu thuoc vao order-service

### 4. Buoc 2 - Demo luong thanh cong

Postman:

- Chay `Order Service > Create Order - Success`

Co the noi:

> Bay gio em tao mot don hang hop le.
> Request nay di vao `POST /api/orders` trong `order-service`.
> Dau tien he thong tao order voi trang thai `PENDING`, tinh tong tien, luu danh sach san pham,
> sau do moi bat dau saga.

Code lien quan:

- `order-service/src/main/java/com/ptudpm/ordersaga/order/api/OrderController.java`
- `order-service/src/main/java/com/ptudpm/ordersaga/order/service/OrderApplicationService.java`
- `order-service/src/main/java/com/ptudpm/ordersaga/order/service/OrderLifecycleService.java`

Nhung diem can chi ro trong code:

- `OrderController.placeOrder(...)` nhan request va tra `OrderResponse`
- `OrderApplicationService.placeOrder(...)` tao order roi goi orchestrator
- `OrderLifecycleService.createPendingOrder(...)` tao order `PENDING` va ghi event `ORDER_CREATED`

Y nghia nghiep vu:

- Order phai duoc tao truoc de co `orderId`
- `orderId` la dinh danh chung de tat ca service con lai bam vao
- Day la cach luu vet giao dich ngay tu dau, du sau nay thanh cong hay that bai

### 5. Buoc 3 - Giai thich reserve inventory

Sau khi request thanh cong, co the noi tiep:

> Sau khi co order, `order-service` chua complete ngay, ma goi sang `inventory-service` de reserve hang.
> O day, orchestrator ghi event `INVENTORY_RESERVE_REQUESTED`, sau do goi qua HTTP sang inventory-service.
> Inventory-service kiem tra ton kho, neu du thi tru so luong kha dung va tao reservation theo `orderId`.

Code lien quan:

- `order-service/src/main/java/com/ptudpm/ordersaga/order/service/OrderSagaOrchestrator.java`
- `order-service/src/main/java/com/ptudpm/ordersaga/order/client/InventoryClient.java`
- `inventory-service/src/main/java/com/ptudpm/ordersaga/inventory/service/InventoryReservationService.java`

Y nghia cua luong nay:

- `order-service` khong sua ton kho truc tiep
- giao tiep giua service duoc tach qua HTTP
- moi service tu commit transaction trong DB cua no

### 6. Buoc 4 - Giai thich authorize payment

Co the noi tiep:

> Khi reserve ton kho thanh cong, orchestrator moi di tiep sang `payment-service`.
> O day he thong ghi event `PAYMENT_AUTHORIZATION_REQUESTED`, goi `payment-service`,
> neu thanh cong thi payment duoc luu voi trang thai `AUTHORIZED`, va order chuyen sang `PAYMENT_AUTHORIZED`.

Code lien quan:

- `order-service/src/main/java/com/ptudpm/ordersaga/order/service/OrderSagaOrchestrator.java`
- `order-service/src/main/java/com/ptudpm/ordersaga/order/client/PaymentClient.java`
- `payment-service/src/main/java/com/ptudpm/ordersaga/payment/service/PaymentApplicationService.java`

Y nghia:

- Payment la mot buoc nghiep vu rieng, co service va data rieng
- Order chi complete khi ca inventory va payment deu thanh cong

### 7. Buoc 5 - Giai thich response thanh cong va saga timeline

Postman:

- Chay `Order Service > Get Order By Id`

Co the noi:

> Day la response cua order sau khi saga ket thuc.
> Em muon nhan manh truong `sagaTimeline`.
> Truong nay cho thay ro tung buoc ma orchestrator da di qua, gom ca service nao xu ly, trang thai luc do la gi, va thong diep cua moi buoc.

Code lien quan:

- `order-service/src/main/java/com/ptudpm/ordersaga/order/api/OrderResponse.java`
- `order-service/src/main/java/com/ptudpm/ordersaga/order/service/OrderSagaEventService.java`
- `order-service/src/main/java/com/ptudpm/ordersaga/order/api/OrderController.java`

Co the doc timeline thanh cong theo thu tu:

1. `ORDER_CREATED`
2. `INVENTORY_RESERVE_REQUESTED`
3. `INVENTORY_RESERVED`
4. `PAYMENT_AUTHORIZATION_REQUESTED`
5. `PAYMENT_AUTHORIZED`
6. `ORDER_COMPLETED`

Y nghia:

- Day la bang chung ro rang nhat cho orchestration flow
- Khong chi biet ket qua cuoi cung, ma con biet tien trinh ben trong
- Rat phu hop de demo va debug

### 8. Buoc 6 - Kiem tra side effect cua luong thanh cong

Postman:

- Chay lai `Inventory Service > Get Inventory Products`
- Chay `Payment Service > Get Payments By Order Id`

Co the noi:

> Sau luong thanh cong, em kiem tra lai hai service phu de chung minh giao dich da tac dong that su vao tung service.
> O inventory-service, ton kho cua cac san pham vua dat da giam.
> O payment-service, order nay da co mot payment voi trang thai `AUTHORIZED`.

Code lien quan:

- `inventory-service/src/main/java/com/ptudpm/ordersaga/inventory/service/InventoryReservationService.java`
- `payment-service/src/main/java/com/ptudpm/ordersaga/payment/service/PaymentApplicationService.java`

Y nghia:

- Day khong phai la ket qua gia lap trong cung mot app
- Moi service da co data rieng duoc cap nhat doc lap

### 9. Buoc 7 - Demo luong loi va compensation

Postman:

- Chay `Order Service > Create Order - Payment Fail`

Co the noi:

> Bay gio em demo phan quan trong nhat cua Saga Pattern: compensation.
> Em gui mot request ma `sourceRef` bat dau bang `FAIL`.
> Trong `payment-service`, day la dieu kien de mo phong authorize bi tu choi.
> Luc nay inventory da reserve thanh cong roi, nhung payment that bai, nen orchestrator phai kich hoat compensation.

Code lien quan:

- `payment-service/src/main/java/com/ptudpm/ordersaga/payment/service/PaymentApplicationService.java`
- `order-service/src/main/java/com/ptudpm/ordersaga/order/service/OrderSagaOrchestrator.java`

Nhung diem can noi ro:

- `PaymentApplicationService.authorize(...)` nem `BusinessException` neu `sourceRef` bat dau bang `FAIL`
- `OrderSagaOrchestrator` bat exception o nhanh `catch (BusinessException ...)`
- Sau do orchestrator goi `compensate(...)`

### 10. Buoc 8 - Giai thich compensation da chay nhu the nao

Postman:

- Chay `Order Service > Get Order By Id` cho order loi

Co the noi:

> O response nay, order ket thuc voi `status = FAILED`.
> Nhung dieu quan trong hon la timeline cho thay compensation da chay dung thu tu.
> He thong khong chi bao loi, ma con tra du lieu nghiep vu ve trang thai hop le.

Co the doc timeline loi theo thu tu:

1. `ORDER_CREATED`
2. `INVENTORY_RESERVE_REQUESTED`
3. `INVENTORY_RESERVED`
4. `PAYMENT_AUTHORIZATION_REQUESTED`
5. `PAYMENT_AUTHORIZATION_FAILED`
6. `INVENTORY_RELEASE_REQUESTED`
7. `INVENTORY_RELEASED`
8. `ORDER_FAILED`

Code lien quan:

- `order-service/src/main/java/com/ptudpm/ordersaga/order/service/OrderSagaOrchestrator.java`
- `order-service/src/main/java/com/ptudpm/ordersaga/order/service/OrderLifecycleService.java`

Y nghia:

- `PAYMENT_AUTHORIZATION_FAILED` cho thay buoc nao gay loi
- `INVENTORY_RELEASE_REQUESTED` va `INVENTORY_RELEASED` cho thay compensation duoc kich hoat
- `ORDER_FAILED` la trang thai nghiep vu cuoi cung de he thong co the audit va truy vet

### 11. Buoc 9 - Chung minh inventory da duoc tra lai

Postman:

- Chay lai `Inventory Service > Get Inventory Products`

Co the noi:

> Day la bang chung truc quan cho compensation.
> San pham da bi reserve o buoc truoc, nhung sau khi payment fail thi inventory duoc release lai.
> Neu compensation dung, so luong ton kho sau cung se quay ve nhu truoc khi tao order loi.

Code lien quan:

- `inventory-service/src/main/java/com/ptudpm/ordersaga/inventory/service/InventoryReservationService.java`

Y nghia:

- Day la muc tieu cot loi cua saga: giu tinh nhat quan nghiep vu ma khong can distributed transaction lon

### 12. Buoc 10 - Kiem tra payment cua order loi

Postman:

- Chay `Payment Service > Get Payments By Order Id`

Co the noi:

> Cuoi cung em kiem tra payment-service cua order loi.
> Neu authorize khong thanh cong thi se khong co ban ghi `AUTHORIZED` hop le cho order nay.
> Dieu nay cho thay he thong khong de lai du lieu thanh toan sai.

Code lien quan:

- `payment-service/src/main/java/com/ptudpm/ordersaga/payment/api/PaymentController.java`
- `payment-service/src/main/java/com/ptudpm/ordersaga/payment/service/PaymentApplicationService.java`

### 13. Doan ket luan co the noi khi chot demo

Co the noi:

> Qua demo nay co the thay he thong da bieu dien dung tinh than cua `Saga Pattern` theo huong `orchestration`.
> `order-service` la thanh phan dieu phoi trung tam,
> `inventory-service` va `payment-service` xu ly nghiep vu rieng,
> moi service co transaction va database rieng,
> va khi co loi o buoc sau thi he thong compensation cac buoc truoc.
> Diem em muon nhan manh la response cua order co `sagaTimeline`,
> nen minh co the quan sat duoc toan bo tien trinh xu ly, khong chi nhin thay trang thai cuoi cung.

## Goi y tra loi phan bien

Neu bi hoi "Tai sao day la orchestration?" thi co the tra loi:

> Vi co mot thanh phan trung tam la `OrderSagaOrchestrator` dieu phoi toan bo flow.
> Inventory va payment khong tu noi chuyen voi nhau, ma chi xu ly khi duoc order-service goi.

Neu bi hoi "Tai sao ban nay la microservice hon monolith cu?" thi co the tra loi:

> Vi moi service da tach module, tach API, tach business logic va tach database.
> `order-service` giao tiep voi `inventory-service` va `payment-service` qua HTTP thay vi goi method noi bo.

Neu bi hoi "Ban nay da production-ready chua?" thi co the tra loi:

> Chua hoan toan.
> Day la microservice orchestration demo theo huong dong bo de de hoc va de demo.
> Neu dua len production manh hon thi se can them broker, retry, idempotency, outbox va monitoring.

## Vi sao ban nay gan voi microservice hon

So voi ban monolith truoc do, ban nay da co:

- service tach rieng
- database tach rieng
- orchestrator trung tam ro rang
- giao tiep qua HTTP thay vi goi method noi bo
- compensation xay ra qua service boundary

No van chua la event-driven saga voi broker nhu Kafka/RabbitMQ, nhung da dung ban chat `orchestration-based saga` trong boi canh microservice local demo.
