# EnterpriseHub

EnterpriseHub 是一个基于 Spring Boot 3 和 Vue 3 的企业级业务协同与智能运营平台。项目采用模块化单体架构，覆盖组织权限、通用申请、审批流、合同、资产、费用、通知、审计、Dashboard、AI 辅助、异步导出和工程化运维能力。

技术规格、表结构、状态值、API 路径、Redis Key、RabbitMQ 事件名和验收标准以 [TECH_SPEC.md](TECH_SPEC.md) 为准。

## 当前状态

已完成 TECH_SPEC.md 定义的 Phase 0 到 Phase 7：

- Phase 0：Java 17、Spring Boot 3、Maven、统一响应、错误码、TraceId、OpenAPI、Actuator、Flyway 基线。
- Phase 1：用户、部门、角色、权限、JWT 登录、Redis Refresh Token、RBAC 和数据范围。
- Phase 2：申请草稿、提交、撤销、审批待办、领取、同意、驳回、审批记录和金额路由。
- Phase 3：合同、资产、资产记录、费用、费用明细、状态机和金额校验。
- Phase 4：Redis 缓存、幂等、分布式锁、RabbitMQ、Outbox、重试、DLQ 和 ShedLock。
- Phase 5：Vue 3 管理端、Dashboard、通知、审计日志和异步导出。
- Phase 6：AI 知识问答、审批辅助、自然语言统计、SafeQueryCode 白名单和 AI 审计。
- Phase 7：Docker Compose、Nginx、Prometheus、Grafana、业务指标、备份恢复文档和 JMeter 冒烟计划。

## 技术栈

| Layer | Technology |
|---|---|
| Backend | Java 17, Spring Boot 3.4, Spring Security 6, MyBatis-Plus, Bean Validation |
| Database | MySQL 8, Flyway |
| Cache | Redis, Spring Data Redis |
| Message | RabbitMQ Topic Exchange, Outbox, Publisher Confirm, Manual Ack |
| File/Object | MinIO |
| Frontend | Vue 3, Vite |
| Observability | Actuator, Micrometer, Prometheus, Grafana |
| Runtime | Docker, Docker Compose, Nginx |
| Tests | JUnit 5, Spring Boot Test, JMeter smoke plan |

## 功能范围

后端 API 统一使用 `/api/v1` 前缀，返回统一 `ApiResponse`，并在响应中携带 `traceId`。

主要模块：

- 认证与会话：登录、刷新、退出、当前用户。
- 组织与权限：部门树、用户、角色、权限、数据范围。
- 申请与审批：通用申请、工作流定义、审批待办、审批历史、领取、同意、驳回。
- 业务模块：合同、资产、费用。
- 消息与一致性：Outbox 事件、RabbitMQ 消费、通知、审计、统计。
- Dashboard：overview、trend、departments、applications。
- AI：知识问答、审批辅助、安全统计查询。
- 导出：异步导出申请和审计日志，结果写入 MinIO。
- 运维：指标、Grafana dashboard、备份、恢复、JMeter 冒烟验证。

## 目录结构

```text
.
├── src/main/java/com/enterprisehub
│   ├── ai                 # AI 问答、审批辅助、SafeQueryCode 统计
│   ├── application        # 申请、工作流、审批
│   ├── audit              # 审计日志与脱敏
│   ├── business           # 合同、资产、费用
│   ├── common             # 统一响应、异常、TraceId、幂等
│   ├── config             # Redis、RabbitMQ、MinIO、OpenAPI、ShedLock
│   ├── dashboard          # Dashboard 聚合查询
│   ├── export             # 异步导出
│   ├── notification       # 站内通知
│   ├── observability      # 业务指标
│   └── security           # JWT、RBAC、用户组织权限
├── src/main/resources
│   ├── application*.yml   # local/dev/docker 配置
│   └── db/migration       # Flyway 迁移
├── frontend               # Vue 3 管理端
├── deploy                 # Nginx、Prometheus、Grafana 配置
├── docs                   # 运维手册
├── performance            # JMeter 冒烟计划
└── scripts                # 备份、恢复、集成检查脚本
```

## 快速启动

### 1. 准备环境变量

```powershell
Copy-Item .env.example .env
```

至少需要填写：

- `JWT_SECRET`：生产或验收环境必须使用足够长的随机密钥。
- `GRAFANA_ADMIN_PASSWORD`：Grafana 管理员密码。
- MySQL、RabbitMQ、MinIO 等基础设施密码：对外暴露前必须替换默认值。

默认 Compose profile 是 `docker,dev`，会启用开发管理员种子数据：

- 用户名：`admin`
- 密码：`Admin@123456`

该账号只用于本地开发和验收，不能用于生产。

### 2. 启动完整栈

```powershell
docker compose --env-file .env up -d --build
docker compose --env-file .env ps
```

访问入口：

| Service | URL |
|---|---|
| 管理端 | `http://localhost:8088` |
| Prometheus | `http://localhost:9090` |
| Grafana | `http://localhost:3000` |
| RabbitMQ Management | `http://localhost:15672` |
| MinIO Console | `http://localhost:9001` |

应用容器不直接暴露到宿主机。Nginx 代理静态前端和 `/api/`，不暴露 `/actuator/`。

### 3. 停止服务

```powershell
docker compose --env-file .env down
```

如需清理数据卷，先确认不需要保留数据，再执行：

```powershell
docker compose --env-file .env down -v
```

## 本地开发

