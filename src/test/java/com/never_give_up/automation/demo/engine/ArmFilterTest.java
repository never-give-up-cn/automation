package com.never_give_up.automation.demo.engine;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 机械臂筛选器（白名单 / 黑名单）的规则测试。
 */
class ArmFilterTest {

    @Test
    @DisplayName("没配筛选器时来什么取什么")
    void acceptsEverythingByDefault() {
        ArmFilter filter = new ArmFilter();
        assertTrue(filter.accepts(Material.PAYLOAD));
        assertTrue(filter.accepts(Material.TCP));
        assertTrue(filter.accepts(Material.UDP));
        assertTrue(filter.accepts(Material.IP));
        assertTrue(filter.accepts(Material.ETH));
        assertFalse(filter.isActive());
    }

    @Test
    @DisplayName("白名单非空时只取名单里的物料")
    void whitelistRestricts() {
        ArmFilter filter = new ArmFilter();
        filter.set(Arrays.asList(Material.TCP, Material.IP), null);
        assertTrue(filter.accepts(Material.TCP));
        assertTrue(filter.accepts(Material.IP));
        assertFalse(filter.accepts(Material.ETH));
        assertFalse(filter.accepts(Material.PAYLOAD));
        assertTrue(filter.isActive());
    }

    @Test
    @DisplayName("黑名单里的物料一律不取")
    void blacklistBlocks() {
        ArmFilter filter = new ArmFilter();
        filter.set(null, Collections.singletonList(Material.ETH));
        assertFalse(filter.accepts(Material.ETH));
        assertTrue(filter.accepts(Material.TCP));
        assertTrue(filter.accepts(Material.IP));
        assertTrue(filter.isActive());
    }

    @Test
    @DisplayName("白名单和黑名单同时生效：黑名单优先")
    void blacklistWinsOverWhitelist() {
        ArmFilter filter = new ArmFilter();
        filter.set(Arrays.asList(Material.TCP, Material.IP), Collections.singletonList(Material.IP));
        assertTrue(filter.accepts(Material.TCP));
        assertFalse(filter.accepts(Material.IP));
    }

    @Test
    @DisplayName("清掉筛选器就恢复成放行一切")
    void resetRestores() {
        ArmFilter filter = new ArmFilter();
        filter.set(Collections.singletonList(Material.TCP), Collections.singletonList(Material.ETH));
        filter.reset();
        assertTrue(filter.accepts(Material.ETH));
        assertTrue(filter.accepts(Material.PAYLOAD));
        assertFalse(filter.isActive());
    }

    @Test
    @DisplayName("null 物料一律不取")
    void nullMaterialRejected() {
        assertFalse(new ArmFilter().accepts(null));
    }
}
