# 项目补充说明

## 已完成的补充内容

### 1. .gitignore 文件
添加了标准的 Java/Maven 项目 .gitignore 文件，忽略编译产物、IDE 配置等。

### 2. 统一响应结果封装
- **Result<T>**: 统一的 API 响应格式
  - `code`: 响应状态码
  - `message`: 响应消息
  - `data`: 响应数据
  - 提供静态方法：`success()`, `error()`

### 3. 全局异常处理器
- **GlobalExceptionHandler**: 使用 `@RestControllerAdvice` 统一处理异常
  - `IllegalArgumentException`: 参数异常 (400)
  - `NullPointerException`: 空指针异常 (500)
  - `Exception`: 通用异常 (500)

### 4. DTO 类优化
- **CreateOrderRequest**: 创建订单请求 DTO
- **OrderItemDTO**: 订单详情 DTO
- 优化了 Controller 的参数接收，使用强类型 DTO 替代 Map

### 5. Controller 层优化
- **UserController**: 所有接口返回统一的 `Result<T>` 格式
- **OrderController**: 
  - 使用 DTO 接收请求参数
  - 返回统一的 `Result<T>` 格式
  - 添加了空值检查和错误处理

### 6. 数据库初始化脚本
- **init.sql**: 完整的 MySQL 数据库初始化脚本
  - 创建 4 个数据库（2主2从）
  - 创建所有分片表（订单表、订单详情表、用户表）
  - 添加索引和注释
  - 位置：`src/main/resources/sql/init.sql`

### 7. 配置文件修复
- 修复了 `application.yml` 中分表算法表达式的错误
  - 原：`t_order$->{order_id % 2}_$->{order_id % 2}`
  - 改：`t_order_$->{order_id % 2}`

### 8. 单元测试
- **ApplicationTest**: 基础的 Spring Boot 应用测试
  - 测试应用上下文加载
  - 测试 ShardingSphere 配置加载
  - 所有测试通过 ✓

## 项目结构总览

```
john-sharding-cc/
├── pom.xml                          # Maven 配置
├── .gitignore                       # Git 忽略文件
├── README.md                        # 项目说明文档
└── src/
    ├── main/
    │   ├── java/com/example/sharding/
    │   │   ├── ShardingJdbcDemoApplication.java  # 启动类
    │   │   ├── common/                           # 公共类
    │   │   │   ├── Result.java                   # 统一响应结果
    │   │   │   └── GlobalExceptionHandler.java   # 全局异常处理
    │   │   ├── dto/                              # 数据传输对象
    │   │   │   ├── CreateOrderRequest.java
    │   │   │   └── OrderItemDTO.java
    │   │   ├── entity/                           # 实体类
    │   │   │   ├── User.java
    │   │   │   ├── Order.java
    │   │   │   └── OrderItem.java
    │   │   ├── mapper/                           # MyBatis Mapper
    │   │   │   ├── UserMapper.java
    │   │   │   ├── OrderMapper.java
    │   │   │   └── OrderItemMapper.java
    │   │   ├── service/                          # 业务逻辑层
    │   │   │   ├── UserService.java
    │   │   │   └── OrderService.java
    │   │   └── controller/                       # 控制器层
    │   │       ├── UserController.java
    │   │       └── OrderController.java
    │   └── resources/
    │       ├── application.yml                   # 主配置文件
    │       └── sql/
    │           └── init.sql                      # 数据库初始化脚本
    └── test/
        ├── java/com/example/sharding/
        │   └── ApplicationTest.java              # 单元测试
        └── resources/
            ├── application.yml                   # 测试配置
            ├── schema-ds0.sql                    # 测试数据源0表结构
            └── schema-ds1.sql                    # 测试数据源1表结构
```

## API 接口示例（更新后）

### 创建订单（使用 DTO）

```bash
POST /api/orders
Content-Type: application/json

{
  "userId": 2,
  "items": [
    {
      "productId": 1001,
      "productName": "Product A",
      "quantity": 2,
      "price": 99.99
    }
  ]
}

# 响应
{
  "code": 200,
  "message": "Order created successfully",
  "data": {
    "orderId": 123456789,
    "userId": 2,
    "orderNo": "abc123...",
    "totalAmount": 199.98,
    "status": "PENDING",
    "createTime": "2026-05-12T14:00:00",
    "updateTime": "2026-05-12T14:00:00"
  }
}
```

### 查询用户

```bash
GET /api/users/1

# 响应
{
  "code": 200,
  "message": "Success",
  "data": {
    "userId": 1,
    "username": "john",
    "email": "john@example.com",
    "phone": "13800138000",
    "address": "Beijing"
  }
}

# 用户不存在时
{
  "code": 404,
  "message": "User not found",
  "data": null
}
```

## 测试结果

```
[INFO] Tests run: 2, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS

✓ Spring Boot 应用上下文加载成功
✓ ShardingSphere 配置加载成功
```

## 技术亮点

1. **完整的分库分表方案**：2库 × 2表 = 4个物理表
2. **读写分离**：主库写，从库读，轮询负载均衡
3. **广播表**：用户表在所有分片同步
4. **绑定表**：订单和订单详情避免笛卡尔积
5. **分布式主键**：雪花算法生成全局唯一ID
6. **统一响应格式**：Result<T> 封装
7. **全局异常处理**：统一的错误处理机制
8. **DTO 模式**：清晰的数据传输对象
9. **完整的数据库脚本**：一键初始化所有表结构

