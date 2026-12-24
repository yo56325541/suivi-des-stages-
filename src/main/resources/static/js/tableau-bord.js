// Graphiques du tableau de bord, tracés à partir des données déjà présentes dans la page.
(() => {
    const NS = "http://www.w3.org/2000/svg";
    const COULEURS = ["#2563eb", "#d97706", "#0891b2", "#a855f7"];
    const AUTRES = "#64748b";

    function svg(tag, attributs, parent) {
        const node = document.createElementNS(NS, tag);
        Object.entries(attributs).forEach(([cle, valeur]) => node.setAttribute(cle, valeur));
        parent?.append(node);
        return node;
    }

    function evolution() {
        const zone = document.getElementById("evolution");
        const lignes = [...document.querySelectorAll("#donnees-evolution tbody tr")]
            .map((tr) => [...tr.cells].map((td) => td.textContent.trim()));
        if (!zone || !lignes.length) return;
        const mois = lignes.map((ligne) => ligne[0]);
        const series = [
            {nom: "Stages démarrés", couleur: COULEURS[0], valeurs: lignes.map((ligne) => Number(ligne[1]))},
            {nom: "Étapes validées", couleur: COULEURS[1], valeurs: lignes.map((ligne) => Number(ligne[2]))}
        ];
        const L = Math.max(zone.clientWidth, 280), H = 210;
        const marge = {g: 34, d: 24, h: 18, b: 28};
        const maximum = Math.max(...series.flatMap((serie) => serie.valeurs));
        const pas = [1, 2, 5, 10, 20, 50, 100, 200, 500].find((p) => p * 4 >= maximum) ?? Math.ceil(maximum / 4);
        const haut = pas * 4;
        const x = (i) => marge.g + i * (L - marge.g - marge.d) / Math.max(mois.length - 1, 1);
        const y = (v) => H - marge.b - v * (H - marge.h - marge.b) / haut;

        zone.replaceChildren();
        const dessin = svg("svg", {viewBox: `0 0 ${L} ${H}`, role: "img", "aria-label": "Stages démarrés et étapes validées par mois"}, zone);
        for (let v = 0; v <= haut; v += pas) {
            svg("line", {x1: marge.g, x2: L - marge.d, y1: y(v), y2: y(v), style: "stroke: var(--piste)"}, dessin);
            svg("text", {x: marge.g - 12, y: y(v) + 4, "text-anchor": "end"}, dessin).textContent = v;
        }
        const saut = Math.ceil(mois.length / Math.max(Math.floor(L / 65), 1));
        mois.forEach((nom, i) => {
            if ((mois.length - 1 - i) % saut === 0) {
                svg("text", {x: x(i), y: H - 6, "text-anchor": "middle"}, dessin).textContent = nom;
            }
        });
        const repere = svg("line", {y1: marge.h, y2: H - marge.b, style: "stroke: var(--mu)", visibility: "hidden"}, dessin);
        series.forEach((serie) => {
            const points = serie.valeurs.map((v, i) => `${x(i)},${y(v)}`);
            svg("path", {d: `M${x(0)},${y(0)}L${points.join("L")}L${x(mois.length - 1)},${y(0)}Z`, fill: serie.couleur, opacity: .08}, dessin);
            svg("path", {d: `M${points.join("L")}`, fill: "none", stroke: serie.couleur, "stroke-width": 2, "stroke-linejoin": "round"}, dessin);
            serie.valeurs.forEach((v, i) => svg("circle", {cx: x(i), cy: y(v), r: 4.5, fill: serie.couleur, style: "stroke: var(--carte)", "stroke-width": 2}, dessin));
        });

        const bulle = document.createElement("div");
        bulle.className = "bulle";
        bulle.hidden = true;
        zone.append(bulle);
        dessin.addEventListener("pointermove", (event) => {
            const cadre = dessin.getBoundingClientRect();
            const position = (event.clientX - cadre.left) * L / cadre.width;
            const i = mois.reduce((proche, _, j) => Math.abs(x(j) - position) < Math.abs(x(proche) - position) ? j : proche, 0);
            repere.setAttribute("x1", x(i));
            repere.setAttribute("x2", x(i));
            repere.setAttribute("visibility", "visible");
            bulle.replaceChildren(...[mois[i], ...series.map((serie) => `${serie.nom} : ${serie.valeurs[i]}`)].map((texte) => {
                const ligne = document.createElement("div");
                ligne.textContent = texte;
                return ligne;
            }));
            bulle.hidden = false;
            const demi = bulle.offsetWidth / 2;
            bulle.style.left = Math.min(Math.max(x(i), demi), L - demi) + "px";
            bulle.style.top = Math.max(y(Math.max(...series.map((serie) => serie.valeurs[i]))) - 12, bulle.offsetHeight - 30) + "px";
        });
        dessin.addEventListener("pointerleave", () => {
            bulle.hidden = true;
            repere.setAttribute("visibility", "hidden");
        });
    }

    function filieres() {
        const zone = document.getElementById("filieres");
        const parts = [...document.querySelectorAll("#donnees-filieres li")]
            .map((li) => ({nom: li.dataset.nom, nombre: Number(li.dataset.nombre)}));
        if (!zone || !parts.length) return;
        const total = parts.reduce((somme, part) => somme + part.nombre, 0);
        const rayon = 44, tour = 2 * Math.PI * rayon;
        const dessin = svg("svg", {class: "anneau", viewBox: "0 0 120 120", role: "img", "aria-label": "Étudiants par filière"}, zone);
        let debut = 0;
        parts.forEach((part, i) => {
            const longueur = part.nombre / total * tour;
            const espace = parts.length > 1 ? 2 : 0;
            const arc = svg("circle", {
                cx: 60, cy: 60, r: rayon, "stroke-width": 26,
                stroke: part.nom === "Autres" ? AUTRES : COULEURS[i],
                "stroke-dasharray": `${Math.max(longueur - espace, 1)} ${tour}`,
                "stroke-dashoffset": -debut,
                transform: "rotate(-90 60 60)"
            }, dessin);
            svg("title", {}, arc).textContent = `${part.nom} : ${part.nombre} étudiant${part.nombre > 1 ? "s" : ""}`;
            debut += longueur;
        });
    }

    evolution();
    filieres();
    let attente;
    window.addEventListener("resize", () => {
        clearTimeout(attente);
        attente = setTimeout(evolution, 150);
    });
})();
