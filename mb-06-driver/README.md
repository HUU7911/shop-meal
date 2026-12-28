# Shipment Platform

## 1. Overview

**Shipment Platform** là hệ thống quản lý vận chuyển và giao hàng thuộc dự án Shop Meal, được xây dựng bằng Java, Spring Boot và Maven Multi-Module.

Hệ thống chịu trách nhiệm quản lý toàn bộ quy trình vận chuyển, từ tính phí giao hàng, quản lý tài xế, điều phối đơn hàng, theo dõi vị trí, quản lý tuyến đường đến xác nhận giao hàng và đối soát tiền thu hộ (COD).

Shipment Platform được thiết kế theo kiến trúc **Modular Monolith**, giúp chia hệ thống thành các module nghiệp vụ độc lập về trách nhiệm, dễ bảo trì, mở rộng và kiểm thử.

### Key Features

- Shipment lifecycle management.
- Driver and vehicle management.
- Automatic driver dispatch and assignment.
- Real-time shipment tracking.
- Route calculation and ETA estimation.
- Shipping fee calculation.
- Cash on Delivery (COD) management.
- Delivery verification and proof of delivery.
- Integration with Shop Meal through shared contracts and external messaging.

---

## 2. Architecture

Shipment Platform sử dụng kiến trúc Maven Multi-Module Modular Monolith.

Các module nghiệp vụ được tổ chức thành những Maven JAR modules và được tích hợp vào một ứng dụng Spring Boot duy nhất thông qua `shipment-server`.

```text
shipment-platform/
│
├── pom.xml
│
├── shipment-core/
│   └── pom.xml
│
├── driver/
│   └── pom.xml
│
├── dispatch/
│   └── pom.xml
│
├── tracking/
│   └── pom.xml
│
├── routing/
│   └── pom.xml
│
├── pricing/
│   └── pom.xml
│
├── cod/
│   └── pom.xml
│
├── delivery-evidence/
│   └── pom.xml
│
├── shipment-server/
│   └── pom.xml
│
└── README.md
```

### Architecture Characteristics

- **Single Application:** Chỉ có một Spring Boot application để khởi chạy toàn bộ Shipment Platform.
- **Modular Structure:** Mỗi module chịu trách nhiệm cho một nhóm nghiệp vụ cụ thể.
- **Shared Runtime:** Các module chạy trong cùng một JVM và Spring Application Context.
- **Module Ownership:** Mỗi module quản lý Entity, Repository và Business Logic thuộc phạm vi của mình.
- **Internal Communication:** Các module giao tiếp thông qua public interfaces, application services hoặc domain events.
- **External Integration:** Giao tiếp với các hệ thống khác của Shop Meal thông qua Kafka events hoặc REST API adapters.
- **Shared Contract:** Sử dụng module `contract-service` chung của toàn bộ Shop Meal.

---

## 3. Technology Stack

| Technology | Purpose |
|---|---|
| Java 25 | Programming Language |
| Spring Boot 4.1.2 | Application Framework |
| Spring MVC | REST API |
| Spring Data JPA | Database Access |
| Spring Security | Authentication and Authorization |
| Spring OAuth2 Resource Server | JWT Validation |
| MySQL | Relational Database |
| Redis | Caching and Real-time Location Data |
| Apache Kafka | Event-driven Integration |
| Maven | Build and Dependency Management |
| Lombok | Boilerplate Reduction |
| MapStruct | Object Mapping |
| Netty Socket.IO | Real-time Communication |

> Công nghệ thực tế có thể được bổ sung hoặc điều chỉnh tùy theo nhu cầu triển khai của từng module.

---

## 4. Business Modules

### 4.1. shipment-core

**Core Shipment Management**

Module trung tâm quản lý vòng đời của đơn vận chuyển.

Responsibilities:

- Create and manage shipments.
- Manage shipment status.
- Maintain shipment status history.
- Store shipping address snapshots.
- Manage shipment lifecycle transitions.
- Coordinate shipment-related business events.

Các nghiệp vụ cốt lõi của Shipment Platform được tổ chức xoay quanh module này.

### 4.2. driver

**Driver Management**

Quản lý tài xế và phương tiện vận chuyển.

Responsibilities:

- Driver profile management.
- Driver document management.
- Vehicle management.
- Driver availability.
- Driver working sessions.
- Driver operational status.

### 4.3. dispatch

**Driver Dispatch and Assignment**

Quản lý quá trình phân công tài xế nhận đơn giao hàng.

Responsibilities:

- Find suitable drivers.
- Rank candidate drivers.
- Send driver assignment offers.
- Manage offer expiration.
- Accept or reject assignment offers.
- Prevent duplicate driver assignments.
- Coordinate assignment workflow.

