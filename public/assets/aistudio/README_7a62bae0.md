# Kartu Indonesia — set mayoritas

36 kartu yang paling sering dipakai. Copy apa adanya dari `kumpulan_aset_worthful/kartu/`
(tidak di-resize). Metadata di `manifest.json`: `file`, `bank`, `product`, `type`, `category`.

Aturan seleksi: 1 debit + 1 kredit untuk 10 bank terbesar, 1 kartu untuk bank lapis kedua,
1 brand untuk tiap e-wallet / paylater / bank digital.

| Kategori | Jumlah | Isi |
|---|---|---|
| `bank_utama` | 20 | BCA, Mandiri, BRI, BNI, CIMB Niaga, Permata, Danamon, BTN, BSI, Mega — debit + kredit |
| `bank_lain` | 4 | OCBC (Nyala), Panin, Maybank, UOB |
| `ewallet` | 5 | GoPay, OVO, DANA, ShopeePay, LinkAja |
| `paylater` | 3 | Kredivo, SPayLater, GoPay Later |
| `bank_digital` | 4 | Jago, Jenius, blu, SeaBank |

Butuh varian lain (prioritas, syariah, co-brand, JCB, UnionPay, dll.)? Semua 316 kartu ID
masih utuh di folder `kartu/` — tinggal copy ulang, jangan ubah folder ini.
