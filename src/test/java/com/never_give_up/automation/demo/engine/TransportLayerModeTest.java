package com.never_give_up.automation.demo.engine;

import com.never_give_up.automation.demo.adapter.FactoryManager;
import com.never_give_up.automation.demo.ui.GameCanvas;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * TCP / UDP 模式切换：传输层的协议头工位和它的供给带都要跟着换。
 */
class TransportLayerModeTest {

    private GameEngine engine;
    private MapManager mapManager;
    private GameCanvas canvas;

    @BeforeEach
    void setUp() {
        engine = new GameEngine(new FactoryManager());
        mapManager = new MapManager();
        canvas = new GameCanvas(engine, mapManager, new ArrayList<>(), new ArrayList<>());
    }

    @Test
    @DisplayName("TCP 模式：传输层工位要 TCP 头，供给带运 TCP 头")
    void tcpMode() {
        assertEquals(Material.TCP, canvas.getStationDemand("T_CORE"));
        assertEquals(Material.TCP, canvas.getStationDemand("RX_TCP"));
        assertEquals(Material.TCP, canvas.getSupplyBeltMaterial("T_CORE"));
    }

    @Test
    @DisplayName("切到 UDP 模式：传输层工位和供给带一起换成 UDP 头")
    void udpMode() {
        engine.setUseUdp(true);
        canvas.refreshTransportLayer();

        assertEquals(Material.UDP, canvas.getStationDemand("T_CORE"));
        assertEquals(Material.UDP, canvas.getStationDemand("RX_TCP"));
        assertEquals(Material.UDP, canvas.getSupplyBeltMaterial("T_CORE"));
    }

    @Test
    @DisplayName("切回 TCP：又变回 TCP 头")
    void switchBackToTcp() {
        engine.setUseUdp(true);
        canvas.refreshTransportLayer();
        engine.setUseUdp(false);
        canvas.refreshTransportLayer();

        assertEquals(Material.TCP, canvas.getStationDemand("T_CORE"));
        assertEquals(Material.TCP, canvas.getSupplyBeltMaterial("T_CORE"));
    }

    @Test
    @DisplayName("网络层 / 链路层不受传输层模式影响")
    void otherLayersUnaffected() {
        engine.setUseUdp(true);
        canvas.refreshTransportLayer();

        assertEquals(Material.IP, canvas.getStationDemand("TX_IPH"));
        assertEquals(Material.IP, canvas.getStationDemand("RX_IP"));
        assertEquals(Material.ETH, canvas.getStationDemand("ETH_TYPE"));
        assertEquals(Material.ETH, canvas.getStationDemand("RX_ETH"));
        assertEquals(Material.IP, canvas.getSupplyBeltMaterial("TX_IPH"));
        assertEquals(Material.ETH, canvas.getSupplyBeltMaterial("ETH_TYPE"));
    }

    @Test
    @DisplayName("普通节点还是吃工件本体")
    void processStationsUnaffected() {
        engine.setUseUdp(true);
        canvas.refreshTransportLayer();

        assertEquals(Material.PAYLOAD, canvas.getStationDemand("TX_APP"));
        assertEquals(Material.PAYLOAD, canvas.getStationDemand("R_LAN"));
    }

    @Test
    @DisplayName("供给带注册在产线上，切换模式后还是同一条带子")
    void supplyBeltIsStableAcrossModes() {
        ProductionLine line = mapManager.getProductionLine();
        assertNotNull(line);
        SupplyBelt before = line.getSupplyBelt("T_CORE");
        assertNotNull(before);

        engine.setUseUdp(true);
        canvas.refreshTransportLayer();

        SupplyBelt after = line.getSupplyBelt("T_CORE");
        assertEquals(before, after, "换协议头不应该换掉整条带子");
        assertEquals(Material.UDP, after.getMaterial());
    }
}
