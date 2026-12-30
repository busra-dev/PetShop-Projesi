package com.busra.petshop.service;

import com.busra.petshop.entity.Kullanici;
import com.busra.petshop.entity.SifreSifirlamaToken;
import com.busra.petshop.repository.KullaniciRepository;
import com.busra.petshop.repository.SifreSifirlamaTokenRepository;
import com.busra.petshop.repository.ApiYenilemeTokeniRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

@Service
public class SifreSifirlamaService {

    private static final int GECERLILIK_DAKIKA = 30;

    private final SifreSifirlamaTokenRepository tokenRepository;
    private final ApiYenilemeTokeniRepository apiYenilemeTokeniRepository;
    private final KullaniciRepository kullaniciRepository;
    private final PasswordEncoder passwordEncoder;
    private final EpostaService epostaService;
    private final String siteUrl;
    private final SecureRandom rastgele = new SecureRandom();

    public SifreSifirlamaService(SifreSifirlamaTokenRepository tokenRepository,
                                 ApiYenilemeTokeniRepository apiYenilemeTokeniRepository,
                                 KullaniciRepository kullaniciRepository,
                                 PasswordEncoder passwordEncoder,
                                 EpostaService epostaService,
                                 // Bağlantı, istekteki Host başlığından DEĞİL buradan üretilir (Host header saldırısını önler)
                                 @Value("${petshop.site-url:http://localhost:8080}") String siteUrl) {
        this.tokenRepository = tokenRepository;
        this.apiYenilemeTokeniRepository = apiYenilemeTokeniRepository;
        this.kullaniciRepository = kullaniciRepository;
        this.passwordEncoder = passwordEncoder;
        this.epostaService = epostaService;
        this.siteUrl = siteUrl.endsWith("/") ? siteUrl.substring(0, siteUrl.length() - 1) : siteUrl;
    }

    /** Hesap varsa bağlantı gönderilir; yoksa sessizce çıkılır (e-posta var/yok bilgisi dışarı sızmasın). */
    @Transactional
    public void sifirlamaBaglantisiGonder(String eposta) {
        if (eposta == null || eposta.isBlank()) {
            return;
        }
        Kullanici kullanici = kullaniciRepository.findByEposta(eposta.trim()).orElse(null);
        if (kullanici == null || !kullanici.isAktifMi()) {
            return;
        }

        tokenRepository.deleteByKullanici(kullanici); // eski bağlantılar geçersiz olsun

        String hamToken = yeniTokenUret();
        SifreSifirlamaToken token = new SifreSifirlamaToken();
        token.setTokenOzeti(ozet(hamToken));
        token.setKullanici(kullanici);
        token.setSonKullanmaTarihi(LocalDateTime.now().plusMinutes(GECERLILIK_DAKIKA));
        tokenRepository.save(token);

        String baglanti = siteUrl + "/sifre-sifirla?token=" + hamToken;
        epostaService.sifirlamaBaglantisiGonder(kullanici.getEposta(), kullanici.getAd(), baglanti);
    }

    @Transactional(readOnly = true)
    public boolean tokenGecerliMi(String hamToken) {
        return gecerliTokenBul(hamToken).isPresent();
    }

    @Transactional
    public void sifreyiYenile(String hamToken, String yeniSifre) {
        if (yeniSifre == null || yeniSifre.length() < 6) {
            throw new IllegalArgumentException("Şifre en az 6 karakter olmalıdır.");
        }
        SifreSifirlamaToken token = gecerliTokenBul(hamToken).orElseThrow(() ->
                new IllegalArgumentException("Bağlantı geçersiz veya süresi dolmuş. Lütfen yeni bir sıfırlama isteyin."));

        Kullanici kullanici = token.getKullanici();
        kullanici.setSifre(passwordEncoder.encode(yeniSifre));
        kullaniciRepository.save(kullanici);
        apiYenilemeTokeniRepository.kullanicininTokenlariniIptalEt(kullanici.getId());

        token.setKullanildi(true); // tek kullanımlık
        tokenRepository.save(token);
    }

    private Optional<SifreSifirlamaToken> gecerliTokenBul(String hamToken) {
        if (hamToken == null || hamToken.isBlank()) {
            return Optional.empty();
        }
        return tokenRepository.findByTokenOzeti(ozet(hamToken))
                .filter(t -> !t.isKullanildi() && t.getSonKullanmaTarihi().isAfter(LocalDateTime.now()));
    }

    private String yeniTokenUret() {
        byte[] bayt = new byte[32];
        rastgele.nextBytes(bayt);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bayt);
    }

    private String ozet(String metin) {
        try {
            byte[] ozet = MessageDigest.getInstance("SHA-256").digest(metin.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(ozet);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 desteklenmiyor", e);
        }
    }
}