后端默认 `local` profile 可在没有 MySQL、Redis、RabbitMQ、MinIO 时启动测试上下文。

运行后端测试：

```powershell
mvn test
```

如果本机没有 Maven，可使用 Docker：

```powershell
docker run --rm -v "${PWD}:/workspace" -w /workspace `
  maven:3.9.9-eclipse-temurin-17 mvn -B test
```

连接本地 Docker 基础设施运行后端：

```powershell
docker run --rm -p 8080:8080 `
  -e SPRING_PROFILES_ACTIVE=dev `
  -e DB_URL="jdbc:mysql://host.docker.internal:3306/enterprise_hub?useUnicode=true&characterEncoding=utf8&serverTimezone=UTC" `
  -e DB_USERNAME=enterprise_hub `
  -e DB_PASSWORD=enterprise_hub `
  -e REDIS_HOST=host.docker.internal `
  -e RABBITMQ_HOST=host.docker.internal `
  -e RABBITMQ_USERNAME=enterprise_hub `
  -e RABBITMQ_PASSWORD=enterprise_hub `
  -e JWT_SECRET="replace-with-local-development-secret-at-least-32-chars" `
  -v "${PWD}:/workspace" -w /workspace `
  maven:3.9.9-eclipse-temurin-17 `
  mvn -B spring-boot:run
```

运行前端开发服务器：

```powershell
cd frontend
npm.cmd install
npm.cmd run dev
```

前端开发地址为 `http://localhost:5173`，Vite 会将 `/api` 代理到 `http://localhost:8080`。

## 常用验证

后端全量测试：

```powershell
mvn test
```

前端构建：

```powershell
cd frontend
npm.cmd run build
```

Compose 配置检查：

```powershell
docker compose --env-file .env config --quiet
```

JMeter 冒烟计划，本机已安装 JMeter 时：

```powershell
jmeter -n -t performance/enterprisehub-api-smoke.jmx `
  -JHOST=localhost -JPORT=8088 `
  -l performance/results.jtl `
  -e -o performance/report
```

不安装 JMeter 时可用 Docker 运行，要求完整 Compose 栈已经启动：

```powershell
docker run --rm --network enterprisehub_default `
  -v "${PWD}:/workspace" -w /workspace `
  maven:3.9.9-eclipse-temurin-17 `
  bash -lc "set -euo pipefail; \
    curl -fsSL https://archive.apache.org/dist/jmeter/binaries/apache-jmeter-5.6.3.tgz -o /tmp/apache-jmeter.tgz; \
    tar -xzf /tmp/apache-jmeter.tgz -C /tmp; \
    /tmp/apache-jmeter-5.6.3/bin/jmeter -n -t performance/enterprisehub-api-smoke.jmx \
      -JHOST=nginx -JPORT=80 \
      -l /tmp/enterprisehub-results.jtl \
      -e -o /tmp/enterprisehub-report"
```

代码空白检查：

```powershell
git diff --check
```

## 观测指标

Prometheus 通过 Compose 内部网络抓取 `app:8080/actuator/prometheus`。Grafana 会自动加载 `EnterpriseHub Operational Metrics` dashboard。

业务指标包括：

- `enterprisehub_login_total`：登录结果。
- `enterprisehub_approval_action_total`：审批动作。
- `enterprisehub_message_consume_total`：MQ 消费结果。
- `enterprisehub_job_execution_total`：定时任务执行结果。
- `enterprisehub_job_duration_seconds`：定时任务耗时。

Spring Boot 和 Micrometer 还会暴露 HTTP、JVM、进程、数据源和 RabbitMQ 客户端指标。

## 备份与恢复

创建 MySQL 逻辑备份：

```powershell
.\scripts\Backup-EnterpriseHub.ps1
```

恢复备份：

```powershell
.\scripts\Restore-EnterpriseHub.ps1 -BackupFile .\backups\enterprisehub-mysql-YYYYMMDDTHHMMSSZ.sql
```

恢复脚本需要显式输入 `RESTORE` 确认。附件和导出文件存储在 MinIO，不包含在 MySQL dump 中，需要单独备份对象存储或数据卷。

更多启动、指标、备份、恢复和事故检查步骤见 [docs/OPERATIONS.md](docs/OPERATIONS.md)。

## 验收记录

最近一次 Docker 化验收结果：

- Maven 源码测试：32 项通过。
- 前端 `npm.cmd run build`：通过。
- `docker compose --env-file .env.example config --quiet`：通过。
- 完整 Compose 栈 `up -d --build`：通过。
- Nginx、Prometheus ready、Grafana health：均返回 200。
- Prometheus target `enterprisehub-api`：`up`。
- 业务指标：登录、审批动作、MQ 消费、定时任务执行/耗时均已暴露。
- JMeter 冒烟计划：2 samples，0 errors。

性能数据必须来自真实压测。本仓库不提交虚构的 QPS、P95、P99 或缓存命中率。

## 生产注意事项

- 生产环境设置 `SPRING_PROFILES_ACTIVE=docker`，不要启用 `dev` 种子数据。
- 替换所有默认密码和密钥，禁止复用 `.env.example` 中的默认值。
- Nginx 默认不暴露 `/actuator/`，外部监控应通过受控网络访问。
- 生产备份必须同时覆盖 MySQL 和 MinIO 对象数据。
- AI 统计只允许落到后端白名单 `SafeQueryCode`，禁止让 LLM 生成 SQL 后直接执行。
