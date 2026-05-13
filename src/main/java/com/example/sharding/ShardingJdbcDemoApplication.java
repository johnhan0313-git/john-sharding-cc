package com.example.sharding;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.transaction.jta.JtaAutoConfiguration;

/**
 * ShardingSphere XA 自带 Atomikos（shardingsphere-transaction-xa-atomikos），
 * 与 Spring Boot 的 JtaAutoConfiguration / AtomikosJtaConfiguration 注册顺序存在冲突，
 * 会触发 {@code AbstractMethodError: JtaTransactionServicePlugin.beforeInit()}。
 * 这里排除 Spring Boot 的 JTA 自动装配，事务类型由 ShardingSphere 自己托管即可。
 */
@SpringBootApplication(exclude = JtaAutoConfiguration.class)
@MapperScan("com.example.sharding.mapper")
public class ShardingJdbcDemoApplication {

    public static void main(String[] args) {
        SpringApplication.run(ShardingJdbcDemoApplication.class, args);
    }
}
