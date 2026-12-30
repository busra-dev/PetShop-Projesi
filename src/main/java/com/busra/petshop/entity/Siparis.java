package com.busra.petshop.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "siparisler")

public class Siparis {

    public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public LocalDateTime getSiparisTarihi() {
		return siparisTarihi;
	}

	public void setSiparisTarihi(LocalDateTime siparisTarihi) {
		this.siparisTarihi = siparisTarihi;
	}

	public double getToplamTutar() {
		return toplamTutar;
	}

	public void setToplamTutar(double toplamTutar) {
		this.toplamTutar = toplamTutar;
	}

	public String getSiparisDurumu() {
		return siparisDurumu;
	}

	public void setSiparisDurumu(String siparisDurumu) {
		this.siparisDurumu = siparisDurumu;
	}

	public Kullanici getKullanici() {
		return kullanici;
	}

	public void setKullanici(Kullanici kullanici) {
		this.kullanici = kullanici;
	}

	public List<SiparisDetay> getSiparisDetaylari() {
		return siparisDetaylari;
	}

	public void setSiparisDetaylari(List<SiparisDetay> siparisDetaylari) {
		this.siparisDetaylari = siparisDetaylari;
	}

	@Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime siparisTarihi = LocalDateTime.now();

    private double toplamTutar;

    // Hazırlanıyor, Kargoya Verildi, Teslim Edildi vb.
    private String siparisDurumu;

    @ManyToOne
    @JoinColumn(name = "kullanici_id", nullable = false)
    private Kullanici kullanici;

    @OneToMany(mappedBy = "siparis", cascade = CascadeType.ALL)
    private List<SiparisDetay> siparisDetaylari;

    @Column(length = 128, unique = true)
    private String iyzicoToken;

    @Column(length = 64)
    private String iyzicoPaymentId;

    @Column(length = 1000)
    private String teslimatAdresi;

    public String getIyzicoToken() { return iyzicoToken; }
    public void setIyzicoToken(String iyzicoToken) { this.iyzicoToken = iyzicoToken; }
    public String getIyzicoPaymentId() { return iyzicoPaymentId; }
    public void setIyzicoPaymentId(String iyzicoPaymentId) { this.iyzicoPaymentId = iyzicoPaymentId; }
    public String getTeslimatAdresi() { return teslimatAdresi; }
    public void setTeslimatAdresi(String teslimatAdresi) { this.teslimatAdresi = teslimatAdresi; }
}
