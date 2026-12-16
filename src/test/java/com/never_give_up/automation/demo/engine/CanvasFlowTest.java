package com.never_give_up.automation.demo.engine;

import com.never_give_up.automation.demo.adapter.FactoryManager;
import com.never_give_up.automation.demo.ui.GameCanvas;
import com.never_give_up.automation.demo.winModel.DataPacket;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Point;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 端到端流程测试：**把画布（机械臂）也算进去**跑一遍协议流程。
 * <p>
 * 之前的流程测试只驱动报文模型，不刷新画布，机械臂根本不参与——所以
 * 「机械臂做完一轮之后不复位、后续工件全被扣住」这类问题一个都测不出来。
 * 这里按 UI 主循环的方式跑：推进协议 → 更新报文位置 → 刷新画布。
 * </p>
 */
class CanvasFlowTest {

    /** 无界面的回调实现 */
    private static class TestCallback implements GameEngine.GameCallback {
        private final MapManager mapManager = new MapManager();
        private final List<DataPacket> pending = new ArrayList<>();
        private final Set<String> arrived = new LinkedHashSet<>();

        @Override
        public void onLog(String message) {
        }

        @Override
        public void onUpdate() {
        }

        @Override
        public void onPacketArrived(DataPacket packet) {
        }

        @Override
        public void addPendingPacket(DataPacket packet) {
            pending.add(packet);
        }

        @Override
        public Point getPcFactory() {
            return mapManager.getPcFactory();
        }

        @Override
        public Point findBuildingCoords(String tag) {
            return mapManager.findBuildingCoords(tag);
        }

        @Override
        public List<Point> getBeltPath(String fromTag, String toTag) {
            return mapManager.getProductionLine().route(fromTag, toTag);
        }

        @Override
        public String findTagAt(Point point) {
            return mapManager.findTagAt(point);
        }
    }

    private TestCallback callback;
    private GameEngine engine;
    private GameCanvas canvas;
    private final List<DataPacket> live = new ArrayList<>();

    @BeforeEach
    void setUp() {
        callback = new TestCallback();
        engine = new GameEngine(new FactoryManager());
        engine.setCallback(callback);
        canvas = new GameCanvas(engine, callback.mapManager, live, new ArrayList<>());
        live.clear();
    }

    /**
     * 按 UI 主循环的方式推进：协议 → 报文位置 → 画布。
     *
     * @param maxFrames 最多推进多少帧
     * @param done      达成就可以收工的判断
     * @return 实际推进的帧数
     */
    private int runWithCanvas(int maxFrames, java.util.function.BooleanSupplier done)
            throws InterruptedException {
        int frame = 0;
        for (; frame < maxFrames; frame++) {
            engine.tick();
            if (frame % 10 == 0 && engine.getServerBufferCount() > 0) {
                engine.consumeServerBuffer();
            }
            if (!callback.pending.isEmpty()) {
                live.addAll(callback.pending);
                callback.pending.clear();
            }
            for (DataPacket packet : new ArrayList<>(live)) {
                packet.update();
                if (packet.isArrived() && !packet.isArrivalNotified()) {
                    packet.setArrivalNotified(true);
                    canvas.markWorking(packet.getCurrentTag(), packet);
                    engine.handlePacketArrival(packet);
                    callback.arrived.add(packet.getCartType());
                }
            }
            live.removeIf(p -> p.isDropped() || p.isArrived());
            canvas.updateEffects();
            if (done.getAsBoolean()) {
                return frame + 1;
            }
            Thread.sleep(2);
        }
        return frame;
    }

    @Test
    @DisplayName("带机械臂的完整流程：DHCP 四步能走完并分配到 IP")
    void dhcpCompletesWithArmsEngaged() throws InterruptedException {
        runWithCanvas(2000, engine::isPcIpAssigned);

        assertTrue(callback.arrived.contains("DHCP_DISCOVER"), "缺少 DHCP Discover");
        assertTrue(callback.arrived.contains("DHCP_OFFER"), "缺少 DHCP Offer");
        assertTrue(callback.arrived.contains("DHCP_REQUEST"), "缺少 DHCP Request");
        assertTrue(callback.arrived.contains("DHCP_ACK"), "缺少 DHCP ACK");
        assertTrue(engine.isPcIpAssigned(), "DHCP 完成后 PC 应该拿到 IP");
        assertEquals("192.168.1.100", engine.getPcIpAddress());
    }

    @Test
    @DisplayName("带机械臂的完整流程：DHCP 之后 DNS 解析也能走完")
    void dnsResolvesWithArmsEngaged() throws InterruptedException {
        runWithCanvas(3000, engine::isDnsResolved);

        assertTrue(engine.isPcIpAssigned(), "PC 应该拿到 IP");
        assertTrue(engine.isDnsResolved(), "DNS 应该解析成功");
    }

    @Test
    @DisplayName("切到 UDP 模式后流程照样能跑（传输层换协议头不影响其它工位）")
    void udpModeStillFlows() throws InterruptedException {
        engine.setUseUdp(true);
        canvas.refreshTransportLayer();

        runWithCanvas(3000, engine::isDnsResolved);

        assertTrue(engine.isPcIpAssigned(), "PC 应该拿到 IP");
        assertTrue(engine.isDnsResolved(), "DNS 应该解析成功");
    }
}
