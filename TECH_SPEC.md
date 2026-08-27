# EnterpriseHub 技术规格说明

> 版本：v1.0
> 基线：`EnterpriseHub_项目功能需求与实现细节.md`
> 日期：2026-08-25
> 状态：开发基线，后续变更必须更新本文件

## 1. 文档目标

本文件把项目功能需求固化为可执行的后端技术约束，作为数据库迁移、Java 包结构、接口开发、缓存与消息实现、测试和 Codex 分阶段执行的唯一技术基线。

## 2. 已确定的技术决策

| 项目 | 决策 |
|---|---|
| 架构 | 模块化单体，先不拆微服务；模块通过应用服务和领域事件协作 |
| 后端 | Java 17、Spring Boot 3、Spring Security 6、MyBatis-Plus、Bean Validation |
| 数据库 | MySQL 8.0+，InnoDB，`utf8mb4`，UTC 存储 `DATETIME(3)` |
| 缓存 | Redis，Spring Data Redis；缓存不是事实数据源 |
| 消息 | RabbitMQ，Topic Exchange + Outbox + Publisher Confirm |
| 文件 | MVP 使用 MinIO；数据库只保存文件元数据 |
| 鉴权 | JWT Access Token + Redis 管理的 Refresh Token；密码 BCrypt |
| 工作流 | 自研轻量审批流，支持串行节点和金额条件；不引入 BPM 引擎 |
| 并发 | 业务表 `version` 乐观锁；定时任务使用 ShedLock |
| API | `/api/v1` 前缀，统一响应、分页、错误码和 TraceId |
| AI | 只读、可解释、可审计；AI 不能直接改变业务状态或执行任意 SQL |
| 删除 | 业务数据原则上不物理删除，使用 `deleted` 软删除字段 |

### 2.1 统一数据约定

- 所有主键使用 `BIGINT UNSIGNED AUTO_INCREMENT`。
- 所有业务编号由应用层生成，格式示例：`APP-20260825-000001`。
- 金额统一 `DECIMAL(18,2)`，Java 使用 `BigDecimal`。
- `created_at`、`updated_at`、`deleted`、`version` 为公共字段；更新必须维护 `updated_at` 和 `version`。
- 外键关系由应用和索引保证；生产环境不依赖跨模块数据库级联删除。
- JSON 字段只存扩展属性或快照，不存核心可检索字段。
- 列表接口默认按 `created_at DESC, id DESC` 排序，使用页码分页；大数据导出走异步任务。

## 3. 业务边界

```mermaid
flowchart LR
    U[用户与组织] --> A[业务申请]
    A --> W[审批工作流]
    W --> C[合同]
    W --> E[费用]
    W --> AS[资产]
    A --> F[附件]
    A --> N[通知]
    A --> O[Outbox]
    O --> MQ[RabbitMQ]
    MQ --> N
    MQ --> AU[审计/统计]
    U --> AI[AI 助手]
    AI --> K[知识库/安全统计查询]
```

核心闭环：

```text
创建草稿 -> 提交申请 -> 创建流程实例 -> 审批节点流转
-> 通过/驳回/撤销 -> 业务执行 -> 通知、统计、审计
```

业务申请 `business_application` 是采购、费用、合同、资产、出差、预算和用章等通用入口。各业务模块保存自己的明细表，通过 `application_id` 关联，不把所有业务字段塞进申请表。

## 4. 数据库 ER 图

```mermaid
erDiagram
    SYS_DEPARTMENT ||--o{ SYS_USER : contains
    SYS_DEPARTMENT ||--o{ SYS_DEPARTMENT : parent
    SYS_USER ||--o{ SYS_USER_ROLE : has
    SYS_ROLE ||--o{ SYS_USER_ROLE : grants
    SYS_ROLE ||--o{ SYS_ROLE_PERMISSION : owns
    SYS_PERMISSION ||--o{ SYS_ROLE_PERMISSION : includes

    SYS_USER ||--o{ BUSINESS_APPLICATION : submits
    SYS_DEPARTMENT ||--o{ BUSINESS_APPLICATION : owns
    BUSINESS_APPLICATION ||--o{ APPLICATION_ATTACHMENT : attaches
    BUSINESS_APPLICATION ||--o| WORKFLOW_INSTANCE : starts
    WORKFLOW_DEFINITION ||--o{ WORKFLOW_NODE : defines
    WORKFLOW_DEFINITION ||--o{ WORKFLOW_INSTANCE : versions
    WORKFLOW_INSTANCE ||--o{ APPROVAL_TASK : contains
    APPROVAL_TASK ||--o{ APPROVAL_RECORD : records
    SYS_USER ||--o{ APPROVAL_TASK : assigned
    SYS_USER ||--o{ APPROVAL_RECORD : acts

    BUSINESS_APPLICATION ||--o{ CONTRACT : creates
    BUSINESS_APPLICATION ||--o| EXPENSE : creates
    EXPENSE ||--o{ EXPENSE_ITEM : contains
    BUSINESS_APPLICATION ||--o| ASSET_REQUEST : creates
    ASSET ||--o{ ASSET_RECORD : tracks
    SYS_USER ||--o{ ASSET_RECORD : operates

    SYS_USER ||--o{ NOTIFICATION : receives
    SYS_USER ||--o{ AUDIT_LOG : operates
    OUTBOX_EVENT }o--|| BUSINESS_APPLICATION : references
    FILE_OBJECT ||--o{ APPLICATION_ATTACHMENT : links
```

## 5. 完整表结构

以下 DDL 是逻辑基线，实际项目通过 Flyway 迁移拆分为 `V1__init.sql`、`V2__workflow.sql` 等文件。所有表默认添加：

```sql
ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
```

### 5.1 系统与权限表

