// SettingBean.java
package com.example.airconditionerremote;

public class SettingBean {

    // 0 = 关机, 1 = 开机
    private int mPower;
    // 温度 (16-30)
    private int mTmp;
    // 模式 (0:自动, 1:制冷, 2:抽湿, 3:送风, 4:制热)
    private int mMode;
    // 节能 (0:正常, 1:节能)
    private int mEnergy;
    // 风向 (0:自动, 1:上下, 2:左右)
    private int mWindDir;
    // 风量 (0:自动, 1:低, 2:中, 3:高)
    private int mWindCount;

    public SettingBean(int mPower, int mTmp, int mMode, int mEnergy, int mWindDir, int mWindCount) {
        this.mPower = mPower;
        this.mTmp = mTmp;
        this.mMode = mMode;
        this.mEnergy = mEnergy;
        this.mWindDir = mWindDir;
        this.mWindCount = mWindCount;
    }

    // --- Getters and Setters ---
    public int getmPower() { return mPower; }
    public void setmPower(int mPower) { this.mPower = mPower; }
    public int getmTmp() { return mTmp; }
    public void setmTmp(int mTmp) { this.mTmp = mTmp; }
    public int getmMode() { return mMode; }
    public void setmMode(int mMode) { this.mMode = mMode; }
    public int getmEnergy() { return mEnergy; }
    public void setmEnergy(int mEnergy) { this.mEnergy = mEnergy; }
    public int getmWindDir() { return mWindDir; }
    public void setmWindDir(int mWindDir) { this.mWindDir = mWindDir; }
    public int getmWindCount() { return mWindCount; }
    public void setmWindCount(int mWindCount) { this.mWindCount = mWindCount; }

    /** 检查是否为关机状态 */
    public boolean isPowerOff() {
        return this.mPower == 0;
    }

    /** 获取当前模式的文本描述 */
    public String getModeInfo() {
        switch (mMode) {
            case 0: return "自动";
            case 1: return "制冷";
            case 2: return "抽湿";
            case 3: return "送风";
            case 4: return "制热";
            default: return "未知";
        }
    }
}