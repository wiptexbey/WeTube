# Otomatik derleme şablonu

`android.yml` GitHub Actions için derleme ve test şablonudur. Bu konumda otomatik
çalışmaz. İlk kaynak yüklemesinde kullanılan oturumun `workflow` izni olmadığı
için şablon olarak paylaşılmıştır; yereldeki etkin dosya korunmuştur.

Etkinleştirmek için uygun yetkiye sahip bir oturumla dosyayı
`.github/workflows/android.yml` konumuna ekleyin ve `.gitignore` içindeki ilgili
satırı kaldırın. Bu işlem için özel imza anahtarı veya `.env` yüklemek gerekmez.
İmzasız derleme kontrolleriyle gizli anahtarlar birbirinden bağımsızdır.