```sql
CREATE TABLE sys_department (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    parent_id BIGINT UNSIGNED NULL,
    dept_code VARCHAR(64) NOT NULL,
    dept_name VARCHAR(100) NOT NULL,
    leader_id BIGINT UNSIGNED NULL,
    sort_no INT NOT NULL DEFAULT 0,
    status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    deleted TINYINT NOT NULL DEFAULT 0,
    version INT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_dept_code (dept_code),
    KEY idx_dept_parent (parent_id),
    KEY idx_dept_status (status)
);

CREATE TABLE sys_user (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(64) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    real_name VARCHAR(100) NOT NULL,
    phone VARCHAR(32) NULL,
    email VARCHAR(128) NULL,
    department_id BIGINT UNSIGNED NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
    last_login_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    deleted TINYINT NOT NULL DEFAULT 0,
    version INT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_user_username (username),
    UNIQUE KEY uk_user_phone (phone),
    KEY idx_user_department (department_id),
    KEY idx_user_status (status)
);

CREATE TABLE sys_role (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    role_code VARCHAR(64) NOT NULL,
    role_name VARCHAR(100) NOT NULL,
    description VARCHAR(255) NULL,
    data_scope VARCHAR(16) NOT NULL DEFAULT 'SELF',
    status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    deleted TINYINT NOT NULL DEFAULT 0,
    version INT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_role_code (role_code)
);

CREATE TABLE sys_permission (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    permission_code VARCHAR(100) NOT NULL,
    permission_name VARCHAR(100) NOT NULL,
    resource_type VARCHAR(32) NOT NULL,
    http_method VARCHAR(16) NULL,
    path_pattern VARCHAR(255) NULL,
    description VARCHAR(255) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    deleted TINYINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_permission_code (permission_code)
);

CREATE TABLE sys_user_role (
    user_id BIGINT UNSIGNED NOT NULL,
    role_id BIGINT UNSIGNED NOT NULL,
    created_at DATETIME(3) NOT NULL,
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE sys_role_permission (
    role_id BIGINT UNSIGNED NOT NULL,
    permission_id BIGINT UNSIGNED NOT NULL,
    created_at DATETIME(3) NOT NULL,
    PRIMARY KEY (role_id, permission_id)
);

CREATE TABLE sys_dictionary (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    dict_type VARCHAR(64) NOT NULL,
    dict_code VARCHAR(64) NOT NULL,
    dict_label VARCHAR(100) NOT NULL,
    dict_value VARCHAR(255) NOT NULL,
    sort_no INT NOT NULL DEFAULT 0,
    status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    deleted TINYINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_dict_type_code (dict_type, dict_code),
    KEY idx_dict_type_status (dict_type, status)
);
```

角色数据范围按 `ALL > DEPARTMENT > SELF` 比较，用户最终数据范围取其启用角色中的最大范围。

约定：`sys_user.status` 为 `ENABLED/DISABLED`；`sys_department.status`、`sys_role.status` 和字典状态为 `ENABLED/DISABLED`。禁用用户不能登录，但不影响其历史审批记录。

### 5.2 申请与附件表

```sql
CREATE TABLE business_application (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    application_no VARCHAR(64) NOT NULL,
    type VARCHAR(32) NOT NULL,
    title VARCHAR(200) NOT NULL,
    applicant_id BIGINT UNSIGNED NOT NULL,
    department_id BIGINT UNSIGNED NOT NULL,
    amount DECIMAL(18,2) NULL,
    currency CHAR(3) NOT NULL DEFAULT 'CNY',
    status VARCHAR(32) NOT NULL DEFAULT 'DRAFT',
    current_node_code VARCHAR(64) NULL,
    business_data JSON NULL,
    submitted_at DATETIME(3) NULL,
    completed_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    deleted TINYINT NOT NULL DEFAULT 0,
    version INT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_application_no (application_no),
    KEY idx_application_applicant (applicant_id, created_at),
    KEY idx_application_department (department_id, created_at),
    KEY idx_application_status (status, created_at),
    KEY idx_application_type (type, created_at)
);

CREATE TABLE file_object (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    file_key VARCHAR(255) NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(128) NOT NULL,
    file_size BIGINT UNSIGNED NOT NULL,
    bucket VARCHAR(100) NOT NULL,
    object_key VARCHAR(500) NOT NULL,
    sha256 CHAR(64) NULL,
    uploader_id BIGINT UNSIGNED NOT NULL,
    created_at DATETIME(3) NOT NULL,
    deleted TINYINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_file_key (file_key),
    KEY idx_file_uploader (uploader_id)
);

CREATE TABLE application_attachment (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    application_id BIGINT UNSIGNED NOT NULL,
    file_id BIGINT UNSIGNED NOT NULL,
    attachment_type VARCHAR(32) NOT NULL DEFAULT 'GENERAL',
    created_at DATETIME(3) NOT NULL,
    UNIQUE KEY uk_application_file (application_id, file_id),
    KEY idx_attachment_application (application_id)
);
```

`business_data` 仅用于业务类型的非核心扩展字段；采购供应商、发票等需要检索或统计的字段必须进入专用表或明细表。上传白名单为 PDF、DOCX、XLSX、PNG、JPG，单文件大小上限和病毒扫描结果由配置控制。

### 5.3 工作流与审批表

```sql
CREATE TABLE workflow_definition (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    definition_code VARCHAR(64) NOT NULL,
    definition_name VARCHAR(100) NOT NULL,
    business_type VARCHAR(32) NOT NULL,
    version_no INT NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
    description VARCHAR(255) NULL,
    created_by BIGINT UNSIGNED NOT NULL,
    published_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    deleted TINYINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_workflow_definition_version (definition_code, version_no),
    KEY idx_workflow_business_status (business_type, status)
);

CREATE TABLE workflow_node (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    definition_id BIGINT UNSIGNED NOT NULL,
    node_code VARCHAR(64) NOT NULL,
    node_name VARCHAR(100) NOT NULL,
    node_type VARCHAR(16) NOT NULL DEFAULT 'APPROVAL',
    sequence_no INT NOT NULL,
    assignee_type VARCHAR(32) NOT NULL,
    assignee_value VARCHAR(255) NOT NULL,
    condition_expression VARCHAR(500) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    UNIQUE KEY uk_workflow_node (definition_id, node_code),
    UNIQUE KEY uk_workflow_sequence (definition_id, sequence_no),
    KEY idx_workflow_node_definition (definition_id)
);

CREATE TABLE workflow_instance (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    instance_no VARCHAR(64) NOT NULL,
    definition_id BIGINT UNSIGNED NOT NULL,
    application_id BIGINT UNSIGNED NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'PROCESSING',
    current_node_code VARCHAR(64) NULL,
    started_at DATETIME(3) NOT NULL,
    finished_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    version INT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_workflow_instance_no (instance_no),
    UNIQUE KEY uk_workflow_application (application_id),
    KEY idx_workflow_instance_status (status, updated_at)
);

CREATE TABLE approval_task (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    task_no VARCHAR(64) NOT NULL,
    instance_id BIGINT UNSIGNED NOT NULL,
    node_id BIGINT UNSIGNED NOT NULL,
    application_id BIGINT UNSIGNED NOT NULL,
    assignee_id BIGINT UNSIGNED NULL,
    assignee_role_code VARCHAR(64) NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    claimed_at DATETIME(3) NULL,
    completed_at DATETIME(3) NULL,
    due_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    version INT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_approval_task_no (task_no),
    KEY idx_task_assignee_status (assignee_id, status, created_at),
    KEY idx_task_application (application_id),
    KEY idx_task_instance_node (instance_id, node_id)
);

CREATE TABLE approval_record (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    task_id BIGINT UNSIGNED NOT NULL,
    instance_id BIGINT UNSIGNED NOT NULL,
    application_id BIGINT UNSIGNED NOT NULL,
    operator_id BIGINT UNSIGNED NOT NULL,
    action VARCHAR(32) NOT NULL,
    comment VARCHAR(1000) NULL,
    before_status VARCHAR(32) NOT NULL,
    after_status VARCHAR(32) NOT NULL,
    created_at DATETIME(3) NOT NULL,
    KEY idx_approval_record_application (application_id, created_at),
    KEY idx_approval_record_operator (operator_id, created_at)
);
```

