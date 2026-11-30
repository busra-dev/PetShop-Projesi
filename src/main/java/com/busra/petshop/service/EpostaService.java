package com.busra.petshop.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * E-posta gönderimi. application.properties içinde spring.mail.host tanımlı değilse
 * e-posta gönderilmez; sıfırlama bağlantısı sadece konsola (log) yazılır. (Yerel geliştirme için)
 */
@Service
public class EpostaService {

    private static final Logger log = LoggerFactory.getLogger(EpostaService.class);

    private final ObjectProvider<JavaMailSender> gondericiSaglayici;
    private final String gonderen;

    public EpostaService(ObjectProvider<JavaMailSender> gondericiSaglayici,
                         @Value("${petshop.mail.from:no-reply@petshop.local}") String gonderen) {
        this.gondericiSaglayici = gondericiSaglayici;
        this.gonderen = gonderen;
    }

    public void sifirlamaBaglantisiGonder(String alici, String ad, String baglanti) {
        JavaMailSender gonderici = gondericiSaglayici.getIfAvailable();
        if (gonderici == null) {
            log.warn("[GELİŞTİRME] SMTP ayarlı değil, e-posta gönderilmedi. {} için şifre sıfırlama bağlantısı: {}",
                    alici, baglanti);
            return;
        }
        try {
            SimpleMailMessage mesaj = new SimpleMailMessage();
            mesaj.setFrom(gonderen);
            mesaj.setTo(alici);
            mesaj.setSubject("PetShop - Şifre sıfırlama");
            mesaj.setText("Merhaba " + (ad == null ? "" : ad) + ",\n\n"
                    + "Hesabınız için bir şifre sıfırlama isteği aldık. "
                    + "Yeni şifrenizi belirlemek için aşağıdaki bağlantıyı kullanabilirsiniz "
                    + "(bağlantı 30 dakika geçerlidir ve yalnızca bir kez kullanılabilir):\n\n"
                    + baglanti + "\n\n"
                    + "Bu isteği siz yapmadıysanız bu e-postayı yok sayabilirsiniz; şifreniz değişmeyecektir.\n\n"
                    + "PetShop");
            gonderici.send(mesaj);
        } catch (MailException e) {
            // Kullanıcıya hata göstermiyoruz (hesap var/yok bilgisi sızmasın), sadece logluyoruz
            log.error("Şifre sıfırlama e-postası gönderilemedi ({}): {}", alici, e.getMessage());
        }
    }
}