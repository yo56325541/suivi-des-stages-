package com.iit.gestionstages.entity;

public enum StatutEtape {
    A_FAIRE("À faire"),
    EN_COURS("En cours"),
    SOUMISE("Soumise"),
    VALIDEE("Validée"),
    A_REPRENDRE("À reprendre");

    private final String libelle;

    StatutEtape(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}