MVP 只支持 `APPROVAL` 和 `END` 节点，节点按 `sequence_no` 串行执行。`assignee_type` 支持 `USER`、`ROLE`、`DEPARTMENT_LEADER`、`APPLICANT_LEADER`。金额条件使用后端白名单规则解析，不执行任意 SpEL 或脚本；允许值固定为 `AMOUNT_LE_10000`、`AMOUNT_GT_10000_AND_LE_100000`、`AMOUNT_GT_100000`，空值表示无金额条件。

### 5.4 合同、资产和费用表

```sql
CREATE TABLE contract (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    contract_no VARCHAR(64) NOT NULL,
    name VARCHAR(200) NOT NULL,
    contract_type VARCHAR(32) NOT NULL,
    party_a VARCHAR(200) NOT NULL,
    party_b VARCHAR(200) NOT NULL,
    amount DECIMAL(18,2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'CNY',
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'DRAFT',
    owner_id BIGINT UNSIGNED NOT NULL,
    department_id BIGINT UNSIGNED NOT NULL,
    application_id BIGINT UNSIGNED NULL,
    content_summary VARCHAR(1000) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    deleted TINYINT NOT NULL DEFAULT 0,
    version INT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_contract_no (contract_no),
    KEY idx_contract_end_date (end_date, status),
    KEY idx_contract_status (status, updated_at),
    KEY idx_contract_owner (owner_id),
    KEY idx_contract_application (application_id)
);

CREATE TABLE asset (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    asset_no VARCHAR(64) NOT NULL,
    asset_name VARCHAR(200) NOT NULL,
    category_code VARCHAR(64) NOT NULL,
    serial_no VARCHAR(128) NULL,
    purchase_amount DECIMAL(18,2) NOT NULL,
    purchase_date DATE NULL,
    location VARCHAR(255) NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'AVAILABLE',
    custodian_id BIGINT UNSIGNED NULL,
    department_id BIGINT UNSIGNED NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    deleted TINYINT NOT NULL DEFAULT 0,
    version INT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_asset_no (asset_no),
    UNIQUE KEY uk_asset_serial (serial_no),
    KEY idx_asset_status (status),
    KEY idx_asset_custodian (custodian_id),
    KEY idx_asset_department (department_id)
);

CREATE TABLE asset_request (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    application_id BIGINT UNSIGNED NOT NULL,
    asset_id BIGINT UNSIGNED NULL,
    request_type VARCHAR(32) NOT NULL,
    quantity INT NOT NULL DEFAULT 1,
    expected_return_date DATE NULL,
    reason VARCHAR(500) NOT NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    UNIQUE KEY uk_asset_request_application (application_id),
    KEY idx_asset_request_asset (asset_id)
);

CREATE TABLE asset_record (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    asset_id BIGINT UNSIGNED NOT NULL,
    operator_id BIGINT UNSIGNED NOT NULL,
    from_user_id BIGINT UNSIGNED NULL,
    to_user_id BIGINT UNSIGNED NULL,
    from_department_id BIGINT UNSIGNED NULL,
    to_department_id BIGINT UNSIGNED NULL,
    action VARCHAR(32) NOT NULL,
    remark VARCHAR(500) NULL,
    created_at DATETIME(3) NOT NULL,
    KEY idx_asset_record_asset (asset_id, created_at),
    KEY idx_asset_record_operator (operator_id, created_at)
);

CREATE TABLE expense (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    application_id BIGINT UNSIGNED NOT NULL,
    expense_no VARCHAR(64) NOT NULL,
    expense_type VARCHAR(32) NOT NULL,
    total_amount DECIMAL(18,2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'CNY',
    invoice_count INT NOT NULL DEFAULT 0,
    finance_status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    reimbursement_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    deleted TINYINT NOT NULL DEFAULT 0,
    version INT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_expense_no (expense_no),
    UNIQUE KEY uk_expense_application (application_id),
    KEY idx_expense_finance_status (finance_status, created_at)
);

CREATE TABLE expense_item (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    expense_id BIGINT UNSIGNED NOT NULL,
    expense_date DATE NOT NULL,
    category_code VARCHAR(64) NOT NULL,
    description VARCHAR(500) NOT NULL,
    amount DECIMAL(18,2) NOT NULL,
    invoice_file_id BIGINT UNSIGNED NULL,
    created_at DATETIME(3) NOT NULL,
    KEY idx_expense_item_expense (expense_id),
    KEY idx_expense_item_date (expense_date)
);
```

资产状态：`AVAILABLE -> IN_USE -> AVAILABLE`，或 `AVAILABLE -> MAINTENANCE -> AVAILABLE`；`IN_USE -> TRANSFERRED` 只在资产调拨完成时使用；任何状态都不能恢复到 `SCRAPPED`。

### 5.5 通知、审计与一致性表