### 4.4. tracking

**Real-time Shipment Tracking**

Quản lý vị trí và quá trình di chuyển của tài xế.

Responsibilities:

- Receive driver GPS coordinates.
- Store current driver location.
- Maintain location history.
- Track shipment progress.
- Publish real-time location updates.
- Integrate with Redis and WebSocket/Socket.IO.

### 4.5. routing

**Route and ETA Management**

Quản lý tuyến đường và thời gian dự kiến giao hàng.

Responsibilities:

- Calculate delivery routes.
- Calculate travel distance.
- Estimate delivery time (ETA).
- Recalculate routes.
- Integrate with external map providers.

Potential integrations:

- OSRM.
- GraphHopper.
- Google Maps Platform.

Các nhà cung cấp bản đồ được tích hợp thông qua adapter để tránh phụ thuộc trực tiếp vào một dịch vụ cụ thể.

### 4.6. pricing

**Shipping Pricing Management**

Quản lý giá vận chuyển và chính sách tính phí.

Responsibilities:

- Shipping fee calculation.
- Shipping price configuration.
- Delivery zone management.
- Distance-based pricing.
- Additional fee management.
- Shipping quotation.

### 4.7. cod

**Cash on Delivery Management**

Quản lý tiền thu hộ trong quá trình giao hàng.

Responsibilities:

- COD amount management.
- Cash collection transactions.
- COD payment status.
- Driver cash settlement.
- Settlement history.
- COD financial reconciliation.

### 4.8. delivery-evidence

**Delivery Verification and Evidence**

Quản lý bằng chứng xác nhận giao hàng.

Responsibilities:

- OTP delivery verification.
- Proof of delivery images.
- Delivery confirmation.
- Failed delivery evidence.
- Delivery incident management.
- Evidence storage integration.

### 4.9. shipment-server

**Application Bootstrap and Infrastructure**

Đây là module thực thi duy nhất của Shipment Platform.

Responsibilities:

- Spring Boot application entry point.
- Component scanning.
- Database configuration.
- Redis configuration.
- Kafka configuration.
- Security configuration.
- JWT resource server configuration.
- WebSocket/Socket.IO configuration.
- Application-wide exception handling.
- Actuator and health monitoring.

Module này phụ thuộc vào tất cả các module nghiệp vụ để khởi tạo toàn bộ hệ thống.

---

## 5. Module Dependency Rules

Để duy trì tính độc lập giữa các module, cần tuân thủ các nguyên tắc sau:

1. Mỗi module sở hữu Entity, Repository, Service và Controller thuộc nghiệp vụ của mình.
2. Không truy cập trực tiếp Repository nội bộ của module khác.
3. Không sử dụng Entity của module khác làm DTO giao tiếp.
4. Khi cần sử dụng nghiệp vụ của module khác, hãy thông qua public service interface hoặc application port.
5. Sử dụng domain events cho các hoạt động cần thông báo giữa các module.
6. Tránh tạo circular dependencies.
7. Không sử dụng Feign hoặc HTTP để giao tiếp giữa các module cùng một ứng dụng.
8. Các DTO và event thực sự được chia sẻ giữa những hệ thống khác nhau cần tuân theo contract chung của Shop Meal.

### Shared Contract

Shipment Platform sử dụng module:

```text
scripts/contract-service
```

Đây là shared contract của toàn bộ hệ thống Shop Meal, không phải contract riêng của Shipment Platform.

Không tạo thêm `shipment-contract`.

Chỉ đưa vào shared contract những thành phần thực sự cần chia sẻ giữa các module hoặc các hệ thống, ví dụ:

- Shared API response.
- Common error codes.
- Shared DTOs.
- Cross-system Kafka event schemas.
- Common enums.

Các DTO và Entity chỉ phục vụ nội bộ Shipment Platform nên được đặt trong module nghiệp vụ tương ứng.

---

## 6. Package Structure

Mỗi module nghiệp vụ nên có package root riêng.

Ví dụ với `shipment-core`:

```text
shipment-core/
└── src/
    └── main/
        └── java/
            └── com/
                └── meal/
                    └── shipment/
                        └── core/
                            ├── controller/
                            ├── service/
                            ├── repository/
                            ├── entity/
                            ├── dto/
                            │   ├── request/
                            │   └── response/
                            ├── mapper/
                            ├── event/
                            ├── exception/
                            └── configuration/
```

Các module khác áp dụng cách tổ chức tương tự:

```text
com.meal.shipment.driver
com.meal.shipment.dispatch
com.meal.shipment.tracking
com.meal.shipment.routing
com.meal.shipment.pricing
com.meal.shipment.cod
com.meal.shipment.evidence
```

