package com.busra.petshop;

import com.busra.petshop.dto.ApiKimlikYanit;
import com.busra.petshop.entity.ApiYenilemeTokeni;
import com.busra.petshop.entity.Kullanici;
import com.busra.petshop.repository.ApiYenilemeTokeniRepository;
import com.busra.petshop.service.ApiTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.HexFormat;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApiTokenServiceTest {
    private static final SecretKey KEY = new SecretKeySpec(
            "test-secret-that-is-long-enough-for-hmac-sha256".getBytes(StandardCharsets.UTF_8), "HmacSHA256");

    @Test
    void accessTokenSureVeKullaniciBilgileriniIcerirYenilemeTokeniTekKullanimlidir() throws Exception {
        Map<String, ApiYenilemeTokeni> kayitlar = new ConcurrentHashMap<>();
        ApiYenilemeTokeniRepository repository = (ApiYenilemeTokeniRepository) Proxy.newProxyInstance(
                ApiYenilemeTokeniRepository.class.getClassLoader(),
                new Class<?>[]{ApiYenilemeTokeniRepository.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "deleteBySonaErmeZamaniBefore" -> 0L;
                    case "save" -> {
                        ApiYenilemeTokeni kayit = (ApiYenilemeTokeni) args[0];
                        kayitlar.put(kayit.getTokenOzeti(), kayit);
                        yield kayit;
                    }
                    case "ozetIleKilitliGetir" -> Optional.ofNullable(kayitlar.get((String) args[0]));
                    case "toString" -> "InMemoryApiYenilemeTokeniRepository";
                    default -> throw new UnsupportedOperationException(method.getName());
                });
        ApiTokenService service = new ApiTokenService(
                new NimbusJwtEncoder(new ImmutableSecret<>(KEY)), repository, 900, 2_592_000);

        Kullanici kullanici = new Kullanici();
        kullanici.setId(7L);
        kullanici.setEposta("mobil@example.com");
        kullanici.setAd("Ada");
        kullanici.setSoyad("Test");
        kullanici.setRol("MUSTERI");
        kullanici.setAktifMi(true);

        ApiKimlikYanit ilk = service.tokenOlustur(kullanici);
        JwtDecoder decoder = NimbusJwtDecoder.withSecretKey(KEY).macAlgorithm(MacAlgorithm.HS256).build();
        var access = decoder.decode(ilk.accessToken());
        assertEquals("mobil@example.com", access.getSubject());
        assertEquals(900, ilk.expiresIn());
        assertEquals(2_592_000, ilk.refreshExpiresIn());
        assertEquals("MUSTERI", access.getClaimAsStringList("roles").get(0));

        ApiYenilemeTokeni eskiKayit = kayitlar.get(ozet(ilk.refreshToken()));
        ApiKimlikYanit yenilenmis = service.yenile(ilk.refreshToken()).orElseThrow();
        assertTrue(eskiKayit.isIptalEdildi());
        assertNotEquals(ilk.refreshToken(), yenilenmis.refreshToken());
        assertEquals("mobil@example.com", decoder.decode(yenilenmis.accessToken()).getSubject());

        assertFalse(service.yenile(ilk.refreshToken()).isPresent());
        assertTrue(eskiKayit.isIptalEdildi());

        ApiYenilemeTokeni yeniKayit = kayitlar.get(ozet(yenilenmis.refreshToken()));
        service.iptalEt(yenilenmis.refreshToken());
        assertTrue(yeniKayit.isIptalEdildi());
    }

    private String ozet(String token) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(token.getBytes(StandardCharsets.UTF_8)));
    }
}
