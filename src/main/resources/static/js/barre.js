// Barre du haut : recherche, notifications et menu du compte.
(() => {
    const champ = document.getElementById("recherche");
    const liste = document.getElementById("resultats");
    const menus = [...document.querySelectorAll("details.menu")];
    let attente, appel, actif = -1;

    function fermer() {
        clearTimeout(attente);
        appel?.abort();
        liste.hidden = true;
        actif = -1;
        champ.setAttribute("aria-expanded", "false");
        champ.removeAttribute("aria-activedescendant");
    }

    function ouvrir() {
        liste.hidden = false;
        champ.setAttribute("aria-expanded", "true");
    }

    function message(texte) {
        const p = document.createElement("p");
        p.textContent = texte;
        liste.replaceChildren(p);
        ouvrir();
    }

    function afficher(resultats) {
        actif = -1;
        champ.removeAttribute("aria-activedescendant");
        if (!resultats.length) {
            message("Aucun résultat.");
            return;
        }
        liste.replaceChildren(...resultats.map((resultat, i) => {
            const lien = document.createElement("a");
            lien.href = resultat.url;
            lien.id = "resultat-" + i;
            lien.setAttribute("role", "option");
            lien.setAttribute("aria-selected", "false");
            [["em", resultat.type], ["b", resultat.titre], ["small", resultat.detail]].forEach(([tag, texte]) => {
                const node = document.createElement(tag);
                node.textContent = texte;
                lien.append(node);
            });
            return lien;
        }));
        ouvrir();
    }

    async function chercher(texte) {
        appel?.abort();
        appel = new AbortController();
        try {
            const reponse = await fetch("/api/recherche?q=" + encodeURIComponent(texte), {
                headers: { Accept: "application/json" }, signal: appel.signal
            });
            if (!reponse.ok) throw new Error();
            afficher(await reponse.json());
        } catch (erreur) {
            if (erreur.name !== "AbortError") message("La recherche a échoué. Rechargez la page.");
        }
    }

    champ.addEventListener("input", () => {
        const texte = champ.value.trim();
        fermer();
        if (texte.length >= 2) attente = setTimeout(() => chercher(texte), 200);
    });

    champ.addEventListener("focus", () => {
        if (champ.value.trim().length >= 2 && liste.hidden) chercher(champ.value.trim());
    });

    champ.addEventListener("keydown", (event) => {
        const liens = liste.hidden ? [] : [...liste.querySelectorAll("a")];
        if (event.key === "Escape") {
            fermer();
        } else if (event.key === "Enter" && liens.length) {
            event.preventDefault();
            liens[Math.max(actif, 0)].click();
        } else if ((event.key === "ArrowDown" || event.key === "ArrowUp") && liens.length) {
            event.preventDefault();
            const pas = event.key === "ArrowDown" ? 1 : -1;
            actif = actif < 0 && pas < 0 ? liens.length - 1 : (actif + pas + liens.length) % liens.length;
            liens.forEach((lien, i) => lien.setAttribute("aria-selected", String(i === actif)));
            champ.setAttribute("aria-activedescendant", liens[actif].id);
            liens[actif].scrollIntoView({ block: "nearest" });
        }
    });

    // Un seul panneau ouvert à la fois ; clic à l'extérieur ou Échap pour fermer.
    menus.forEach((menu) => menu.addEventListener("toggle", () => {
        if (menu.open) menus.filter((autre) => autre !== menu).forEach((autre) => { autre.open = false; });
    }));
    document.addEventListener("click", (event) => {
        menus.filter((menu) => !menu.contains(event.target)).forEach((menu) => { menu.open = false; });
        if (!event.target.closest(".sr")) fermer();
    });
    document.addEventListener("keydown", (event) => {
        if (event.key !== "Escape") return;
        menus.filter((menu) => menu.open).forEach((menu) => {
            menu.open = false;
            menu.querySelector("summary").focus();
        });
    });

    // La notification peut mener à un bloc de la page déjà affichée : le panneau doit alors se refermer.
    document.querySelectorAll(".notifs a").forEach((lien) => lien.addEventListener("click", () => {
        lien.closest("details").open = false;
    }));

    // Ouvrir la cloche marque les notifications comme lues.
    const notifications = document.getElementById("menu-notifications");
    notifications.addEventListener("toggle", async () => {
        const pastille = notifications.querySelector(".pastille");
        if (!notifications.open || !pastille) return;
        const entete = document.querySelector('meta[name="_csrf_header"]').content;
        const jeton = document.querySelector('meta[name="_csrf"]').content;
        const reponse = await fetch("/notifications/lues", { method: "POST", headers: { [entete]: jeton } }).catch(() => null);
        if (reponse?.ok) {
            pastille.remove();
            notifications.querySelector("summary").setAttribute("aria-label", "Notifications");
        }
    });
})();
