// MainActivity.java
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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // 初始化UI组件
        tvStatus = findViewById(R.id.tv_status);
        layoutControls = findViewById(R.id.layout_controls);
        setupButtons();

        // 初始化红外服务
        irManager = (ConsumerIrManager) getSystemService(Context.CONSUMER_IR_SERVICE);
        isSupportIr = irManager != null && irManager.hasIrEmitter();

        if (isSupportIr) {
            // 初始化状态和命令生成器
            // 初始状态: 关机, 25度, 制冷模式, 其他为自动/默认
            settingBean = new SettingBean(0, 25, 1, 0, 0, 0);
            commandPacker = new GreeCommandPacker(irManager);
            Toast.makeText(this, "红外设备就绪", Toast.LENGTH_SHORT).show();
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
        findViewById(R.id.btn_mode_cool).setOnClickListener(this);
        findViewById(R.id.btn_mode_heat).setOnClickListener(this);
        findViewById(R.id.btn_mode_dry).setOnClickListener(this);
    }

    @Override
    public void onClick(View v) {
        if (!isSupportIr) {
            Toast.makeText(this, "设备不支持红外功能", Toast.LENGTH_SHORT).show();
            return;
        }

        // 如果空调是关机状态，除了电源键，其他键都无效
        if (settingBean.isPowerOff() && v.getId() != R.id.btn_power) {
            Toast.makeText(this, "请先按电源开机", Toast.LENGTH_SHORT).show();
            return;
        }

        int id = v.getId();
        if (id == R.id.btn_power) {
            // 切换电源状态
            settingBean.setmPower(settingBean.isPowerOff() ? 1 : 0);
        } else if (id == R.id.btn_temp_up) {
            int temp = settingBean.getmTmp();
            if (temp < 30) {
                settingBean.setmTmp(temp + 1);
            }
        } else if (id == R.id.btn_temp_down) {
            int temp = settingBean.getmTmp();
            if (temp > 16) {
                settingBean.setmTmp(temp - 1);
            }
        } else if (id == R.id.btn_mode_cool) {
            settingBean.setmMode(1); // 制冷
        } else if (id == R.id.btn_mode_heat) {
            settingBean.setmMode(4); // 制热
        } else if (id == R.id.btn_mode_dry) {
            settingBean.setmMode(2); // 抽湿
        }

        // 发送指令并更新UI
        commandPacker.sendCommand(settingBean);
        updateStatusUI();
    }

    /** 更新界面上的状态显示 */
    private void updateStatusUI() {
        if (settingBean.isPowerOff()) {
            tvStatus.setText("状态：已关机");
        } else {
            String status = String.format("状态：已开机 | %s | %d°C",
                    settingBean.getModeInfo(),
                    settingBean.getmTmp()
            );
            tvStatus.setText(status);
        }
    }
}