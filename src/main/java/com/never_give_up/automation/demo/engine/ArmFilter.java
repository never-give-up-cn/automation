package com.never_give_up.automation.demo.engine;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 机械臂筛选器。
 * <p>
 * 决定一台机械臂<b>愿不愿意取某种物料</b>：
 * 白名单非空时只取名单里的物料；黑名单里的物料一律不取；
 * 两个名单都没配就来什么取什么。被挡掉的物料就留在供给带上排队。
 * </p>
 * <p>这个类不依赖任何界面代码，可以在单元测试里直接验证筛选规则。</p>
 */
public class ArmFilter {

    /** 白名单（留空 = 全部放行） */
    private final Set<String> whitelist = new LinkedHashSet<>();
    /** 黑名单 */
    private final Set<String> blacklist = new LinkedHashSet<>();

    /**
     * 这个机械臂愿不愿意取这种物料。
     *
     * @param material 物料种类；null 一律不取
     * @return true 表示愿意取
     */
    public boolean accepts(String material) {
        if (material == null) {
            return false;
        }
        if (!whitelist.isEmpty() && !whitelist.contains(material)) {
            return false;
        }
        return !blacklist.contains(material);
    }

    /**
     * 设置筛选器。
     *
     * @param white 白名单（只有名单里的物料才取，空 / null = 全部放行）
     * @param black 黑名单（名单里的物料一律不取）
     */
    public void set(Collection<String> white, Collection<String> black) {
        whitelist.clear();
        blacklist.clear();
        if (white != null) {
            whitelist.addAll(white);
        }
        if (black != null) {
            blacklist.addAll(black);
        }
    }

    /** 清掉筛选器，恢复成「来什么取什么」 */
    public void reset() {
        whitelist.clear();
        blacklist.clear();
    }

    /** 是否配过筛选器（画布上要挂个「筛」牌） */
    public boolean isActive() {
        return !whitelist.isEmpty() || !blacklist.isEmpty();
    }

    public Set<String> getWhitelist() {
        return Collections.unmodifiableSet(whitelist);
    }

    public Set<String> getBlacklist() {
        return Collections.unmodifiableSet(blacklist);
    }
}
