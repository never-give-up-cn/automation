package com.never_give_up.automation.demo.engine;

import com.never_give_up.automation.demo.adapter.FactoryManager;
import com.never_give_up.automation.demo.winModel.DataPacket;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 工位判定规则的测试：该不该加工、该不该钉头、是不是等不及了。
 */
class StationRulesTest {

    @Test
    @DisplayName("同一个工位不重复加工")
    void alreadyHandled() {
        Set<String> visited = new LinkedHashSet<>(Arrays.asList("TX_APP", "T_CORE"));
        assertTrue(StationRules.alreadyHandled(visited, "T_CORE"));
        assertFalse(StationRules.alreadyHandled(visited, "TX_IPH"));
        assertTrue(StationRules.alreadyHandled(null, "T_CORE"));
    }

    @Test
    @DisplayName("筛选器挡掉的需求，这台设备不收")
    void acceptsDemand() {
        ArmFilter filter = new ArmFilter();
        assertTrue(StationRules.acceptsDemand(filter, Material.PAYLOAD));

        filter.set(Collections.singletonList(Material.TCP), null);
        assertTrue(StationRules.acceptsDemand(filter, Material.TCP));
        assertFalse(StationRules.acceptsDemand(filter, Material.ETH));
    }

    @Test
    @DisplayName("封装工位：协议栈里有这一层、但工件上还没装上，才需要钉")
    void sealApplicable() {
        Set<String> wearing = new LinkedHashSet<>();
        // 工件还没装 TCP 头，协议栈里有 → 要钉
        assertTrue(StationRules.layerApplicable(false, Material.TCP, wearing, true));
        // 协议栈里没有这一层 → 不用钉
        assertFalse(StationRules.layerApplicable(false, Material.TCP, wearing, false));
        // 已经装上了 → 不用再钉
        wearing.add(Material.TCP);
        assertFalse(StationRules.layerApplicable(false, Material.TCP, wearing, true));
    }

    @Test
    @DisplayName("拆包工位：工件身上确实带着这一层，才需要拆")
    void stripApplicable() {
        Set<String> wearing = new LinkedHashSet<>();
        // 没带着 → 不用拆
        assertFalse(StationRules.layerApplicable(true, Material.ETH, wearing, true));
        // 带着了 → 要拆
        wearing.add(Material.ETH);
        assertTrue(StationRules.layerApplicable(true, Material.ETH, wearing, true));
    }

    @Test
    @DisplayName("等不及的判定：放行了 / 没到位 / 走太远")
    void isStale() {
        GameEngine engine = new GameEngine(new FactoryManager());
        DataPacket packet = engine.createDataPacket(0, 0, "DATA", 0);
        packet.setCurrentTag("T_CORE");
        packet.waitForArm(300);

        // 正常情况：在工位上、等着机械臂
        assertFalse(StationRules.isStale("T_CORE", true, packet, 0, 100));

        // 协议头工位必须「抵达」才动手
        assertTrue(StationRules.isStale("TX_IPH", true, packet, 0, 100));
        // 普通工位不要求抵达
        assertFalse(StationRules.isStale("TX_IPH", false, packet, 0, 100));

        // 走太远，机械臂够不着
        assertTrue(StationRules.isStale("T_CORE", true, packet, 500, 100));

        // 已经被放行了
        packet.releaseFromArm();
        assertTrue(StationRules.isStale("T_CORE", true, packet, 0, 100));
    }
}
