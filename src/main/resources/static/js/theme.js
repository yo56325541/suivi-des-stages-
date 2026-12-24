// Thème clair ou sombre. Chargé dans <head> pour éviter un flash blanc à l'ouverture de la page.
(() => {
    const CLE = "theme";
    const systeme = matchMedia("(prefers-color-scheme: dark)");

    function choisi() {
        try { return localStorage.getItem(CLE); } catch { return null; }
    }

    function appliquer() {
        const sombre = (choisi() || (systeme.matches ? "dark" : "light")) === "dark";
        document.documentElement.dataset.theme = sombre ? "dark" : "light";
        document.querySelectorAll("[data-theme-bascule]").forEach((bouton) => {
            bouton.setAttribute("aria-pressed", String(sombre));
            bouton.title = sombre ? "Passer en mode clair" : "Passer en mode sombre";
        });
    }

    appliquer();
    document.addEventListener("DOMContentLoaded", appliquer);
    systeme.addEventListener("change", appliquer);
    addEventListener("storage", appliquer);
    document.addEventListener("click", (event) => {
        if (!event.target.closest("[data-theme-bascule]")) return;
        const nouveau = document.documentElement.dataset.theme === "dark" ? "light" : "dark";
        try { localStorage.setItem(CLE, nouveau); } catch { /* choix valable pour cette page seulement */ }
        appliquer();
        document.documentElement.dataset.theme = nouveau;
    });
})();
