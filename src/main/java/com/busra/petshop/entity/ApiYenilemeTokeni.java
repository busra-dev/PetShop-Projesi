package com.busra.petshop.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "api_yenileme_tokenlari", indexes = {
        @Index(name = "idx_api_yenileme_kullanici", columnList = "kullanici_id")
})
public class ApiYenilemeTokeni {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String tokenOzeti;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "kullanici_id", nullable = false)
    private Kullanici kullanici;

    @Column(nullable = false)
    private Instant sonaErmeZamani;

    @Column(nullable = false)
    private boolean iptalEdildi;

    public Long getId() { return id; }
    public String getTokenOzeti() { return tokenOzeti; }
    public void setTokenOzeti(String tokenOzeti) { this.tokenOzeti = tokenOzeti; }
    public Kullanici getKullanici() { return kullanici; }
    public void setKullanici(Kullanici kullanici) { this.kullanici = kullanici; }
    public Instant getSonaErmeZamani() { return sonaErmeZamani; }
    public void setSonaErmeZamani(Instant sonaErmeZamani) { this.sonaErmeZamani = sonaErmeZamani; }
    public boolean isIptalEdildi() { return iptalEdildi; }
    public void setIptalEdildi(boolean iptalEdildi) { this.iptalEdildi = iptalEdildi; }
}
