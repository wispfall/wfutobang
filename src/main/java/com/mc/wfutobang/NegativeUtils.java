package com.mc.wfutobang;

/**
 * "负世界"的集中工具类：名称倒转 + 颜色取反。
 * <p>
 * 名称规则：中英文一律按字符倒序（草方块 → 块方草，Stone → enotS）。
 * 颜色规则：RGB 每个通道取补色（255 - value），得到"负片"效果。
 */
public final class NegativeUtils {

    private NegativeUtils() {
    }

    /** 倒转名称：按 Unicode 码点倒序，正确处理中文与代理对。 */
    public static String reverse(String text) {
        if (text == null || text.length() < 2) {
            return text == null ? "" : text;
        }
        int[] cps = text.codePoints().toArray();
        StringBuilder sb = new StringBuilder(cps.length);
        for (int i = cps.length - 1; i >= 0; i--) {
            sb.appendCodePoint(cps[i]);
        }
        return sb.toString();
    }

    /** 判断给定字符串是否处于"已倒转"状态（用于避免二次倒转）。 */
    public static boolean isReversed(String original, String reversed) {
        return original != null && reversed != null && reversed.equals(reverse(original));
    }

    /** 颜色取反：0xRRGGBB → (255-R)(255-G)(255-B)。 */
    public static int invertColor(int rgb) {
        int r = 255 - ((rgb >> 16) & 0xFF);
        int g = 255 - ((rgb >> 8) & 0xFF);
        int b = 255 - (rgb & 0xFF);
        return (r << 16) | (g << 8) | b;
    }

    /** 带 Alpha 的颜色取反，Alpha 保持不变。 */
    public static int invertArgb(int argb) {
        int a = argb & 0xFF000000;
        return a | invertColor(argb & 0xFFFFFF);
    }

    /** 取反单个通道，供贴图逐像素处理时使用。 */
    public static int invertChannel(int value) {
        return 255 - (value & 0xFF);
    }
}
