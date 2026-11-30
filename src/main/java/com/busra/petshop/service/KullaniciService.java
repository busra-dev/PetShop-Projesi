package com.busra.petshop.service;

import com.busra.petshop.entity.Kullanici;
import com.busra.petshop.repository.KullaniciRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class KullaniciService {

    private final KullaniciRepository kullaniciRepository;
    private final PasswordEncoder passwordEncoder;

    public KullaniciService(KullaniciRepository kullaniciRepository, PasswordEncoder passwordEncoder) {
        this.kullaniciRepository = kullaniciRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public Kullanici kayitOl(Kullanici kullanici) {
        if (kullanici.getEposta() == null || kullanici.getEposta().isBlank()
                || kullanici.getSifre() == null || kullanici.getSifre().length() < 6) {
            throw new IllegalArgumentException("E-posta zorunludur ve şifre en az 6 karakter olmalıdır.");
        }
        if (kullaniciRepository.findByEposta(kullanici.getEposta()).isPresent()) {
            throw new IllegalArgumentException("Bu e-posta adresi zaten kayıtlı.");
        }

        kullanici.setId(null);                                                    // var olan kaydı ezmesin
        kullanici.setSifre(passwordEncoder.encode(kullanici.getSifre()));         // BCrypt
        kullanici.setRol("MUSTERI");                                              // dışarıdan ADMIN gelmesin
        kullanici.setAktifMi(true);
        return kullaniciRepository.save(kullanici);
    }

    /**
     * Google/Facebook ile giriş: e-postaya ait hesap varsa onu döndürür, yoksa MUSTERI olarak yeni hesap açar.
     * Hesabın kendi şifresi yoktur (rastgele); isterse "Parolamı Unuttum" ile bir şifre belirleyebilir.
     */
    @Transactional
    public Kullanici oauthKullaniciGetirVeyaOlustur(String eposta, String ad, String soyad) {
        return kullaniciRepository.findByEposta(eposta).orElseGet(() -> {
            Kullanici yeni = new Kullanici();
            yeni.setEposta(eposta);
            yeni.setAd(ad);
            yeni.setSoyad(soyad);
            yeni.setSifre(passwordEncoder.encode(UUID.randomUUID().toString()));
            yeni.setRol("MUSTERI");
            yeni.setAktifMi(true);
            return kullaniciRepository.save(yeni);
        });
    }

    /** KullaniciController'ın kullandığı yardımcı: bu e-posta daha önce kayıtlı mı? */
    @Transactional(readOnly = true)
    public boolean epostaKayitliMi(String eposta) {
        return eposta != null && kullaniciRepository.findByEposta(eposta).isPresent();
    }

    /** KullaniciController uyumluluğu: kayitOl ile aynı işi yapar (BCrypt + rol MUSTERI). */
    public Kullanici kullaniciKaydet(Kullanici kullanici) {
        return kayitOl(kullanici);
    }

    public Kullanici epostaIleGetir(String eposta) {
        return kullaniciRepository.findByEposta(eposta).orElse(null);
    }

    public Kullanici idIleGetir(Long id) {
        return kullaniciRepository.findById(id).orElse(null);
    }
}