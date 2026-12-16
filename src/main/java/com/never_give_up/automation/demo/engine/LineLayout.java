package com.never_give_up.automation.demo.engine;

/**
 * 产线车间的固定布局尺寸。
 * <p>
 * 组装机、供给带、生成机的位置都由这些常量推出来。产线模型
 * （{@link ProductionLine} / {@link SupplyBelt}）和画布（{@code demo.ui.GameCanvas}）
 * 共用同一份尺寸，免得模型算出来的位置和画出来的位置对不上。
 * </p>
 */
public final class LineLayout {

    /** 主干传送带半宽 */
    public static final int BELT_HALF_WIDTH = 18;

    /** 组装机宽 */
    public static final int MACHINE_W = 76;
    /** 组装机高 */
    public static final int MACHINE_H = 56;
    /** 组装机相对主干传送带的纵向偏移：机器摆在传送带外侧（上方） */
    public static final int MACHINE_OFFSET = -76;
    /** 组装机进料口相对主干中心的纵向距离（机器在传送带上方，进料口也在上方） */
    public static final int MACHINE_MOUTH_DY = MACHINE_OFFSET + MACHINE_H / 2 - 8;

    /** 供给传送带宽度 */
    public static final int SUPPLY_BELT_W = 40;
    /** 供给传送带长度 */
    public static final int SUPPLY_BELT_LEN = 104;
    /** 取件点距供给带下沿的距离 */
    public static final int SUPPLY_PICK_OFFSET = 16;

    /** 生成机 / 收纳箱尺寸 */
    public static final int GEN_SIZE = 76;
    /** 生成机中心相对供给带上沿的偏移 */
    public static final int GEN_OFFSET = GEN_SIZE / 2 + 2;

    /** 机械臂底座相对工位的横向偏移 */
    public static final int ARM_BASE_DX = 66;
    /** 机械臂底座相对组装机的纵向偏移 */
    public static final int ARM_BASE_DY = -24;
    /** 机械臂待机位相对工位的横向偏移 */
    public static final int ARM_HOME_DX = 30;
    /** 机械臂待机位相对组装机的纵向偏移 */
    public static final int ARM_HOME_DY = -78;

    /** 工件净荷宽度 */
    public static final int PAYLOAD_W = 40;
    /** 工件上一个协议头块的宽度 */
    public static final int HEAD_W = 14;
    /** 工件净荷高度 */
    public static final int PAYLOAD_H = 28;

    /** 机械臂两节长度 */
    public static final double ARM_L1 = 78;
    public static final double ARM_L2 = 78;

    private LineLayout() {
    }
}
