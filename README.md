# Sharding JDBC 电商示例项目

基于 Spring Boot + MyBatis Plus + Sharding JDBC 实现的电商系统示例，展示了分库分表、读写分离等核心特性。

## 项目特性

### 1. 分库分表
- **分库策略**：根据 `user_id` 进行分库（user_id % 2）
- **分表策略**：根据 `order_id` 进行分表（order_id % 2）
- **实际节点**：2个数据库 × 2个分表 = 4个物理表

### 2. 读写分离
- **主库**：处理写操作（INSERT、UPDATE、DELETE）
- **从库**：处理读操作（SELECT）
- **负载均衡**：轮询（ROUND_ROBIN）策略

### 3. 广播表
- **用户表（t_user）**：作为广播表，在所有数据源中保持完整数据
- **应用场景**：字典表、配置表等需要在所有分片中存在的表

### 4. 绑定表
- **订单表（t_order）** 和 **订单详情表（t_order_item）** 绑定
- **优势**：避免跨分片关联查询产生笛卡尔积，提升查询性能

### 5. 分布式主键
- **雪花算法（Snowflake）**：自动生成全局唯一的分布式 ID
- **应用字段**：order_id、order_item_id

## 技术栈

- **Spring Boot**: 2.7.18
- **MyBatis Plus**: 3.5.5
- **Sharding JDBC**: 5.3.2
- **MySQL**: 8.0.33
- **Druid**: 1.2.20（连接池）
- **Lombok**: 简化实体类代码
- **H2 Database**: 用于单元测试

## 项目结构

```
src/
├── main/
│   ├── java/com/example/sharding/
│   │   ├── entity/          # 实体类
│   │   │   ├── User.java
│   │   │   ├── Order.java
│   │   │   └── OrderItem.java
│   │   ├── mapper/          # MyBatis Mapper
│   │   │   ├── UserMapper.java
│   │   │   ├── OrderMapper.java
│   │   │   └── OrderItemMapper.java
│   │   ├── service/         # 业务逻辑层
│   │   │   ├── UserService.java
│   │   │   └── OrderService.java
│   │   ├── controller/      # 控制器层
│   │   │   ├── UserController.java
│   │   │   └── OrderController.java
│   │   └── ShardingJdbcDemoApplication.java
│   └── resources/
│       └── application.yml  # 配置文件
└── test/
    ├── java/com/example/sharding/
    │   └── ShardingJdbcTest.java  # 单元测试
    └── resources/
        ├── application.yml
        ├── schema-ds0.sql
        └── schema-ds1.sql
```

## 数据库设计

### 分片规则

| 表名 | 分库字段 | 分表字段 | 实际节点 |
|------|---------|---------|---------|
| t_order | user_id | order_id | ds0.t_order_0, ds0.t_order_1, ds1.t_order_0, ds1.t_order_1 |
| t_order_item | user_id | order_id | ds0.t_order_item_0, ds0.t_order_item_1, ds1.t_order_item_0, ds1.t_order_item_1 |
| t_user | - | - | ds0.t_user, ds1.t_user（广播表） |

### 数据路由示例

```
user_id = 2 -> ds0 (2 % 2 = 0)
user_id = 3 -> ds1 (3 % 2 = 1)

order_id = 100 -> t_order_0 (100 % 2 = 0)
order_id = 101 -> t_order_1 (101 % 2 = 1)
```

## 快速开始

### 1. 环境准备

确保已安装：
- JDK 1.8+
- Maven 3.6+
- MySQL 8.0+

### 2. 数据库初始化

创建以下数据库：

```sql
-- 主库
CREATE DATABASE ecommerce_db0;
CREATE DATABASE ecommerce_db1;

-- 从库
CREATE DATABASE ecommerce_db0_slave;
CREATE DATABASE ecommerce_db1_slave;
```

在每个数据库中执行建表语句：

```sql
-- 订单表 0
CREATE TABLE t_order_0 (
    order_id BIGINT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    order_no VARCHAR(64) NOT NULL,
    total_amount DECIMAL(10, 2) NOT NULL,
    status VARCHAR(32) NOT NULL,
    create_time TIMESTAMP NOT NULL,
    update_time TIMESTAMP NOT NULL,
    deleted INT DEFAULT 0
);

-- 订单表 1
CREATE TABLE t_order_1 (
    order_id BIGINT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    order_no VARCHAR(64) NOT NULL,
    total_amount DECIMAL(10, 2) NOT NULL,
    status VARCHAR(32) NOT NULL,
    create_time TIMESTAMP NOT NULL,
    update_time TIMESTAMP NOT NULL,
    deleted INT DEFAULT 0
);

-- 订单详情表 0
CREATE TABLE t_order_item_0 (
    order_item_id BIGINT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    product_name VARCHAR(128) NOT NULL,
    quantity INT NOT NULL,
    price DECIMAL(10, 2) NOT NULL,
    subtotal DECIMAL(10, 2) NOT NULL,
    create_time TIMESTAMP NOT NULL,
    update_time TIMESTAMP NOT NULL,
    deleted INT DEFAULT 0
);

-- 订单详情表 1
CREATE TABLE t_order_item_1 (
    order_item_id BIGINT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    product_name VARCHAR(128) NOT NULL,
    quantity INT NOT NULL,
    price DECIMAL(10, 2) NOT NULL,
    subtotal DECIMAL(10, 2) NOT NULL,
    create_time TIMESTAMP NOT NULL,
    update_time TIMESTAMP NOT NULL,
    deleted INT DEFAULT 0
);

-- 用户表（广播表）
CREATE TABLE t_user (
    user_id BIGINT PRIMARY KEY,
    username VARCHAR(64) NOT NULL,
    email VARCHAR(128),
    phone VARCHAR(32),
    address VARCHAR(256),
    create_time TIMESTAMP NOT NULL,
    update_time TIMESTAMP NOT NULL,
    deleted INT DEFAULT 0
);
```

