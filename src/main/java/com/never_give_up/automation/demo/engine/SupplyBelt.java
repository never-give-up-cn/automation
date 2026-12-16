package com.never_give_up.automation.demo.engine;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * 供给传送带 C1：一条带子只运输一种物料。
 * <p>
 * 每条供给带的顶端是一台「生成机」，源源不断地生产这种物料的料块，料块顺着带子
 * 往下走，停在取件点等机械臂来取。机械臂取不过来（或者被筛选器挡掉）时，
 * 料块就在带上排队；带上最多堆 {@link #MAX_QUEUE} 块。
 * </p>
 * <p>
 * 供给带是从主干传送带分出来的一条支线：它<b>不参与</b>工件的路由（工件不走供给带），
 * 但它确实是产线的一部分，所以在 {@link ProductionLine} 里注册，物料也是真的。
 * </p>
 */
public class SupplyBelt extends ProductionLine.Belt {

    /** 生成机出料间隔（毫秒）：比机械臂一个周期短，供给带上就会排队 */
    public static final long GEN_INTERVAL = 320;
    /** 供给带上允许同时排队的料块数 */
    public static final int MAX_QUEUE = 4;
    /** 供给带上料块之间的间距 */
    public static final double QUEUE_GAP = 30;
    /** 料块下移速度（像素/毫秒） */
    public static final double BELT_SPEED = 0.32;
    /** 生成机出料时料块离上沿的距离 */
    public static final double GEN_OFFSET_Y = 18;
    /** 料块之间至少要留出的空隙（出料时的间隔） */
    public static final double GEN_MIN_GAP = 46;

    /** 供给带上的一块料 */
    public static class Block {
        /** 物料种类 */
        private final String material;
        /** 在供给带上的 y 坐标 */
        private double y;

        Block(String material, double y) {
            this.material = material;
            this.y = y;
        }

        public String getMaterial() {
            return material;
        }

        public double getY() {
            return y;
        }

        void setY(double y) {
            this.y = y;
        }
    }

    /** 供给带上沿（靠近生成机） */
    private final Point top;
    /** 供给带下沿（靠近组装机） */
    private final Point bottom;
    /** 取件点 y：料块停在这里等机械臂 */
    private final double pickY;
    /** 生成机中心 */
    private final Point generator;

    /** 供给带上排队的料块（最前面的一块在最下） */
    private final List<Block> blocks = new ArrayList<>();
    /** 上次出料时间 */
    private long genAt = 0;

    /**
     * 给一个工位装一条专属供给带。
     *
     * @param stationTag 工位标签
     * @param material   这条带子运的物料
     * @param trunk      工位在主干传送带上的坐标
     */
    public SupplyBelt(String stationTag, String material, Point trunk) {
        this(stationTag, material, trunk, supplyTop(trunk), supplyBottom(trunk));
    }

    private SupplyBelt(String stationTag, String material, Point trunk, Point top, Point bottom) {
        super(Arrays.asList(top, bottom), stationTag + "@GEN", stationTag,
                ProductionLine.Belt.Kind.SUPPLY, material);
        this.top = top;
        this.bottom = bottom;
        this.pickY = bottom.y - LineLayout.SUPPLY_PICK_OFFSET;
        this.generator = new Point(trunk.x, top.y - LineLayout.GEN_OFFSET);
    }

    /** 供给带下沿：紧挨着组装机的上沿 */
    private static Point supplyBottom(Point trunk) {
        int machineY = trunk.y + LineLayout.MACHINE_OFFSET;
        return new Point(trunk.x, machineY - LineLayout.MACHINE_H / 2 - 4);
    }

    /** 供给带上沿 */
    private static Point supplyTop(Point trunk) {
        return new Point(trunk.x, supplyBottom(trunk).y - LineLayout.SUPPLY_BELT_LEN);
    }

    /**
     * 换这条带子运的物料。
     * <p>带上的旧料块跟新物料不搭，清掉重新生产。</p>
     */
    public void setMaterial(String material) {
        if (material == null || material.equals(this.material)) {
            return;
        }
        this.material = material;
        blocks.clear();
        genAt = 0;
    }

    /**
     * 推进供给带：生成机出料 + 料块顺着带子往下走。
     *
     * @param now  当前时间戳（毫秒）
     * @param dtMs 这一帧过了多少毫秒
     */
    public void tick(long now, double dtMs) {
        if (genAt == 0) {
            genAt = now;
        }
        // 生成机出料
        while (now - genAt >= GEN_INTERVAL) {
            genAt += GEN_INTERVAL;
            double last = blocks.isEmpty() ? Double.MAX_VALUE
                    : blocks.get(blocks.size() - 1).getY();
            if (blocks.size() < MAX_QUEUE && last > top.y + GEN_MIN_GAP) {
                blocks.add(new Block(material, top.y + GEN_OFFSET_Y));
            }
        }
        // 传送带把料块往下送：最前面的一块停在取件点，后面的依次排在他后面
        double step = BELT_SPEED * dtMs;
        for (int i = 0; i < blocks.size(); i++) {
            Block item = blocks.get(i);
            double limit = (i == 0) ? pickY : blocks.get(i - 1).getY() - QUEUE_GAP;
            double y = item.getY();
            if (y < limit) {
                y = Math.min(limit, y + step);
            }
            item.setY(y);
        }
    }

    /**
     * 从供给带上挑一块机械臂愿意取的料。
     * <p>被筛选器挡掉的料块留在带上排队。</p>
     *
     * @param filter 机械臂的筛选器
     * @return 挑中的料块；没有合适的就返回 null
     */
    public Block pick(ArmFilter filter) {
        for (int i = 0; i < blocks.size(); i++) {
            Block item = blocks.get(i);
            if (filter != null && !filter.accepts(item.getMaterial())) {
                continue;
            }
            if (item.getY() >= pickY - 0.5) {
                blocks.remove(i);
                return item;
            }
        }
        return null;
    }

    /** 带上堆了多少料块（机械臂取不过来就积压在带上） */
    public int backlog() {
        return blocks.size();
    }

    /** 清空带上的料块 */
    public void clear() {
        blocks.clear();
        genAt = 0;
    }

    /** 带上的料块（供画布绘制） */
    public List<Block> getBlocks() {
        return Collections.unmodifiableList(blocks);
    }

    public Point getTop() {
        return top;
    }

    public Point getBottom() {
        return bottom;
    }

    /** 取件点 y */
    public double getPickY() {
        return pickY;
    }

    /** 生成机中心 */
    public Point getGenerator() {
        return generator;
    }
}
