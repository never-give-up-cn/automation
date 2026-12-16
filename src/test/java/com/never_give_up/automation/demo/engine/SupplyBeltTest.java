package com.never_give_up.automation.demo.engine;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Point;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 供给传送带 C1 的测试：一条带子只运一种物料，机械臂取不走就积压在带上。
 */
class SupplyBeltTest {

    /** 一个工位在主干传送带上的坐标 */
    private static final Point TRUNK = new Point(100, 500);

    @Test
    @DisplayName("供给带的几何：挂在组装机上方，取件点在下沿附近")
    void geometry() {
        SupplyBelt belt = new SupplyBelt("T_CORE", Material.TCP, TRUNK);
        int machineY = TRUNK.y + LineLayout.MACHINE_OFFSET;
        assertEquals(machineY - LineLayout.MACHINE_H / 2 - 4, belt.getBottom().y);
        assertEquals(belt.getBottom().y - LineLayout.SUPPLY_BELT_LEN, belt.getTop().y);
        assertEquals(belt.getBottom().y - LineLayout.SUPPLY_PICK_OFFSET, belt.getPickY(), 1e-9);
        assertEquals(TRUNK.x, belt.getGenerator().x);
        assertEquals(belt.getTop().y - LineLayout.GEN_OFFSET, belt.getGenerator().y);
    }

    @Test
    @DisplayName("生成机按间隔出料")
    void generatorProducesOnInterval() {
        SupplyBelt belt = new SupplyBelt("T_CORE", Material.TCP, TRUNK);
        belt.tick(1000, 33);
        assertEquals(0, belt.backlog(), "刚开机还没到出料间隔");

        belt.tick(1000 + SupplyBelt.GEN_INTERVAL, 33);
        assertEquals(1, belt.backlog(), "到了出料间隔就产出一块");

        // 出料还要满足「上一块已经挪开」的间隔条件，所以第二块会晚一点
        long now = 1000 + SupplyBelt.GEN_INTERVAL;
        for (int i = 0; i < 5 && belt.backlog() < 2; i++) {
            now += SupplyBelt.GEN_INTERVAL;
            belt.tick(now, SupplyBelt.GEN_INTERVAL);
        }
        assertEquals(2, belt.backlog(), "多等几个间隔之后应该攒下第二块");
    }

    @Test
    @DisplayName("料块顺着带子往下走，最后停在取件点")
    void blocksSlideDownToPickPoint() {
        SupplyBelt belt = new SupplyBelt("T_CORE", Material.TCP, TRUNK);
        belt.tick(1000, 33);
        belt.tick(1000 + SupplyBelt.GEN_INTERVAL, 33);
        assertEquals(1, belt.backlog());

        double before = belt.getBlocks().get(0).getY();
        belt.tick(1000 + SupplyBelt.GEN_INTERVAL + 100, 100);
        double after = belt.getBlocks().get(0).getY();
        assertTrue(after > before, "料块应该往下走");

        // 一直推进，料块最终停在取件点上
        long now = 1000 + SupplyBelt.GEN_INTERVAL;
        for (int i = 0; i < 20; i++) {
            now += 100;
            belt.tick(now, 100);
        }
        assertEquals(belt.getPickY(), belt.getBlocks().get(0).getY(), 1e-6);
    }

    @Test
    @DisplayName("带上的料块数不会超过上限")
    void backlogIsCapped() {
        SupplyBelt belt = new SupplyBelt("T_CORE", Material.TCP, TRUNK);
        long now = 1000;
        for (int i = 0; i < 40; i++) {
            now += SupplyBelt.GEN_INTERVAL;
            belt.tick(now, SupplyBelt.GEN_INTERVAL);
            assertTrue(belt.backlog() <= SupplyBelt.MAX_QUEUE,
                    "料块数 " + belt.backlog() + " 超过了上限 " + SupplyBelt.MAX_QUEUE);
        }
        assertTrue(belt.backlog() >= 2, "机械臂一直不取，料块应该在带上积压");
    }

    @Test
    @DisplayName("机械臂取走料块后，积压减少")
    void pickRemovesBlock() {
        SupplyBelt belt = new SupplyBelt("T_CORE", Material.TCP, TRUNK);
        long now = 1000;
        for (int i = 0; i < 3; i++) {
            now += SupplyBelt.GEN_INTERVAL;
            belt.tick(now, SupplyBelt.GEN_INTERVAL);
        }
        int before = belt.backlog();
        assertTrue(before > 0);

        SupplyBelt.Block picked = belt.pick(new ArmFilter());
        assertNotNull(picked);
        assertEquals(Material.TCP, picked.getMaterial());
        assertEquals(before - 1, belt.backlog(), "取走一块，积压应该少一块");
    }

    @Test
    @DisplayName("料块还没到取件点时取不走")
    void cannotPickBeforeArriving() {
        SupplyBelt belt = new SupplyBelt("T_CORE", Material.TCP, TRUNK);
        belt.tick(1000, 33);
        belt.tick(1000 + SupplyBelt.GEN_INTERVAL, 1);
        // 刚出料，位置还在上沿附近
        assertNull(belt.pick(new ArmFilter()));
        assertEquals(1, belt.backlog());
    }

    @Test
    @DisplayName("筛选器挡掉的物料取不走，料块留在带上")
    void blockedMaterialStaysOnBelt() {
        SupplyBelt belt = new SupplyBelt("T_CORE", Material.TCP, TRUNK);
        long now = 1000;
        for (int i = 0; i < 6; i++) {
            now += SupplyBelt.GEN_INTERVAL;
            belt.tick(now, SupplyBelt.GEN_INTERVAL);
        }
        int before = belt.backlog();

        ArmFilter filter = new ArmFilter();
        filter.set(null, java.util.Collections.singletonList(Material.TCP));
        assertNull(belt.pick(filter));
        assertEquals(before, belt.backlog(), "被挡掉的料块应该留在带上");
    }

    @Test
    @DisplayName("换物料：旧料块清掉，带子只运新物料")
    void setMaterialClearsBlocks() {
        SupplyBelt belt = new SupplyBelt("T_CORE", Material.TCP, TRUNK);
        long now = 1000;
        for (int i = 0; i < 3; i++) {
            now += SupplyBelt.GEN_INTERVAL;
            belt.tick(now, SupplyBelt.GEN_INTERVAL);
        }
        assertTrue(belt.backlog() > 0);

        belt.setMaterial(Material.UDP);
        assertEquals(Material.UDP, belt.getMaterial());
        assertEquals(0, belt.backlog());

        // 换了物料之后生成机要重新开始计时，第一帧不出料，第二帧才出
        now += SupplyBelt.GEN_INTERVAL;
        belt.tick(now, SupplyBelt.GEN_INTERVAL);
        belt.tick(now + SupplyBelt.GEN_INTERVAL, SupplyBelt.GEN_INTERVAL);
        assertEquals(1, belt.backlog());
        assertEquals(Material.UDP, belt.getBlocks().get(0).getMaterial());
    }
}
