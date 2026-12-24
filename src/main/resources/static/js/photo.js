// Recadre et réduit la photo dans le navigateur avant l'envoi (respecte l'orientation des photos de téléphone).
(() => {
    const COTE = 320;
    const formulaire = document.getElementById("form-photo");
    const champ = formulaire.querySelector('input[type="file"]');
    const erreur = document.getElementById("erreur-photo");

    champ.addEventListener("change", async () => {
        const fichier = champ.files[0];
        if (!fichier) return;
        erreur.textContent = "";
        const url = URL.createObjectURL(fichier);
        try {
            const image = new Image();
            image.src = url;
            await image.decode();
            const cote = Math.min(image.naturalWidth, image.naturalHeight);
            const toile = document.createElement("canvas");
            toile.width = toile.height = COTE;
            const dessin = toile.getContext("2d");
            dessin.fillStyle = "#fff";
            dessin.fillRect(0, 0, COTE, COTE);
            dessin.imageSmoothingQuality = "high";
            dessin.drawImage(image, (image.naturalWidth - cote) / 2, (image.naturalHeight - cote) / 2, cote, cote, 0, 0, COTE, COTE);
            const blob = await new Promise((resolve) => toile.toBlob(resolve, "image/jpeg", 0.9));
            const transfert = new DataTransfer();
            transfert.items.add(new File([blob], "photo.jpg", { type: "image/jpeg" }));
            champ.files = transfert.files;
            formulaire.submit();
        } catch {
            champ.value = "";
            erreur.textContent = "Cette image ne peut pas être lue. Choisissez un fichier JPEG ou PNG.";
        } finally {
            URL.revokeObjectURL(url);
        }
    });
})();
