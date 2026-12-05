# Kasir Omega Lokal

Versi tanpa login dan tanpa Firebase. Semua data tersimpan di HP.

- Cadangkan data secara rutin lewat menu Lainnya > Cadangkan Data.
- Menghapus aplikasi atau menghapus datanya akan menghilangkan data yang belum dicadangkan.
- Tidak ada sinkronisasi antar-HP, akun karyawan, atau undangan tim.
- Build: `gradle assembleDebug` (Gradle 9.3.1, JDK 21).

## Nota & Laporan (tambahan)

- **Nota**: setelah pesanan disimpan, dialog *Kirim nota* muncul otomatis. Pilihan: PDF ke WhatsApp
  (langsung ke nomor pelanggan), teks WhatsApp, bagikan PDF ke aplikasi lain, atau cetak.
  Tombol yang sama ada di Detail pesanan.
- **Laporan**: tab Keuangan > tombol *Laporan* (atau Lainnya > Laporan). Periode: hari ini, kemarin,
  7 hari, bulan ini, bulan lalu, semua. Bisa dibagikan sebagai PDF, ringkasan teks, atau CSV, dan dicetak.
- **Profil laundry**: Lainnya > Profil Laundry (nama, alamat, telepon) tampil di kepala nota dan laporan.
