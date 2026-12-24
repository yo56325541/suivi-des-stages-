package com.iit.gestionstages.entity;

public enum Role {
    ADMIN("Administrateur pédagogique"),
    ENSEIGNANT("Enseignant encadrant"),
    ETUDIANT("Étudiant stagiaire");

    private final String libelle;

    Role(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}
