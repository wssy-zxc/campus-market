# 校园集市 · 校园二手交易平台

一个面向高校学生的 C2C 闲置交易平台。学生既是买家也是卖家：同一个账号可以浏览、购买别人的闲置，也可以直接发布自己的闲置，不需要单独申请卖家资格。管理员负责用户与闲置审核、订单纠纷与资金结算、平台内容配置。

项目采用前后端分离架构，前端 Vue 3 + Vite + Element Plus，后端 Spring Boot 3 + MyBatis-Plus + MySQL，使用 JWT 完成无状态登录认证。

## 功能特性

**学生端（买卖一体）**

- 首页浏览闲置、按分类筛选、关键词搜索、收藏与取消收藏
- 发布闲置、编辑闲置信息、上架/下架、图片上传
- 购物车、提交订单、支付方式选择、订单进度跟踪
- 站内会话（轮询式聊天）、站内通知、评价与回复
- 个人资料、头像、密码维护

**管理端**

- 数据看板：交易概览、热销闲置、趋势统计（ECharts）
- 用户管理：检索、禁用/启用、重置密码、查看账号详情
- 闲置审核：待审核、通过、驳回
- 订单管理：平台介入纠纷、处理退款、强制关单、放款结算
- 评价管理、轮播图、公告、平台参数、系统消息推送

**核心业务规则**

- 二手闲置只有一件：`stock` 为 `1`（在售）或 `0`（已售出），下单即置 0，取消或退款后还原；购物车无数量选择，订单项无数量字段。
- 资金托管：买家付款后钱由平台保管，卖家当面交付、买家确认收到后，管理员放款，钱才到卖家账户。
- 订单状态：`0` 待付款、`1` 待交付、`2` 已交付、`3` 已完成、`4` 已取消、`5` 取消待确认。
- 交易方式：当面交易，交易地点只记录在闲置的 `trade_place` 字段，无物流、无收货地址。
- 已付款订单买家取消时先进入「取消待确认」，卖家确认未交付后才退款，避免卖家钱货两空。
- 定时任务：下单 15 分钟未付款自动取消并释放闲置；卖家确认交付后 7 天买家未确认则系统自动确认收货。

## 技术栈

| 层 | 技术 | 版本 |
| --- | --- | --- |
| 前端 | Vue 3 / Vite / Vue Router / Pinia | 3.4 / 5.4 / 4.3 / 2.1 |
| 前端 | Element Plus / Axios / ECharts | 2.7 / 1.7 / 5.5 |
| 后端 | Spring Boot / Java | 3.2.5 / 17 |
| 持久层 | MyBatis-Plus / MySQL | 3.5.6 / 8.0 |
| 认证 | JWT（jjwt） | 0.12.5 |
| 接口文档 | SpringDoc OpenAPI（Swagger UI） | 2.5.0 |

## 目录结构

```
campus-second/
├── campus-second-backend/        # Spring Boot 后端
│   ├── pom.xml
│   ├── sql/markat.sql            # 建库 + 建表 + 种子数据（唯一初始化脚本）
│   ├── src/main/java/com/campus/market/
│   │   ├── common/               # 统一响应、常量、业务异常
│   │   ├── config/               # CORS、MVC、Swagger 配置
│   │   ├── controller/           # 13 个业务 Controller + 1 个全局异常处理器
│   │   ├── dto/                  # 请求 / 响应对象
│   │   ├── entity/               # 实体类
│   │   ├── interceptor/          # JWT 登录拦截器
│   │   ├── mapper/               # MyBatis-Plus Mapper
│   │   ├── service/              # 业务接口与实现
│   │   ├── task/                 # 自动取消 / 自动确认定时任务
│   │   └── util/                 # JWT、订单号、上传路径工具
│   ├── src/main/resources/
│   │   ├── application.yml
│   │   └── mapper/               # 手写 SQL 的 XML
│   └── uploads/                  # 种子数据引用的图片
└── campus-second-frontend/       # Vue 3 前端
    ├── index.html
    ├── vite.config.js            # /api 与 /uploads 代理到 8080
    ├── package.json
    └── src/
        ├── api/                  # 按业务模块拆分的 Axios 封装
        ├── components/            # 通用组件
        ├── layouts/               # 前台框架 / 后台内容区框架
        ├── router/                # 路由与角色守卫
        ├── stores/                # Pinia 用户 / 购物车状态
        ├── utils/                 # 常量、登录态、视图缓存
        └── views/                 # 前台页面 / 后台页面
```

## 快速开始

### 环境要求

- JDK 17
- Maven 3.9+
- MySQL 8.0
- Node.js 18+

### 1. 初始化数据库

```bash
mysql -u root -p < campus-second-backend/sql/markat.sql
```

脚本会创建 `campus_market` 库、13 张表和种子数据（6 个账号、14 件闲置）。脚本内部设置了 `SQL_MODE=''`，因为种子数据的时间字面量不规范；从命令行导入时不要额外启用严格模式。

### 2. 配置后端

编辑 `campus-second-backend/src/main/resources/application.yml`，把 MySQL 用户名和密码改成自己本机的值。JWT 密钥与上传目录也在该文件中，上传目录可通过环境变量 `UPLOAD_PATH` 覆盖（默认 `./uploads`，相对后端工作目录）。

> 提交到公开仓库前，请务必把数据库密码和 JWT 密钥换成自己的值，不要把本机凭据推上去。

### 3. 启动后端

```bash
cd campus-second-backend
mvn spring-boot:run
```

服务监听 `8080`，接口统一前缀 `/api/v1`。接口文档：

- Swagger UI：<http://localhost:8080/swagger-ui/index.html>
- OpenAPI JSON：<http://localhost:8080/v3/api-docs>

### 4. 启动前端

```bash
cd campus-second-frontend
npm install
npm run dev
```

访问 <http://localhost:5173>。开发服务器已配置代理，`/api` 和 `/uploads` 都会转发到 `http://localhost:8080`，不需要额外配置跨域。

生产构建：

```bash
npm run build
```

## 默认测试账号

初始密码统一为 `123456`（与 `platform_setting.default_password` 一致，数据库存的是 BCrypt 哈希）。

| 账号 | 角色 | 用途 |
| --- | --- | --- |
| `admin` | 管理员 | 审核、用户管理、纠纷处理、放款 |
| `student1` | 学生 | 已发布多件闲置，适合测试详情、下单、评价 |
| `student2` | 学生 | 已发布闲置，适合测试买卖交互 |
| `student3` ~ `student5` | 学生 | 无闲置，适合测试空列表与发布流程 |

## 接口约定

所有接口返回统一结构：

```json
{ "code": 0, "message": "success", "data": {} }
```

`code` 为 `0` 表示成功；分页数据的 `data` 结构为 `{ "list": [], "total": 0, "page": 1, "size": 10, "totalPages": 0 }`。

需要登录的接口在请求头携带 `Authorization: Bearer <token>`，Token 从登录接口的 `data` 中取，有效期 7 天。账号被禁用或角色变更后，旧 Token 会立刻按数据库最新状态失效。

权限失败返回 HTTP 200 + `code: 10003`，未登录返回 HTTP 401；不要只看 HTTP 状态码判断业务结果。

完整接口清单、鉴权规则和逐接口测试示例见 [接口测试.md](接口测试.md)；需求与业务规则见 [项目需求文档.md](项目需求文档.md)。

## 说明

本项目用于学习与交流。资金支付为模拟流程（记录支付方式与支付时间），未接入真实支付网关；通知为站内消息，未接入短信或邮件。