## 下一步建议

1. **实际数据库测试**：在真实 MySQL 环境中测试分库分表功能
2. **性能测试**：使用 JMeter 进行压力测试
3. **监控集成**：添加 Prometheus + Grafana 监控
4. **日志优化**：集成 ELK 日志系统
5. **接口文档**：集成 Swagger/OpenAPI 文档
6. **Docker 化**：创建 Docker Compose 一键部署

---

## ShardingSphere 进阶特性补充

本次在原有"分库分表 + 读写分离"的基础上，补充了以下 4 项 ShardingSphere 核心特性。
所有规则均已集成到 `src/main/resources/application.yml`，无需额外的 Java 配置类。

### 10. 数据加密（Encrypt Rule）

- **作用**：写入前自动 AES 加密，查询时自动解密，业务代码无感知。
- **被保护字段**：`t_user` 表的 `phone`、`address`、`id_card`、`bank_card`。
- **存储形态**：物理表只有 `phone_cipher` 等密文列，逻辑层仍然叫 `phone`。
- **密钥**：示例用 `1234567890abcdef`，生产请改为 KMS 托管。

```java
User u = User.builder().userId(2L).username("alice")
        .phone("13812345678")
        .idCard("410101199001011234")
        .bankCard("6222021234567890123")
        .build();
userService.createUser(u);   // DB 中只能看到密文
userService.getUserById(2L); // 回到明文
```

### 11. 数据脱敏（Mask Rule）

- **作用**：查询结果按规则打码输出，**源数据不变**，适合报表、客服、日志等场景。
- **已配置规则**：
  - `phone`：`MASK_FROM_X_TO_Y` 3~6 位 → `138****5678`
  - `id_card`：`MASK_FROM_X_TO_Y` 4~13 位 → `4101********1234`
  - `bank_card`：`KEEP_LAST_N` 仅保留后 4 位 → `***************0123`
  - `email`：`MASK_BEFORE_SPECIAL_CHARS` @ 前全掩码 → `****@example.com`
- **与加密的关系**：先解密再脱敏，两者可叠加使用。

### 12. 影子库（Shadow DB）

- **作用**：识别"压测流量"后，自动把 SQL 路由到独立的影子库，保证生产库零污染。
- **新增数据源**：`shadow-ds0`、`shadow-ds1`（对应 `ecommerce_db0_shadow` / `ecommerce_db1_shadow`）。
- **识别方式**：
  1. `SQL_HINT`：代码里 `HintManager.setShadow(true)`，当前会话全部走影子库；
  2. `VALUE_MATCH`：`user_id` 以 `9999` 开头的插入自动被识别为压测流量。
- **演示接口**：
  ```bash
  # Hint 方式（整次会话都进影子库）
  POST /api/shadow/orders/hint?userId=2

  # 列值匹配（userId 必须以 9999 开头）
  POST /api/shadow/orders/value-match?userId=99990001

  # Hint 下查询也会走影子库
  GET /api/shadow/orders?userId=99990001
  ```

### 13. 分布式事务（XA）

- **作用**：跨分片事务 ACID，任一分片失败则整体回滚。
- **实现**：引入 `shardingsphere-transaction-xa-core`（内置 Atomikos XA 事务管理器）。
- **使用方式**：在方法上同时使用 `@Transactional` 和 `@ShardingSphereTransactionType(TransactionType.XA)`。
- **演示接口**：
  ```bash
  # 正常提交（user_id=2 → ds0, user_id=3 → ds1，两库各一笔订单）
  POST /api/tx/cross-shard?userId1=2&userId2=3&forceFail=false

  # 强制失败，XA 应使两库订单全部回滚
  POST /api/tx/cross-shard?userId1=2&userId2=3&forceFail=true
  ```
- **对比实验**：临时去掉 `@ShardingSphereTransactionType(XA)`，再触发 `forceFail=true`，
  会看到部分分片已经写入但另一部分被回滚的"脏数据"，能直观理解 XA 的必要性。
- **BASE 模式（可选）**：`pom.xml` 中已预留 `shardingsphere-transaction-base-seata-at` 的注释依赖，
  如需最终一致性方案，放开注释并部署 Seata Server 即可。

### 新增接口一览

| 模块 | Method | Path | 说明 |
|---|---|---|---|
| 数据加密/脱敏 | POST | `/api/users` | 写入带敏感字段的用户，自动加密 |
| 数据加密/脱敏 | GET | `/api/users/{id}` | 查询返回自动解密 + 按规则脱敏的结果 |
| 影子库 | POST | `/api/shadow/orders/hint` | 通过 HintManager 标记压测流量 |
| 影子库 | POST | `/api/shadow/orders/value-match` | `user_id` 以 9999 开头触发影子库 |
| 影子库 | GET | `/api/shadow/orders` | Hint 会话内查询影子库 |
| 分布式事务 | POST | `/api/tx/cross-shard` | XA 跨分片下单，支持强制回滚演示 |

