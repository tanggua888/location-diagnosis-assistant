package com.example.locationdiagnostics;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int REQ_LOCATION = 100;
    private TextView status;
    private EditText addressInput;
    private LocationManager locationManager;
    private LocationListener listener;
    private SharedPreferences prefs;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        prefs = getSharedPreferences("test_log", MODE_PRIVATE);
        buildUi();
        refreshStatus();
    }

    private void buildUi() {
        int pad = dp(18);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(pad, pad, pad, pad);
        page.setBackgroundColor(0xFFF6F7F9);

        TextView title = new TextView(this);
        title.setText("定位诊断助手");
        title.setTextSize(24);
        title.setTextColor(0xFF172033);
        title.setGravity(Gravity.CENTER_VERTICAL);
        page.addView(title);

        TextView intro = new TextView(this);
        intro.setText("检查本机定位权限、GPS 状态、定位精度及系统是否标记模拟位置。仅用于设备诊断与合规测试。");
        intro.setTextSize(14);
        intro.setTextColor(0xFF596579);
        intro.setPadding(0, dp(8), 0, dp(14));
        page.addView(intro);

        addressInput = new EditText(this);
        addressInput.setSingleLine(true);
        addressInput.setHint("输入地点或地址进行查询");
        page.addView(addressInput, new LinearLayout.LayoutParams(-1, -2));

        Button search = button("查询地址经纬度");
        search.setOnClickListener(v -> searchAddress());
        page.addView(search);

        Button locate = button("读取当前设备定位");
        locate.setOnClickListener(v -> getCurrentLocation());
        page.addView(locate);

        Button refresh = button("刷新权限与定位状态");
        refresh.setOnClickListener(v -> refreshStatus());
        page.addView(refresh);

        Button record = button("记录本次定位测试");
        record.setOnClickListener(v -> recordTest());
        page.addView(record);

        Button export = button("导出测试记录");
        export.setOnClickListener(v -> exportTests());
        page.addView(export);

        Button launchWechat = button("打开微信（手动测试）");
        launchWechat.setOnClickListener(v -> launchApp("com.tencent.mm"));
        page.addView(launchWechat);

        Button launchUnionPay = button("打开云闪付（手动测试）");
        launchUnionPay.setOnClickListener(v -> launchApp("com.unionpay"));
        page.addView(launchUnionPay);

        status = new TextView(this);
        status.setTextSize(14);
        status.setTextColor(0xFF202938);
        status.setTextIsSelectable(true);
        status.setPadding(dp(12), dp(12), dp(12), dp(12));
        status.setBackgroundColor(0xFFFFFFFF);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, 0, 1);
        sp.topMargin = dp(12);
        page.addView(status, sp);

        TextView foot = new TextView(this);
        foot.setText("说明：本应用不会修改系统定位，也不会伪造第三方应用的位置或绕过平台校验。");
        foot.setTextSize(12);
        foot.setTextColor(0xFF707B8C);
        foot.setPadding(0, dp(12), 0, 0);
        page.addView(foot);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(page);
        setContentView(scroll);
    }

    private Button button(String label) {
        Button b = new Button(this);
        b.setText(label);
        return b;
    }

    private void refreshStatus() {
        StringBuilder s = new StringBuilder();
        boolean fine = checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        boolean coarse = checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        s.append("【权限状态】\n精确位置权限：").append(fine ? "已允许" : "未允许")
         .append("\n大致位置权限：").append(coarse ? "已允许" : "未允许").append("\n\n");
        boolean gps = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER);
        boolean network = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
        s.append("【系统定位】\nGPS：").append(gps ? "已开启" : "未开启")
         .append("\n网络定位：").append(network ? "已开启" : "未开启")
         .append("\n系统位置总开关：").append(isLocationEnabled() ? "开启" : "关闭").append("\n\n")
         .append("点击“读取当前设备定位”获取坐标、来源、精度和模拟位置标记。");
        status.setText(s.toString());
    }

    private boolean isLocationEnabled() {
        try { return Settings.Secure.getInt(getContentResolver(), Settings.Secure.LOCATION_MODE) != Settings.Secure.LOCATION_MODE_OFF; }
        catch (Exception e) { return false; }
    }

    private void getCurrentLocation() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOCATION);
            return;
        }
        String provider = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ?
                LocationManager.GPS_PROVIDER : LocationManager.NETWORK_PROVIDER;
        try {
            Location last = locationManager.getLastKnownLocation(provider);
            if (last != null) showLocation(last, provider + "（最近一次缓存）");
            else status.setText("暂时没有缓存定位，正在请求新定位……");
            if (listener != null) locationManager.removeUpdates(listener);
            listener = new LocationListener() {
                @Override public void onLocationChanged(Location loc) {
                    showLocation(loc, provider + "（实时更新）");
                    locationManager.removeUpdates(this);
                }
            };
            locationManager.requestSingleUpdate(provider, listener, Looper.getMainLooper());
        } catch (SecurityException e) {
            status.setText("定位权限不足，请在系统设置中允许定位权限。");
        } catch (Exception e) {
            status.setText("读取定位失败：" + e.getMessage());
        }
    }

    private void showLocation(Location loc, String source) {
        boolean mock = false;
        if (android.os.Build.VERSION.SDK_INT >= 31) mock = loc.isMock();
        else mock = loc.isFromMockProvider();
        String result = "【定位结果】\n纬度：" + loc.getLatitude() +
                "\n经度：" + loc.getLongitude() +
                "\n精度：" + loc.getAccuracy() + " 米" +
                "\n来源：" + source +
                "\n系统模拟位置标记：" + (mock ? "是" : "否") +
                "\n时间：" + new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new java.util.Date(loc.getTime())) +
                "\n\n提示：模拟位置标记仅反映 Android 系统提供的信息；第三方应用可能采用其他检测方式。";
        status.setText(result);
    }

    private void searchAddress() {
        String q = addressInput.getText().toString().trim();
        if (q.isEmpty()) { Toast.makeText(this, "请先输入地点或地址", Toast.LENGTH_SHORT).show(); return; }
        if (!Geocoder.isPresent()) { status.setText("当前设备没有可用的地理编码服务。"); return; }
        status.setText("正在查询地址……");
        new Thread(() -> {
            try {
                Geocoder geocoder = new Geocoder(this, Locale.getDefault());
                List<Address> list = geocoder.getFromLocationName(q, 5);
                runOnUiThread(() -> {
                    if (list == null || list.isEmpty()) { status.setText("未找到结果，请尝试更完整的地址或地名。"); return; }
                    StringBuilder out = new StringBuilder("【地址查询结果】\n");
                    for (int i = 0; i < list.size(); i++) {
                        Address a = list.get(i);
                        out.append(i + 1).append(". ").append(a.getAddressLine(0) == null ? q : a.getAddressLine(0))
                           .append("\n纬度：").append(a.getLatitude())
                           .append("\n经度：").append(a.getLongitude()).append("\n\n");
                    }
                    out.append("地址查询结果依赖设备地理编码服务，可能不完整或存在偏差。");
                    status.setText(out.toString());
                });
            } catch (IOException e) {
                runOnUiThread(() -> status.setText("地址查询失败，请检查网络后重试。"));
            }
        }).start();
    }


    private void recordTest() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            status.setText("请先授予定位权限，再读取定位并记录。");
            return;
        }
        String provider = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) ?
                LocationManager.GPS_PROVIDER : LocationManager.NETWORK_PROVIDER;
        try {
            Location loc = locationManager.getLastKnownLocation(provider);
            if (loc == null) {
                status.setText("当前没有定位缓存。请先点击“读取当前设备定位”，再记录测试。");
                return;
            }
            boolean mock = android.os.Build.VERSION.SDK_INT >= 31 ? loc.isMock() : loc.isFromMockProvider();
            String line = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new java.util.Date())
                    + " | lat=" + loc.getLatitude()
                    + " | lon=" + loc.getLongitude()
                    + " | accuracy_m=" + loc.getAccuracy()
                    + " | provider=" + loc.getProvider()
                    + " | mock_flag=" + mock;
            String old = prefs.getString("entries", "");
            prefs.edit().putString("entries", old + (old.isEmpty() ? "" : "\\n") + line).apply();
            status.setText("已保存一条测试记录：\\n" + line
                    + "\\n\\n说明：这是 Android 系统提供的定位记录。请在授权测试设备上手动观察目标应用表现；本工具不会修改其他应用的位置或规避其安全检测。");
        } catch (SecurityException e) {
            status.setText("定位权限不足，无法记录。");
        }
    }

    private void exportTests() {
        String data = prefs.getString("entries", "");
        if (data.isEmpty()) {
            status.setText("目前没有测试记录。先读取定位，再点击“记录本次定位测试”。");
            return;
        }
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, "定位诊断测试记录");
        send.putExtra(Intent.EXTRA_TEXT, "定位诊断助手测试记录\\n" + data);
        startActivity(Intent.createChooser(send, "导出或分享测试记录"));
    }

    private void launchApp(String packageName) {
        try {
            Intent launch = getPackageManager().getLaunchIntentForPackage(packageName);
            if (launch == null) {
                status.setText("未检测到该应用，或系统不允许查询其启动入口。请确认已安装。");
                return;
            }
            startActivity(launch);
        } catch (Exception e) {
            status.setText("无法打开应用：" + e.getMessage());
        }
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(requestCode, permissions, results);
        if (requestCode == REQ_LOCATION) {
            refreshStatus();
            if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) getCurrentLocation();
        }
    }

    private int dp(int v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }

    @Override protected void onDestroy() {
        super.onDestroy();
        if (listener != null) locationManager.removeUpdates(listener);
    }
}
