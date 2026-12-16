package com.never_give_up.automation.demo.engine;

import com.never_give_up.automation.demo.adapter.FactoryManager;
import com.never_give_up.automation.demo.ui.GameCanvas;
import com.never_give_up.automation.demo.winModel.DataPacket;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 机械臂「做完一轮之后能接下一件」的回归测试。
 * <p>
 * 曾经的 bug：一轮动作结束后进度被归零，导致「这一轮干完了」的判断永远不成立，
 * 机械臂从此一直占着 busy 状态，后面每个经过这个工位的工件都要干等到
 * {@code ARM_WAIT_LIMIT} 帧（300 帧 ≈ 10 秒）才被强行放行——表现就是产线卡住。
 * </p>
 */
class ArmRecoveryTest {

    /** 一个工位的机械臂一个周期 300ms，留几帧余量 */
    private static final int MAX_FRAMES = 60;

    private GameEngine engine;
    private MapManager mapManager;
    private GameCanvas canvas;
    private List<DataPacket> onCanvas;

    @BeforeEach
    void setUp() {
        engine = new GameEngine(new FactoryManager());
        mapManager = new MapManager();
        onCanvas = new ArrayList<>();
        canvas = new GameCanvas(engine, mapManager, onCanvas, new ArrayList<>());
    }

    /** 造一个停在某个工位上的工件 */
    private DataPacket workpieceAt(String tag) {
        Point pos = mapManager.findBuildingCoords(tag);
        DataPacket packet = engine.createDataPacket(pos.x, pos.y, "DATA", 0);
        packet.setCurrentTag(tag);
        packet.setX(pos.x);
        packet.setY(pos.y);
        onCanvas.add(packet);
        return packet;
    }

    /**
     * 像 UI 主循环那样推进：报文更新 + 画布刷新。
     *
     * @return 放行这个工件用掉的帧数
     */
    private int driveUntilReleased(DataPacket packet) throws InterruptedException {
        // 先刷一帧：工位要把工件排进机械臂的等候队列，之后才会 waitingForArm
        canvas.updateEffects();
        int frames = 0;
        while (packet.isWaitingForArm() && frames < MAX_FRAMES) {
            packet.update();
            canvas.updateEffects();
            frames++;
            Thread.sleep(20);
        }
        return frames;
    }

    @Test
    @DisplayName("机械臂加工完第一个工件之后，还能接着加工第二个")
    void armCanTakeTheNextWorkpiece() throws InterruptedException {
        String tag = "TX_APP";

        DataPacket first = workpieceAt(tag);
        int firstFrames = driveUntilReleased(first);
        assertFalse(first.isWaitingForArm(),
                "第一个工件应该在几个周期内被机械臂放行，实际等了 " + firstFrames + " 帧");
        assertTrue(firstFrames < MAX_FRAMES,
                "第一个工件等了 " + firstFrames + " 帧才放行，太慢了");

        // 关键：机械臂必须已经复位，能接下一件
        DataPacket second = workpieceAt(tag);
        int secondFrames = driveUntilReleased(second);
        assertFalse(second.isWaitingForArm(),
                "机械臂做完一轮之后卡住了，第二个工件等了 " + secondFrames
                        + " 帧才被强行放行（ARM_WAIT_LIMIT 兜底），说明机械臂没有复位");
        assertTrue(secondFrames < MAX_FRAMES,
                "第二个工件等了 " + secondFrames + " 帧，说明机械臂没有复位接活");
    }

    @Test
    @DisplayName("工件不会在工位上被无限期扣住")
    void workpieceIsNotHeldForever() throws InterruptedException {
        DataPacket packet = workpieceAt("T_SP");
        int frames = driveUntilReleased(packet);
        assertFalse(packet.isWaitingForArm(),
                "工件在工位上等了 " + frames + " 帧才放行");
        assertTrue(frames < MAX_FRAMES, "工件被扣住太久了：" + frames + " 帧");
    }
}
