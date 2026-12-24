package com.iit.gestionstages.service;

import com.iit.gestionstages.dto.Dtos;
import com.iit.gestionstages.entity.Avancement;
import com.iit.gestionstages.entity.Enseignant;
import com.iit.gestionstages.entity.Entreprise;
import com.iit.gestionstages.entity.EtapeStage;
import com.iit.gestionstages.entity.Etudiant;
import com.iit.gestionstages.entity.Livrable;
import com.iit.gestionstages.entity.Observation;
import com.iit.gestionstages.entity.ReunionSuivi;
import com.iit.gestionstages.entity.Stage;
import com.iit.gestionstages.entity.Utilisateur;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class Presentateur {

    public Dtos.ProfilDto profil(Utilisateur utilisateur) {
        return new Dtos.ProfilDto(
                utilisateur.getUsername(),
                utilisateur.getNom(),
                utilisateur.getPrenom(),
                utilisateur.getNomComplet(),
                utilisateur.getEmail(),
                utilisateur.getRole().name(),
                utilisateur.getRole().getLibelle());
    }

    public Dtos.EtudiantDto etudiant(Etudiant etudiant) {
        return new Dtos.EtudiantDto(
                etudiant.getId(),
                etudiant.getMatricule(),
                etudiant.getNom(),
                etudiant.getPrenom(),
                etudiant.getEmail(),
                etudiant.getFiliere(),
                etudiant.getNiveau(),
                etudiant.getTelephone(),
                etudiant.getStage() == null ? null : etudiant.getStage().getId());
    }

    public Dtos.EnseignantDto enseignant(Enseignant enseignant) {
        return new Dtos.EnseignantDto(
                enseignant.getId(),
                enseignant.getMatricule(),
                enseignant.getNom(),
                enseignant.getPrenom(),
                enseignant.getEmail(),
                enseignant.getSpecialite(),
                enseignant.getGrade(),
                enseignant.getTelephone(),
                enseignant.getStages().size());
    }

    public Dtos.EntrepriseDto entreprise(Entreprise entreprise) {
        return new Dtos.EntrepriseDto(
                entreprise.getId(),
                entreprise.getNom(),
                entreprise.getSecteur(),
                entreprise.getAdresse(),
                entreprise.getVille(),
                entreprise.getTelephone(),
                entreprise.getEmail(),
                entreprise.getNomTuteur(),
                entreprise.getStages().size());
    }

    public Dtos.StageDto stage(Stage stage) {
        Enseignant enseignant = stage.getEnseignant();
        return new Dtos.StageDto(
                stage.getId(),
                stage.getSujet(),
                stage.getDescription(),
                stage.getDateDebut(),
                stage.getDateFin(),
                stage.getStatut().name(),
                stage.getStatut().getLibelle(),
                stage.getEtudiant().getId(),
                stage.getEtudiant().getNomComplet(),
                stage.getEtudiant().getMatricule(),
                stage.getEtudiant().getFiliere(),
                enseignant == null ? null : enseignant.getId(),
                enseignant == null ? "Non affecté" : enseignant.getNomComplet(),
                stage.getEntreprise().getId(),
                stage.getEntreprise().getNom(),
                stage.getEntreprise().getVille(),
                stage.getEntreprise().getNomTuteur(),
                stage.getProgression(),
                stage.isModifiableParEtudiant(),
                stage.getEtapes().stream().map(this::etape).toList(),
                stage.getReunions().stream().map(this::reunion).toList(),
                stage.getObservations().stream().map(this::observation).toList(),
                stage.getLivrables().stream().map(this::livrable).toList(),
                stage.getAvancements().stream().map(this::avancement).toList());
    }

    public Dtos.EtapeDto etape(EtapeStage etape) {
        return new Dtos.EtapeDto(
                etape.getId(),
                etape.getOrdre(),
                etape.getLibelle(),
                etape.getDescription(),
                etape.getStatut().name(),
                etape.getStatut().getLibelle(),
                etape.getDateValidation(),
                etape.getCommentaireValidation());
    }

    private Dtos.ReunionDto reunion(ReunionSuivi reunion) {
        return new Dtos.ReunionDto(
                reunion.getId(),
                reunion.getDateReunion(),
                reunion.getLieu(),
                reunion.getObjet(),
                reunion.getCompteRendu(),
                reunion.getEnseignant().getNomComplet());
    }

    private Dtos.ObservationDto observation(Observation observation) {
        EtapeStage etape = observation.getEtape();
        return new Dtos.ObservationDto(
                observation.getId(),
                observation.getContenu(),
                observation.getRecommandation(),
                observation.getDateCreation(),
                observation.getEnseignant().getNomComplet(),
                etape == null ? null : etape.getId(),
                etape == null ? null : etape.getLibelle());
    }

    private Dtos.LivrableDto livrable(Livrable livrable) {
        EtapeStage etape = livrable.getEtape();
        return new Dtos.LivrableDto(
                livrable.getId(),
                livrable.getTitre(),
                livrable.getDescription(),
                livrable.getLien(),
                livrable.getDateDepot(),
                livrable.getEtudiant().getNomComplet(),
                etape == null ? null : etape.getId(),
                etape == null ? null : etape.getLibelle());
    }

    private Dtos.AvancementDto avancement(Avancement avancement) {
        EtapeStage etape = avancement.getEtape();
        return new Dtos.AvancementDto(
                avancement.getId(),
                avancement.getPourcentage(),
                avancement.getDescription(),
                avancement.getDateDeclaration(),
                avancement.isSoumis(),
                etape == null ? null : etape.getId(),
                etape == null ? null : etape.getLibelle());
    }

    public List<Dtos.StageDto> stages(List<Stage> stages) {
        return stages.stream().map(this::stage).toList();
    }
}
