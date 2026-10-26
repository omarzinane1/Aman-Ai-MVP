# AMAN-AI MVP · Setup & Administration Guide

AMAN-AI provides discreet and intelligent personal protection by analyzing biometrics (WearOS smartwatch sensors), environmental hazards (ESP32 nodes), and audio signals to predict risk levels in real time and trigger emergency alerts.

---

## 🏗 System Architecture & Flows

The following diagram illustrates how the Android App, the WearOS Smartwatch, the ESP32 IoT board, the Node.js Backend, and Firebase interact:

```mermaid
graph TD
    %% Wearable & IoT Synced Devices
    SubGraph_Nodes[Synced Peripherals]
    WearOS[⌚ WearOS Smartwatch] -- Bluetooth/Google Data layer --> AndroidApp[📱 Android App / Hub]
    ESP32[🔌 ESP32 Sensor Board] -- BLE Advertising --> AndroidApp

    %% Alert Pipeline
    AndroidApp -- 1. Process Biometrics & Environment through AI --> AIModels[🧠 CNN/Bi-LSTM TFLite Models]
    AIModels -- 2. Calculated Risk > Threshold --> AndroidApp
    AndroidApp -- 3. REST API /api/v1/alerts --> Backend[🟢 Node.js Express API]
    
    %% Notifications & Storage
    Backend -- 4. Save Event Logs --> DB[(PostgreSQL Database)]
    Backend -- 5. Trigger Push --> FCM[🔥 Firebase FCM Broker]
    FCM -- 6. Secure Push Alert --> Contacts[🚨 Emergency Contacts]
    AndroidApp -- 7. Fallback Direct SMS --> Contacts
    
    %% Admin view
    Admin[💻 Web Admin Console] -- 8. Monitor Alerts / Clean DB --> Backend
```

---

## 📋 Components Role

1. **Android App**: Serves as the primary local hub. It collects sensor data from the wearable (BPM, skin temp) and IoT board (gas leak PPM, panic GPIO trigger), processes them through offline TFLite models, manages local state, and fires API requests or SMS.
2. **Node.js Backend**: Central API gateway. Logs security events in the database, maps contacts to active push tokens, and formats push notifications via Firebase Admin SDK.
3. **Admin Web Console**: Built-in visual dashboard inside the backend to allow supervisors/administrators to monitor registered devices, track risk levels, and manage database records.
4. **Jupyter Notebook**: Sandbox container containing scripts for training/tuning the CNN (audio anomaly detection) and Bi-LSTM (motion fall/distress detection) models.

---

## ⚙️ Setup & Deployment

Follow these sequential steps to run the complete environment:

### 1. Firebase Configuration (Mandatory)
FCM coordinates secure delivery of push notifications to emergency contacts.
* **For the App**: Register the app in the Firebase Console, download your `google-services.json`, and place it in the `android/app/` folder.
* **For the Backend**: Generate a private Service Account Key JSON file from the Firebase Console (Settings -> Service Accounts) and place it as `backend/fcm_key.json`.

---

### 2. Backend & Database Deployment (Docker)
The backend service and database are fully containerized using Docker Compose.

1. Navigate to the `backend/` directory:
   ```bash
   cd backend
   ```
2. Verify that `backend/.env` is present with the configuration (default setup):
   ```env
   DB_PASSWORD=AmanAI_Children
   DB_HOST=postgres
   DB_USER=aman
   DB_NAME=aman_db
   ```
3. Boot the environment:
   ```bash
   docker-compose up --build
   ```
   *This initializes the PostgreSQL database (mapped to local volume `postgres_data`), Express server (port 3000), and Nginx if configured.*

---

### 3. Exposing the Backend (ngrok)
To allow physical Android phones or external networks to communicate with your local backend instance, you must create a secure tunnel:

1. Install ngrok (if not already present):
   ```bash
   sudo snap install ngrok
   ```
2. Link your account authtoken:
   ```bash
   ngrok config add-authtoken <VOTRE_AUTHTOKEN>
   ```
3. Expose port 3000:
   ```bash
   ngrok http 3000
   ```
4. Copy the generated forwarding URL (e.g. `https://xxxx-xx-xx.ngrok-free.app`).

---

### 4. Android App Configuration
1. Open the `/android` directory inside Android Studio.
2. Build and run the project on your emulator or physical test device.
3. **Change Server URL**:
   * **In the UI**: Navigate to the **Safety Settings** screen, and edit the **Server API Base URL** field. Paste your ngrok forwarding URL (or `http://10.0.2.2:3000` if testing solely on the Android Studio emulator).
   * **Config Fallback**: The default startup URL fallback is configured inside `PreferenceManager.kt` via the `apiBaseUrl` variable.

---

### 5. Jupyter AI Training Sandbox
1. Once Docker Compose is running, access the Jupyter Notebook server at:
   * URL: `http://localhost:8888`
2. All modifications to the python notebooks inside `/training` will persist on your host machine.

---

## 💻 Web Admin Console & Credentials

The backend comes pre-packaged with an admin dashboard to monitor user activity and security alerts.

* **Dashboard URL**: `http://localhost:3000/admin` (or opening `http://localhost:3000` will redirect you there).
* **Security Password (x-admin-token)**: `AmanAiAdmin2026!`
  *(You can override this by adding `ADMIN_PASSWORD=your_secure_password` to `backend/.env`).*

### Console Features:
* **Live Statistics**: Displays the count of registered devices, total alerts logged, and active critical emergencies (events with risk factor > 70%).
* **Registered Users Hub**: Lists all device hashes, registered usernames, phone numbers, and join dates.
* **Emergency Alert Stream**: Real-time display of incoming distress calls, calculated biometric/audio/motion sub-scores, and a **Direct Google Maps Link** to trace coordinates of the device.
* **Danger Zone**: One-click actions to truncate/reset the database (`/api/v1/admin/users/clear` and `/api/v1/admin/alerts/clear`).

---
*Projet de fin de module - FST Marrakech - Avril 2026*
