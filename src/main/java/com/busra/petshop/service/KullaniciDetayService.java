package com.busra.petshop.service;

import com.busra.petshop.entity.Kullanici;
import com.busra.petshop.repository.KullaniciRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class KullaniciDetayService implements UserDetailsService {

    private final KullaniciRepository kullaniciRepository;

    public KullaniciDetayService(KullaniciRepository kullaniciRepository) {
        this.kullaniciRepository = kullaniciRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String eposta) throws UsernameNotFoundException {
        Kullanici kullanici = kullaniciRepository.findByEposta(eposta)
                .orElseThrow(() -> new UsernameNotFoundException("Kullanıcı bulunamadı: " + eposta));

        // roles() kendisi "ROLE_" ekler; veritabanında "ROLE_ADMIN" yazılmışsa hata vermesin
        String rol = kullanici.getRol() == null ? "MUSTERI" : kullanici.getRol().replaceFirst("^ROLE_", "");

        return User.builder()
                .username(kullanici.getEposta())
                .password(kullanici.getSifre())      // BCrypt hash
                .roles(rol)
                .disabled(!kullanici.isAktifMi())    // pasif hesap giriş yapamasın
                .build();
    }
}