### 3. 修改配置

编辑 `src/main/resources/application.yml`，修改数据库连接信息：

```yaml
spring:
  shardingsphere:
    datasource:
      ds0-master:
        url: jdbc:mysql://localhost:3306/ecommerce_db0?...
        username: root
        password: your_password
      # ... 其他数据源配置
```

### 4. 编译运行

```bash
# 编译项目
mvn clean package

# 运行应用
mvn spring-boot:run
```

应用启动后访问：http://localhost:8080

### 5. 运行测试

```bash
mvn test
```

## API 接口

### 用户管理

```bash
# 创建用户
POST /api/users
Content-Type: application/json
{
  "userId": 1,
  "username": "john",
  "email": "john@example.com",
  "phone": "13800138000",
  "address": "Beijing"
}

# 查询用户
GET /api/users/1

# 查询所有用户
GET /api/users

# 更新用户
PUT /api/users/1
Content-Type: application/json
{
  "username": "john_updated",
  "email": "john_new@example.com"
}

# 删除用户（逻辑删除）
DELETE /api/users/1
```

### 订单管理

```bash
# 创建订单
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
    },
    {
      "productId": 1002,
      "productName": "Product B",
      "quantity": 1,
      "price": 199.99
    }
  ]
}

# 查询订单
GET /api/orders/123456?userId=2

# 查询用户所有订单
GET /api/orders/user/2

# 查询订单详情
GET /api/orders/123456/items?userId=2

# 更新订单状态
PUT /api/orders/123456/status?userId=2&status=PAID
```

## 测试用例

项目包含完整的单元测试，覆盖以下场景：

1. **广播表测试**：验证用户表在所有数据源中同步
2. **分库测试**：验证根据 user_id 分库逻辑
3. **分表测试**：验证根据 order_id 分表逻辑
4. **绑定表测试**：验证订单和订单详情的绑定关系
5. **复杂查询测试**：验证跨分片查询功能
6. **事务测试**：验证分布式事务的正确性

运行测试：

```bash
mvn test
```

测试输出示例：

```
✓ 广播表测试通过：用户数据在所有数据源中同步
✓ 分库测试通过：user_id=2 -> ds0, user_id=3 -> ds1
✓ 分表测试通过：订单根据 order_id 分布到不同的表
✓ 绑定表测试通过：订单和订单详情在同一分片，避免笛卡尔积
✓ 复杂查询测试通过：跨分片查询正常工作
✓ 事务测试通过：订单创建和查询正常
```

## 核心配置说明

### 分片算法

```yaml
sharding-algorithms:
  # 分库算法
  database-inline:
    type: INLINE
    props:
      algorithm-expression: ds$->{user_id % 2}
  
  # 分表算法
  table-inline:
    type: INLINE
    props:
      algorithm-expression: t_order_$->{order_id % 2}
```

### 读写分离

```yaml
readwrite-splitting:
  data-sources:
    ds0:
      type: Static
      props:
        write-data-source-name: ds0-master
        read-data-source-names: ds0-slave0
      load-balancer-name: round-robin
```

### 主键生成

```yaml
key-generators:
  snowflake:
    type: SNOWFLAKE
```

## 性能优化建议

1. **合理选择分片键**：选择数据分布均匀的字段作为分片键
2. **避免跨分片查询**：尽量在单个分片内完成查询
3. **使用绑定表**：关联表使用相同的分片键并配置绑定关系
4. **读写分离**：将读操作分散到从库，减轻主库压力
5. **连接池优化**：合理配置 Druid 连接池参数

## 常见问题

### 1. 如何查看实际执行的 SQL？

在配置文件中启用 SQL 日志：

```yaml
spring:
  shardingsphere:
    props:
      sql-show: true
```

### 2. 如何处理跨分片事务？

Sharding JDBC 支持 XA 和 BASE 两种分布式事务模式，可以通过配置启用。

### 3. 如何扩展分片数量？

修改分片算法和实际节点配置，例如从 2 个库扩展到 4 个库：

```yaml
actual-data-nodes: ds$->{0..3}.t_order_$->{0..1}
algorithm-expression: ds$->{user_id % 4}
```

## 参考资料

- [Apache ShardingSphere 官方文档](https://shardingsphere.apache.org/)
- [MyBatis Plus 官方文档](https://baomidou.com/)
- [Spring Boot 官方文档](https://spring.io/projects/spring-boot)

## 许可证

MIT License
