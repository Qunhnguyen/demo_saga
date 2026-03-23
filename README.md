# Order Saga Demo

Du an minh hoa use case dat don hang bang `Saga Pattern` theo kieu `orchestration` voi:

- Framework: `Spring Boot 3`
- Database: `PostgreSQL`
- Build tool: `Maven`
- ORM: `Spring Data JPA`

Muc tieu cua project la mo phong mot quy trinh tao don hang co nhieu buoc xu ly va co the rollback neu mot buoc that bai, thay vi gom tat ca vao mot transaction lon.

## Bai toan nghiep vu

Khi nguoi dung dat hang, he thong can:

1. Tao don hang
2. Tru ton kho tam thoi
3. Thanh toan
4. Xac nhan don neu moi buoc thanh cong

Neu mot buoc that bai sau khi buoc truoc do da thanh cong, he thong can chay `compensation` de dua du lieu ve trang thai hop le.

Vi du:

- Ton kho da reserve xong
- Payment bi fail
- He thong phai release ton kho
- Don hang duoc danh dau `FAILED`

## Cach ap dung Saga trong project

Project nay dung `orchestrator-based saga`.

`OrderSagaOrchestrator` la thanh phan trung tam dieu phoi cac buoc:

1. Tao order voi trang thai `PENDING`
2. Goi `InventoryService.reserve(...)`
3. Neu thanh cong, cap nhat order thanh `INVENTORY_RESERVED`
4. Goi `PaymentService.authorize(...)`
5. Neu thanh cong, cap nhat order thanh `PAYMENT_AUTHORIZED`
6. Ket thuc saga bang cach cap nhat order thanh `COMPLETED`

Neu xay ra loi:

- Neu da authorize payment, he thong se `void` payment
- Neu da reserve inventory, he thong se `release` inventory
- Cuoi cung order duoc cap nhat thanh `FAILED`

## Trang thai don hang

Project dang su dung cac trang thai sau:

- `PENDING`
- `INVENTORY_RESERVED`
- `PAYMENT_AUTHORIZED`
- `COMPLETED`
- `FAILED`

## Cau truc chinh

- `order`: quan ly order, lifecycle va saga orchestrator
- `inventory`: quan ly ton kho va reservation
- `payment`: mo phong authorize/void payment
- `common`: xu ly exception va response loi

## Cac bang du lieu

Ung dung luu du lieu vao PostgreSQL thong qua cac bang:

- `orders`
- `order_items`
- `product_inventory`
- `inventory_reservations`
- `payments`

Du lieu ton kho mau duoc khoi tao trong file `src/main/resources/data.sql`.

## Dieu kien chay

Can co san:

- `Java 17`
- `Maven 3.9+`
- `Docker` va `Docker Compose`

## Cau hinh mac dinh

Thong tin ket noi database trong `src/main/resources/application.yml`:

- Database: `order_saga`
- Username: `postgres`
- Password: `postgres`
- Port PostgreSQL: `5432`
- Port ung dung: `8080`

## Cach chay du an

### 1. Chay PostgreSQL

Tai thu muc goc project:

```bash
docker compose up -d
```

Kiem tra container:

```bash
docker ps
```

### 2. Chay ung dung Spring Boot

```bash
mvn spring-boot:run
```

Mac dinh app se chay tai:

```text
http://localhost:8080
```

### 3. Chay test

```bash
mvn test
```

## API chinh

### 1. Tao don hang

Endpoint:

```http
POST /api/orders
```

Payload thanh cong:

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

Lenh `curl`:

```bash
curl -X POST http://localhost:8080/api/orders ^
  -H "Content-Type: application/json" ^
  -d "{\"customerId\":\"CUS-001\",\"items\":[{\"productCode\":\"SKU-IPHONE-15\",\"quantity\":1,\"unitPrice\":19990000},{\"productCode\":\"SKU-AIRPODS-PRO\",\"quantity\":1,\"unitPrice\":5990000}],\"payment\":{\"method\":\"CREDIT_CARD\",\"sourceRef\":\"tok_visa_123\"}}"
```

### 2. Tao don hang de mo phong payment fail

Neu `sourceRef` bat dau bang `FAIL`, `PaymentService` se mo phong payment bi tu choi.

Payload:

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

Ket qua mong doi:

- Payment fail
- Inventory duoc rollback
- Order co trang thai `FAILED`

### 3. Lay chi tiet don hang

Endpoint:

```http
GET /api/orders/{orderId}
```

Vi du:

```bash
curl http://localhost:8080/api/orders/{orderId}
```

## Luong du lieu tong quat

```text
Client
  -> POST /api/orders
  -> OrderApplicationService
  -> OrderLifecycleService.createPendingOrder()
  -> OrderSagaOrchestrator
      -> InventoryService.reserve()
      -> PaymentService.authorize()
      -> complete or compensate
  -> tra ve thong tin order
```

## Kich ban compensation

Khi payment fail sau khi reserve ton kho:

1. Order da duoc tao
2. Inventory da bi tru tam thoi
3. Payment bi fail
4. Saga goi `InventoryService.release(...)`
5. Order duoc cap nhat thanh `FAILED`

Day la phan cot loi de minh hoa `Saga Pattern`.

## Ghi chu

- Day la demo theo huong `monolith` de de hoc va trinh bay luong saga.
- Payment dang duoc mo phong bang rule don gian, chua goi cong thanh toan that.
- Co the mo rong thanh microservice va event-driven saga bang Kafka/RabbitMQ neu can.
