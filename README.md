# Screen Masjid

Layar informasi masjid di Android TV, diubah dari HP lewat WiFi atau hotspot, tanpa internet.

## Build APK

Butuh Android Studio. Buka folder ini, tunggu sinkronisasi Gradle, lalu **Build > Build APK(s)**.
Hasilnya di `app/build/outputs/apk/debug/app-debug.apk`. Pasang di TV lewat flashdisk atau `adb install`.

## Pakai

1. Nyalakan hotspot HP, sambungkan TV ke hotspot itu (atau keduanya ke router yang sama).
2. Buka aplikasi di TV, scan QR dari HP. Tombol **OK** di remote memunculkan QR lagi.
3. Isi PIN yang tampil di TV, ubah data, tekan **Simpan ke TV**.

Isi lokasi masjid (lintang, bujur, zona waktu) pada pemakaian pertama, lalu cocokkan jadwalnya
dengan jadwal resmi Kemenag dan atur koreksi menit bila perlu.

## Mode online (opsional)

Pasang repo BE-TV-MASJID di hosting, lalu isi **Alamat server** di admin TV. TV mengecek server tiap
1 menit; setiap simpanan baru di server menimpa data TV. Perubahan offline tidak dikirim ke server.

## Buka otomatis saat TV menyala

Android 9 ke bawah langsung jalan. Android 10+ perlu izin "tampil di atas aplikasi lain":

```bash
adb shell appops set com.screenmasjid SYSTEM_ALERT_WINDOW allow
```

Sebagian TV tetap memblokirnya.

## Batasan

- Data hilang bila aplikasi di-uninstall atau "Hapus data".
- Maksimal 8 gambar.
- PIN dikirim lewat HTTP biasa: pakai WiFi atau hotspot yang berpassword.

## Mencoba di komputer

```bash
node test/core.test.js
```

```bash
node test/dev-server.js
```

Buka `http://localhost:8080` (layar TV) dan `http://localhost:8080/admin` (PIN `123456`).
