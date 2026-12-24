// Tableaux du tableau de bord, rendus dans le navigateur à partir de l'API REST /api.
(() => {
    const token = document.querySelector('meta[name="_csrf"]').content;
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]').content;
    const zone = document.getElementById("tableaux");
    const ONGLET = "tableaux.onglet";
    const MESSAGE = "tableaux.message";
    const CRAYON = '<svg class="i" viewBox="0 0 24 24" aria-hidden="true"><path d="M4 20l1-4L16 5l3 3L8 19zM14 7l3 3"></path></svg>';
    const CORBEILLE = '<svg class="i" viewBox="0 0 24 24" aria-hidden="true"><path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v5M14 11v5"></path></svg>';

    let donnees = null;
    let onglet = sessionStorage.getItem(ONGLET) || "stages";

    function el(tag, classe, texte) {
        const node = document.createElement(tag);
        if (classe) node.className = classe;
        if (texte !== undefined && texte !== null) node.textContent = texte;
        return node;
    }

    async function api(url, options = {}) {
        const headers = { Accept: "application/json", ...(options.headers || {}) };
        if (options.body) headers["Content-Type"] = "application/json";
        if (options.method && options.method !== "GET") headers[csrfHeader] = token;
        const response = await fetch(url, { ...options, headers });
        if (response.status === 204) return null;
        const data = await response.json().catch(() => ({}));
        if (!response.ok) {
            const detail = data.champs ? Object.values(data.champs).join(" ") : "";
            throw new Error((data.message || "L'appel a échoué.") + (detail ? " " + detail : ""));
        }
        return data;
    }

    function champ(libelle, nom, valeur, type = "text") {
        const bloc = el("label", null, libelle);
        const input = document.createElement(type === "textarea" ? "textarea" : "input");
        if (type !== "textarea") input.type = type;
        input.name = nom;
        input.value = valeur || "";
        bloc.append(input);
        return bloc;
    }

    function select(libelle, nom, options, valeur) {
        const bloc = el("label", null, libelle);
        const liste = document.createElement("select");
        liste.name = nom;
        options.forEach(option => {
            const node = document.createElement("option");
            node.value = option.value;
            node.textContent = option.label;
            if (String(option.value) === String(valeur ?? "")) node.selected = true;
            liste.append(node);
        });
        bloc.append(liste);
        return bloc;
    }

    function lire(formulaire) {
        const valeurs = {};
        new FormData(formulaire).forEach((valeur, cle) => {
            valeurs[cle] = valeur === "" ? null : valeur;
        });
        ["etudiantId", "enseignantId", "entrepriseId"].forEach(cle => {
            if (valeurs[cle] !== undefined && valeurs[cle] !== null) valeurs[cle] = Number(valeurs[cle]);
        });
        return valeurs;
    }

    /** Recharge la page : les compteurs et graphiques au-dessus changent aussi. */
    function actualiser(message) {
        sessionStorage.setItem(MESSAGE, message);
        location.reload();
    }

    /** Bouton ouvrant un formulaire en popup ; en cas d'erreur la popup reste ouverte avec la saisie. */
    function boutonPopup(libelle, titre, url, champs, valider) {
        return bouton(libelle, "", () => {
            const formulaire = document.createElement("form");
            const erreur = el("div", "alert ko");
            erreur.setAttribute("role", "alert");
            erreur.hidden = true;
            const actions = el("div", "popup-actions");
            const annuler = el("button", "btn-ghost", "Annuler");
            annuler.type = "button";
            annuler.dataset.fermer = "";
            const envoi = el("button", null, valider);
            actions.append(annuler, envoi);
            formulaire.append(erreur, ...champs(), actions);
            const dialogue = popup.creer(titre, formulaire);
            formulaire.addEventListener("submit", async event => {
                event.preventDefault();
                envoi.disabled = true;
                try {
                    await api(url, { method: "POST", body: JSON.stringify(lire(formulaire)) });
                    dialogue.close();
                    actualiser("Enregistré.");
                } catch (error) {
                    erreur.textContent = error.message;
                    erreur.hidden = false;
                    erreur.scrollIntoView({ block: "nearest" });
                    envoi.disabled = false;
                }
            });
        });
    }

    function badge(statut, libelle) {
        return el("span", "badge " + statut, libelle);
    }

    function identite(nom, url, detail, entreprise) {
        const mots = nom.trim().split(/\s+/);
        const initiales = entreprise || mots.length < 2 ? mots[0][0] : mots[0][0] + mots[1][0];
        const bloc = el("div", "pn");
        const avatar = el("span", entreprise ? "av carre" : "av", initiales.toUpperCase());
        avatar.setAttribute("aria-hidden", "true");
        const texte = el("div");
        const lien = el("a", null, nom);
        lien.href = url;
        texte.append(lien);
        if (detail) texte.append(el("small", null, detail));
        bloc.append(avatar, texte);
        return bloc;
    }

    function avancement(pourcentage) {
        const bloc = el("div", "avance");
        const barre = el("div", "pb");
        const remplissage = el("i");
        remplissage.style.width = pourcentage + "%";
        barre.append(remplissage);
        bloc.append(barre, el("b", null, pourcentage + "%"));
        return bloc;
    }

    /** Étapes validées par l'encadrant, puis dernier pourcentage déclaré par l'étudiant. */
    function suivi(stage) {
        if (!stage) return el("span", "vide", "Aucun stage");
        const bloc = el("div");
        const barre = avancement(stage.progression);
        barre.title = "Étapes validées par l'encadrant";
        bloc.append(barre);
        if (stage.avancements.length) bloc.append(el("small", "ligne2", "Déclaré : " + stage.avancements[0].pourcentage + "%"));
        return bloc;
    }

    function table(entetes, lignes) {
        const wrap = el("div", "table-wrap");
        const tableauHtml = document.createElement("table");
        const head = document.createElement("thead");
        const row = document.createElement("tr");
        entetes.forEach(titre => row.append(el("th", titre === "Actions" ? "fin" : null, titre)));
        head.append(row);
        const body = document.createElement("tbody");
        lignes.forEach(cellules => {
            const tr = document.createElement("tr");
            cellules.forEach(cellule => {
                const td = document.createElement("td");
                if (cellule instanceof DocumentFragment) td.className = "actions";
                td.append(cellule ?? "");
                tr.append(td);
            });
            body.append(tr);
        });
        tableauHtml.append(head, body);
        wrap.append(tableauHtml);
        return wrap;
    }

    function bouton(libelle, classe, action) {
        const button = el("button", "btn-small " + (classe || ""), libelle);
        button.type = "button";
        button.addEventListener("click", action);
        return button;
    }

    function actions(nom, urlFiche, urlApi) {
        const modifier = el("a", "btn btn-ghost btn-icone");
        modifier.href = urlFiche;
        modifier.title = "Modifier";
        modifier.setAttribute("aria-label", "Modifier " + nom);
        modifier.innerHTML = CRAYON;
        const effacer = bouton("", "btn-clay btn-icone", () => supprimer(nom, urlApi));
        effacer.title = "Supprimer";
        effacer.setAttribute("aria-label", "Supprimer " + nom);
        effacer.innerHTML = CORBEILLE;
        const bloc = document.createDocumentFragment();
        bloc.append(modifier, " ", effacer);
        return bloc;
    }

    async function supprimer(nom, url) {
        if (!await popup.confirmer("Supprimer " + nom + " ?")) return;
        try {
            await api(url, { method: "DELETE" });
            actualiser("Suppression effectuée.");
        } catch (error) {
            dessiner(error.message, true);
        }
    }

    const ONGLETS = {
        stages: {
            titre: "Stages", page: "/admin/stages", vide: "Aucun stage pour le moment.",
            colonnes: ["Étudiant", "Sujet", "Entreprise", "Encadrant", "Statut", "Progression", "Actions"],
            lignes: () => donnees.stages.map(stage => [
                identite(stage.etudiant, "/admin/stages/" + stage.id), stage.sujet, stage.entreprise,
                stage.enseignantId ? stage.enseignant : el("span", "vide", stage.enseignant),
                badge(stage.statut, stage.statutLibelle), avancement(stage.progression),
                actions("le stage de " + stage.etudiant, "/admin/stages/" + stage.id + "?modifier=oui", "/api/stages/" + stage.id)
            ]),
            ajouter: () => {
                const etudiants = donnees.etudiants.filter(etudiant => !etudiant.stageId);
                if (!etudiants.length) {
                    return bouton("Ajouter", "", () => popup.creer("Ouvrir un stage", el("p", "popup-texte",
                        "Tous les étudiants ont déjà un stage, et chaque étudiant ne peut en avoir qu’un. Ajoutez d’abord un étudiant dans l’onglet Étudiants.")));
                }
                const personne = p => ({ value: p.id, label: p.prenom + " " + p.nom });
                return boutonPopup("Ajouter", "Ouvrir un stage", "/api/stages", () => [
                    select("Étudiant", "etudiantId", [{ value: "", label: "Choisir" }, ...etudiants.map(personne)]),
                    select("Entreprise", "entrepriseId", [{ value: "", label: "Choisir" }, ...donnees.entreprises.map(e => ({ value: e.id, label: e.nom }))]),
                    select("Encadrant", "enseignantId", [{ value: "", label: "Plus tard" }, ...donnees.enseignants.map(personne)]),
                    champ("Sujet", "sujet"), champ("Description", "description", "", "textarea"),
                    champ("Début", "dateDebut", "", "date"), champ("Fin", "dateFin", "", "date")
                ], "Ouvrir le stage");
            }
        },
        etudiants: {
            titre: "Étudiants", page: "/admin/etudiants", vide: "Aucun étudiant pour le moment.",
            colonnes: ["Matricule", "Nom", "Filière", "Avancement", "Actions"],
            lignes: () => donnees.etudiants.map(etudiant => {
                const nom = etudiant.prenom + " " + etudiant.nom;
                const fiche = "/admin/etudiants/" + etudiant.id;
                return [el("span", "code", etudiant.matricule), identite(nom, fiche, etudiant.email), etudiant.filiere,
                    suivi(donnees.stages.find(stage => stage.id === etudiant.stageId)),
                    actions(nom, fiche, "/api/etudiants/" + etudiant.id)];
            }),
            ajouter: () => boutonPopup("Ajouter", "Nouvel étudiant", "/api/etudiants", () => [
                champ("Matricule", "matricule"), champ("Nom", "nom"), champ("Prénom", "prenom"),
                champ("E-mail", "email", "", "email"), champ("Filière", "filiere"), champ("Niveau", "niveau"),
                el("p", "note", "Le compte est créé avec le matricule comme identifiant et etu123 comme mot de passe.")
            ], "Créer le compte")
        },
        enseignants: {
            titre: "Enseignants", page: "/admin/enseignants", vide: "Aucun enseignant pour le moment.",
            colonnes: ["Matricule", "Nom", "Spécialité", "Actions"],
            lignes: () => donnees.enseignants.map(enseignant => {
                const nom = enseignant.prenom + " " + enseignant.nom;
                const fiche = "/admin/enseignants/" + enseignant.id;
                return [el("span", "code", enseignant.matricule), identite(nom, fiche, enseignant.email), enseignant.specialite,
                    actions(nom, fiche, "/api/enseignants/" + enseignant.id)];
            }),
            ajouter: () => boutonPopup("Ajouter", "Nouvel enseignant", "/api/enseignants", () => [
                champ("Matricule", "matricule"), champ("Nom", "nom"), champ("Prénom", "prenom"),
                champ("E-mail", "email", "", "email"), champ("Spécialité", "specialite"), champ("Grade", "grade"),
                el("p", "note", "Le compte est créé avec le matricule comme identifiant et ens123 comme mot de passe.")
            ], "Créer le compte")
        },
        entreprises: {
            titre: "Entreprises", page: "/admin/entreprises", vide: "Aucune entreprise pour le moment.",
            colonnes: ["Nom", "Ville", "Tuteur", "Actions"],
            lignes: () => donnees.entreprises.map(entreprise => {
                const fiche = "/admin/entreprises/" + entreprise.id;
                return [identite(entreprise.nom, fiche, entreprise.secteur, true), entreprise.ville, entreprise.nomTuteur,
                    actions(entreprise.nom, fiche, "/api/entreprises/" + entreprise.id)];
            }),
            ajouter: () => boutonPopup("Ajouter", "Nouvelle entreprise", "/api/entreprises", () => [
                champ("Nom", "nom"), champ("Secteur", "secteur"), champ("Adresse", "adresse"),
                champ("Ville", "ville"), champ("Tuteur", "nomTuteur")
            ], "Créer l'entreprise")
        }
    };

    function dessiner(message, echec) {
        const navigation = el("div", "tabs");
        Object.entries(ONGLETS).forEach(([id, definition]) => {
            const choix = bouton(definition.titre, id === onglet ? "active" : "", () => {
                onglet = id;
                sessionStorage.setItem(ONGLET, id);
                dessiner();
                zone.querySelector(".tabs .active").focus();
            });
            choix.setAttribute("aria-pressed", String(id === onglet));
            navigation.append(choix);
        });
        const { titre, page, vide, colonnes, lignes, ajouter } = ONGLETS[onglet];
        const tout = el("a", null, "Voir tout →");
        tout.href = page;
        const droite = el("div", "actions");
        droite.append(tout, ajouter());
        const tete = el("div", "carte-tete");
        tete.append(el("h2", null, titre), droite);
        const contenu = lignes();
        zone.replaceChildren(navigation, tete, contenu.length ? table(colonnes, contenu) : el("p", "empty", vide));
        if (message) {
            const alerte = el("div", echec ? "alert ko" : "alert ok", message);
            alerte.setAttribute("role", echec ? "alert" : "status");
            zone.prepend(alerte);
        }
    }

    if (!ONGLETS[onglet]) onglet = "stages";
    api("/api/tableau").then(reponse => {
        donnees = reponse;
        const message = sessionStorage.getItem(MESSAGE);
        sessionStorage.removeItem(MESSAGE);
        dessiner(message);
        if (message) zone.scrollIntoView({ block: "nearest" });
    }).catch(error => {
        zone.replaceChildren(el("div", "alert ko", error.message));
    });
})();
