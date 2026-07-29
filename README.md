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

## 登录说明

无注册，演示账号（密码均为 `123456`）：

| 邮箱 | 类型 | 租户 |
|------|------|------|
| boss@youyicang.com | 主账号 | 优衣仓商户 |
| staff@youyicang.com | 子账号 | 优衣仓商户 |
| boss@chaoliu.com | 主账号 | 潮流服饰商户 |
| staff@chaoliu.com | 子账号 | 潮流服饰商户 |

创建工单时会写入当前登录用户的 `tenant_id`（`UserContext.getCurrentTenantId()`）。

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
