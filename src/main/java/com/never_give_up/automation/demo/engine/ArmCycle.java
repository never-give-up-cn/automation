package com.never_give_up.automation.demo.engine;

/**
 * 机械臂一轮动作的节奏与关键节点。
 * <p>
 * 机械臂的动作按「周期进度 u ∈ [0,1)」描述，每个模式在进度上钉了几个关键点：
 * 什么时候把料抓走、什么时候把工件放行。这里把模式、周期长度、关键点全部集中
 * 到一处，画布只负责按进度插值画姿态，单元测试可以直接验证节奏。
 * </p>
 * <p>四种取料方式：</p>
 * <ul>
 *   <li>{@link Mode#SEAL}：从自己的供给带上抓原料块，加工完钉到工件尾部；</li>
 *   <li>{@link Mode#STRIP}：从工件身上把协议头拆下来丢进回收箱；</li>
 *   <li>{@link Mode#PROCESS}：工件本身就是原料，抓进组装机加工完再放回传送带；</li>
 *   <li>{@link Mode#MIX}：普通节点也要协议头原料——先取料送进机器，再把工件抓进机器加工。</li>
 * </ul>
 */
public final class ArmCycle {

    /** 工位类型 */
    public enum Kind {
        /** 协议头工位（有专属供给带 / 回收箱） */
        HEADER,
        /** 通用加工工位（每个节点都有，机械臂抓工件进机加工） */
        PROCESS
    }

    /** 机械臂的取料方式 */
    public enum Mode {
        /** 取料钉头 */
        SEAL,
        /** 拆包 */
        STRIP,
        /** 加工工件本体 */
        PROCESS,
        /** 又取料又加工 */
        MIX
    }

    /** 通用工位（工件本身就是原料）一个完整周期（毫秒）：每个节点都要过一遍，节奏要快 */
    public static final long CYCLE_MS_PROCESS = 300;
    /** 又取料又加工的工位一个完整周期（毫秒） */
    public static final long CYCLE_MS_MIX = 560;
    /** 协议头工位（封装 / 拆包）一个完整周期（毫秒） */
    public static final long CYCLE_MS_ARM = 720;

    /**
     * 这个工位的机械臂怎么取料。
     * <p>协议头工位：封装工位从自己的供给带取原料块，拆包工位从工件上拆；
     * 普通节点默认消耗工件本体，用户把需求改成协议头原料后，
     * 它就先去供给带取料送进机器，再把工件抓进机器加工。</p>
     *
     * @param kind   工位类型
     * @param strip  是不是拆包工位
     * @param demand 工位声明的原料需求
     */
    public static Mode modeOf(Kind kind, boolean strip, String demand) {
        if (kind == Kind.HEADER) {
            return strip ? Mode.STRIP : Mode.SEAL;
        }
        return Material.isHeader(demand) ? Mode.MIX : Mode.PROCESS;
    }

    /** 一个动作周期的时长（毫秒） */
    public static long cycleMs(Mode mode) {
        switch (mode) {
            case PROCESS:
                return CYCLE_MS_PROCESS;
            case MIX:
                return CYCLE_MS_MIX;
            default:
                return CYCLE_MS_ARM;
        }
    }

    /**
     * 「把料抓走」这个关键点在周期进度上的位置。
     * <p>没有这个动作的模式返回 -1。</p>
     */
    public static double grabAt(Mode mode) {
        switch (mode) {
            case STRIP:
                return 0.14;
            case MIX:
                return 0.27;
            default:
                return -1;
        }
    }

    /**
     * 「把工件放行」这个关键点在周期进度上的位置。
     * <p>放行之后工件才能继续往前走。</p>
     */
    public static double releaseAt(Mode mode) {
        switch (mode) {
            case PROCESS:
                return 0.74;
            case MIX:
                return 0.75;
            default:
                return 0.80;
        }
    }

    /**
     * 机械臂当前的周期进度。
     * <p>
     * <b>这个值不封顶</b>：一轮动作做完之后进度会大于 1，调用方靠
     * {@code u >= 1} 判断「这一轮干完了，机械臂可以接下一件」。
     * 要画姿态的话记得自己把超出的部分归零。
     * </p>
     *
     * @param cycleStart 本轮动作的开始时间戳（<= 0 表示空闲）
     * @param now        当前时间戳
     * @param mode       取料方式
     * @return 0 表示空闲；否则是周期进度（可能大于 1）
     */
    public static double progress(long cycleStart, long now, Mode mode) {
        if (cycleStart <= 0) {
            return 0;
        }
        return (now - cycleStart) / (double) cycleMs(mode);
    }

    /** 进度是否已经越过了某个关键点 */
    public static boolean passed(double u, double keyFrame) {
        return keyFrame >= 0 && u >= keyFrame;
    }

    private ArmCycle() {
    }
}