Application entry point nên đặt trong package cha:

```text
com.meal.shipment.ShipmentApplication
```

Điều này giúp component scanning nhận diện các module con.

---

## 7. Build and Run

Tất cả các lệnh Maven được thực hiện từ thư mục gốc `shop-meal`.

### 7.1. Build Shipment Platform

Build toàn bộ Shipment Platform và các module phụ thuộc:

```bash
./mvnw -pl mb-06/shipment-platform -am clean install
```

### 7.2. Build Shipment Server

Build riêng module chạy ứng dụng và các module phụ thuộc:

```bash
./mvnw -pl mb-06/shipment-platform/shipment-server -am clean package
```

### 7.3. Run Application

Sau khi build thành công:

```bash
java -jar mb-06/shipment-platform/shipment-server/target/shipment-server-1.0.0.jar
```

Hoặc chạy trực tiếp bằng Maven:

```bash
./mvnw -pl mb-06/shipment-platform/shipment-server -am spring-boot:run
```

### 7.4. Clean Project

```bash
./mvnw -pl mb-06/shipment-platform -am clean
```

---

## 8. Configuration

Các cấu hình dùng chung của ứng dụng được tập trung tại `shipment-server`.

Ví dụ các nhóm cấu hình cần thiết:

```yaml
spring:
  application:
    name: shipment-server

  datasource:
    url: ${DB_URL}
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}

  data:
    redis:
      host: ${REDIS_HOST}
      port: ${REDIS_PORT}

  kafka:
    bootstrap-servers: ${KAFKA_BOOTSTRAP_SERVERS}
```

Các thông tin nhạy cảm như database password, JWT secret và API keys phải được cung cấp thông qua environment variables hoặc secret manager.

Không commit file `.env` chứa thông tin bí mật lên Git.

---

## 9. Integration with Shop Meal

Shipment Platform tích hợp với các hệ thống khác trong Shop Meal.

Các nhóm tích hợp chính:

| External System | Integration Purpose |
|---|---|
| Order Service | Nhận thông tin đơn hàng cần vận chuyển |
| Payment Service | Đồng bộ thông tin thanh toán và COD |
| Notification Service | Gửi thông báo trạng thái giao hàng |
| Profile Service | Tham chiếu thông tin khách hàng và địa chỉ |
| File Service | Lưu trữ ảnh bằng chứng giao hàng |

### Integration Methods

**Kafka Events**

Sử dụng khi cần trao đổi sự kiện nghiệp vụ bất đồng bộ giữa các hệ thống.

Ví dụ:

- Shipment creation requested.
- Shipment assigned.
- Shipment picked up.
- Shipment delivered.
- Shipment delivery failed.
- COD collected.

**REST API**

Sử dụng khi cần truy vấn hoặc thực hiện một thao tác đồng bộ với hệ thống bên ngoài.

Các tích hợp này nên được đặt trong adapter riêng để tránh làm phụ thuộc nghiệp vụ cốt lõi vào hệ thống bên ngoài.

---

## 10. Development Guidelines

Khi phát triển Shipment Platform, cần tuân thủ:

- Keep business logic inside the owning module.
- Follow Single Responsibility Principle.
- Apply clear module boundaries.
- Use DTOs for API communication.
- Use MapStruct for object mapping where appropriate.
- Validate incoming requests.
- Use transactions for operations that require data consistency.
- Handle concurrency in driver assignment and COD settlement.
- Avoid exposing internal repositories.
- Write unit tests for business logic.
- Write integration tests for database and messaging interactions.
- Use structured logging and monitoring.

---

## 11. Future Improvements

Các chức năng có thể mở rộng trong tương lai:

- Intelligent driver assignment.
- Dynamic shipping fee calculation.
- Advanced route optimization.
- Traffic-aware ETA estimation.
- Geofencing and delivery zone validation.
- Driver performance analytics.
- COD automated reconciliation.
- Delivery fraud detection.
- Shipment analytics dashboard.

---

## 12. Summary

Shipment Platform là một hệ thống quản lý vận chuyển được tổ chức theo kiến trúc Maven Multi-Module Modular Monolith.

Việc phân chia module theo nghiệp vụ giúp:

- Tăng khả năng bảo trì và mở rộng.
- Giảm sự phụ thuộc giữa các nhóm nghiệp vụ.
- Dễ dàng kiểm thử và phát triển độc lập từng module.
- Quản lý dependency rõ ràng.
- Giữ một quy trình build và deployment thống nhất.

**Một ứng dụng Spring Boot duy nhất – nhiều module nghiệp vụ – ranh giới trách nhiệm rõ ràng.**