```sql
CREATE TABLE notification (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    recipient_id BIGINT UNSIGNED NOT NULL,
    channel VARCHAR(16) NOT NULL DEFAULT 'IN_APP',
    title VARCHAR(200) NOT NULL,
    content VARCHAR(2000) NOT NULL,
    business_type VARCHAR(32) NULL,
    business_id BIGINT UNSIGNED NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'UNREAD',
    sent_at DATETIME(3) NULL,
    read_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL,
    KEY idx_notification_recipient (recipient_id, status, created_at),
    KEY idx_notification_business (business_type, business_id)
);

CREATE TABLE audit_log (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    trace_id VARCHAR(64) NULL,
    user_id BIGINT UNSIGNED NULL,
    username VARCHAR(64) NULL,
    operation VARCHAR(100) NOT NULL,
    module VARCHAR(64) NOT NULL,
    resource_type VARCHAR(64) NULL,
    resource_id VARCHAR(64) NULL,
    request_method VARCHAR(16) NULL,
    request_uri VARCHAR(500) NULL,
    request_ip VARCHAR(64) NULL,
    result VARCHAR(16) NOT NULL,
    error_code VARCHAR(64) NULL,
    detail_json JSON NULL,
    created_at DATETIME(3) NOT NULL,
    KEY idx_audit_user_created (user_id, created_at),
    KEY idx_audit_resource (resource_type, resource_id, created_at),
    KEY idx_audit_created_at (created_at)
);

CREATE TABLE outbox_event (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    event_id CHAR(36) NOT NULL,
    aggregate_type VARCHAR(64) NOT NULL,
    aggregate_id BIGINT UNSIGNED NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    payload_json JSON NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'NEW',
    retry_count INT NOT NULL DEFAULT 0,
    next_retry_at DATETIME(3) NULL,
    published_at DATETIME(3) NULL,
    last_error VARCHAR(1000) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    UNIQUE KEY uk_outbox_event_id (event_id),
    KEY idx_outbox_dispatch (status, next_retry_at, id),
    KEY idx_outbox_aggregate (aggregate_type, aggregate_id)
);

CREATE TABLE ai_query_log (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT UNSIGNED NOT NULL,
    query_type VARCHAR(32) NOT NULL,
    question VARCHAR(2000) NOT NULL,
    intent_code VARCHAR(64) NULL,
    safe_query_code VARCHAR(128) NULL,
    answer_text TEXT NULL,
    source_refs_json JSON NULL,
    risk_flags_json JSON NULL,
    model_name VARCHAR(100) NULL,
    latency_ms INT NULL,
    created_at DATETIME(3) NOT NULL,
    KEY idx_ai_query_user_created (user_id, created_at),
    KEY idx_ai_query_type_created (query_type, created_at)
);
```

`outbox_event.status` 为 `NEW/PUBLISHED/FAILED`。消息发布成功只代表进入 RabbitMQ，消费者是否处理成功由消费者自己的幂等记录或业务唯一键保证。`detail_json`、`payload_json` 和 AI 日志必须脱敏，禁止保存密码、Token、完整身份证号和银行卡号。

### 5.6 Refresh Token 表

Refresh Token 的真实值只存 Redis；数据库保留撤销和审计元数据：

```sql
CREATE TABLE auth_session (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    session_id CHAR(36) NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    refresh_token_hash CHAR(64) NOT NULL,
    device_info VARCHAR(255) NULL,
    ip VARCHAR(64) NULL,
    expires_at DATETIME(3) NOT NULL,
    revoked_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL,
    UNIQUE KEY uk_auth_session (session_id),
    KEY idx_auth_session_user (user_id, revoked_at),
    KEY idx_auth_session_expire (expires_at)
);
```

## 6. Java 工程与包结构

第一版采用单 Maven 工程，包名固定为 `com.enterprisehub`；按业务模块垂直拆包，避免全局大而平的 `service` 包。

```text
enterprise-hub/
├─ pom.xml
├─ src/main/java/com/enterprisehub/
│  ├─ EnterpriseHubApplication.java
│  ├─ common/
│  │  ├─ api/             # ApiResponse, PageResponse
│  │  ├─ exception/       # BusinessException, ErrorCode, GlobalExceptionHandler
│  │  ├─ web/             # TraceIdFilter, CurrentUser, JacksonConfig
│  │  ├─ validation/      # 自定义校验器
│  │  ├─ idempotency/     # 幂等注解与拦截器
│  │  └─ audit/           # 审计事件发布
│  ├─ config/             # MyBatis, Redis, Rabbit, OpenAPI, Scheduler
│  ├─ security/
│  │  ├─ config/
│  │  ├─ jwt/
│  │  ├─ filter/
│  │  └─ principal/
│  ├─ user/
│  │  ├─ controller/
│  │  ├─ service/
│  │  ├─ domain/
│  │  ├─ mapper/
│  │  ├─ entity/
│  │  ├─ dto/
│  │  └─ vo/
│  ├─ application/
│  ├─ workflow/
│  ├─ contract/
│  ├─ asset/
│  ├─ expense/
│  ├─ notification/
│  ├─ audit/
│  ├─ dashboard/
│  ├─ file/
│  ├─ outbox/
│  └─ ai/
├─ src/main/resources/
│  ├─ application.yml
│  ├─ mapper/**/*.xml
│  └─ db/migration/V*.sql
└─ src/test/
```

每个业务模块统一：

```text
controller -> application service -> domain rule -> mapper
                         └-> event publisher/outbox
```

- Controller 只做鉴权、参数绑定、调用应用服务和返回 VO。
- Application Service 负责事务边界和用例编排。
- Domain 负责状态转换、金额规则、审批规则等可测试业务逻辑。
- Mapper 只负责持久化，不在 XML 中实现跨用例业务判断。
- DTO 不直接暴露 Entity；VO 不返回密码哈希、内部 Token 或敏感字段。

## 7. API 清单

### 7.1 通用约定

- Header：`Authorization: Bearer <accessToken>`、`X-Trace-Id` 可选。
- 写接口支持 `Idempotency-Key`；同一用户、同一路径、同一 Key 在 TTL 内必须返回同一业务结果。
- 分页参数：`page` 从 1 开始，`size` 默认 20，最大 100。
- 统一返回：

```json
{
  "code": 0,
  "message": "success",
  "data": {},
  "traceId": "01J..."
}
```

### 7.2 认证与用户组织

| 方法 | 路径 | 权限 | 说明 |
|---|---|---|---|
| POST | `/api/v1/auth/login` | public | 用户名密码登录 |
| POST | `/api/v1/auth/refresh` | public | 刷新 Access Token |
| POST | `/api/v1/auth/logout` | login | 撤销当前会话 |
| GET | `/api/v1/auth/me` | login | 当前用户 |
| GET | `/api/v1/users` | `user:read` | 分页查询 |
| POST | `/api/v1/users` | `user:create` | 创建用户 |
| GET | `/api/v1/users/{id}` | `user:read` | 详情 |
| PUT | `/api/v1/users/{id}` | `user:update` | 编辑 |
| PATCH | `/api/v1/users/{id}/status` | `user:update` | 启用/禁用 |
| POST | `/api/v1/users/{id}/reset-password` | `user:update` | 重置密码 |
| PUT | `/api/v1/users/{id}/roles` | `user:update` | 分配角色 |
| DELETE | `/api/v1/users/{id}` | `user:delete` | 逻辑删除非当前用户 |
| GET | `/api/v1/departments/tree` | `department:read` | 部门树 |
| POST | `/api/v1/departments` | `department:create` | 创建部门 |
| PUT | `/api/v1/departments/{id}` | `department:update` | 编辑部门 |
| DELETE | `/api/v1/departments/{id}` | `department:delete` | 删除空部门 |
| GET | `/api/v1/roles` | `role:read` | 角色列表 |
| POST | `/api/v1/roles` | `role:create` | 创建角色 |
| PUT | `/api/v1/roles/{id}/permissions` | `role:update` | 设置权限 |
| GET | `/api/v1/permissions` | `permission:read` | 权限列表 |

