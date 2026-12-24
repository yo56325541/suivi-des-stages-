package com.iit.gestionstages.entity;

import java.util.List;

public final class Progression {

    private Progression() {
    }

    public static int calculer(List<EtapeStage> etapes) {
        if (etapes == null || etapes.isEmpty()) {
            return 0;
        }
        long valides = etapes.stream().filter(etape -> etape.getStatut() == StatutEtape.VALIDEE).count();
        return (int) Math.round(valides * 100.0 / etapes.size());
    }
}
