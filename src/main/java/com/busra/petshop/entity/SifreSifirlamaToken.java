package com.busra.petshop.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Şifre sıfırlama bağlantısı için tek kullanımlık token.
 * Veritabanında token'ın kendisi değil SHA-256 özeti saklanır (veritabanı sızsa bile bağlantılar kullanılamaz).
 */
@Entity
@Table(name = "sifre_sifirlama_tokenlari")
public class SifreSifirlamaToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String tokenOzeti;

    @ManyToOne(optional = false)
    @JoinColumn(name = "kullanici_id", nullable = false)
    private Kullanici kullanici;

    @Column(nullable = false)
    private LocalDateTime sonKullanmaTarihi;

    private boolean kullanildi;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTokenOzeti() {
        return tokenOzeti;
    }

    public void setTokenOzeti(String tokenOzeti) {
        this.tokenOzeti = tokenOzeti;
    }

    public Kullanici getKullanici() {
        return kullanici;
    }

    public void setKullanici(Kullanici kullanici) {
        this.kullanici = kullanici;
    }

    public LocalDateTime getSonKullanmaTarihi() {
        return sonKullanmaTarihi;
    }

    public void setSonKullanmaTarihi(LocalDateTime sonKullanmaTarihi) {
        this.sonKullanmaTarihi = sonKullanmaTarihi;
    }

    public boolean isKullanildi() {
        return kullanildi;
    }

    public void setKullanildi(boolean kullanildi) {
        this.kullanildi = kullanildi;
    }
}