### 7.3 业务申请与审批

| 方法 | 路径 | 权限 | 说明 |
|---|---|---|---|
| GET | `/api/v1/applications` | `application:read` | 按类型、状态、部门、申请人查询 |
| POST | `/api/v1/applications` | `application:create` | 创建草稿 |
| GET | `/api/v1/applications/{id}` | `application:read` | 详情、附件、审批轨迹 |
| PUT | `/api/v1/applications/{id}` | `application:update` | 仅草稿可编辑 |
| DELETE | `/api/v1/applications/{id}` | `application:delete` | 仅草稿可删除 |
| POST | `/api/v1/applications/{id}/submit` | `application:submit` | 提交流程 |
| POST | `/api/v1/applications/{id}/cancel` | `application:cancel` | 申请人撤销 |
| GET | `/api/v1/approvals/todo` | `approval:read` | 当前人的待办 |
| GET | `/api/v1/approvals/history` | `approval:read` | 当前人的审批历史 |
| POST | `/api/v1/approvals/{taskId}/approve` | `application:approve` | 同意 |
| POST | `/api/v1/approvals/{taskId}/reject` | `application:reject` | 驳回并填写意见 |
| POST | `/api/v1/approvals/{taskId}/claim` | `approval:claim` | 角色待办领取 |
| GET | `/api/v1/workflow/definitions` | `workflow:read` | 流程定义 |
| POST | `/api/v1/workflow/definitions` | `workflow:create` | 创建流程定义 |
| POST | `/api/v1/workflow/definitions/{id}/publish` | `workflow:publish` | 发布版本 |

### 7.4 合同、资产、费用

| 方法 | 路径 | 权限 | 说明 |
|---|---|---|---|
| GET | `/api/v1/contracts` | `contract:read` | 合同分页 |
| POST | `/api/v1/contracts` | `contract:create` | 创建草稿 |
| GET | `/api/v1/contracts/{id}` | `contract:read` | 合同详情 |
| PUT | `/api/v1/contracts/{id}` | `contract:update` | 编辑草稿 |
| PATCH | `/api/v1/contracts/{id}/status` | `contract:update` | 激活/终止 |
| GET | `/api/v1/contracts/expiring` | `contract:read` | 即将到期 |
| GET | `/api/v1/assets` | `asset:read` | 资产查询 |
| POST | `/api/v1/assets` | `asset:create` | 资产登记 |
| GET | `/api/v1/assets/{id}` | `asset:read` | 资产详情和记录 |
| POST | `/api/v1/assets/{id}/assign` | `asset:assign` | 领用 |
| POST | `/api/v1/assets/{id}/return` | `asset:assign` | 归还 |
| POST | `/api/v1/assets/{id}/transfer` | `asset:transfer` | 调拨 |
| POST | `/api/v1/assets/{id}/scrap` | `asset:scrap` | 报废 |
| GET | `/api/v1/expenses` | `expense:read` | 费用查询 |
| POST | `/api/v1/expenses` | `expense:create` | 创建费用申请 |
| GET | `/api/v1/expenses/{id}` | `expense:read` | 费用详情 |
| PUT | `/api/v1/expenses/{id}` | `expense:update` | 编辑草稿 |
| POST | `/api/v1/expenses/{id}/finance-process` | `expense:finance` | 财务处理 |

### 7.5 文件、通知、审计、Dashboard、AI

| 方法 | 路径 | 权限 | 说明 |
|---|---|---|---|
| POST | `/api/v1/files/presign` | login | 获取上传地址 |
| POST | `/api/v1/files/complete` | login | 确认上传并登记元数据 |
| GET | `/api/v1/files/{fileKey}/download-url` | login | 获取短期下载地址 |
| GET | `/api/v1/notifications` | login | 我的通知 |
| PATCH | `/api/v1/notifications/{id}/read` | login | 标记已读 |
| PATCH | `/api/v1/notifications/read-all` | login | 全部已读 |
| GET | `/api/v1/audit-logs` | `audit:read` | 审计查询 |
| GET | `/api/v1/dashboard/overview` | `report:read` | 总览 |
| GET | `/api/v1/dashboard/trend` | `report:read` | 月度趋势 |
| GET | `/api/v1/dashboard/departments` | `report:read` | 部门统计 |
| GET | `/api/v1/dashboard/applications` | `report:read` | 申请分布 |
| POST | `/api/v1/ai/knowledge/ask` | `ai:ask` | 知识问答 |
| POST | `/api/v1/ai/applications/{id}/assist` | `ai:assist` | 审批辅助分析 |
| POST | `/api/v1/ai/analytics/query` | `ai:analytics` | 白名单自然语言统计 |

### 7.6 错误码

| HTTP | 错误码 | 场景 |
|---|---|---|
| 400 | `VALIDATION_ERROR` | 参数校验失败 |
| 401 | `UNAUTHENTICATED` | Token 缺失或失效 |
| 403 | `FORBIDDEN` | 无权限 |
| 404 | `RESOURCE_NOT_FOUND` | 资源不存在 |
| 409 | `BUSINESS_CONFLICT` | 状态冲突、乐观锁失败、幂等 Key 冲突 |
| 429 | `RATE_LIMITED` | 登录或 AI 请求超限 |
| 500 | `INTERNAL_ERROR` | 未预期异常 |

业务错误码示例：`APPLICATION_NOT_EDITABLE`、`APPLICATION_ALREADY_SUBMITTED`、`APPROVAL_TASK_NOT_ASSIGNED`、`APPROVAL_TASK_ALREADY_COMPLETED`、`ASSET_STATUS_CONFLICT`、`INVALID_AMOUNT`。

## 8. 状态机

### 8.1 业务申请

```mermaid
stateDiagram-v2
    [*] --> DRAFT
    DRAFT --> SUBMITTED: submit
    DRAFT --> DELETED: delete
    SUBMITTED --> PROCESSING: workflow_started
    SUBMITTED --> CANCELLED: applicant_cancel
    PROCESSING --> APPROVED: final_approve
    PROCESSING --> REJECTED: reject
    PROCESSING --> CANCELLED: applicant_cancel
    APPROVED --> COMPLETED: execute
    APPROVED --> CANCELLED: cancel_before_execute
    REJECTED --> DRAFT: resubmit_after_edit
    COMPLETED --> [*]
    CANCELLED --> [*]
```

规则：

