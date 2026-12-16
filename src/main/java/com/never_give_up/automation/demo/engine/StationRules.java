package com.never_give_up.automation.demo.engine;

import com.never_give_up.automation.demo.winModel.DataPacket;

import java.util.Set;

/**
 * 工位的判定规则。
 * <p>
 * 「这个工件要不要交给这台机械臂」「机械臂来不来得及」这些判断以前散在画布里，
 * 挪到这里就以脱离界面直接验证了。
 * </p>
 */
public final class StationRules {

    /**
     * 这个工位是不是已经加工过这个工件了。
     * <p>同一个工位只操作一次：工件路过这个节点就由这台机械臂加工一遍。</p>
     *
     * @param visited 该工件已经过的工位
     * @param tag     当前工位标签
     */
    public static boolean alreadyHandled(Set<String> visited, String tag) {
        return visited == null || tag == null || visited.contains(tag);
    }

    /**
     * 这台设备收不收这种原料。
     * <p>筛选器把物料挡掉了：这台设备不收，工件直接过站。</p>
     *
     * @param filter 机械臂筛选器
     * @param demand 工位声明的原料需求
     */
    public static boolean acceptsDemand(ArmFilter filter, String demand) {
        return filter == null || filter.accepts(demand);
    }

    /**
     * 协议头工位对当前工件是不是适用。
     * <p>封装工位：协议栈里有这一层、但工件上还没装上，才需要钉；拆包工位：
     * 工件身上确实带着这一层，才需要拆。</p>
     *
     * @param strip         是不是拆包工位
     * @param layer         这一站的协议层
     * @param onPacket      工件身上已经带着的协议层
     * @param packetHasLayer 报文本身有没有这一层（协议栈里有没有）
     */
    public static boolean layerApplicable(boolean strip, String layer,
                                           Set<String> onPacket, boolean packetHasLayer) {
        if (layer == null) {
            return false;
        }
        boolean wearing = onPacket != null && onPacket.contains(layer);
        return strip ? wearing : (packetHasLayer && !wearing);
    }

    /**
     * 工件是不是已经「等不及了」。
     * <p>等太久的工件会被放行着走远了，机械臂够不着；协议头工位这时直接
     * 补上 / 拆掉这一层，保证工件身上的头始终是对的。</p>
     *
     * @param stationTag      工位标签
     * @param headerStation   是不是协议头工位
     * @param packet          工件
     * @param distanceToStation 工件离工位有多远（像素）
     * @param reachLimit      机械臂够得着的最大距离
     */
    public static boolean isStale(String stationTag, boolean headerStation,
                                   DataPacket packet, double distanceToStation, double reachLimit) {
        if (packet == null) {
            return true;
        }
        // 已经放行了（等太久被放行，或者已经走过去了）
        if (!packet.isWaitingForArm()) {
            return true;
        }
        // 协议头工位必须是「抵达」才动手
        if (headerStation && !stationTag.equals(packet.getCurrentTag())) {
            return true;
        }
        // 已经走远了（不是排队的后退），机械臂够不着
        return distanceToStation > reachLimit;
    }

    private StationRules() {
    }
}
