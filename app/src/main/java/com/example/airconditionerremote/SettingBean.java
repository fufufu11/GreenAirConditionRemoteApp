package com.example.airconditionerremote;

public class SettingBean {
    private int mPower;     // 0 = Off, 1 = On
    private int mTmp;       // Temperature (16-30)
    private int mMode;      // Mode (使用 GreeCommandPacker 中的常量)
    private int mFanSpeed;  // Fan speed (使用 GreeCommandPacker 中的常量)

    public SettingBean(int mPower, int mTmp, int mMode, int mFanSpeed) {
        this.mPower = mPower;
        this.mTmp = mTmp;
        this.mMode = mMode;
        this.mFanSpeed = mFanSpeed;
    }

    // --- Getters and Setters ---
    public int getmPower() { return mPower; }
    public void setmPower(int mPower) { this.mPower = mPower; }
    public int getmTmp() { return mTmp; }
    public void setmTmp(int mTmp) { this.mTmp = mTmp; }
    public int getmMode() { return mMode; }
    public void setmMode(int mMode) { this.mMode = mMode; }
    public int getmFanSpeed() { return mFanSpeed; }
    public void setmFanSpeed(int mFanSpeed) { this.mFanSpeed = mFanSpeed; }

    public boolean isPowerOff() {
        return this.mPower == 0;
    }

    public String getModeInfo() {
        switch (mMode) {
            case GreeCommandPacker.MODE_AUTO: return "自动";
            case GreeCommandPacker.MODE_COOL: return "制冷";
            case GreeCommandPacker.MODE_DRY:  return "抽湿";
            case GreeCommandPacker.MODE_FAN:  return "送风";
            case GreeCommandPacker.MODE_HEAT: return "制热";
            default: return "未知模式";
        }
    }

    public String getFanSpeedInfo() {
        switch (mFanSpeed) {
            case GreeCommandPacker.FAN_AUTO: return "自动";
            case GreeCommandPacker.FAN_1: return "1档";
            case GreeCommandPacker.FAN_2: return "2档";
            case GreeCommandPacker.FAN_3: return "3档";
            default: return "未知风速";
        }
    }
}
