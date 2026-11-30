package com.busra.petshop.entity;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "sepetler")

public class Sepet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Her kullanıcının 1 aktif sepeti olur
    @OneToOne
    @JoinColumn(name = "kullanici_id", nullable = false)
    private Kullanici kullanici;

    private double toplamTutar;

    @OneToMany(mappedBy = "sepet", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<SepetUrun> sepetUrunleri = new ArrayList<>();

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public Kullanici getKullanici() {
		return kullanici;
	}

	public void setKullanici(Kullanici kullanici) {
		this.kullanici = kullanici;
	}

	public double getToplamTutar() {
		return toplamTutar;
	}

	public void setToplamTutar(double toplamTutar) {
		this.toplamTutar = toplamTutar;
	}

	public List<SepetUrun> getSepetUrunleri() {
		return sepetUrunleri;
	}

	public void setSepetUrunleri(List<SepetUrun> sepetUrunleri) {
		this.sepetUrunleri = sepetUrunleri;
	}
}