package com.never_give_up.automation.demo.engine;

import java.util.ArrayList;
import java.util.List;

/**
 * 协议头工位（封装 / 拆包）的定义。
 * <p>
 * 协议栈里真正会「往工件上钉一层头」或者「从工件上拆一层头」的工位就这几个：
 * 传输层（T_CORE 封装 / RX_TCP 拆解）、网络层（TX_IPH / RX_IP）、
 * 链路层（ETH_TYPE / RX_ETH）。
 * </p>
 * <p>传输层用 {@link #TRANSPORT} 占位：到底是 TCP 头还是 UDP 头，看运行模式。</p>
 */
public final class HeaderStations {

    /** 传输层占位符 */
    public static final String TRANSPORT = "TRANSPORT";

    /** 一个协议头工位的定义 */
    public static final class Def {
        /** 工位标签 */
        public final String tag;
        /** 这台设备负责的协议层（已按运行模式解析） */
        public final String layer;
        /** 是不是拆包工位 */
        public final boolean strip;

        Def(String tag, String layer, boolean strip) {
            this.tag = tag;
            this.layer = layer;
            this.strip = strip;
        }
    }

    /** 原始定义：工位标签、协议层、是否拆包 */
    private static final Object[][] DEFS = {
            {"T_CORE", TRANSPORT, Boolean.FALSE},
            {"TX_IPH", Material.IP, Boolean.FALSE},
            {"ETH_TYPE", Material.ETH, Boolean.FALSE},
            {"RX_ETH", Material.ETH, Boolean.TRUE},
            {"RX_IP", Material.IP, Boolean.TRUE},
            {"RX_TCP", TRANSPORT, Boolean.TRUE},
    };

    /**
     * 把协议层占位符解析成具体物料。
     *
     * @param layer  协议层（可能是 {@link #TRANSPORT} 占位符）
     * @param useUdp 当前是不是 UDP 模式
     */
    public static String resolveLayer(String layer, boolean useUdp) {
        return TRANSPORT.equals(layer) ? Material.transportOf(useUdp) : layer;
    }

    /** 全部协议头工位 */
    public static List<Def> all(boolean useUdp) {
        List<Def> list = new ArrayList<>();
        for (Object[] def : DEFS) {
            list.add(new Def((String) def[0], resolveLayer((String) def[1], useUdp), (Boolean) def[2]));
        }
        return list;
    }

    /** 封装工位（各有一条专属供给带） */
    public static List<Def> sealStations(boolean useUdp) {
        List<Def> list = new ArrayList<>();
        for (Def d : all(useUdp)) {
            if (!d.strip) {
                list.add(d);
            }
        }
        return list;
    }

    /** 拆包工位（各有一个回收箱） */
    public static List<Def> stripStations(boolean useUdp) {
        List<Def> list = new ArrayList<>();
        for (Def d : all(useUdp)) {
            if (d.strip) {
                list.add(d);
            }
        }
        return list;
    }

    private HeaderStations() {
    }
}
