// GreeCommandPacker.java
package com.example.airconditionerremote;

import android.hardware.ConsumerIrManager;
import android.util.Log;

public class GreeCommandPacker {

    private final ConsumerIrManager irManager;

    // --- 红外脉冲时序定义 ---
    private static final int START_DOWN = 9000;
    private static final int START_UP = 4500;
    private static final int ZERO_DOWN = 600;
    private static final int ZERO_UP = 600;
    private static final int ONE_DOWN = 600;
    private static final int ONE_UP = 1600;
    private static final int CONNECT_DOWN = 600;
    private static final int CONNECT_UP = 20000;

    // 格力 YB0F2 遥控器的基础码元模板 (共 67 对脉冲 = 134 个整数)
    private static final int[] BASE_COMMAND_TEMPLATE = {
            START_DOWN, START_UP,
            // --- 前 35 位数据码 ---
            ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, // 1-3
            ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, // 4-6
            ONE_DOWN, ONE_UP, ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP,  // 7-9
            ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, // 10-12
            ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, // 13-15
            ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, // 16-18
            ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, // 19-21
            ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, // 22-24
            ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, // 25-27
            ZERO_DOWN, ZERO_UP, ONE_DOWN, ONE_UP, ZERO_DOWN, ZERO_UP,   // 28-30
            ONE_DOWN, ONE_UP, ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP,  // 31-33
            ONE_DOWN, ONE_UP, ZERO_DOWN, ZERO_UP,                      // 34-35
            // --- 连接码 ---
            CONNECT_DOWN, CONNECT_UP,
            // --- 后 32 位数据码 ---
            ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, // 36-38
            ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, // 39-41
            ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, ONE_DOWN, ONE_UP,   // 42-44
            ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, // 45-47
            ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, // 48-50
            ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, // 51-53
            ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, // 54-56
            ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, // 57-59
            ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, // 60-62
            ZERO_DOWN, ZERO_UP,                                        // 63
            // 64-67 (四位检验码)
            ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP, ZERO_DOWN, ZERO_UP
    };

    public GreeCommandPacker(ConsumerIrManager irManager) {
        this.irManager = irManager;
    }

    /**
     * 发送最终的红外指令
     * @param settings 包含所有空调状态的设置对象
     */
    public void sendCommand(SettingBean settings) {
        // 创建一个模板的副本进行修改，避免污染原始模板
        int[] command = BASE_COMMAND_TEMPLATE.clone();

        // 1. 设置开关状态 (第5位)
        setBit(command, 5, settings.getmPower());

        // 2. 设置模式 (前3位)
        int mode = settings.getmMode();
        // 模式编码: 自动=000, 制冷=001, 抽湿=010, 送风=011, 制热=100
        setBit(command, 1, (mode & 0b001));
        setBit(command, 2, (mode & 0b010) >> 1);
        setBit(command, 3, (mode & 0b100) >> 2);

        // 3. 设置风量 (第6, 7位)
        int windCount = settings.getmWindCount();
        setBit(command, 6, (windCount & 0b01));
        setBit(command, 7, (windCount & 0b10) >> 1);

        // 4. 设置温度 (第10-13位, 值为: 温度-16)
        int tempCode = settings.getmTmp() - 16;
        setBit(command, 10, (tempCode & 0b0001));
        setBit(command, 11, (tempCode & 0b0010) >> 1);
        setBit(command, 12, (tempCode & 0b0100) >> 2);
        setBit(command, 13, (tempCode & 0b1000) >> 3);

        // 5. 计算并设置校验码 (第64-67位)
        // 校验码 = [(模式–1) + (温度–16) + 5 + 左右扫风 + 节能] 取二进制后四位，再逆序
        // (为简化，我们暂时将左右扫风和节能设为0)
        int checkValue = (mode - 1) + (settings.getmTmp() - 16) + 5 + 0 + 0;
        String checksumBinary = Integer.toBinaryString(checkValue);

        // 补齐4位
        while(checksumBinary.length() < 4) {
            checksumBinary = "0" + checksumBinary;
        }
        // 取末4位
        checksumBinary = checksumBinary.substring(checksumBinary.length() - 4);

        // 逆序并设置
        setBit(command, 64, checksumBinary.charAt(3) - '0');
        setBit(command, 65, checksumBinary.charAt(2) - '0');
        setBit(command, 66, checksumBinary.charAt(1) - '0');
        setBit(command, 67, checksumBinary.charAt(0) - '0');

        // 发送指令
        transmit(38000, command);
    }

    /**
     * 辅助方法，用于设置指令模板中特定“位”的值
     * @param command 指令数组
     * @param bitPosition 逻辑位的序号 (从1开始)
     * @param value 0 或 1
     */
    private void setBit(int[] command, int bitPosition, int value) {
        // 脉冲对的起始索引 = (起始码占1对) + (数据码位置-1) * 1对
        // 再 *2 是因为每对脉冲占数组2个位置
        int index = (1 + (bitPosition - 1)) * 2;
        if (value == 1) {
            command[index] = ONE_DOWN;
            command[index + 1] = ONE_UP;
        } else {
            command[index] = ZERO_DOWN;
            command[index + 1] = ZERO_UP;
        }
    }

    /**
     * 调用系统服务发送红外信号
     * @param frequency 频率
     * @param pattern   脉冲数组
     */
    private void transmit(int frequency, int[] pattern) {
        if (irManager == null) {
            Log.e("GreeCommandPacker", "ConsumerIrManager is not available.");
            return;
        }
        try {
            irManager.transmit(frequency, pattern);
        } catch (Exception e) {
            Log.e("GreeCommandPacker", "Error transmitting IR command", e);
        }
    }
}
