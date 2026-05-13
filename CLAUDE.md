# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

This is a Spring Boot e-commerce demo showcasing Apache ShardingSphere-JDBC for database sharding and read-write splitting. The project demonstrates:

- **Database sharding**: 2 databases × 2 tables = 4 physical tables
- **Read-write splitting**: Master handles writes, slave handles reads with round-robin load balancing
- **Broadcast tables**: User table synchronized across all shards
- **Binding tables**: Order and OrderItem tables bound to avoid Cartesian products
- **Distributed primary keys**: Snowflake algorithm for globally unique IDs

## Build and Run Commands

```bash
# Compile the project
mvn clean compile

# Run tests
mvn test

# Package the application
mvn clean package

# Run the application
mvn spring-boot:run

# Run a single test class
mvn test -Dtest=ApplicationTest

# Run with SQL logging enabled (already configured in application.yml)
mvn spring-boot:run
```

The application starts on port 8080.

## Database Setup

Before running the application, initialize the databases using the provided script:

```bash
mysql -u root -p < src/main/resources/sql/init.sql
```

This creates 4 databases (2 master + 2 slave) with all required sharded tables. Update database credentials in `src/main/resources/application.yml` before running.

## Architecture

### Sharding Strategy

**Database sharding** (by `user_id`):
- `user_id % 2 = 0` → routes to `ds0` (ecommerce_db0)
- `user_id % 2 = 1` → routes to `ds1` (ecommerce_db1)

**Table sharding** (by `order_id`):
- `order_id % 2 = 0` → routes to `t_order_0` / `t_order_item_0`
- `order_id % 2 = 1` → routes to `t_order_1` / `t_order_item_1`

**Example routing**:
- User with `user_id=2`, `order_id=100` → `ds0.t_order_0`
- User with `user_id=3`, `order_id=101` → `ds1.t_order_item_1`

### Table Types

1. **Sharded tables**: `t_order`, `t_order_item` - distributed across databases and tables
2. **Broadcast table**: `t_user` - replicated to all databases for join optimization
3. **Binding tables**: `t_order` and `t_order_item` share the same sharding key (`order_id`) to ensure they're co-located in the same shard

### Layer Structure

```
Controller → Service → Mapper → ShardingSphere → Physical Databases
```

- **Controller**: REST API endpoints with unified `Result<T>` response format
- **Service**: Business logic with `@Transactional` support
- **Mapper**: MyBatis Plus interfaces for database operations
- **Entity**: Domain models with Lombok annotations
- **DTO**: Data transfer objects for API requests/responses
- **Common**: `Result<T>` wrapper and `GlobalExceptionHandler`

## Key Configuration

ShardingSphere configuration is in `src/main/resources/application.yml`:

- **Data sources**: 4 data sources (ds0-master, ds0-slave0, ds1-master, ds1-slave0)
- **Sharding algorithms**: Inline expressions for database and table routing
- **Read-write splitting**: Configured per logical data source (ds0, ds1)
- **Key generation**: Snowflake algorithm for `order_id` and `order_item_id`
- **SQL logging**: Enabled via `sql-show: true` to see actual routed SQL

## Important Constraints

### Sharding Key Requirements

When querying sharded tables, **always include the sharding key** to avoid full-table scans:

- For `t_order` and `t_order_item`: Include both `user_id` (database sharding key) and `order_id` (table sharding key) when possible
- Example: `getOrderById(orderId, userId)` includes both keys for optimal routing

### Transaction Boundaries

Transactions work within a single shard. Cross-shard transactions require distributed transaction support (XA or BASE mode), which is not configured in this demo.

### Broadcast Table Behavior

Updates to `t_user` are automatically broadcast to all shards. Be aware this increases write latency proportional to the number of shards.

## Testing

Tests use H2 in-memory databases to simulate sharding without requiring MySQL. Test configuration is in `src/test/resources/application.yml` with schema files `schema-ds0.sql` and `schema-ds1.sql`.

## Common Patterns

### Creating Orders

Orders must be created with `userId` to determine the database shard. The `order_id` is auto-generated via Snowflake and determines the table shard:

```java
@Transactional(rollbackFor = Exception.class)
public Order createOrder(Long userId, List<OrderItem> items) {
    // Order and OrderItem are inserted in the same transaction
    // Both use userId for database routing
    // Both use orderId for table routing (binding tables)
}
```

### Querying Orders

Always provide both `orderId` and `userId` for efficient single-shard queries:

```java
public Order getOrderById(Long orderId, Long userId) {
    // userId routes to correct database
    // orderId routes to correct table
}
```

### API Response Format

All controller methods return `Result<T>`:

```java
Result.success(data)           // 200 with data
Result.error(message)          // 500 with error message
Result.error(code, message)    // Custom error code
```

## Extending Sharding

To change the number of shards, update `application.yml`:

```yaml
# Change from 2 databases to 4 databases
actual-data-nodes: ds$->{0..3}.t_order_$->{0..1}
algorithm-expression: ds$->{user_id % 4}
```

Then create the additional databases and tables using the pattern in `init.sql`.
