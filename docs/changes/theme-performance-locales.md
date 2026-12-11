# Tema, simge ve dil düzenlemeleri

- Open Source şekli sabit; oynat/dalga seçenekleri kaldırıldı. Eski tercihler özgün simgeye döner.
- Ana ekran simgesi, manifestte tanımlanmış renkli activity-alias seçenekleriyle değişir. Tema paletleri birebir desteklenir; serbest renkte en yakın mevcut simge seçilir. Android başlatıcısı değişikliği gecikmeli gösterebilir.
- Açılış ve uygulama simgesinin rengi aynı tercihten beslenir. SVG dışa aktarımı özgün şekli korur.
- AMOLED, koyu temanın ana zeminini gerçek siyah yapar; açık tema korunur.
- Performans bölümündeki Patates modu yeniden başlatma onayıyla uygulanır. Compose animasyon süre ölçeği sıfırlanır; açılış animasyonu atlanır.
- Dil değişikliği yeniden başlatma onayı ister. Varsayılan cihaz dilidir; otomatik altyazı seçimi aynı etkin dili izler.
- Almanca ve İspanyolca: 899 ortak arayüz metni, uygulama ayar metinleri ve Android dil kaydı eklendi. Çeviriler otomatik oluşturuldu; dilbilimsel inceleme yapılmadı. Henüz kaynak dosyasına taşınmamış eski sabit metinler önceki dillerinde kalabilir.
- İlk dört video gelmeden devam et rafı eklenmez. Rafın kendi yükleme görünümü vardır.
- Kapakların Crop ile kırpılması kaldırıldı; görsel oranı korunur. Kaynağın kendi içindeki siyah kenarlar korunabilir.

Telefon işlevsel testi ve kurulum yapılmadı. Gerçek cihazdaki kare hızı veya ağ hızı ölçülmedi.
