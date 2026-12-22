package com.hospital;

import org.junit.Before;

/**
 * Service 集成测试基类：每个用例开始前重建独立测试库并重置演示数据。
 */
public abstract class IntegrationTestBase {

    static {
        TestDatabase.configureSystemProperties();
    }

    @Before
    public void resetTestDatabase() {
        TestDatabase.reset();
    }
}
