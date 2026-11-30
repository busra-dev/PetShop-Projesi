package com.busra.petshop.service;

import com.busra.petshop.entity.Kullanici;
import com.busra.petshop.service.KullaniciService;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Google / Facebook ile giriş yapan kişiyi PetShop kullanıcısına bağlar:
 *  - e-posta ile kayıtlı kullanıcı varsa onu kullanır, yoksa MUSTERI olarak yeni hesap açar
 *  - Principal.getName() artık e-postayı döndürür; böylece sepet/sipariş kodu form girişiyle aynı çalışır
 *  - OAuth ile girişte ADMIN yetkisi VERİLMEZ (yönetici e-posta + şifreyle girmelidir)
 */
@Component
public class OAuthKullaniciIslemleri {

    private final KullaniciService kullaniciService;
    private final DefaultOAuth2UserService oauth2Servisi = new DefaultOAuth2UserService();
    private final OidcUserService oidcServisi = new OidcUserService();

    public OAuthKullaniciIslemleri(KullaniciService kullaniciService) {
        this.kullaniciService = kullaniciService;
    }

    /** Facebook gibi düz OAuth2 sağlayıcıları. */
    public OAuth2User oauth2KullaniciYukle(OAuth2UserRequest istek) throws OAuth2AuthenticationException {
        OAuth2User disKullanici = oauth2Servisi.loadUser(istek);
        Map<String, Object> nitelikler = new HashMap<>(disKullanici.getAttributes());

        // Facebook yalnızca doğrulanmış e-postaları döndürür; e-posta yoksa giriş reddedilir
        hesabiHazirla(metin(nitelikler.get("email")), true, metin(nitelikler.get("name")), null, null);
        return new DefaultOAuth2User(yetkiler(), nitelikler, "email");
    }

    /** Google (OpenID Connect). */
    public OidcUser oidcKullaniciYukle(OidcUserRequest istek) throws OAuth2AuthenticationException {
        OidcUser oidc = oidcServisi.loadUser(istek);

        hesabiHazirla(oidc.getEmail(), Boolean.TRUE.equals(oidc.getEmailVerified()),
                oidc.getFullName(), oidc.getGivenName(), oidc.getFamilyName());
        return new DefaultOidcUser(yetkiler(), oidc.getIdToken(), oidc.getUserInfo(), "email");
    }

    private void hesabiHazirla(String eposta, boolean epostaDogrulandi, String adSoyad, String ad, String soyad) {
        if (eposta == null || eposta.isBlank()) {
            throw hata("eposta_yok", "Sağlayıcı e-posta adresinizi paylaşmadı.");
        }
        if (!epostaDogrulandi) {
            throw hata("eposta_dogrulanmamis", "E-posta adresiniz sağlayıcıda doğrulanmamış.");
        }

        if (ad == null || ad.isBlank()) {
            if (adSoyad == null || adSoyad.isBlank()) {
                ad = "Müşteri";
                soyad = "";
            } else {
                String temiz = adSoyad.trim();
                int bosluk = temiz.lastIndexOf(' ');
                ad = bosluk > 0 ? temiz.substring(0, bosluk) : temiz;
                soyad = bosluk > 0 ? temiz.substring(bosluk + 1) : "";
            }
        }

        Kullanici kullanici = kullaniciService.oauthKullaniciGetirVeyaOlustur(eposta.trim(), ad, soyad == null ? "" : soyad);
        if (!kullanici.isAktifMi()) {
            throw hata("hesap_pasif", "Hesabınız pasif durumda.");
        }
    }

    private List<GrantedAuthority> yetkiler() {
        return List.of(new SimpleGrantedAuthority("ROLE_MUSTERI"));
    }

    private OAuth2AuthenticationException hata(String kod, String aciklama) {
        return new OAuth2AuthenticationException(new OAuth2Error(kod), aciklama);
    }

    private static String metin(Object nesne) {
        return nesne == null ? null : nesne.toString();
    }
}