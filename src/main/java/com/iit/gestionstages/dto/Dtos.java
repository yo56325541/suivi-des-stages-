package com.iit.gestionstages.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class Dtos {

    private Dtos() {
    }

    public record ProfilDto(String username, String nom, String prenom, String nomComplet, String email, String role, String roleLibelle) {
    }

    public record EtudiantDto(Long id, String matricule, String nom, String prenom, String email, String filiere,
                              String niveau, String telephone, Long stageId) {
    }

    public record EnseignantDto(Long id, String matricule, String nom, String prenom, String email, String specialite,
                                String grade, String telephone, int nombreStages) {
    }

    public record EntrepriseDto(Long id, String nom, String secteur, String adresse, String ville, String telephone,
                                String email, String nomTuteur, int nombreStages) {
    }

    public record EtapeDto(Long id, int ordre, String libelle, String description, String statut, String statutLibelle,
                           LocalDate dateValidation, String commentaireValidation) {
    }

    public record ReunionDto(Long id, LocalDateTime dateReunion, String lieu, String objet, String compteRendu, String enseignant) {
    }

    public record ObservationDto(Long id, String contenu, String recommandation, LocalDateTime dateCreation,
                                 String enseignant, Long etapeId, String etape) {
    }

    public record LivrableDto(Long id, String titre, String description, String lien, LocalDateTime dateDepot,
                              String etudiant, Long etapeId, String etape) {
    }

    public record AvancementDto(Long id, int pourcentage, String description, LocalDateTime dateDeclaration,
                                boolean soumis, Long etapeId, String etape) {
    }

    public record StageDto(Long id, String sujet, String description, LocalDate dateDebut, LocalDate dateFin,
                           String statut, String statutLibelle, Long etudiantId, String etudiant, String matriculeEtudiant,
                           String filiere, Long enseignantId, String enseignant, Long entrepriseId, String entreprise,
                           String villeEntreprise, String tuteur, int progression, boolean modifiableParEtudiant,
                           List<EtapeDto> etapes, List<ReunionDto> reunions, List<ObservationDto> observations,
                           List<LivrableDto> livrables, List<AvancementDto> avancements) {
    }

    public record StatistiquesDto(long etudiants, long enseignants, long entreprises, long stages, long stagesEnCours,
                                  long stagesValides, long stagesSansEncadrant, long reunions, long livrables,
                                  long observations, double progressionMoyenne, Map<String, Long> parStatut,
                                  Map<String, Long> parEntreprise) {
    }

    public record TableauDto(ProfilDto profil, StatistiquesDto statistiques, List<EtudiantDto> etudiants,
                             List<EnseignantDto> enseignants, List<EntrepriseDto> entreprises, List<StageDto> stages) {
    }
}
