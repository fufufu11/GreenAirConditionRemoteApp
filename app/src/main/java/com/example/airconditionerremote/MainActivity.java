package com.example.airconditionerremote;

import android.content.Context;
import android.hardware.ConsumerIrManager;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity implements View.OnClickListener {

    private TextView tvStatus;
    private LinearLayout layoutControls;
    private ConsumerIrManager irManager;

    private boolean isSupportIr;
    private SettingBean settingBean;
    private GreeCommandPacker commandPacker;

    // 用于循环切换风速
    private final int[] fanSpeedCycle = {
            GreeCommandPacker.FAN_AUTO,
            GreeCommandPacker.FAN_1,
            GreeCommandPacker.FAN_2,
            GreeCommandPacker.FAN_3
    };
    private int currentFanIndex = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        tvStatus = findViewById(R.id.tv_status);
        layoutControls = findViewById(R.id.layout_controls);
        setupButtons();

        irManager = (ConsumerIrManager) getSystemService(Context.CONSUMER_IR_SERVICE);
        isSupportIr = irManager != null && irManager.hasIrEmitter();

        if (isSupportIr) {
            // 初始化状态: 关机, 25 度, 制冷模式, 自动风速
            settingBean = new SettingBean(0, 25, GreeCommandPacker.MODE_COOL, GreeCommandPacker.FAN_AUTO);
            commandPacker = new GreeCommandPacker(irManager);
            Toast.makeText(this, "红外设备就绪 (Python协议版)", Toast.LENGTH_SHORT).show();
        } else {
            layoutControls.setVisibility(View.GONE);
            tvStatus.setText("状态：当前设备不支持红外功能");
            Toast.makeText(this, "未找到红外发射器", Toast.LENGTH_LONG).show();
        }
        updateStatusUI();
    }

    private void setupButtons() {
        findViewById(R.id.btn_power).setOnClickListener(this);
        findViewById(R.id.btn_temp_up).setOnClickListener(this);
        findViewById(R.id.btn_temp_down).setOnClickListener(this);
        findViewById(R.id.btn_mode_auto).setOnClickListener(this);
        findViewById(R.id.btn_mode_cool).setOnClickListener(this);
        findViewById(R.id.btn_mode_heat).setOnClickListener(this);
        findViewById(R.id.btn_mode_dry).setOnClickListener(this);
        findViewById(R.id.btn_mode_fan).setOnClickListener(this);
        findViewById(R.id.btn_fan_up).setOnClickListener(this);
        findViewById(R.id.btn_fan_down).setOnClickListener(this);
    }

    @Override
    public void onClick(View v) {
        if (!isSupportIr) {
            Toast.makeText(this, "设备不支持红外功能", Toast.LENGTH_SHORT).show();
            return;
        }

        boolean shouldSendCommand = true;

        if (settingBean.isPowerOff() && v.getId() != R.id.btn_power) {
            Toast.makeText(this, "请先按电源开机", Toast.LENGTH_SHORT).show();
            return;
        }

        int id = v.getId();
        if (id == R.id.btn_power) {
            settingBean.setmPower(settingBean.isPowerOff() ? 1 : 0);
        } else if (id == R.id.btn_temp_up) {
            if (settingBean.getmTmp() < 31) settingBean.setmTmp(settingBean.getmTmp() + 1); // 温度上限31
        } else if (id == R.id.btn_temp_down) {
            if (settingBean.getmTmp() > 16) settingBean.setmTmp(settingBean.getmTmp() - 1);
        } else if (id == R.id.btn_mode_auto) {
            settingBean.setmMode(GreeCommandPacker.MODE_AUTO);
        } else if (id == R.id.btn_mode_cool) {
            settingBean.setmMode(GreeCommandPacker.MODE_COOL);
        } else if (id == R.id.btn_mode_heat) {
            settingBean.setmMode(GreeCommandPacker.MODE_HEAT);
        } else if (id == R.id.btn_mode_dry) {
            settingBean.setmMode(GreeCommandPacker.MODE_DRY);
        } else if (id == R.id.btn_mode_fan) {
            settingBean.setmMode(GreeCommandPacker.MODE_FAN);
        } else if (id == R.id.btn_fan_up) {
            currentFanIndex = (currentFanIndex + 1) % fanSpeedCycle.length;
            settingBean.setmFanSpeed(fanSpeedCycle[currentFanIndex]);
        } else if (id == R.id.btn_fan_down) {
            currentFanIndex = (currentFanIndex - 1 + fanSpeedCycle.length) % fanSpeedCycle.length;
            settingBean.setmFanSpeed(fanSpeedCycle[currentFanIndex]);
        } else {
            shouldSendCommand = false;
        }

        if (shouldSendCommand) {
            commandPacker.sendCommand(settingBean);
            updateStatusUI();
        }
    }

    private void updateStatusUI() {
        if (settingBean == null) return;

        if (settingBean.isPowerOff()) {
            tvStatus.setText("状态：已关机");
        } else {
            String status = String.format("状态：%s | %d°C | 风速: %s",
                    settingBean.getModeInfo(),
                    settingBean.getmTmp(),
                    settingBean.getFanSpeedInfo()
            );
            tvStatus.setText(status);
        }
    }
}
