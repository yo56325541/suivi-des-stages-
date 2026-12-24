package com.iit.gestionstages.dto;

import jakarta.validation.constraints.NotBlank;

public class ObservationForm {

    @NotBlank(message = "L’observation est obligatoire")
    private String contenu;

    private String recommandation;

    private Long etapeId;

    public String getContenu() {
        return contenu;
    }

    public void setContenu(String contenu) {
        this.contenu = contenu;
    }

    public String getRecommandation() {
        return recommandation;
    }

    public void setRecommandation(String recommandation) {
        this.recommandation = recommandation;
    }

    public Long getEtapeId() {
        return etapeId;
    }

    public void setEtapeId(Long etapeId) {
        this.etapeId = etapeId;
    }
}
