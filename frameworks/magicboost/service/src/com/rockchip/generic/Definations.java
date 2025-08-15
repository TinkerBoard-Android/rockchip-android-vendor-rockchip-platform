package com.rockchip.generic;

public class Definations {
    public static final int AFFINITY_NOT_SET = -100;
    public static final int AFFINITY_ALL = 0;
    public static final int AFFINITY_LITTLE = -1;
    public static final int AFFINITY_BIG = -2;
    public static final int AFFINITY_SUPER_BIG = -3;

    public static final int CPU_0 = 1 << 0;
    public static final int CPU_1 = 1 << 1;
    public static final int CPU_2 = 1 << 2;
    public static final int CPU_3 = 1 << 3;
    public static final int CPU_4 = 1 << 4;
    public static final int CPU_5 = 1 << 5;
    public static final int CPU_6 = 1 << 6;
    public static final int CPU_7 = 1 << 7;

    public static int getCpuMaskInt(String cpuMask) {
        if (cpuMask == null) return AFFINITY_NOT_SET;
        if (cpuMask.equals("super_big")) return AFFINITY_SUPER_BIG;
        if (cpuMask.equals("big")) return AFFINITY_BIG;
        if (cpuMask.equals("little")) return AFFINITY_LITTLE;
        if (cpuMask.equals("all")) return AFFINITY_ALL;
        try {
            // 支持十进制、十六进制(0x前缀)和二进制(0b前缀)格式
            if (cpuMask.startsWith("0x") || cpuMask.startsWith("0X")) {
                return Integer.parseInt(cpuMask.substring(2), 16);
            } else if (cpuMask.startsWith("0b") || cpuMask.startsWith("0B")) {
                return Integer.parseInt(cpuMask.substring(2), 2);
            } else {
                return Integer.parseInt(cpuMask);
            }
        } catch (NumberFormatException e) {
            return AFFINITY_NOT_SET;
        }
    }
}
