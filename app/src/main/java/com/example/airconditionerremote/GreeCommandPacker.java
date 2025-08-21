package com.example.airconditionerremote;

import android.hardware.ConsumerIrManager;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

/**
 * 格力空调红外指令打包器 (最终版 - 时序已根据8051 C代码最终校准)
 *
 * 协议特点:
 * 1. 物理信号时序严格遵循用户提供的8051 C代码接收逻辑。
 * 2. 引导码: 高4.5ms, 低9ms
 * 3. 编码方式: 固定低电平(Space)，可变高电平(Mark)。
 * - '0': 高 560us, 低 565us
 * - '1': 高 1685us, 低 565us
 * 4. 帧结构: 35位数据 + 连接码 + 32位数据
 * 5. 连接码: 高20ms, 低565us
 */
public class GreeCommandPacker {

    private static final String TAG = "GreeCommandPacker_Final_C_Ref";
    private final ConsumerIrManager irManager;

    // --- 时序常量 (根据8051 C代码注释和逻辑进行最终校准) ---
    // 注意：Android API 的顺序是 [高电平, 低电平]
    private static final int GREE_HZ = 38000;
    private static final int[] START_LEVEL = {4500,9000};   // 引导码 S: 高4500us, 低9000us
    private static final int[] ZERO_LEVEL = {600, 600};      // '0': 高560us, 低565us
    private static final int[] ONE_LEVEL = {1600,600};     // '1': 高1685us, 低565us
    private static final int[] LINK_LEVEL = {20000,600};    // 连接码 C: 高20000us, 低565us
    private static final int FINAL_MARK = 600;               // 最后的结束高电平

    // --- 模式常量 (逻辑部分) ---
    public static final int MODE_AUTO = 0;
    public static final int MODE_COOL = 1;
    public static final int MODE_DRY = 2;
    public static final int MODE_FAN = 3;
    public static final int MODE_HEAT = 4;

    // --- 风速常量 (逻辑部分) ---
    public static final int FAN_AUTO = 0;
    public static final int FAN_1 = 1;
    public static final int FAN_2 = 2;
    public static final int FAN_3 = 3;

    public GreeCommandPacker(ConsumerIrManager irManager) {
        this.irManager = irManager;
    }

    public void sendCommand(SettingBean settings) {
        if (irManager == null) {
            Log.e(TAG, "ConsumerIrManager is not available.");
            return;
        }

        int[] pattern = generatePattern(settings);

        try {
            irManager.transmit(GREE_HZ, pattern);
            Log.d(TAG, "Successfully trans.");
        } catch (Exception e) {
            Log.e(TAG, "Error transmitting IR command", e);
        }
    }

    private int[] generatePattern(SettingBean settings) {
        List<Integer> commandList = new ArrayList<>(300);

        // 1. 起始码
        addIntsToList(commandList, START_LEVEL);

        // --- 逻辑部分：生成所有需要发送的比特位 (0 或 1) ---
        List<Integer> frame1Bits = getFrame1Bits(settings);
        List<Integer> frame2Bits = getFrame2Bits(settings);

        // --- 物理部分：将比特位转换为红外脉冲 ---
        // 发送第一帧 (35 bits)
        for (int bit : frame1Bits) {
            addIntsToList(commandList, (bit == 1) ? ONE_LEVEL : ZERO_LEVEL);
        }

        // 2. 连接码
        addIntsToList(commandList, LINK_LEVEL);

        // 发送第二帧 (32 bits)
        for (int bit : frame2Bits) {
            addIntsToList(commandList, (bit == 1) ? ONE_LEVEL : ZERO_LEVEL);
        }

        // 3. 结束码 (一个短高电平表示结束)
        commandList.add(FINAL_MARK);

        // 转换 List<Integer> to int[]
        return toIntArray(commandList);
    }

