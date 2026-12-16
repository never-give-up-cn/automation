package com.never_give_up.automation.demo.engine;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 机械臂取料方式、周期时长和关键节点的测试。
 */
class ArmCycleTest {

    @Test
    @DisplayName("协议头工位：封装工位取料钉头，拆包工位从工件上拆")
    void headerStations() {
        assertEquals(ArmCycle.Mode.SEAL,
                ArmCycle.modeOf(ArmCycle.Kind.HEADER, false, Material.TCP));
        assertEquals(ArmCycle.Mode.SEAL,
                ArmCycle.modeOf(ArmCycle.Kind.HEADER, false, Material.UDP));
        assertEquals(ArmCycle.Mode.STRIP,
                ArmCycle.modeOf(ArmCycle.Kind.HEADER, true, Material.ETH));
    }

    @Test
    @DisplayName("普通节点：默认吃工件本体，改成协议头原料后变成又取料又加工")
    void processStations() {
        assertEquals(ArmCycle.Mode.PROCESS,
                ArmCycle.modeOf(ArmCycle.Kind.PROCESS, false, Material.PAYLOAD));
        assertEquals(ArmCycle.Mode.MIX,
                ArmCycle.modeOf(ArmCycle.Kind.PROCESS, false, Material.IP));
        assertEquals(ArmCycle.Mode.MIX,
                ArmCycle.modeOf(ArmCycle.Kind.PROCESS, false, Material.UDP));
    }

    @Test
    @DisplayName("每个模式的周期时长不一样：普通节点最快")
    void cycleDurations() {
        assertEquals(ArmCycle.CYCLE_MS_PROCESS, ArmCycle.cycleMs(ArmCycle.Mode.PROCESS));
        assertEquals(ArmCycle.CYCLE_MS_MIX, ArmCycle.cycleMs(ArmCycle.Mode.MIX));
        assertEquals(ArmCycle.CYCLE_MS_ARM, ArmCycle.cycleMs(ArmCycle.Mode.SEAL));
        assertEquals(ArmCycle.CYCLE_MS_ARM, ArmCycle.cycleMs(ArmCycle.Mode.STRIP));
    }

    @Test
    @DisplayName("抓取关键点只在需要抓料的模式下存在")
    void grabKeyFrames() {
        assertEquals(0.14, ArmCycle.grabAt(ArmCycle.Mode.STRIP), 1e-9);
        assertEquals(0.27, ArmCycle.grabAt(ArmCycle.Mode.MIX), 1e-9);
        assertEquals(-1, ArmCycle.grabAt(ArmCycle.Mode.SEAL), 1e-9);
        assertEquals(-1, ArmCycle.grabAt(ArmCycle.Mode.PROCESS), 1e-9);
    }

    @Test
    @DisplayName("放行关键点都在周期后段")
    void releaseKeyFrames() {
        assertEquals(0.74, ArmCycle.releaseAt(ArmCycle.Mode.PROCESS), 1e-9);
        assertEquals(0.75, ArmCycle.releaseAt(ArmCycle.Mode.MIX), 1e-9);
        assertEquals(0.80, ArmCycle.releaseAt(ArmCycle.Mode.SEAL), 1e-9);
        assertEquals(0.80, ArmCycle.releaseAt(ArmCycle.Mode.STRIP), 1e-9);
    }

    @Test
    @DisplayName("抓取一定早于放行")
    void grabBeforeRelease() {
        for (ArmCycle.Mode mode : ArmCycle.Mode.values()) {
            double grab = ArmCycle.grabAt(mode);
            double release = ArmCycle.releaseAt(mode);
            if (grab >= 0) {
                assertTrue(grab < release, mode + " 的抓取点应该早于放行点");
            }
            assertTrue(release < 1.0, mode + " 的放行点应该在本轮之内");
        }
    }

    @Test
    @DisplayName("周期进度：空闲是 0，做完之后大于 1（用来判断这一轮干完了）")
    void progress() {
        assertEquals(0.0, ArmCycle.progress(-1, 1000, ArmCycle.Mode.PROCESS), 1e-9);
        assertEquals(0.0, ArmCycle.progress(0, 1000, ArmCycle.Mode.PROCESS), 1e-9);

        long start = 1000;
        long cycle = ArmCycle.cycleMs(ArmCycle.Mode.PROCESS);
        assertEquals(0.5, ArmCycle.progress(start, start + cycle / 2, ArmCycle.Mode.PROCESS), 1e-6);
        // 进度不封顶：超过 1 就表示这一轮干完了，机械臂该复位接下一件
        assertTrue(ArmCycle.progress(start, start + cycle + 1, ArmCycle.Mode.PROCESS) > 1.0);
    }

    @Test
    @DisplayName("关键点判定：没有抓取动作的模式不会被判成已抓取")
    void passed() {
        assertTrue(ArmCycle.passed(0.5, ArmCycle.grabAt(ArmCycle.Mode.STRIP)));
        assertFalse(ArmCycle.passed(0.5, ArmCycle.grabAt(ArmCycle.Mode.SEAL)));
        assertFalse(ArmCycle.passed(0.10, ArmCycle.grabAt(ArmCycle.Mode.STRIP)));
    }
}
