-- ====================================
-- 数据库初始化脚本
-- 包含：分库分表 + 读写分离 + 数据加密 + 数据脱敏 + 影子库
-- ====================================

-- 创建数据库
CREATE DATABASE IF NOT EXISTS ecommerce_db0 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS ecommerce_db0_slave DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS ecommerce_db1 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS ecommerce_db1_slave DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 影子库（用于压测流量隔离）
CREATE DATABASE IF NOT EXISTS ecommerce_db0_shadow DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS ecommerce_db1_shadow DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- ====================================
-- 数据源 0 主库 (ecommerce_db0)
-- ====================================
USE ecommerce_db0;

-- 订单表 0
CREATE TABLE IF NOT EXISTS t_order_0 (
    order_id BIGINT PRIMARY KEY COMMENT '订单ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    order_no VARCHAR(64) NOT NULL COMMENT '订单号',
    total_amount DECIMAL(10, 2) NOT NULL COMMENT '订单总金额',
    status VARCHAR(32) NOT NULL COMMENT '订单状态',
    create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT DEFAULT 0 COMMENT '逻辑删除标识',
    INDEX idx_user_id (user_id),
    INDEX idx_order_no (order_no),
    INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表0';

-- 订单表 1
CREATE TABLE IF NOT EXISTS t_order_1 (
    order_id BIGINT PRIMARY KEY COMMENT '订单ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    order_no VARCHAR(64) NOT NULL COMMENT '订单号',
    total_amount DECIMAL(10, 2) NOT NULL COMMENT '订单总金额',
    status VARCHAR(32) NOT NULL COMMENT '订单状态',
    create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT DEFAULT 0 COMMENT '逻辑删除标识',
    INDEX idx_user_id (user_id),
    INDEX idx_order_no (order_no),
    INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表1';

-- 订单详情表 0
CREATE TABLE IF NOT EXISTS t_order_item_0 (
    order_item_id BIGINT PRIMARY KEY COMMENT '订单详情ID',
    order_id BIGINT NOT NULL COMMENT '订单ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    product_id BIGINT NOT NULL COMMENT '商品ID',
    product_name VARCHAR(128) NOT NULL COMMENT '商品名称',
    quantity INT NOT NULL COMMENT '购买数量',
    price DECIMAL(10, 2) NOT NULL COMMENT '商品单价',
    subtotal DECIMAL(10, 2) NOT NULL COMMENT '小计金额',
    create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT DEFAULT 0 COMMENT '逻辑删除标识',
    INDEX idx_order_id (order_id),
    INDEX idx_user_id (user_id),
    INDEX idx_product_id (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单详情表0';

-- 订单详情表 1
CREATE TABLE IF NOT EXISTS t_order_item_1 (
    order_item_id BIGINT PRIMARY KEY COMMENT '订单详情ID',
    order_id BIGINT NOT NULL COMMENT '订单ID',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    product_id BIGINT NOT NULL COMMENT '商品ID',
    product_name VARCHAR(128) NOT NULL COMMENT '商品名称',
    quantity INT NOT NULL COMMENT '购买数量',
    price DECIMAL(10, 2) NOT NULL COMMENT '商品单价',
    subtotal DECIMAL(10, 2) NOT NULL COMMENT '小计金额',
    create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT DEFAULT 0 COMMENT '逻辑删除标识',
    INDEX idx_order_id (order_id),
    INDEX idx_user_id (user_id),
    INDEX idx_product_id (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单详情表1';

-- 用户表（广播表 + 加密 + 脱敏）
-- 注意：phone / address / id_card / bank_card 实际只存密文列 *_cipher
CREATE TABLE IF NOT EXISTS t_user (
    user_id BIGINT PRIMARY KEY COMMENT '用户ID',
    username VARCHAR(64) NOT NULL COMMENT '用户名',
    email VARCHAR(128) COMMENT '邮箱（查询时脱敏）',
    phone_cipher VARCHAR(256) COMMENT '手机号（AES 密文）',
    address_cipher VARCHAR(512) COMMENT '地址（AES 密文）',
    id_card_cipher VARCHAR(256) COMMENT '身份证（AES 密文）',
    bank_card_cipher VARCHAR(256) COMMENT '银行卡（AES 密文）',
    create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted INT DEFAULT 0 COMMENT '逻辑删除标识',
    UNIQUE KEY uk_username (username),
    INDEX idx_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- ====================================
-- 数据源 0 从库 (ecommerce_db0_slave)
-- ====================================
USE ecommerce_db0_slave;

CREATE TABLE IF NOT EXISTS t_order_0 LIKE ecommerce_db0.t_order_0;
CREATE TABLE IF NOT EXISTS t_order_1 LIKE ecommerce_db0.t_order_1;
CREATE TABLE IF NOT EXISTS t_order_item_0 LIKE ecommerce_db0.t_order_item_0;
CREATE TABLE IF NOT EXISTS t_order_item_1 LIKE ecommerce_db0.t_order_item_1;
CREATE TABLE IF NOT EXISTS t_user LIKE ecommerce_db0.t_user;

-- ====================================
-- 数据源 1 主库 (ecommerce_db1)
-- ====================================
USE ecommerce_db1;

CREATE TABLE IF NOT EXISTS t_order_0 LIKE ecommerce_db0.t_order_0;
CREATE TABLE IF NOT EXISTS t_order_1 LIKE ecommerce_db0.t_order_1;
CREATE TABLE IF NOT EXISTS t_order_item_0 LIKE ecommerce_db0.t_order_item_0;
CREATE TABLE IF NOT EXISTS t_order_item_1 LIKE ecommerce_db0.t_order_item_1;
CREATE TABLE IF NOT EXISTS t_user LIKE ecommerce_db0.t_user;

-- ====================================
-- 数据源 1 从库 (ecommerce_db1_slave)
-- ====================================
USE ecommerce_db1_slave;

CREATE TABLE IF NOT EXISTS t_order_0 LIKE ecommerce_db0.t_order_0;
CREATE TABLE IF NOT EXISTS t_order_1 LIKE ecommerce_db0.t_order_1;
CREATE TABLE IF NOT EXISTS t_order_item_0 LIKE ecommerce_db0.t_order_item_0;
CREATE TABLE IF NOT EXISTS t_order_item_1 LIKE ecommerce_db0.t_order_item_1;
CREATE TABLE IF NOT EXISTS t_user LIKE ecommerce_db0.t_user;

-- ====================================
-- 影子库 0 (ecommerce_db0_shadow) - 与生产库 Schema 完全一致
-- ====================================
USE ecommerce_db0_shadow;

CREATE TABLE IF NOT EXISTS t_order_0 LIKE ecommerce_db0.t_order_0;
CREATE TABLE IF NOT EXISTS t_order_1 LIKE ecommerce_db0.t_order_1;
CREATE TABLE IF NOT EXISTS t_order_item_0 LIKE ecommerce_db0.t_order_item_0;
CREATE TABLE IF NOT EXISTS t_order_item_1 LIKE ecommerce_db0.t_order_item_1;
CREATE TABLE IF NOT EXISTS t_user LIKE ecommerce_db0.t_user;

-- ====================================
-- 影子库 1 (ecommerce_db1_shadow)
-- ====================================
USE ecommerce_db1_shadow;

CREATE TABLE IF NOT EXISTS t_order_0 LIKE ecommerce_db0.t_order_0;
CREATE TABLE IF NOT EXISTS t_order_1 LIKE ecommerce_db0.t_order_1;
CREATE TABLE IF NOT EXISTS t_order_item_0 LIKE ecommerce_db0.t_order_item_0;
CREATE TABLE IF NOT EXISTS t_order_item_1 LIKE ecommerce_db0.t_order_item_1;
CREATE TABLE IF NOT EXISTS t_user LIKE ecommerce_db0.t_user;
