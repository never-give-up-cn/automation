package com.never_give_up.automation.demo.engine;

import com.never_give_up.automation.demo.adapter.FactoryManager;
import com.never_give_up.automation.demo.winModel.DataPacket;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 物料模型的测试：协议头有哪几种、怎么叠、报文身上带没带。
 */
class MaterialTest {

    @Test
    @DisplayName("协议头物料：TCP / UDP / IP / ETH，工件本体单独一种")
    void headerMaterials() {
        assertTrue(Material.isHeader(Material.TCP));
        assertTrue(Material.isHeader(Material.UDP));
        assertTrue(Material.isHeader(Material.IP));
        assertTrue(Material.isHeader(Material.ETH));
        assertFalse(Material.isHeader(Material.PAYLOAD));
    }

    @Test
    @DisplayName("传输层物料：TCP 和 UDP")
    void transportMaterials() {
        assertTrue(Material.isTransport(Material.TCP));
        assertTrue(Material.isTransport(Material.UDP));
        assertFalse(Material.isTransport(Material.IP));
        assertFalse(Material.isTransport(Material.ETH));
        assertFalse(Material.isTransport(Material.PAYLOAD));
    }

    @Test
    @DisplayName("运行模式决定传输层用哪种协议头")
    void transportFollowsMode() {
        assertEquals(Material.TCP, Material.transportOf(false));
        assertEquals(Material.UDP, Material.transportOf(true));
    }

    @Test
    @DisplayName("叠放顺序：传输层 → IP → ETH")
    void layerOrder() {
        assertEquals(Material.TCP, Material.LAYER_ORDER.get(0));
        assertEquals(Material.UDP, Material.LAYER_ORDER.get(1));
        assertEquals(Material.IP, Material.LAYER_ORDER.get(2));
        assertEquals(Material.ETH, Material.LAYER_ORDER.get(3));
    }

    @Test
    @DisplayName("槽位：排在前面且已经带着的协议头才占位置")
    void slotIndex() {
        Set<String> empty = new LinkedHashSet<>();
        assertEquals(0, Material.slotIndex(empty, Material.TCP));
        assertEquals(0, Material.slotIndex(empty, Material.ETH));

        Set<String> tcp = new LinkedHashSet<>();
        tcp.add(Material.TCP);
        assertEquals(0, Material.slotIndex(tcp, Material.TCP));
        assertEquals(1, Material.slotIndex(tcp, Material.IP));
        // 只带着 TCP 时，ETH 排在 TCP 后面，占第 1 号槽位
        assertEquals(1, Material.slotIndex(tcp, Material.ETH));

        Set<String> tcpIp = new LinkedHashSet<>();
        tcpIp.add(Material.TCP);
        tcpIp.add(Material.IP);
        assertEquals(2, Material.slotIndex(tcpIp, Material.ETH));
    }

    @Test
    @DisplayName("TCP 模式下的报文不带 UDP 头，UDP 模式下不带 TCP 头")
    void packetTransportLayerFollowsMode() {
        GameEngine engine = new GameEngine(new FactoryManager());

        engine.setUseUdp(false);
        DataPacket tcpPacket = engine.createDataPacket(0, 0, "DATA", 0);
        tcpPacket.setHasTcp(true);
        assertTrue(Material.hasOnPacket(tcpPacket, Material.TCP));
        assertFalse(Material.hasOnPacket(tcpPacket, Material.UDP));

        engine.setUseUdp(true);
        DataPacket udpPacket = engine.createDataPacket(0, 0, "DATA", 0);
        udpPacket.setHasTcp(true);
        assertTrue(Material.hasOnPacket(udpPacket, Material.UDP));
        assertFalse(Material.hasOnPacket(udpPacket, Material.TCP));
    }

    @Test
    @DisplayName("网络层 / 链路层协议头和运行模式无关")
    void networkAndLinkLayers() {
        GameEngine engine = new GameEngine(new FactoryManager());
        DataPacket packet = engine.createDataPacket(0, 0, "DATA", 0);
        packet.setHasIp(true);
        packet.setHasEther(true);
        assertTrue(Material.hasOnPacket(packet, Material.IP));
        assertTrue(Material.hasOnPacket(packet, Material.ETH));
    }

    @Test
    @DisplayName("空报文 / 未知层：不带任何协议头")
    void nullSafety() {
        assertFalse(Material.hasOnPacket(null, Material.TCP));
        GameEngine engine = new GameEngine(new FactoryManager());
        DataPacket packet = engine.createDataPacket(0, 0, "DATA", 0);
        assertFalse(Material.hasOnPacket(packet, Material.TCP));
        assertFalse(Material.hasOnPacket(packet, "XYZ"));
    }
}
