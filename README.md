# QR File Opener

QR kodunu tarayıp telefondaki PDF'i açan Android uygulaması. İnternet gerekmez. Android 7 ve üstünde çalışır.

Örnek: Bir gezide her durağa bir QR kodu asılır. Kodu tarayınca o durağın PDF'i açılır.

## Nasıl kullanılır?

1. PDF'leri telefonda bir klasöre koyun, örneğin `Documents/Gezi`.
2. Her PDF için, içinde dosyanın adı yazan bir QR kodu hazırlayın. `Müze.pdf` için QR koduna `Müze.pdf` ya da sadece `Müze` yazın.
3. Uygulamada **PDF klasörünü seç** düğmesine basıp klasörü seçin. Bu bir kez yapılır.
4. **QR tara** düğmesine basıp kodu gösterin. PDF bulunur ve hangi uygulamayla açılacağı sorulur.

Büyük/küçük harf fark etmez, alt klasörlere de bakılır. Aynı adda birden fazla dosya varsa hangisinin açılacağı sorulur.

QR kodunda dosya adı yerine bir internet bağlantısı varsa adres gösterilir, **Bağlantıyı aç** düğmesine basmadan açılmaz.

## Kurulum

[Actions](https://github.com/omerfatihozdemir3866-cyber/QR-File-Opener/actions/workflows/build-apk.yml) sayfasında en son başarılı çalışmayı açıp `QR-File-Opener-apk` dosyasını indirin. ZIP'in içindeki APK'yı telefona kurun.

Kendiniz derlemek için Android Studio ile açın ya da:

```
./gradlew assembleDebug
```

## Lisans

[MIT](LICENSE) © 2026 [omerfatihozdemir3866-cyber](https://github.com/omerfatihozdemir3866-cyber)
