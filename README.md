# Auto Breaker Utility (Fabric 1.21.11, client-side)

## Build (butuh JDK 21 dan internet)
- Windows: `gradlew.bat build`
- Linux/macOS: `chmod +x gradlew && ./gradlew build`
- Tanpa PC: upload isi folder ini ke repo GitHub; tab Actions akan membuild, lalu unduh artifact `autobreaker-jar`.

Hasil: `build/libs/autobreaker-1.0.0.jar`. Pasang ke folder `mods` bersama Fabric API 0.141.7+1.21.11.

## Pakai
- V: ON/OFF (selalu OFF saat masuk world/server)
- Right Shift: pengaturan
- Tambah target bidikan dan toggle HUD: atur di Controls (awalnya kosong)
- Mode CROSSHAIR (default) memecah block yang dibidik. Mode AREA memecah block terdekat yang terlihat.
- Blacklist selalu diutamakan. Mode BLACKLIST menghancurkan SEMUA block selain isi blacklist.

## Multiplayer
Server tetap menentukan hasil. Jika block muncul lagi, mod berhenti mencobanya sekitar 30 detik.
Banyak server melarang otomatisasi (terutama mode AREA, yang memecah tanpa mengarahkan kamera).
Cek aturan server atau minta izin admin sebelum memakai.
