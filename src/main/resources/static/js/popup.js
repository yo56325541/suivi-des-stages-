// Fenêtres popup de toute l'application.
//   <button data-popup="id">              ouvre <dialog id="id">
//   <dialog data-ouvrir="true">           s'ouvre au chargement (modification, erreur de saisie)
//   <dialog data-retour="/url">           revient à cette page à la fermeture
//   <form data-confirmer="Question ?">    demande confirmation avant l'envoi
window.popup = (() => {
    const CROIX = '<svg class="i" viewBox="0 0 24 24" aria-hidden="true"><path d="M6 6l12 12M18 6L6 18"></path></svg>';

    function ouvrir(dialogue) {
        if (dialogue.open) return;
        dialogue.showModal();
        const champs = [...dialogue.querySelectorAll("input:not([type=hidden]), select, textarea")];
        const enErreur = champs.find((champ) => {
            const suivant = (champ.closest("label") || champ).nextElementSibling;
            return suivant?.tagName === "SMALL" && suivant.textContent.trim();
        });
        (enErreur || champs[0])?.focus();
    }

    /** Crée une popup à la volée ; elle est retirée de la page à sa fermeture. */
    function creer(titre, contenu, classe = "") {
        const dialogue = document.createElement("dialog");
        dialogue.className = "popup " + classe;
        const tete = document.createElement("div");
        tete.className = "popup-tete";
        const h2 = document.createElement("h2");
        h2.id = "popup-titre-" + Date.now();
        h2.textContent = titre;
        dialogue.setAttribute("aria-labelledby", h2.id);
        const fermer = document.createElement("button");
        fermer.type = "button";
        fermer.className = "popup-fermer";
        fermer.dataset.fermer = "";
        fermer.setAttribute("aria-label", "Fermer");
        fermer.innerHTML = CROIX;
        tete.append(h2, fermer);
        dialogue.append(tete, contenu);
        dialogue.addEventListener("close", () => dialogue.remove());
        document.body.append(dialogue);
        ouvrir(dialogue);
        return dialogue;
    }

    function confirmer(question, action = "Supprimer") {
        return new Promise((resolve) => {
            const actions = document.createElement("div");
            actions.className = "popup-actions";
            const non = document.createElement("button");
            non.type = "button";
            non.className = "btn-ghost";
            non.dataset.fermer = "";
            non.textContent = "Annuler";
            const oui = document.createElement("button");
            oui.type = "button";
            oui.textContent = action;
            if (action === "Supprimer" || action === "Retirer") oui.className = "btn-danger";
            actions.append(non, oui);
            const dialogue = creer(question, actions, "popup-petite");
            oui.addEventListener("click", () => { resolve(true); dialogue.close(); });
            dialogue.addEventListener("close", () => resolve(false));
            non.focus();
        });
    }

    document.addEventListener("click", (event) => {
        const fermer = event.target.closest("[data-fermer]");
        if (fermer) {
            fermer.closest("dialog").close();
            return;
        }
        const bouton = event.target.closest("[data-popup]");
        if (!bouton) return;
        const dialogue = document.getElementById(bouton.dataset.popup);
        // Une même popup peut servir à plusieurs lignes : le bouton fournit alors l'adresse et les textes.
        if (bouton.dataset.action) {
            const formulaire = dialogue.querySelector("form");
            formulaire.reset();
            formulaire.action = bouton.dataset.action;
            formulaire.elements.statut.value = bouton.dataset.statut;
            dialogue.querySelector("h2").textContent = bouton.dataset.titre;
            formulaire.querySelector("[type=submit]").textContent = bouton.textContent;
        }
        ouvrir(dialogue);
    });

    document.addEventListener("submit", async (event) => {
        const formulaire = event.target;
        if (!formulaire.dataset.confirmer) return;
        event.preventDefault();
        if (await confirmer(formulaire.dataset.confirmer, formulaire.dataset.oui)) formulaire.submit();
    });

    document.querySelectorAll("dialog[data-retour]").forEach((dialogue) =>
        dialogue.addEventListener("close", () => location.replace(dialogue.dataset.retour)));
    const aOuvrir = document.querySelector('dialog[data-ouvrir="true"]');
    if (aOuvrir) ouvrir(aOuvrir);
    const parametres = new URLSearchParams(location.search);
    const fiche = document.getElementById("popup-fiche");
    if (parametres.has("nouveau") && fiche) ouvrir(fiche);
    // Sans cela, recharger la page rouvrirait la popup.
    if (parametres.has("modifier") || parametres.has("nouveau")) history.replaceState(null, "", location.pathname);

    return { creer, confirmer };
})();
