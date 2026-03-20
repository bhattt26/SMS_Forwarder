package com.smsforwarder.app;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;
import android.text.TextUtils;
import android.view.View;
import android.widget.*;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    // ── Permission request codes ─────────────────────────────────────────────
    private static final int REQ_PERMISSIONS = 100;
    private static final String[] REQUIRED_PERMISSIONS = {
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.READ_SMS,
            Manifest.permission.SEND_SMS,
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.READ_PHONE_NUMBERS
    };

    // ── Views ────────────────────────────────────────────────────────────────
    private Switch   switchEnable;
    private EditText etKeywords;
    private EditText etTargetNumber;
    private RadioGroup rgSim;
    private RadioButton rbSim1, rbSim2;
    private CheckBox cbSms, cbWhatsApp;
    private Button btnSave;
    private TextView tvSimStatus, tvStatus;

    private PrefsHelper prefs;

    // ── Lifecycle ────────────────────────────────────────────────────────────

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = new PrefsHelper(this);
        bindViews();
        requestPermissionsIfNeeded();
        loadSettings();
        setupListeners();
        detectSims();
    }

    // ── View binding ─────────────────────────────────────────────────────────

    private void bindViews() {
        switchEnable   = findViewById(R.id.switchEnable);
        etKeywords     = findViewById(R.id.etKeywords);
        etTargetNumber = findViewById(R.id.etTargetNumber);
        rgSim          = findViewById(R.id.rgSim);
        rbSim1         = findViewById(R.id.rbSim1);
        rbSim2         = findViewById(R.id.rbSim2);
        cbSms          = findViewById(R.id.cbSms);
        cbWhatsApp     = findViewById(R.id.cbWhatsApp);
        btnSave        = findViewById(R.id.btnSave);
        tvSimStatus    = findViewById(R.id.tvSimStatus);
        tvStatus       = findViewById(R.id.tvStatus);
    }

    // ── Permissions ──────────────────────────────────────────────────────────

    private void requestPermissionsIfNeeded() {
        List<String> missing = new ArrayList<>();
        for (String perm : REQUIRED_PERMISSIONS) {
            if (ContextCompat.checkSelfPermission(this, perm)
                    != PackageManager.PERMISSION_GRANTED) {
                missing.add(perm);
            }
        }
        if (!missing.isEmpty()) {
            ActivityCompat.requestPermissions(
                    this, missing.toArray(new String[0]), REQ_PERMISSIONS);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
            @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_PERMISSIONS) {
            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    showStatus("⚠️ Some permissions denied — app may not work correctly.", false);
                    return;
                }
            }
            detectSims();
        }
    }

    // ── SIM Detection ────────────────────────────────────────────────────────

    @SuppressLint("MissingPermission")
    private void detectSims() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE)
                != PackageManager.PERMISSION_GRANTED) return;

        SubscriptionManager sm =
                (SubscriptionManager) getSystemService(TELEPHONY_SUBSCRIPTION_SERVICE);
        List<SubscriptionInfo> subs = sm.getActiveSubscriptionInfoList();

        if (subs == null || subs.isEmpty()) {
            tvSimStatus.setText("No SIM detected");
            rbSim1.setEnabled(false);
            rbSim2.setEnabled(false);
            return;
        }

        rbSim1.setEnabled(subs.size() >= 1);
        rbSim2.setEnabled(subs.size() >= 2);

        if (subs.size() >= 1) {
            CharSequence label = subs.get(0).getDisplayName();
            rbSim1.setText("SIM 1" + (label != null ? " — " + label : ""));
        }
        if (subs.size() >= 2) {
            CharSequence label = subs.get(1).getDisplayName();
            rbSim2.setText("SIM 2" + (label != null ? " — " + label : ""));
            tvSimStatus.setText("Dual SIM detected ✓");
        } else {
            tvSimStatus.setText("Single SIM detected");
            rbSim2.setEnabled(false);
        }
    }

    // ── Settings load / save ─────────────────────────────────────────────────

    private void loadSettings() {
        switchEnable.setChecked(prefs.isEnabled());
        etKeywords.setText(prefs.getKeywordsRaw());
        etTargetNumber.setText(prefs.getTargetNumber());
        cbSms.setChecked(prefs.isViaSms());
        cbWhatsApp.setChecked(prefs.isViaWhatsApp());
        if (prefs.getSimIndex() == 0) rbSim1.setChecked(true);
        else rbSim2.setChecked(true);
    }

    private void saveSettings() {
        String keywords = etKeywords.getText().toString().trim();
        String number   = etTargetNumber.getText().toString().trim();

        if (TextUtils.isEmpty(number)) {
            showStatus("❌ Please enter a target phone number.", false);
            return;
        }
        if (!cbSms.isChecked() && !cbWhatsApp.isChecked()) {
            showStatus("❌ Select at least one forwarding method.", false);
            return;
        }

        prefs.setKeywordsRaw(keywords);
        prefs.setTargetNumber(number);
        prefs.setSimIndex(rbSim2.isChecked() ? 1 : 0);
        prefs.setViaSms(cbSms.isChecked());
        prefs.setViaWhatsApp(cbWhatsApp.isChecked());
        prefs.setEnabled(switchEnable.isChecked());

        // Start or stop background service based on toggle
        if (switchEnable.isChecked()) {
            ForwardingService.start(this);
            showStatus("✅ Saved & forwarding is ACTIVE", true);
        } else {
            ForwardingService.stop(this);
            showStatus("✅ Saved. Forwarding is PAUSED.", true);
        }
    }

    // ── Listeners ────────────────────────────────────────────────────────────

    private void setupListeners() {
        btnSave.setOnClickListener(v -> saveSettings());

        switchEnable.setOnCheckedChangeListener((btn, isChecked) -> {
            if (isChecked) {
                ForwardingService.start(this);
                tvStatus.setText("● Forwarding is ACTIVE");
                tvStatus.setTextColor(getColor(R.color.green));
            } else {
                ForwardingService.stop(this);
                tvStatus.setText("○ Forwarding is PAUSED");
                tvStatus.setTextColor(getColor(R.color.gray));
            }
            prefs.setEnabled(isChecked);
        });
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private void showStatus(String msg, boolean success) {
        tvStatus.setText(msg);
        tvStatus.setTextColor(getColor(success ? R.color.green : R.color.red));
    }
}
