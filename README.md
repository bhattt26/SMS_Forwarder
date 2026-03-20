# 📱 SMS Forwarder — Android App

Automatically forwards incoming SMS messages that contain specific keywords
to a target phone number, via **SMS** (on a chosen SIM) and/or **WhatsApp**.

---

## ✨ Features

| Feature | Details |
|---|---|
| Keyword filter | Only forward messages containing your keywords |
| SIM selection | Choose SIM 1 or SIM 2 for outgoing SMS |
| Dual forwarding | SMS (silent) + WhatsApp (opens app) |
| Background service | Works even when app is closed or phone rebooted |
| On/Off toggle | Instantly pause forwarding without losing settings |

---

## 🛠️ Setup in Android Studio

1. **Open the project**
   - Launch Android Studio → `File → Open` → select the `SmsForwarder` folder

2. **Sync Gradle**
   - Click "Sync Now" when prompted

3. **Connect a device**
   - Physical Android device (API 23+) recommended for SMS testing
   - Enable Developer Mode + USB Debugging on your phone

4. **Run the app**
   - Press ▶ Run or `Shift+F10`

---

## 🔑 Permissions Required

The app will ask for these at first launch:

- `RECEIVE_SMS` — detect incoming messages  
- `READ_SMS` — read message content  
- `SEND_SMS` — forward via SMS  
- `READ_PHONE_STATE` + `READ_PHONE_NUMBERS` — detect available SIMs  

> **Grant all permissions** for full functionality.

---

## 📖 How to Use

1. Open the app
2. Enter your **keywords** (comma-separated, e.g. `OTP, bank, credited`)
3. Enter the **target phone number** (with country code, e.g. `+919876543210`)
4. Select **SIM 1 or SIM 2** for outgoing SMS
5. Check **SMS** and/or **WhatsApp** as forwarding methods
6. Tap **SAVE SETTINGS**
7. Toggle **Enable Forwarding** → ON

The app runs silently in the background. A persistent notification confirms it is active.

---

## ⚠️ Known Limitations

### WhatsApp
WhatsApp does **not** allow fully silent background sending on stock Android.
When WhatsApp is selected, the app opens the WhatsApp chat screen with the
message pre-filled — the user still needs to tap Send.

For **fully automatic** WhatsApp forwarding, a rooted device or the
WhatsApp Business API is required.

### Battery Optimization
Some Android OEMs (Xiaomi, Samsung, OnePlus) aggressively kill background
services. To prevent this:
- Go to **Settings → Battery → App Launch / Battery Optimization**
- Set SMS Forwarder to **"Manage manually"** or **"Unrestricted"**

### Android 13+
On Android 13 and later, `RECEIVE_SMS` permission must be explicitly granted.
The app requests it at launch.

---

## 📁 Project Structure

```
SmsForwarder/
├── app/src/main/
│   ├── AndroidManifest.xml         — permissions & component declarations
│   └── java/com/smsforwarder/app/
│       ├── MainActivity.java       — settings UI
│       ├── SmsReceiver.java        — detects & forwards messages
│       ├── ForwardingService.java  — keeps app alive in background
│       ├── BootReceiver.java       — restarts after device reboot
│       └── PrefsHelper.java        — SharedPreferences wrapper
│   └── res/
│       ├── layout/activity_main.xml
│       ├── values/colors.xml
│       ├── values/strings.xml
│       └── drawable/input_bg.xml
├── app/build.gradle
├── build.gradle
└── settings.gradle
```

---

## 🧪 Testing

1. Save settings with a keyword like `TEST`
2. From another phone, send an SMS containing `TEST` to your device
3. The app should automatically forward it to the target number

Check **Logcat** in Android Studio (filter by tag `SmsForwarder`) to see
detailed forwarding logs.