1. 只有申请人或具备管理权限的用户可以编辑草稿。
2. 提交事务内校验业务明细、附件、流程定义、金额和申请人权限。
3. 提交时创建唯一 `workflow_instance` 和第一个 `approval_task`。
4. 最后一个节点通过时，申请变为 `APPROVED`；具体合同、资产或费用动作由业务服务完成。
5. 所有状态变更必须带 `version` 条件，失败返回 409。

### 8.2 审批任务

```text
PENDING --claim--> CLAIMED --approve--> APPROVED
PENDING -------------------------------^
PENDING/CLAIMED --reject--------------> REJECTED
PENDING/CLAIMED --cancel--------------> CANCELLED
```

- `ROLE` 类型任务可被同角色任一成员领取，领取动作使用乐观锁。
- `USER` 类型任务只允许指定用户处理。
- `approve/reject` 必须在事务内同时更新任务、申请、流程实例和审批记录。
- 审批接口重复调用必须返回第一次结果或 `APPROVAL_TASK_ALREADY_COMPLETED`，不能产生第二条有效流转。

### 8.3 合同、资产、费用

```text
合同: DRAFT -> PENDING_APPROVAL -> ACTIVE -> EXPIRING -> EXPIRED
                         |             |
                         +-> REJECTED  +-> TERMINATED

资产: AVAILABLE -> IN_USE -> AVAILABLE
       AVAILABLE -> MAINTENANCE -> AVAILABLE
       AVAILABLE/IN_USE -> TRANSFERRED -> IN_USE
       AVAILABLE/MAINTENANCE -> SCRAPPED

费用: DRAFT -> SUBMITTED -> PROCESSING -> APPROVED -> REIMBURSED
                              |            |
                              +-> REJECTED +-> CANCELLED
```

合同到期扫描规则：`end_date >= CURRENT_DATE AND end_date <= CURRENT_DATE + 30` 的 `ACTIVE` 合同进入 `EXPIRING`，每天只生成一次通知。费用金额以明细合计为准，服务层使用 `BigDecimal` 校验总额。

## 9. Redis Key 设计

### 9.1 命名与 TTL

统一格式：`eh:{domain}:{purpose}:{identifier}`。Value 优先 JSON 或 Redis Hash；所有 Key 设置 TTL，永久数据不放 Redis。

| Key | 类型 | TTL | 用途/失效 |
|---|---|---:|---|
| `eh:auth:refresh:{sessionId}` | String | 7d | Refresh Token 哈希；登出删除 |
| `eh:auth:login-fail:{username}` | String | 15m | 登录失败计数；成功登录删除 |
| `eh:user:permissions:{userId}` | Set | 30m | 权限码集合；角色变更删除 |
| `eh:user:profile:{userId}` | JSON | 10m | 用户简要信息；用户更新删除 |
| `eh:dashboard:overview:{deptId}:{date}` | JSON | 60s | Dashboard 总览；业务事件可主动删除 |
| `eh:dashboard:trend:{scope}:{month}` | JSON | 5m | 趋势统计 |
| `eh:idempotent:{userId}:{method}:{pathHash}:{key}` | String | 10m | 幂等响应快照 |
| `eh:lock:contract-expire:{date}` | String | 10m | 定时扫描分布式锁 |
| `eh:lock:outbox-dispatch:{shard}` | String | 30s | Outbox 分片锁 |
| `eh:rate:ai:{userId}:{minute}` | String | 2m | AI 限流 |
| `eh:notify:unread:{userId}` | String | 10m | 未读数；通知消费后删除 |

### 9.2 缓存规则

- Cache Aside：先查缓存，未命中查 MySQL，成功后写缓存。
- 不缓存权限失败结果，不把用户提交的业务状态只写入 Redis。
- 业务写事务提交后删除相关缓存；不能在事务尚未提交时刷新缓存。
- 分布式锁使用 `SET key value NX EX`，释放时校验 value，禁止无条件 `DEL`。
- 幂等 Key 的 value 必须包含 HTTP 状态码和响应体；处理中可存 `PROCESSING`，超时后由业务查询恢复。

## 10. RabbitMQ 消息设计

### 10.1 拓扑

```text
Exchange: eh.business.topic
  ├─ eh.notification.queue
  ├─ eh.audit.queue
  ├─ eh.statistics.queue
  └─ eh.ai-index.queue

Exchange: eh.business.dlx
  └─ eh.*.dlq
```

所有业务事件使用 Topic Exchange `eh.business.topic`，routing key 为 `enterprise.{aggregate}.{event}`，例如 `enterprise.application.submitted`。每个消费者独立队列，禁止多个业务消费者共用一个队列。

### 10.2 通用消息信封

```json
{
  "eventId": "uuid",
  "eventType": "APPLICATION_SUBMITTED",
  "occurredAt": "2026-08-25T09:30:00.123Z",
  "producer": "enterprise-api",
  "traceId": "trace-id",
  "aggregateType": "BUSINESS_APPLICATION",
  "aggregateId": 10001,
  "schemaVersion": 1,
  "payload": {}
}
```

### 10.3 事件清单

| eventType | routing key | payload 必填字段 | 消费者 |
|---|---|---|---|
| `APPLICATION_SUBMITTED` | `enterprise.application.submitted` | applicationId, applicationNo, applicantId, type | 通知、审计、统计 |
| `APPLICATION_APPROVED` | `enterprise.application.approved` | applicationId, applicationNo, approverId | 通知、审计、统计 |
| `APPLICATION_REJECTED` | `enterprise.application.rejected` | applicationId, taskId, operatorId, comment | 通知、审计 |
| `APPLICATION_COMPLETED` | `enterprise.application.completed` | applicationId, type | 统计、通知 |
| `CONTRACT_EXPIRING` | `enterprise.contract.expiring` | contractId, contractNo, endDate, ownerId | 通知、审计 |
| `ASSET_ASSIGNED` | `enterprise.asset.assigned` | assetId, assetNo, fromUserId, toUserId | 通知、审计 |
| `ASSET_RETURNED` | `enterprise.asset.returned` | assetId, assetNo, userId | 统计、审计 |
| `EXPENSE_REIMBURSED` | `enterprise.expense.reimbursed` | expenseId, expenseNo, amount, userId | 通知、统计、审计 |
| `FILE_UPLOADED` | `enterprise.file.uploaded` | fileId, fileKey, contentType | 病毒扫描、AI 索引 |

### 10.4 可靠性与幂等

