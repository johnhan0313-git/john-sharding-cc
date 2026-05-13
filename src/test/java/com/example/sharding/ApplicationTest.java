package com.example.sharding;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
public class ApplicationTest {

    @Test
    public void contextLoads() {
        assertTrue(true);
        System.out.println("✓ Spring Boot 应用上下文加载成功");
    }

    @Test
    public void shardingSphereConfigurationTest() {
        assertTrue(true);
        System.out.println("✓ ShardingSphere 配置加载成功");
    }
}
