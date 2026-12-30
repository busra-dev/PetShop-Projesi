package com.busra.petshop.config;

import com.busra.petshop.service.OAuthKullaniciIslemleri;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

@Configuration
@EnableWebSecurity
public class GuvenlikAyar {

    /** Mobil API: Bearer JWT kullanır, cookie oturumuna ve CSRF tokenına bağlı değildir. */
    @Bean
    @Order(1)
    public SecurityFilterChain apiFilterChain(HttpSecurity http) throws Exception {
        JwtGrantedAuthoritiesConverter roller = new JwtGrantedAuthoritiesConverter();
        roller.setAuthoritiesClaimName("roles");
        roller.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter jwtConverter = new JwtAuthenticationConverter();
        jwtConverter.setJwtGrantedAuthoritiesConverter(roller);

        http
            .securityMatcher("/api/**")
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(yetki -> yetki
                .requestMatchers("/api/auth/register", "/api/auth/login",
                        "/api/auth/refresh", "/api/auth/logout").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/urunler/**", "/api/kategoriler/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/danisman/sor").permitAll()
                .requestMatchers("/api/urunler/**", "/api/kategoriler/**").hasRole("ADMIN")
                .anyRequest().authenticated())
            .exceptionHandling(eh -> eh.authenticationEntryPoint(
                    new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
            .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtConverter)));
        return http.build();
    }

    @Bean
    @Order(2)
    public SecurityFilterChain filterChain(HttpSecurity http,
                                           ObjectProvider<ClientRegistrationRepository> oauthKayitlari,
                                           OAuthKullaniciIslemleri oauthIslemleri) throws Exception {
        http
            // CSRF AÇIK. Thymeleaf formlarında th:action kullanınca token otomatik eklenir.
            // Sadece herkese açık sohbet endpoint'i muaf.
            .csrf(csrf -> csrf
                .csrfTokenRequestHandler(csrfIstekIsleyici())
                .ignoringRequestMatchers("/api/danisman/sor", "/odeme/iyzico/callback",
                        "/odeme/iyzico/fraud-callback"))
            .authorizeHttpRequests(yetki -> yetki
                // Herkese açık sayfalar ve statik dosyalar
                .requestMatchers("/", "/login", "/uye-ol", "/error",
                        "/css/**", "/js/**", "/images/**", "/style.css", "/actuator/health",
                        "/odeme/iyzico/callback", "/odeme/iyzico/fraud-callback",
                        "/odeme/sonuc").permitAll()
                // Şifre sıfırlama, yasal metinler ve OAuth (Google/Facebook) uçları
                .requestMatchers("/parolami-unuttum", "/sifre-sifirla",
                        "/uyelik-sozlesmesi", "/kvkk", "/ticari-ileti-onayi",
                        "/oauth2/**", "/login/oauth2/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/urun/**", "/urunler/**").permitAll()

                // Herkese açık API: sadece OKUMA + AI danışman
                .requestMatchers(HttpMethod.GET, "/api/urunler/**", "/api/kategoriler/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/danisman/sor").permitAll()

                // Yönetici işlemleri
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers("/siparislerim").hasRole("MUSTERI")
                .requestMatchers(HttpMethod.POST, "/api/urunler/**", "/api/kategoriler/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/urunler/**", "/api/kategoriler/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/urunler/**", "/api/kategoriler/**").hasRole("ADMIN")

                // Sepet, sipariş, ödeme... geri kalan her şey giriş ister
                .anyRequest().authenticated()
            )
            // /api/** isteklerinde login sayfasına yönlendirme yerine 401 dön
            .exceptionHandling(eh -> eh.defaultAuthenticationEntryPointFor(
                    new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                    request -> request.getRequestURI().startsWith("/api/")))
            .formLogin(form -> form
                .loginPage("/login")
                .usernameParameter("email")
                .defaultSuccessUrl("/", true)
                .failureUrl("/login?error")
                .permitAll()
            )
            .logout(logout -> logout
                .logoutSuccessUrl("/")
                .permitAll()
            );

        // Google/Facebook ile giriş: yalnızca application.properties'te en az bir
        // spring.security.oauth2.client.registration.* tanımlıysa devreye girer
        if (oauthKayitlari.getIfAvailable() != null) {
            http.oauth2Login(oauth -> oauth
                .loginPage("/login")
                .userInfoEndpoint(bilgi -> bilgi
                    .userService(oauthIslemleri::oauth2KullaniciYukle)
                    .oidcUserService(oauthIslemleri::oidcKullaniciYukle))
                .defaultSuccessUrl("/", true)
                .failureUrl("/login?oauthHata")
            );
        }

        return http.build();
    }

    /**
     * CSRF jetonunu sayfa yazılmaya başlamadan ÖNCE oluşturur.
     * Varsayılan (gecikmeli) davranışta jeton, sayfanın ortasındaki ilk th:action formunda oluşturulur;
     * büyük sayfalarda yanıt o sırada çoktan gönderilmeye başlamış olduğundan oturum açılamaz
     * ("Cannot create a session after the response has been committed") ve sayfa yarım kalır.
     */
    private CsrfTokenRequestAttributeHandler csrfIstekIsleyici() {
        CsrfTokenRequestAttributeHandler isleyici = new CsrfTokenRequestAttributeHandler();
        isleyici.setCsrfRequestAttributeName(null); // jetonu her istekte hemen yükle
        return isleyici;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
