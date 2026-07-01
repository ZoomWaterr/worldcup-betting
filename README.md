# World Cup Betting

2026 世界杯竞猜平台，期末课程作业项目。项目采用 Spring Cloud 微服务后端 + Vue 3 前端，围绕赛事数据、用户登录、积分竞猜、赛果结算、排行榜和链路追踪构建完整业务闭环。

![数据看板](docs/screenshots/dashboard.png)

## 项目亮点

- 微服务拆分：`gateway`、`user-service`、`match-service`、`common` 多模块 Maven 工程。
- 服务治理：接入 Nacos 注册与配置中心，通过网关统一转发前端请求。
- 业务闭环：用户注册登录、比赛列表、下注、赛果结算、积分变动、排行榜展示。
- 异步结算：RabbitMQ 传递结算消息，用户服务消费后更新积分。
- 可观测性：Spring Cloud Sleuth + Zipkin 支持链路追踪。
- 前端展示：Vue 3 + Vite + ECharts，包含世界杯视觉首页、竞猜页、排行榜页和登录态导航。

## 技术栈

| 层级 | 技术 |
| --- | --- |
| 前端 | Vue 3, Vite, TypeScript, Vue Router, ECharts, GSAP, Tailwind CSS |
| 后端 | Spring Boot 2.7, Spring Cloud 2021, Spring Cloud Alibaba |
| 网关与治理 | Spring Cloud Gateway, Nacos, OpenFeign, Sentinel |
| 数据与消息 | MySQL, Redis, RabbitMQ |
| 追踪 | Sleuth, Zipkin |
| 构建 | Maven, npm |

## 系统结构

```mermaid
flowchart LR
  Browser[Vue 前端] --> Gateway[API Gateway]
  Gateway --> User[User Service]
  Gateway --> Match[Match Service]
  Match --> MQ[RabbitMQ]
  MQ --> User
  User --> MySQL[(MySQL)]
  Match --> MySQL
  User --> Redis[(Redis)]
  Match --> Redis
  Gateway --> Nacos[Nacos]
  User --> Nacos
  Match --> Nacos
  Gateway --> Zipkin[Zipkin]
  User --> Zipkin
  Match --> Zipkin
```

## 页面展示

### 竞猜页

展示赛程卡片、赔率信息、登录态下注入口和下注反馈。

![竞猜页](docs/screenshots/betting.png)

### 排行榜

展示用户积分排名、结算后的积分变化和前端动效。

![排行榜](docs/screenshots/leaderboard.png)

## 本地运行

### 后端

项目根目录提供了一键启动脚本：

```powershell
cd F:\Aweifuwu\worldcup-betting
.\start.bat
```

脚本会按本机课程环境启动或检查 MySQL、Redis、RabbitMQ、Nacos、Zipkin，并启动网关与两个业务服务。数据库初始化脚本在 `init.sql`。

### 前端

```powershell
cd F:\Aweifuwu\worldcup-betting\frontend
npm install
npm run dev
```

默认前端开发地址为 `http://127.0.0.1:5173`，API 网关默认地址为 `http://localhost:9000`。

## 验证命令

```powershell
cd F:\Aweifuwu\worldcup-betting\frontend
npm test
npm run build
```

后端可使用 Maven 多模块构建：

```powershell
mvn -DskipTests install
```

## 目录说明

| 路径 | 说明 |
| --- | --- |
| `frontend/` | Vue 3 前端应用 |
| `gateway/` | Spring Cloud Gateway 网关 |
| `user-service/` | 用户、登录、积分服务 |
| `match-service/` | 赛事、竞猜、结算服务 |
| `common/` | 公共实体和工具模块 |
| `nacos-config/` | Nacos 配置文件 |
| `scripts/` | 本地启动、环境检查、验收脚本 |
| `docs/screenshots/` | GitHub README 展示截图 |

