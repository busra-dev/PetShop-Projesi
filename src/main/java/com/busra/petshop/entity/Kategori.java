package com.busra.petshop.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.util.List;

@Entity
@Table(name = "kategoriler")

public class Kategori {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String kategoriAdi;

    private String aciklama;

    // Üst kategori: boşsa ana kategoridir (Kedi, Köpek, Kuş...), doluysa alt kategoridir (Kedi Mamaları...)
    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "ust_kategori_id")
    private Kategori ustKategori;

    // Menüde gösterilecek FontAwesome ikonu (örn. fa-cat). Boşsa kategori adından tahmin edilir.
    private String ikon;

    // Menüdeki sıra (küçük olan önce)
    private int menuSirasi;

    // Kategori bannerı: ana sayfada ve kategori sayfasının üstünde gösterilir (örn. /gorseller/banner-kedi.jpg)
    @Column(length = 500)
    private String bannerUrl;

    // Bir kategorinin birden fazla ürünü olabilir
    // cascade KALDIRILDI: kategori silinince ürünlerin sessizce silinmesini engeller
    @JsonIgnore // Urun <-> Kategori JSON sonsuz döngüsünü keser
    @OneToMany(mappedBy = "kategori")
    private List<Urun> urunler;

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getKategoriAdi() {
		return kategoriAdi;
	}

	public void setKategoriAdi(String kategoriAdi) {
		this.kategoriAdi = kategoriAdi;
	}

	public String getAciklama() {
		return aciklama;
	}

	public void setAciklama(String aciklama) {
		this.aciklama = aciklama;
	}

	public List<Urun> getUrunler() {
		return urunler;
	}

	public void setUrunler(List<Urun> urunler) {
		this.urunler = urunler;
	}

	public Kategori getUstKategori() {
		return ustKategori;
	}

	public void setUstKategori(Kategori ustKategori) {
		this.ustKategori = ustKategori;
	}

	public String getIkon() {
		return ikon;
	}

	public void setIkon(String ikon) {
		this.ikon = ikon;
	}

	public int getMenuSirasi() {
		return menuSirasi;
	}

	public void setMenuSirasi(int menuSirasi) {
		this.menuSirasi = menuSirasi;
	}

	public String getBannerUrl() {
		return bannerUrl;
	}

	public void setBannerUrl(String bannerUrl) {
		this.bannerUrl = bannerUrl;
	}
}