package com.iit.gestionstages.dto;

import com.iit.gestionstages.entity.StatutEtape;
import jakarta.validation.constraints.NotNull;

public class DecisionEtapeForm {

    @NotNull(message = "La décision est obligatoire")
    private StatutEtape statut;

    private String commentaire;

    public StatutEtape getStatut() {
        return statut;
    }

    public void setStatut(StatutEtape statut) {
        this.statut = statut;
    }

    public String getCommentaire() {
        return commentaire;
    }

    public void setCommentaire(String commentaire) {
        this.commentaire = commentaire;
    }
}
