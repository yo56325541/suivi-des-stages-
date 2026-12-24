package com.iit.gestionstages.entity;

public enum StatutStage {
    PLANIFIE("Planifié"),
    EN_COURS("En cours"),
    SUSPENDU("Suspendu"),
    TERMINE("Terminé"),
    VALIDE("Validé");

    private final String libelle;

    StatutStage(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}
