# 客服工单 Demo

服装卖家多平台订单 + 客服工单：Java Spring Boot + Vue3。

## 数据表

- `orders` / `order_items`：`sql/001_orders.sql`
- `tickets`：`sql/002_tickets.sql`
- 店铺字段：`sql/003_add_shop.sql`

## 敏感配置（勿提交）

数据库地址/账号/密码放在项目根目录 **`.env`**（已加入 `.gitignore`）。

```bash
cp .env.example .env
# 编辑 .env，填入你的 MySQL 信息
```

## 页面

- 订单列表 `/orders`：查单，可「创建工单」
- 工单列表 `/tickets`：打款/瑕疵/补发/退货

## 启动

```bash
# 后端（会自动读取根目录 .env）
mvn spring-boot:run

# 前端
cd frontend
npm install
npm run dev
```

- API：`http://localhost:8080/api/orders` 、`/api/tickets`
- 页面：`http://localhost:5173`
