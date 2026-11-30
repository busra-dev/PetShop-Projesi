// PetShop - Üye Girişi / Üye Ol sayfaları
// Konum: src/main/resources/static/js/auth.js
(function () {
    // Şifre göster / gizle (göz ikonu)
    document.querySelectorAll('[data-goz]').forEach(function (dugme) {
        dugme.addEventListener('click', function () {
            var girdi = dugme.parentElement.querySelector('input');
            var gizliydi = girdi.type === 'password';
            girdi.type = gizliydi ? 'text' : 'password';
            dugme.querySelector('i').className = gizliydi ? 'fa-regular fa-eye-slash' : 'fa-regular fa-eye';
            dugme.setAttribute('aria-label', gizliydi ? 'Şifreyi gizle' : 'Şifreyi göster');
        });
    });

    // Henüz aktif olmayan özellikler (Google/Facebook girişi, şifre sıfırlama, metin sayfaları)
    var kutu = document.getElementById('yakinda-bildirim');
    document.querySelectorAll('[data-yakinda]').forEach(function (eleman) {
        eleman.addEventListener('click', function (olay) {
            // Gerçek bir bağlantıysa (ör. /oauth2/authorization/google) engelleme
            if (eleman.tagName === 'A' && eleman.getAttribute('href') !== '#') { return; }
            olay.preventDefault();
            if (!kutu) { return; }
            kutu.textContent = eleman.getAttribute('data-yakinda');
            kutu.hidden = false;
            kutu.scrollIntoView({ behavior: 'smooth', block: 'center' });
        });
    });
})();