# VolPower Gesture (Android)

Aplikasi pengganti tombol power rusak dengan tampilan **hanya ON / OFF (tidak bisa dipencet)**. Perizinan Kamera dan Aksesibilitas langsung diminta otomatis saat aplikasi dibuka.

## Cara Build Jadi `.apk` Tanpa Install Android Studio (Paling Cepat via GitHub)
1. Buat repository baru di GitHub (gratis, boleh Private).
2. Ekstrak ZIP ini lalu upload semua isi folder `VolPowerGesture` (termasuk folder `.github`) ke repo tersebut.
3. Buka tab **Actions** di GitHub → workflow **Build VolPowerGesture APK** akan otomatis jalan, mengunduh model `hand_landmarker.task`, dan mengompilasi `app-debug.apk`.
4. Klik run yang selesai → download **VolPowerGesture-debug-apk** di bagian *Artifacts*, lalu install `.apk` di HP Android kamu.

## Atau Build Lokal di Android Studio
1. Download model `hand_landmarker.task`:
   `https://storage.googleapis.com/mediapipe-models/hand_landmarker/hand_landmarker/float16/1/hand_landmarker.task`
2. Taruh di `app/src/main/assets/hand_landmarker.task`.
3. Buka folder di Android Studio → **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
