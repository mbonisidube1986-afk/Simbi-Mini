# Simba Mini — compact floating Android test build

This revision changes the app direction to the requested compact, draggable Android overlay. It includes the supplied Simba Mini Bot Lion logo, manual selection of all 13 requested OTC markets, optional auto-scan mode selection, timeframe selection, a single WAIT/analysis area, SAST clock, and the small creator credit.

## Build the APK without installing Android Studio on the phone
1. Create/open a GitHub repository and upload the **contents** of this folder.
2. Open **Actions** → **Build Simba Android APK** → **Run workflow**.
3. When the workflow completes successfully, download the `simba-trading-bot-debug-apk` artifact.
4. Extract `app-debug.apk` and install it on the Huawei phone.
5. Open Simba Mini, tap **OPEN FLOATING SIMBA**, and grant **Display over other apps** permission.

## Honest functionality status
- The overlay is a native Android floating window, draggable by its header.
- Market, scan mode, and timeframe controls are included.
- The Analyze button currently returns WAIT because no verified Pocket Option market-data connection or independently calibrated 98% out-of-sample model is connected.
- Auto-scan mode is a UI selection only until a real feed/scanning engine is implemented.
- No synthetic or invented prices are used for trade signals; no automatic trade execution is included.

Application ID: `com.simba.tradingbot`  
Minimum Android: 8.0 (API 26)  
Target device context: Huawei Android phone
