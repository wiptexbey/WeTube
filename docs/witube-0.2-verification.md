# witube 0.2.0 — Doğrulama

Tarih: 2026-11-01. Uygulama adı ve simgesi değişti; paket kimliği ve yerel
imza korundu. Geliştirici sunucusu, API anahtarı veya yeni bağımlılık eklenmedi.

## Derleme ve test

- Yeni 480p/codec testleri uygulamadan önce eksik API nedeniyle başarısız oldu.
  Uygulama sonrası model testleri geçti.
- `ktlintFormat :app:assembleDebug :core:model:test :core:innertube:test
  :feature:search:testDebugUnitTest`: başarılı, 500 görev, 1 dakika 51 saniye.
- Son güncel sürüm: `ktlintFormat :app:assembleOptimized :core:model:test
  :core:innertube:test :feature:search:testDebugUnitTest ktlintCheck`:
  **BUILD SUCCESSFUL**, 948 görev, 6 dakika 17 saniye. R8 ve Android lint geçti.
- Son XML sonuçları: model 8, URL ayrıştırıcı 4, arama 2: **14 test, 0 hata,
  0 başarısız, 0 atlanan**.
- Bağımsız kaynak incelemesinde tam ekranda hatanın gizlenmesi bulundu;
  hata halinde normal görünümde yeniden denemeye dönülecek şekilde düzeltildi.
  Dar ekran için kontrol satırları FlowRow oldu; ikinci incelemede önemli
  bir somut bulgu kalmadı.

## APK

`app/build/outputs/apk/optimized/app-universal-optimized.apk`

- 3,561,036 bayt (yaklaşık 3.56 MB).
- SHA-256: `faa8f9fe7851b923c02f840023e0d7dc3dd9c24947003a93d29ad87ee800d097`.
- `apksigner verify` başarılı.
- Yerel deneme imzası; üretim imzası değildir. Release küçültmesi kullanılır,
  debug tooling paketlenmez. Önceki `.debug` kurulumunu güncelleyebilir.

## Gerçek cihaz

GM 5 Plus, Android 9, 1080×1920 ekran. `adb install -r`: **Success**.
Package Manager: versionCode 2, versionName 0.2.0; DEBUGGABLE bayrağı yok.
Kullanıcı telefonun kilidini kendisi açtıktan sonra test edildi.

- Yeni witube adı ana ekranda görüldü. Önceki geçmiş kayıtları güncellemeden
  sonra arayüzde duruyordu; uygulama verileri temizlenmedi.
- Herkese açık Blender Big Buck Bunny bağlantısı açıldı; küçültülmüş APK'de
  gerçek video görüntüsü oynadı. Menüde 360/480/720/1080p etkin göründü.
- 720p oynatma duraklatıldı; 1080p seçildi. Çözülmüş video boyutundan gelen
  **1080p** etiketi ve **Oynat** düğmesi görüldü; konum **0:08** olarak kaldı.
- Tam ekran 1920×1080 yatay görüntüde açıldı, sistem çubukları gizlendi;
  konum ve 1080p korundu. Görüntü oranı korunarak ekrana sığdırıldı.
- Hız menüsünde 0.5/0.75/1/1.25/1.5/2× seçenekleri görüldü. 1.25× seçimi
  tam ekranda ve mini oynatıcıdan normal görünüme geri dönünce korundu.
- Oynatırken kontrollerin otomatik gizlendiği, dokununca menünün açıldığı
  gözlendi. Geri tuşu sistem çubukları ve normal oynatıcı başlığını geri getirdi.
- Son uygulama süreci log kontrolünde FATAL EXCEPTION/AndroidRuntime eşleşmesi
  yoktu. Bu, uzun süreli çökmesizlik garantisi değildir.

## Optimizasyonlar ve sınırlar

Aynı çözünürlükte AVC/H.264 tercihi, tek servis oynatıcısı, kalite değişiminde
aynı seçeneğin tekrar yüklenmemesi, konum/duraklatma/hızın korunması eklendi.
500 ms ilerleme güncellemesi yalnızca kontrol bileşenini etkiler; lifecycle
STARTED dışında ve tam ekran kontrolleri kaldırıldığında çalışmaz. SurfaceView
ve donanım destekli varsayılan Media3 çözücü yolu korunur. Ekranı açık tutma
yalnızca görüntü oynarken etkinleşir. Mevcut cache sınırları değişmedi.

- Uzun süreli batarya, jank/dropped frames ve karşılaştırmalı açılış/bellek
  ölçümü: **doğrulanmadı**. Küçük APK, ölçülmüş hız üstünlüğü iddiası değildir.
- Tüm videolarda/codec'lerde 1080p ve tüm hız seçenekleri: **doğrulanmadı**.
  Kaynakta ilgili akış bulunması ve cihazın codec desteği gerekir.
- Ses/görüntü senkronunun uzun süreli ölçümü, ağ kesilmesi, HLS kalite geçişi
  ve tüm çift-dokunma senaryoları: **doğrulanmadı**.
- Yeni düz release APK ve GitHub CI bu turda çalıştırılmadı; telefona yüklenen
  artifact `optimized` varyantıdır. Önceki sürüm raporu ayrı tutulur.

Yerel kanıtlar `.scaffold/witube-*.log`, test XML'leri ve cihazdan alınan
`.scaffold/witube-*.xml/png` dosyalarıdır; yayımlanan kaynaklara dahil edilmez.
Tam ekran yaklaşımı resmi Android belgelerine dayanır:
https://developer.android.com/develop/ui/views/layout/immersive
