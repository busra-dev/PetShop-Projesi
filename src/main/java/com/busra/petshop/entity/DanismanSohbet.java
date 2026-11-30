package com.busra.petshop.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "danisman_sohbetleri")

public class DanismanSohbet {

    public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getKullaniciMesaji() {
		return kullaniciMesaji;
	}

	public void setKullaniciMesaji(String kullaniciMesaji) {
		this.kullaniciMesaji = kullaniciMesaji;
	}

	public String getAiCevabi() {
		return aiCevabi;
	}

	public void setAiCevabi(String aiCevabi) {
		this.aiCevabi = aiCevabi;
	}

	public LocalDateTime getSohbetTarihi() {
		return sohbetTarihi;
	}

	public void setSohbetTarihi(LocalDateTime sohbetTarihi) {
		this.sohbetTarihi = sohbetTarihi;
	}

	public Kullanici getKullanici() {
		return kullanici;
	}

	public void setKullanici(Kullanici kullanici) {
		this.kullanici = kullanici;
	}

	public Urun getOnerilenUrun() {
		return onerilenUrun;
	}

	public void setOnerilenUrun(Urun onerilenUrun) {
		this.onerilenUrun = onerilenUrun;
	}

	@Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 1000, nullable = false)
    private String kullaniciMesaji;

    @Column(length = 2000, nullable = false)
    private String aiCevabi;

    private LocalDateTime sohbetTarihi = LocalDateTime.now();

    @ManyToOne
    @JoinColumn(name = "kullanici_id")
    private Kullanici kullanici;

    // Önerilen ürün varsa bağlantısı
    @ManyToOne
    @JoinColumn(name = "onerilen_urun_id")
    private Urun onerilenUrun;
}