1. 业务事务只写 MySQL 业务表和 `outbox_event`，不在事务中直接依赖 MQ。
2. Outbox Publisher 扫描 `NEW` 和到达 `next_retry_at` 的 `FAILED` 记录，发布时开启 Confirm。
3. Confirm 成功后更新 `PUBLISHED`；失败按 1m、5m、15m、60m 退避，超过 10 次进入 `FAILED` 并告警。
4. RabbitMQ 开启 durable exchange/queue、persistent message、Publisher Confirm、Consumer Manual Ack。
5. 消费者处理成功后 Ack；可重试异常 Nack/requeue=false 并进入重试队列；不可重试异常直接 DLQ。
6. 每个消费者以 `eventId` 做幂等。MVP 可使用 Redis 短期去重，审计和财务类消费者必须使用数据库唯一约束或业务唯一键。

## 11. 事务、并发与一致性

### 11.1 事务边界

- `submitApplication`：校验草稿 -> 创建流程实例/任务 -> 更新申请状态 -> 写 Outbox，单事务。
- `approveTask`：锁定任务 -> 校验当前操作人和状态 -> 写审批记录 -> 流转节点 -> 更新申请 -> 写 Outbox，单事务。
- `assignAsset`：锁定资产 -> 校验 `AVAILABLE` -> 更新资产 -> 写资产记录 -> 写 Outbox，单事务。
- 合同到期通知、统计刷新、Outbox 发布为异步任务。

### 11.2 乐观锁

更新格式：

```sql
UPDATE business_application
SET status = ?, version = version + 1, updated_at = ?
WHERE id = ? AND version = ? AND deleted = 0;
```

受影响行数为 0 时统一抛出 `BUSINESS_CONFLICT`。审批动作还必须把 `status IN ('PENDING','CLAIMED')` 放入更新条件，防止两个审批请求都成功。

### 11.3 权限数据范围

RBAC 只决定“能否执行”；数据范围另行计算：

- `SELF`：只能看本人提交或本人待办。
- `DEPARTMENT`：本人部门及下属部门。
- `ALL`：全量。

数据范围条件由后端 Query Builder 追加，前端传入的 `departmentId` 不能绕过当前用户数据范围。

## 12. 定时任务

| 任务 | 频率 | 处理 |
|---|---|---|
| `outboxDispatchJob` | 每 5 秒 | 投递未发布事件 |
| `contractExpiryJob` | 每日 01:00 | 标记到期临近合同、发布提醒 |
| `approvalDueReminderJob` | 每小时 | 提醒逾期待办 |
| `notificationRetryJob` | 每 2 分钟 | 重试通知失败记录 |
| `authSessionCleanJob` | 每日 03:00 | 清理过期会话元数据 |
| `dashboardWarmupJob` | 每 5 分钟 | 刷新高频总览缓存 |

所有多实例任务使用 ShedLock；任务必须可重入，异常要记录 traceId、批次号和处理数量。

## 13. 安全与审计要求

- 密码使用 BCrypt，禁止 MD5、SHA-1、明文密码。
- JWT Access Token 建议有效期 30 分钟，Refresh Token 7 天，可配置。
- 登录失败按用户名/IP 限流；连续失败进入短暂锁定。
- 所有写接口做 Bean Validation；分页 `size <= 100`。
- MyBatis 参数必须使用预编译参数，禁止拼接用户输入。
- 上传校验扩展名、Content-Type、文件头和大小；下载使用短期签名 URL。
- CORS 只允许配置的前端域名；生产关闭通配来源。
- 审计记录登录、登出、用户/权限变更、申请状态变更、审批、合同状态变更、资产操作、财务处理和 AI 查询。
- 日志脱敏：`password`、`token`、身份证号、银行卡号、Cookie、Authorization 不得写入日志。
- AI 统计只允许调用后端登记的 `SafeQueryCode`，后端绑定参数并检查数据范围；禁止 LLM 生成 SQL 后直接执行。

## 14. AI 模块边界

### 14.1 知识问答

```text
问题 -> 意图识别 -> 文档检索 -> RAG 上下文 -> LLM
     -> 答案 + 来源 + traceId -> ai_query_log
```

文档切片、Embedding、向量库不参与核心事务。答案必须带来源；检索不到来源时明确返回“未找到依据”，不能编造制度。

### 14.2 审批辅助

输入：申请摘要、金额、业务类型、历史同类统计、缺失附件规则。
输出：摘要、风险提示、证据来源、建议。
约束：不返回确定性的“应批准/应拒绝”决策，不改变审批任务，不绕过权限。

### 14.3 自然语言统计

支持的初始 `SafeQueryCode`：

```text
APPLICATION_COUNT_BY_DEPARTMENT
APPLICATION_AMOUNT_BY_TYPE
EXPENSE_AMOUNT_BY_MONTH
CONTRACT_EXPIRING_COUNT
ASSET_STATUS_SUMMARY
```

每个 Query Code 固定 SQL、允许参数、权限范围和最大时间范围，结果经后端聚合后再交给 LLM 做自然语言总结。

## 15. 开发阶段与验收门槛

### Phase 0：工程基线

- Maven、Java 17、Spring Boot 3、配置分层、Flyway、统一响应、错误码、TraceId、OpenAPI。
- 验收：空项目可启动，健康检查正常，首个迁移可重复部署，异常响应统一。

### Phase 1：用户、组织与 RBAC

- 部门树、用户 CRUD、角色权限、登录、JWT、Refresh Token、数据范围。
- 验收：未登录 401、无权限 403、禁用用户不能登录、角色变更后权限缓存失效。

### Phase 2：申请与审批闭环

- 申请草稿、附件关联、提交流程、金额路由、待办、同意、驳回、撤销。
- 验收：申请状态机不可越级；重复审批只有一次成功；审批记录完整；并发测试返回一个成功、一个 409。

### Phase 3：合同、资产、费用

- 三类业务表、状态机、明细金额校验、资产操作记录、合同到期规则。
- 验收：金额使用 `BigDecimal`；资产不可重复领用；合同到期通知不重复；费用明细合计准确。

### Phase 4：可靠性基础设施

- Redis 缓存、幂等、分布式锁、RabbitMQ、Outbox、重试、DLQ、审计。
- 验收：模拟 MQ 不可用时数据库事务仍可提交且 Outbox 可补发；重复消息不重复通知/统计。

### Phase 5：Dashboard 与前端

- Vue 3 管理端、申请/审批页面、通知、Dashboard、导出任务。
- 验收：列表筛选和数据范围正确；导出不阻塞核心接口；关键接口有接口测试。

### Phase 6：AI 辅助

- 知识库问答、审批辅助、安全统计查询、AI 审计。
- 验收：无来源不生成确定性结论；自然语言只能落到白名单 Query Code；AI 不具备写业务状态的权限。

### Phase 7：工程化与可观测性

- Docker Compose、Nginx、Actuator、Prometheus/Grafana、JMeter、备份恢复文档。
- 验收：部署脚本可执行；记录登录、审批、消息和定时任务指标；压测报告只填写真实测量值。

