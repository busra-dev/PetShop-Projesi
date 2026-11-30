package com.busra.petshop.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Üye Ol sayfasındaki sözleşme / KVKK / ticari ileti metinleri (yasal-metin.html). */
@Controller
public class YasalMetinController {

    @GetMapping("/uyelik-sozlesmesi")
    public String uyelikSozlesmesi(Model model) {
        model.addAttribute("sayfa", "sozlesme");
        model.addAttribute("baslik", "Üyelik Sözleşmesi");
        return "yasal-metin";
    }

    @GetMapping("/kvkk")
    public String kvkk(Model model) {
        model.addAttribute("sayfa", "kvkk");
        model.addAttribute("baslik", "KVKK Aydınlatma Metni");
        return "yasal-metin";
    }

    @GetMapping("/ticari-ileti-onayi")
    public String ticariIleti(Model model) {
        model.addAttribute("sayfa", "ticari");
        model.addAttribute("baslik", "Ticari Elektronik İleti Onayı");
        return "yasal-metin";
    }
}