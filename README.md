# GangCity (J2ME, MIDP 2.0)

Game open-world top-down ringan bergaya GTA Advance / Gangstar.

## Fitur
- Peta kota top-down 32x24 tile, gaya flat ala GBA. Peta ada di `res/map.txt` dan bisa kamu edit.
- Jalan kaki, naik dan turun mobil atau motor (pakai tombol 1).
- Senjata: Pistol, SMG, dan Shotgun (ganti dengan tombol 3).
- NPC: warga sipil yang lari saat ditembak, lalu lintas, dan motor.
- Wanted level 1 sampai 5 bintang. Polisi jalan kaki muncul di 1 bintang, mobil polisi di 2 bintang ke atas.
- Mobil polisi mengejar dan menembak. Pemain bisa tertangkap, lalu uang dipotong separuh.
- Minimap di pojok kanan atas, HUD darah dan uang.

## Kontrol
| Tombol | Fungsi |
|---|---|
| 2 4 6 8 / panah | Jalan, atau gas (2), rem/mundur (8), belok (4/6) saat di kendaraan |
| 5 | Tembak (di kendaraan, tembak ke arah depan) |
| 1 | Naik/turun kendaraan dekat kamu (mencuri jika dikendarai NPC) |
| 3 | Ganti senjata |

## Struktur
```
gangcity/
  src/        source Java (GangMIDlet, GameScreen, World, Vehicle, Ped, Bullet, Trig)
  res/map.txt peta kota (resource)
  MANIFEST.MF
  build.sh
```

Legenda `map.txt`: `.` jalan, `=` trotoar, `g` rumput (bisa dilewati), `#` gedung (solid), `~` air (solid). Semua baris harus sama panjang (32 karakter) agar peta rapi.

## Build
1. Pasang JDK 8 dan Java ME toolkit (mis. Sun WTK 2.5.2). Pastikan ada `cldcapi11.jar`, `midpapi20.jar`, dan `preverify`.
2. Atur path bila perlu, lalu jalankan:
   ```
   WTK=/path/ke/wtk ./build.sh
   ```
3. Hasilnya `build/GangCity.jar`.

Di Windows, jalankan lewat Git Bash atau WSL.

## Load ke J2ME Loader
1. Salin `GangCity.jar` ke HP.
2. Buka dengan J2ME Loader lalu install.
3. Jalankan dari daftar aplikasi. Pakai mode landscape atau portrait sesuai selera.

## Catatan
- Kode ditulis untuk subset CLDC 1.1 (tanpa generics, tanpa StringBuilder, tanpa String.format). Jadi kalau dikompilasi ulang dengan toolkit lain, tetap kompatibel.
- Ukuran layar otomatis mengikuti layar HP, jadi tampilan bisa lebih lega di layar besar.
- Ide lanjutan: ganti gambar kendaraan dengan sprite PNG (kirim PNG lalu dimuat via `Image.createImage`), tambah misi, tambah sistem amunisi, atau tambah suara lewat `javax.microedition.media`.
