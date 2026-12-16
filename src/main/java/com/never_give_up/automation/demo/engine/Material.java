package com.never_give_up.automation.demo.engine;

import com.never_give_up.automation.demo.winModel.DataPacket;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * 产线上的物料类型。
 * <p>
 * 产线的规矩：<b>一条传送带只运输一种物料</b>。
 * 主干传送带 C2 运的是工件本体（PAYLOAD），每条供给传送带 C1 运一种原料块
 * （TCP / UDP / IP / ETH 协议头）。设备（组装机）声明自己需要哪种原料，
 * 机械臂按需求去对应那条带上取料，送进机器。
 * </p>
 * <p>
 * 物料只覆盖链路层 / 网络层 / 传输层的<b>协议头</b>：DNS、DHCP、HTTP 这些是
 * 装在传输层载荷里的应用层报文，不是独立的一层协议头，所以不占物料。
 * </p>
 */
public final class Material {

    /** 工件本体（数据包净荷）：主干传送带 C2 上的货 */
    public static final String PAYLOAD = "PAYLOAD";
    /** TCP 段首部块 */
    public static final String TCP = "TCP";
    /** UDP 段首部块 */
    public static final String UDP = "UDP";
    /** IP 首部块 */
    public static final String IP = "IP";
    /** 以太网首部块 */
    public static final String ETH = "ETH";

    /** 全部可选物料 */
    public static final List<String> ALL = Collections.unmodifiableList(
            Arrays.asList(PAYLOAD, TCP, UDP, IP, ETH));

    /**
     * 协议头从内到外的叠放顺序：传输层 → 网络层 → 链路层。
     * <p>TCP 和 UDP 互斥，工件身上最多只会出现其中一个。</p>
     */
    public static final List<String> LAYER_ORDER = Collections.unmodifiableList(
            Arrays.asList(TCP, UDP, IP, ETH));

    /** 展示用名称 */
    public static String displayName(String material) {
        if (material == null) {
            return "-";
        }
        switch (material) {
            case PAYLOAD:
                return "工件";
            case TCP:
                return "TCP 头";
            case UDP:
                return "UDP 头";
            case IP:
                return "IP 头";
            case ETH:
                return "ETH 头";
            default:
                return material;
        }
    }

    /** 是否是协议头块（可被装到工件上 / 从工件上拆下来） */
    public static boolean isHeader(String material) {
        return TCP.equals(material) || UDP.equals(material)
                || IP.equals(material) || ETH.equals(material);
    }

    /** 是否是传输层协议头 */
    public static boolean isTransport(String material) {
        return TCP.equals(material) || UDP.equals(material);
    }

    /** 当前传输层用的是哪种协议头 */
    public static String transportOf(boolean useUdp) {
        return useUdp ? UDP : TCP;
    }

    /**
     * 报文身上是否带着这一层协议头。
     * <p>
     * 报文模型里传输层只有一根 {@code hasTcp} 标志，TCP / UDP 靠运行模式区分，
     * 所以这里要同时看模式和标志：UDP 模式下 {@code hasTcp} 表示的是 UDP 头。
     * </p>
     */
    public static boolean hasOnPacket(DataPacket packet, String layer) {
        if (packet == null || layer == null) {
            return false;
        }
        switch (layer) {
            case TCP:
                return packet.isHasTcp() && !packet.isUseUdp();
            case UDP:
                return packet.isHasTcp() && packet.isUseUdp();
            case IP:
                return packet.isHasIp();
            case ETH:
                return packet.isHasEther();
            default:
                return false;
        }
    }

    /**
     * 这一层协议头在工件上该占第几个槽位（从 0 开始）。
     * <p>槽位由「排在它前面、并且工件上已经带着的协议头」决定，所以这一层
     * 自己带没带着都一样算得出来（封装时还没装上，拆包时已经装上了）。</p>
     */
    public static int slotIndex(Set<String> onPacket, String layer) {
        int index = 0;
        for (String l : LAYER_ORDER) {
            if (l.equals(layer)) {
                return index;
            }
            if (onPacket != null && onPacket.contains(l)) {
                index++;
            }
        }
        return -1;
    }

    private Material() {
    }
}