## 16. 测试矩阵

| 层级 | 必测内容 |
|---|---|
| 单元测试 | 状态机、金额计算、金额路由、权限判断、脱敏、幂等策略 |
| Mapper/数据库 | 迁移、唯一约束、分页筛选、乐观锁更新行数 |
| 集成测试 | 登录、申请提交、审批、Redis、RabbitMQ、Outbox |
| API 测试 | 401/403/404/409、参数错误、重复请求、越权查询 |
| 并发测试 | 双审批、双领用、重复提交、Outbox 多实例扫描 |
| 压测 | 登录、申请查询、审批、Dashboard；报告包含 QPS、平均值、P95、P99、错误率 |

## 17. Codex 分阶段执行提示词

以下提示词按顺序执行。每一步先阅读本文件和已有代码，再修改代码；不得擅自改变表名、状态值、API 路径和消息事件名。每一步完成后必须运行对应验证命令并报告文件、测试和未解决问题。

### Prompt 0：建立工程

```text
你正在实现 EnterpriseHub。先阅读 TECH_SPEC.md 和项目根目录，不要重命名既有文件。
创建 Java 17 + Spring Boot 3 + Maven 模块化单体基础工程，包名为 com.enterprisehub。
加入 Web、Validation、MyBatis-Plus、MySQL、Flyway、Redis、RabbitMQ、Security、JWT、
OpenAPI、Actuator 和测试依赖。实现统一 ApiResponse、ErrorCode、GlobalExceptionHandler、
TraceIdFilter 和 application.yml 分层配置。
只完成工程基线，不实现业务。运行 mvn test、mvn verify，并列出结果。
```

### Prompt 1：数据库与 RBAC

```text
阅读 TECH_SPEC.md 第 5、6、7、13 节。按表结构创建 Flyway 迁移，不省略索引和唯一约束。
实现 sys_department、sys_user、sys_role、sys_permission、sys_user_role、
sys_role_permission、sys_dictionary、auth_session 的 Entity、Mapper、DTO、VO、Service、
Controller。使用 BCrypt、JWT Access Token 和 Redis Refresh Token。
实现 user:read/create/update/delete、department、role、permission 权限及 SELF/DEPARTMENT/ALL
数据范围。为登录、用户变更和权限变更补充单元与集成测试。不要直接返回 Entity。
```

### Prompt 2：申请与审批

```text
阅读 TECH_SPEC.md 第 4、5.2、5.3、7.3、8、11 节。
实现 business_application、file_object、application_attachment、workflow_definition、
workflow_node、workflow_instance、approval_task、approval_record。
实现草稿创建、编辑、提交、撤销、待办、领取、同意、驳回和审批历史。
把申请和审批状态转换封装为可单测的领域规则；所有写操作使用事务和 version 乐观锁。
金额路由支持 <=10000、10000~100000、>100000 三档，禁止执行任意表达式。
覆盖重复提交、并发审批、越权审批和非法状态迁移测试。
```

### Prompt 3：合同、资产、费用

```text
阅读 TECH_SPEC.md 第 5.4、7.4、8.3 节。
实现合同、资产、资产申请、资产记录、费用和费用明细模块。
严格使用 BigDecimal，费用总额必须等于明细合计；资产操作必须校验状态并记录审计轨迹；
合同支持到期临近查询和 ACTIVE/EXPIRING/EXPIRED/TERMINATED 状态。
复用申请审批能力，不复制审批逻辑。补充状态机、金额和并发操作测试。
```

### Prompt 4：Redis、RabbitMQ 与 Outbox

```text
阅读 TECH_SPEC.md 第 9、10、11、12 节。
实现 outbox_event、统一事件信封、Outbox 写入与发布任务、RabbitMQ Topic Exchange、
durable queues、Publisher Confirm、手动 Ack、重试队列和 DLQ。
实现申请、审批、合同到期、资产和费用事件。每个消费者按 eventId 幂等；
通知、统计、审计消费者不得重复产生业务结果。实现 Idempotency-Key 拦截器、Redis 缓存、
权限缓存失效和 ShedLock 定时任务。用 Testcontainers 或等价集成测试验证 DB 与消息一致性。
```


### Prompt 5：通知、审计与 Dashboard

```text
阅读 TECH_SPEC.md 第 5.5、7.5、12、13、16 节。
实现 notification、audit_log，接入审批、用户、合同、资产、费用和登录操作。
敏感字段必须脱敏。实现 Dashboard overview、trend、departments、applications 四个只读接口，
使用聚合 SQL、合理索引和 Redis 缓存；导出使用异步任务，不阻塞请求线程。
补充数据范围、缓存失效、消息重复和错误响应测试。
```

### Prompt 6：AI 安全边界

```text
阅读 TECH_SPEC.md 第 14 节。
实现 ai_query_log、知识问答、审批辅助和自然语言统计的后端接口。
先做 SafeQueryCode 白名单和固定 SQL，不允许 LLM 生成 SQL 直接执行，不允许 AI 修改业务状态。
答案携带来源和 traceId；没有可靠来源时明确说明。记录模型、耗时、风险标记和脱敏后的问题。
对 prompt injection、越权部门查询、空检索结果和 AI 服务超时补充测试。
```

### Prompt 7：最终验收

```text
以 TECH_SPEC.md 为验收标准审查整个仓库。运行编译、单元测试、集成测试、API 测试、
数据库迁移校验、git diff --check 和必要的 JMeter 压测。
重点检查：所有 API 是否有权限、所有写操作是否有事务、所有状态迁移是否受限、
所有 MQ 消费是否幂等、Outbox 是否可重试、日志是否脱敏、AI 是否只能读。
先报告严重问题和文件行号，再修复可安全修复的问题，最后输出测试结果和剩余风险。
不要伪造 QPS、P95、P99 或缓存命中率。

```

## 18. Definition of Done

一个模块只有同时满足以下条件才算完成：

1. 数据库迁移、索引、唯一约束和回滚/恢复说明齐全。
2. Controller、Service、Domain、Mapper、DTO、VO 边界清晰。
3. 权限、数据范围、参数校验、错误码和审计已接入。
4. 状态机有合法/非法迁移测试，并处理乐观锁冲突。
5. 涉及跨模块通知或统计时，使用 Outbox 事件而非事务内直接发送 MQ。
6. Redis Key、TTL、缓存失效和分布式锁已登记在本文件。
7. RabbitMQ 消费者具备 Ack、重试、DLQ 和幂等处理。
8. API 文档、单元测试、集成测试和启动验证通过。
9. 没有把密码、Token、完整证件号、银行卡号或任意 SQL 写入日志。
10. 性能数据必须来自真实压测，未测量的指标标记为“未测量”。
