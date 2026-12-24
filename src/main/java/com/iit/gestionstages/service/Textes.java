package com.iit.gestionstages.service;

public final class Textes {

    private Textes() {
    }

    public static String propre(String valeur) {
        return valeur == null ? null : valeur.trim();
    }

    public static String videCommeNul(String valeur) {
        String propre = propre(valeur);
        return propre == null || propre.isEmpty() ? null : propre;
    }

    public static boolean vide(String valeur) {
        return valeur == null || valeur.isBlank();
    }
}
