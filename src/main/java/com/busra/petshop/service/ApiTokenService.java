package com.busra.petshop.service;

import com.busra.petshop.dto.ApiKimlikYanit;
import com.busra.petshop.entity.ApiYenilemeTokeni;
import com.busra.petshop.entity.Kullanici;
import com.busra.petshop.repository.ApiYenilemeTokeniRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class ApiTokenService {
    private final JwtEncoder encoder;
    private final long expirationSeconds;
    private final long refreshExpirationSeconds;
    private final ApiYenilemeTokeniRepository refreshRepository;
    private static final SecureRandom RANDOM = new SecureRandom();

    public ApiTokenService(JwtEncoder encoder,
                           ApiYenilemeTokeniRepository refreshRepository,
                           @Value("${petshop.security.jwt-expiration-seconds:900}") long expirationSeconds,
                           @Value("${petshop.security.refresh-expiration-seconds:2592000}") long refreshExpirationSeconds) {
        this.encoder = encoder;
        this.expirationSeconds = expirationSeconds;
        this.refreshRepository = refreshRepository;
        this.refreshExpirationSeconds = refreshExpirationSeconds;
    }

    @Transactional
    public ApiKimlikYanit tokenOlustur(Kullanici kullanici) {
        refreshRepository.deleteBySonaErmeZamaniBefore(Instant.now());
        String refreshToken = yeniYenilemeTokeni(kullanici);
        return yanitOlustur(kullanici, refreshToken);
    }

    @Transactional
    public Optional<ApiKimlikYanit> yenile(String hamToken) {
        if (hamToken == null || hamToken.isBlank()) {
            return Optional.empty();
        }
        ApiYenilemeTokeni eski = refreshRepository.ozetIleKilitliGetir(ozetle(hamToken)).orElse(null);
        if (eski == null) {
            return Optional.empty();
        }
        Instant now = Instant.now();
        Kullanici kullanici = eski.getKullanici();
        if (eski.isIptalEdildi() || !eski.getSonaErmeZamani().isAfter(now) || !kullanici.isAktifMi()) {
            eski.setIptalEdildi(true);
            return Optional.empty();
        }
        // Tek kullanımlık döndürme. Eşzamanlı iki yenilemeden yalnızca biri başarılı olur.
        eski.setIptalEdildi(true);
        String yeniToken = yeniYenilemeTokeni(kullanici);
        return Optional.of(yanitOlustur(kullanici, yeniToken));
    }

    @Transactional
    public void iptalEt(String hamToken) {
        if (hamToken == null || hamToken.isBlank()) {
            return;
        }
        refreshRepository.ozetIleKilitliGetir(ozetle(hamToken))
                .ifPresent(token -> token.setIptalEdildi(true));
    }

    private ApiKimlikYanit yanitOlustur(Kullanici kullanici, String refreshToken) {
        Instant now = Instant.now();
        String rol = kullanici.getRol().toUpperCase(Locale.ROOT);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("petshop-api")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(expirationSeconds))
                .subject(kullanici.getEposta())
                .claim("roles", List.of(rol))
                .build();
        String token = encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new ApiKimlikYanit(token, "Bearer", expirationSeconds,
                refreshToken, refreshExpirationSeconds,
                new ApiKimlikYanit.KullaniciOzet(kullanici.getId(), kullanici.getAd(),
                        kullanici.getSoyad(), kullanici.getEposta(), rol));
    }

    private String yeniYenilemeTokeni(Kullanici kullanici) {
        byte[] rastgele = new byte[32];
        RANDOM.nextBytes(rastgele);
        String hamToken = Base64.getUrlEncoder().withoutPadding().encodeToString(rastgele);
        ApiYenilemeTokeni kayit = new ApiYenilemeTokeni();
        kayit.setTokenOzeti(ozetle(hamToken));
        kayit.setKullanici(kullanici);
        kayit.setSonaErmeZamani(Instant.now().plusSeconds(refreshExpirationSeconds));
        kayit.setIptalEdildi(false);
        refreshRepository.save(kayit);
        return hamToken;
    }

    private String ozetle(String token) {
        try {
            byte[] ozet = MessageDigest.getInstance("SHA-256").digest(token.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(ozet);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 desteklenmiyor.", e);
        }
    }
}
