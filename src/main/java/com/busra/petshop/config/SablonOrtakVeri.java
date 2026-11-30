package com.busra.petshop.config;

import com.busra.petshop.entity.Kullanici;
import com.busra.petshop.service.KategoriMenuService;
import com.busra.petshop.service.KullaniciService;
import com.busra.petshop.service.SepetService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.security.Principal;

/**
 * Her sayfanın (Thymeleaf şablonunun) başlığı için gereken değerleri tüm sayfalara otomatik ekler:
 * girisYapildi, sepetAdet (giriş/çıkış butonu, sepet rozeti) ve menuKategorileri (kategori açılır menüsü).
 * REST (/api/**) yanıtlarına dokunmaz.
 */
@Configuration
public class SablonOrtakVeri implements WebMvcConfigurer, HandlerInterceptor {

    private final KullaniciService kullaniciService;
    private final SepetService sepetService;
    private final KategoriMenuService menuService;

    public SablonOrtakVeri(@Lazy KullaniciService kullaniciService,
                           @Lazy SepetService sepetService,
                           @Lazy KategoriMenuService menuService) {
        this.kullaniciService = kullaniciService;
        this.sepetService = sepetService;
        this.menuService = menuService;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(this)
                .excludePathPatterns("/css/**", "/js/**", "/images/**", "/api/**", "/error");
    }

    @Override
    public void postHandle(HttpServletRequest request, HttpServletResponse response,
                           Object handler, ModelAndView modelAndView) {
        if (modelAndView == null || !modelAndView.hasView()) {
            return;
        }
        String gorunum = modelAndView.getViewName();
        if (gorunum == null || gorunum.startsWith("redirect:") || gorunum.startsWith("forward:")) {
            return;
        }

        Principal principal = request.getUserPrincipal();
        boolean girisYapildi = principal != null;
        int sepetAdet = 0;
        if (girisYapildi) {
            Kullanici kullanici = kullaniciService.epostaIleGetir(principal.getName());
            if (kullanici != null) {
                sepetAdet = sepetService.sepetAdetiGetir(kullanici);
            }
        }
        modelAndView.addObject("girisYapildi", girisYapildi);
        modelAndView.addObject("sepetAdet", sepetAdet);
        modelAndView.addObject("menuKategorileri", menuService.menuyuGetir()); // başlıktaki kategori menüsü
    }
}