package com.iit.gestionstages.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class AvancementForm {

    @NotNull(message = "Le pourcentage est obligatoire")
    @Min(value = 0, message = "Le pourcentage minimum est 0")
    @Max(value = 100, message = "Le pourcentage maximum est 100")
    private Integer pourcentage;

    @NotBlank(message = "Décrivez l’avancement")
    private String description;

    private Long etapeId;

    private boolean soumettre;

    public Integer getPourcentage() {
        return pourcentage;
    }

    public void setPourcentage(Integer pourcentage) {
        this.pourcentage = pourcentage;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Long getEtapeId() {
        return etapeId;
    }

    public void setEtapeId(Long etapeId) {
        this.etapeId = etapeId;
    }

    public boolean isSoumettre() {
        return soumettre;
    }

    public void setSoumettre(boolean soumettre) {
        this.soumettre = soumettre;
    }
}