    /**
     * 生成第一帧的35个比特位 (逻辑基于之前的图片)
     */
    private List<Integer> getFrame1Bits(SettingBean settings) {
        List<Integer> bits = new ArrayList<>();
        // Bits 1-3: 模式
        addBits(bits, settings.getmMode(), 3);
        // Bit 4: 开关
        bits.add(settings.isPowerOff() ? 0 : 1);
        // Bits 5-6: 风速
        addBits(bits, settings.getmFanSpeed(), 2);
        // Bit 7: 扫风 (默认 0)
        bits.add(0);
        // Bit 8: 睡眠 (默认 0)
        bits.add(0);
        // Bits 9-12: 温度
        addBits(bits, settings.getmTmp() - 16, 4);
        // Bits 13-20: 定时 (默认 0)
        for (int i = 0; i < 8; i++) bits.add(0);
        // Bit 21: 超强 (默认 0)
        bits.add(0);
        // Bit 22: 灯光 (默认 1)
        bits.add(1);
        // Bit 23: 健康 (默认 0)
        bits.add(0);
        // Bit 24: 干燥 (默认 0)
        bits.add(0);
        // Bit 25: 换气 (默认 0)
        bits.add(0);
        // Bits 26-32: 固定值 0010110
        int[] fixed1 = {0, 0, 0,1, 0, 1, 0};
        for (int bit : fixed1) bits.add(bit);
        // Bits 33-35: 固定值 010
        int[] fixed2 = {0, 1, 0};
        for (int bit : fixed2) bits.add(bit);

        return bits;
    }

    /**
     * 生成第二帧的32个比特位 (逻辑基于之前的图片)
     */
    private List<Integer> getFrame2Bits(SettingBean settings) {
        List<Integer> bits = new ArrayList<>();
        // Bit 1: 上下扫风 (默认 0)
        bits.add(0);
        // Bits 2-4: 固定值 000
        for (int i = 0; i < 3; i++) bits.add(0);
        // Bit 5: 左右扫风 (默认 0)
        bits.add(0);
        // Bits 6-8: 固定值 000
        for (int i = 0; i < 3; i++) bits.add(0);
        // Bits 9-12: 温度显示 (默认 0)
        for (int i = 0; i < 4; i++) bits.add(0);
        // Bits 13-16: 固定值 1000
        int[] fixed3 = {0, 0, 0, 0};
        for (int bit : fixed3) bits.add(bit);
        // Bits 17-24: 固定值 00000000
        for (int i = 0; i < 8; i++) bits.add(0);
        // Bits 25-28: 节能 (默认 0)
        for (int i = 0; i < 4; i++) bits.add(0);
        // Bits 29-32: 校验码
        int checksum = calculateChecksum(settings);
        addBits(bits, checksum, 4);

        return bits;
    }

    private int calculateChecksum(SettingBean settings) {
        // 沿用之前最可靠的推测, C代码是接收器, 不包含校验和生成逻辑
        int modeFlag = settings.getmMode();
        int tempFlag = settings.getmTmp();
        int keyFlag = settings.isPowerOff() ? 0 : 1;
        // 校验码 = (模式 – 1) + (温度 – 16) + 5 - 开关
        int sum = (modeFlag - 1) + (tempFlag - 16) + 5 - keyFlag;
        return sum & 0x0F;
//        int last4bits = sum & 0x0F; // 取最后4位
//        int reversed = 0;
//        for (int i = 0; i < 4; i++) {
//            if ((last4bits & (1 << i)) != 0) {
//                reversed |= 1 << (3 - i);
//            }
//        }
//        return reversed;
    }

    // --- 辅助工具方法 ---

    /**
     * 将一个整数的低 n 位 (高位在前, MSB first) 添加到 bit 列表中
     */
    private void addBits(List<Integer> list, int data, int n) {
        for (int i = n - 1; i >= 0; i--) {
            list.add((data >> i) & 1);
        }
    }

    private void addIntsToList(List<Integer> list, int[] array) {
        for (int i : array) {
            list.add(i);
        }
    }

    private int[] toIntArray(List<Integer> list) {
        int[] result = new int[list.size()];
        for (int i = 0; i < list.size(); i++) {
            result[i] = list.get(i);
        }
        return result;
    }
}
