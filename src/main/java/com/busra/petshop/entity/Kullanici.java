package com.busra.petshop.entity;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;


@Entity
@Table(name = "kullanicilar")

public class Kullanici {

    public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getAd() {
		return ad;
	}

	public void setAd(String ad) {
		this.ad = ad;
	}

	public String getSoyad() {
		return soyad;
	}

	public void setSoyad(String soyad) {
		this.soyad = soyad;
	}

	public String getEposta() {
		return eposta;
	}

	public void setEposta(String eposta) {
		this.eposta = eposta;
	}

	public String getSifre() {
		return sifre;
	}

	public void setSifre(String sifre) {
		this.sifre = sifre;
	}

	public String getTelefon() {
		return telefon;
	}

	public void setTelefon(String telefon) {
		this.telefon = telefon;
	}

	public String getAdres() {
		return adres;
	}

	public void setAdres(String adres) {
		this.adres = adres;
	}

	public String getRol() {
		return rol;
	}

	public void setRol(String rol) {
		this.rol = rol;
	}

	public boolean isAktifMi() {
		return aktifMi;
	}

	public void setAktifMi(boolean aktifMi) {
		this.aktifMi = aktifMi;
	}

	@Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String ad;

    @Column(nullable = false)
    private String soyad;

    @Column(nullable = false, unique = true)
    private String eposta;

    @Column(nullable = false)
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) // JSON yanıtlarında şifre (hash) dönmesin
    private String sifre;

    private String telefon;

    @Column(length = 500)
    private String adres;

    // MUSTERI veya ADMIN
    @Column(nullable = false)
    private String rol;

    private boolean aktifMi = true;

    // Üye Ol formundaki "Ticari Elektronik İleti Onayı" (isteğe bağlı, varsayılan: onay yok)
    private boolean ticariIletiOnayi;

    public boolean isTicariIletiOnayi() {
        return ticariIletiOnayi;
    }

    public void setTicariIletiOnayi(boolean ticariIletiOnayi) {
        this.ticariIletiOnayi = ticariIletiOnayi;
    }
}