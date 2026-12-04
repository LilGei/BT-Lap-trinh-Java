# OISM — Inventory & POS Management System

Hệ thống quản lý tồn kho, nghiệp vụ kho nội bộ và bán hàng tại quầy (POS) đa chi nhánh / đa tenant, xây dựng với **Spring Boot 3.3.5**, **Hibernate 6.5.3**, **PostgreSQL** và **React (Vite)**.

## 1. Tổng quan kiến trúc & tính năng chính

* **Backend (`oism-backend`)**:
  * Phân quyền theo vai trò (RBAC) với Spring Security (`OWNER`, `STAFF`, `CASHIER`).
  * Hỗ trợ `CASHIER` xem tồn kho thời gian thực tại quầy POS (`GET /api/inventory/stock`) đồng thời giữ cô lập chặt chẽ (trả `403 Forbidden`) cho các endpoint nhạy cảm như sổ cái (`ledger`), phiếu nhập (`receipts`), điều chuyển kho (`transfers`) và kiểm kê (`stocktakes`).
  * Tích hợp `UnifiedInventoryService` và Flyway migration (bao gồm `V3__uuid_inventory_docs.sql`) cùng cơ chế cô lập dữ liệu đa tenant.
* **Frontend (`oism-fe`)**:
  * Giao diện bán hàng tại quầy (`/pos`), cập nhật tồn kho trực tiếp, thanh toán đơn POS và các trang quản trị kho, đơn hàng và báo cáo.

## 2. Cây thư mục dự án

```text
BT-Lap-trinh-Java/
├── README.md
├── oism-backend/
│   ├── pom.xml
│   └── src/
│       └── main/
│           ├── java/com/oism/
│           │   ├── OismApplication.java
│           │   ├── application/
│           │   │   └── service/
│           │   │       └── UnifiedInventoryService.java
│           │   ├── infrastructure/
│           │   │   └── security/
│           │   │       └── SecurityConfig.java
│           │   └── presentation/
│           │       ├── advice/
│           │       │   └── ApiExceptionHandler.java
│           │       └── controller/
│           │           └── InventoryController.java
│           └── resources/
│               ├── application.yml # hoặc application.properties
│               └── db/migration/
│                   └── V3__uuid_inventory_docs.sql
└── oism-fe/
    ├── package.json
    ├── package-lock.json
    └── src/
        ├── infrastructure/
        │   ├── api/
        │   │   ├── authApi.js
        │   │   ├── inventoryApi.js
        │   │   ├── orderApi.js
        │   │   ├── productApi.js
        │   │   └── reportApi.js
        │   └── http/
        │       └── axiosClient.js
        └── presentation/
            ├── components/pos/
            │   ├── CartArea.jsx
            │   ├── CartCheckoutModal.jsx
            │   └── ProductArea.jsx
            ├── pages/
            │   ├── admin/
            │   │   ├── ImportPage.jsx
            │   │   ├── OrdersPage.jsx
            │   │   ├── OverviewPage.jsx
            │   │   ├── ProductPage.jsx
            │   │   ├── ReportsPage.jsx
            │   │   ├── SkuPage.jsx
            │   │   ├── StocktakePage.jsx
            │   │   └── WebhookSimulatorPage.jsx
            │   ├── auth/
            │   │   └── Register.jsx
            │   └── pos/
            │       └── PosPage.jsx
            └── router/
                └── router.jsx
```

*(Ghi chú: Cây thư mục trên tập trung vào cấu trúc chính của `oism-backend` và `oism-fe`; các file/thư mục phụ trong repo có thể mở rộng thêm theo từng module.)*

## 3. Tạo môi trường và chạy dự án

### Yêu cầu hệ thống

* **JDK 21** (`java -version`)
* **Maven** (hoặc IDE hỗ trợ Java/Maven như VS Code / IntelliJ IDEA)
* **PostgreSQL** (mặc định chạy ở port `5432`)
* **Node.js & npm** (`node -v`, `npm -v`)
* **Git** (`git --version`)

### Bước 1: Cấu hình PostgreSQL

1. Khởi động dịch vụ PostgreSQL.
2. Tạo database (ví dụ `oism`) và kiểm tra thông tin kết nối (`url`, `username`, `password`) trong cấu hình backend (`oism-backend/src/main/resources/` hoặc biến môi trường).
3. Khi backend khởi động, Flyway sẽ tự động chạy các migration script.

### Bước 2: Chạy Backend (`oism-backend`)

Chạy lớp `com.oism.OismApplication` trong IDE hoặc qua Maven:

```bash
cd oism-backend
mvn spring-boot:run
```

Đợi đến khi ứng dụng khởi động hoàn tất (mặc định port `8080`) và không có lỗi biên dịch hay khởi tạo bean.

### Bước 3: Chạy Frontend (`oism-fe`)

Mở một terminal khác:

```bash
cd oism-fe
npm install
npm run dev
```

Truy cập địa chỉ frontend được hiển thị trong terminal (thường là `http://localhost:5173`).

## 4. Quy trình kiểm thử (Verification Checklist)

1. **Quyền xem tồn kho & bán hàng POS (`CASHIER`)**:
   * Đăng nhập tài khoản `cashier.alpha@oism.vn`, vào `/pos`, bấm **↻ Cập nhật tồn kho**.
   * Kiểm tra tồn kho chi nhánh (ví dụ `NUOC-500`), thêm vào giỏ và thanh toán một đơn POS.
   * Xác nhận đơn tạo thành công và số lượng tồn kho cập nhật đúng.
2. **Chặn quyền truy cập endpoint nhạy cảm (`403`)**:
   * Với phiên của `cashier.alpha@oism.vn`, kiểm tra các endpoint/chức năng nhạy cảm (`ledger`, `receipts`, `transfers`, `stocktakes`) đều bị từ chối với mã `403`.
3. **Cô lập dữ liệu đa tenant**:
   * Đối chiếu dữ liệu giữa các tenant (ví dụ `alpha` và `beta`) để đảm bảo không hiển thị hoặc thao tác chéo dữ liệu.
4. **Đối chiếu số liệu & quyền quản trị (`OWNER` / `STAFF`)**:
   * Đăng nhập `owner.alpha@oism.vn` (hoặc `STAFF`) để kiểm tra lại tồn kho sau đơn POS và các chức năng quản trị.

