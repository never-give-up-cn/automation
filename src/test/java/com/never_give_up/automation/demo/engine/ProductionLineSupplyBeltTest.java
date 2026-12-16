package com.never_give_up.automation.demo.engine;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 供给传送带是产线的一部分：注册在 {@link ProductionLine} 上，物料是真的。
 */
class ProductionLineSupplyBeltTest {

    private ProductionLine line;

    @BeforeEach
    void setUp() {
        MapManager mapManager = new MapManager();
        line = mapManager.getProductionLine();
    }

    @Test
    @DisplayName("供给带注册在产线上，工位标签能查到")
    void supplyBeltIsRegistered() {
        SupplyBelt belt = line.supplyBeltFor("T_CORE", Material.TCP);
        assertNotNull(belt);
        assertEquals("T_CORE", belt.getToTag());
        assertEquals("T_CORE@GEN", belt.getFromTag());
        assertEquals(Material.TCP, belt.getMaterial());
        assertEquals(belt, line.getSupplyBelt("T_CORE"));
        assertTrue(line.getSupplyBelts().contains(belt));
    }

    @Test
    @DisplayName("同一条供给带只运一种物料：换物料等于换料")
    void oneBeltOneMaterial() {
        SupplyBelt belt = line.supplyBeltFor("T_CORE", Material.TCP);
        long now = 1000;
        for (int i = 0; i < 3; i++) {
            now += SupplyBelt.GEN_INTERVAL;
            belt.tick(now, SupplyBelt.GEN_INTERVAL);
        }
        assertTrue(belt.backlog() > 0);

        SupplyBelt again = line.supplyBeltFor("T_CORE", Material.UDP);
        assertEquals(belt, again, "同一条带子，不应该换对象");
        assertEquals(Material.UDP, again.getMaterial());
        assertEquals(0, again.backlog(), "换了物料，旧的料块要清掉");
    }

    @Test
    @DisplayName("产线上每条传送带都只运一种物料")
    void everyBeltHasExactlyOneMaterial() {
        List<ProductionLine.Belt> all = line.getAllBelts();
        assertTrue(all.size() > 10);
        Set<String> supplyMaterials = new HashSet<>();
        for (ProductionLine.Belt belt : all) {
            assertNotNull(belt.getMaterial(), "传送带 " + belt.getFromTag() + " 没有物料");
            assertTrue(Material.ALL.contains(belt.getMaterial()),
                    "传送带上的物料 " + belt.getMaterial() + " 不是合法物料");
            if (belt.isSupply()) {
                // 供给带运的必须是协议头，不能是工件本体
                assertTrue(Material.isHeader(belt.getMaterial()),
                        "供给带 " + belt.getToTag() + " 运的应该是协议头");
                supplyMaterials.add(belt.getMaterial());
            } else {
                // 主干带和回程带运的是工件本体
                assertEquals(Material.PAYLOAD, belt.getMaterial());
            }
        }
        assertTrue(supplyMaterials.contains(Material.TCP));
        assertTrue(supplyMaterials.contains(Material.IP));
        assertTrue(supplyMaterials.contains(Material.ETH));
    }

    @Test
    @DisplayName("供给带是支线：不参与工件的路由")
    void supplyBeltsAreNotInTheRoutingGraph() {
        // 供给带挂在工位上，不是主干的一环，主干路由不受影响
        assertTrue(line.hasRoute("PC_FACTORY", "RX_ST"));
        line.supplyBeltFor("T_CORE", Material.TCP);
        assertTrue(line.hasRoute("PC_FACTORY", "RX_ST"));
    }

    @Test
    @DisplayName("不在产线上的工位没有供给带")
    void unknownStationHasNoSupplyBelt() {
        assertNull(line.supplyBeltFor("NOT_A_STATION", Material.TCP));
        assertNull(line.getSupplyBelt("NOT_A_STATION"));
    }
}
