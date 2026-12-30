package com.busra.petshop.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class OdemeBilgisiFormu {
    @NotBlank @Size(max = 50)
    private String ad;
    @NotBlank @Size(max = 50)
    private String soyad;
    @NotBlank @Email @Size(max = 254)
    private String eposta;
    @NotBlank @Pattern(regexp = "^\\+?[0-9 ()-]{10,20}$")
    private String telefon;
    @NotBlank @Pattern(regexp = "^[0-9]{11}$")
    private String kimlikNumarasi;
    @NotBlank @Size(max = 80)
    private String il;
    @NotBlank @Size(max = 80)
    private String ulke = "Turkey";
    @NotBlank @Size(max = 500)
    private String adres;
    @NotBlank @Size(max = 20)
    private String postaKodu;

    public String getAd() { return ad; }
    public void setAd(String ad) { this.ad = ad; }
    public String getSoyad() { return soyad; }
    public void setSoyad(String soyad) { this.soyad = soyad; }
    public String getEposta() { return eposta; }
    public void setEposta(String eposta) { this.eposta = eposta; }
    public String getTelefon() { return telefon; }
    public void setTelefon(String telefon) { this.telefon = telefon; }
    public String getKimlikNumarasi() { return kimlikNumarasi; }
    public void setKimlikNumarasi(String kimlikNumarasi) { this.kimlikNumarasi = kimlikNumarasi; }
    public String getIl() { return il; }
    public void setIl(String il) { this.il = il; }
    public String getUlke() { return ulke; }
    public void setUlke(String ulke) { this.ulke = ulke; }
    public String getAdres() { return adres; }
    public void setAdres(String adres) { this.adres = adres; }
    public String getPostaKodu() { return postaKodu; }
    public void setPostaKodu(String postaKodu) { this.postaKodu = postaKodu; }
}
