package com.busra.petshop.controller;

import com.busra.petshop.dto.ApiKimlikIstek;
import com.busra.petshop.dto.ApiKimlikYanit;
import com.busra.petshop.dto.ApiYenilemeIstek;
import com.busra.petshop.entity.Kullanici;
import com.busra.petshop.service.ApiTokenService;
import com.busra.petshop.service.KullaniciService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
public class ApiKimlikController {
    private final KullaniciService kullaniciService;
    private final PasswordEncoder passwordEncoder;
    private final ApiTokenService tokenService;

    public ApiKimlikController(KullaniciService kullaniciService, PasswordEncoder passwordEncoder,
                               ApiTokenService tokenService) {
        this.kullaniciService = kullaniciService;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

    @PostMapping("/register")
    public ResponseEntity<?> kayitOl(@Valid @RequestBody ApiKimlikIstek istek) {
        Kullanici yeni = new Kullanici();
        yeni.setEposta(epostaNormalizeEt(istek.getEposta()));
        yeni.setSifre(istek.getSifre());
        yeni.setAd(istek.getAd() == null ? "" : istek.getAd().trim());
        yeni.setSoyad(istek.getSoyad() == null ? "" : istek.getSoyad().trim());
        try {
            Kullanici kayitli = kullaniciService.kayitOl(yeni);
            return ResponseEntity.status(HttpStatus.CREATED).body(tokenService.tokenOlustur(kayitli));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("hata", e.getMessage()));
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> girisYap(@Valid @RequestBody ApiKimlikIstek istek) {
        Kullanici kullanici = kullaniciService.epostaIleGetir(epostaNormalizeEt(istek.getEposta()));
        if (kullanici == null || !kullanici.isAktifMi()
                || !passwordEncoder.matches(istek.getSifre(), kullanici.getSifre())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("hata", "E-posta veya şifre hatalı."));
        }
        return ResponseEntity.ok(tokenService.tokenOlustur(kullanici));
    }

    @GetMapping("/me")
    public ResponseEntity<?> profil(Principal principal) {
        Kullanici kullanici = principal == null ? null : kullaniciService.epostaIleGetir(principal.getName());
        if (kullanici == null || !kullanici.isAktifMi()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(new ApiKimlikYanit.KullaniciOzet(kullanici.getId(), kullanici.getAd(),
                kullanici.getSoyad(), kullanici.getEposta(), kullanici.getRol()));
    }

    @PostMapping("/refresh")
    public ResponseEntity<?> yenile(@Valid @RequestBody ApiYenilemeIstek istek) {
        Optional<ApiKimlikYanit> yanit = tokenService.yenile(istek.refreshToken());
        return yanit.<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("hata", "Yenileme tokenı geçersiz veya süresi dolmuş.")));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> cikis(@Valid @RequestBody ApiYenilemeIstek istek) {
        tokenService.iptalEt(istek.refreshToken());
        return ResponseEntity.noContent().build();
    }

    private String epostaNormalizeEt(String eposta) {
        return eposta == null ? "" : eposta.trim().toLowerCase(Locale.ROOT);
    }
}
