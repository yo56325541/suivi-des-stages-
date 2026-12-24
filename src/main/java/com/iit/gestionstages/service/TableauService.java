package com.iit.gestionstages.service;

import com.iit.gestionstages.dto.Dtos;
import com.iit.gestionstages.entity.Role;
import com.iit.gestionstages.entity.Stage;
import com.iit.gestionstages.entity.Utilisateur;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class TableauService {

    private final SecuriteService securiteService;
    private final EtudiantService etudiantService;
    private final EnseignantService enseignantService;
    private final EntrepriseService entrepriseService;
    private final StageService stageService;
    private final StatistiqueService statistiqueService;
    private final Presentateur presentateur;

    public TableauService(SecuriteService securiteService,
                          EtudiantService etudiantService,
                          EnseignantService enseignantService,
                          EntrepriseService entrepriseService,
                          StageService stageService,
                          StatistiqueService statistiqueService,
                          Presentateur presentateur) {
        this.securiteService = securiteService;
        this.etudiantService = etudiantService;
        this.enseignantService = enseignantService;
        this.entrepriseService = entrepriseService;
        this.stageService = stageService;
        this.statistiqueService = statistiqueService;
        this.presentateur = presentateur;
    }

    public Dtos.TableauDto construire() {
        Utilisateur utilisateur = securiteService.courant();
        Dtos.ProfilDto profil = presentateur.profil(utilisateur);
        if (utilisateur.getRole() == Role.ADMIN) {
            return new Dtos.TableauDto(
                    profil,
                    statistiqueService.calculer(),
                    etudiantService.lister().stream().map(presentateur::etudiant).toList(),
                    enseignantService.lister().stream().map(presentateur::enseignant).toList(),
                    entrepriseService.lister().stream().map(presentateur::entreprise).toList(),
                    presentateur.stages(stageService.lister()));
        }
        if (utilisateur.getRole() == Role.ENSEIGNANT) {
            var enseignant = securiteService.enseignantCourant();
            return new Dtos.TableauDto(
                    profil,
                    null,
                    List.of(),
                    List.of(),
                    List.of(),
                    presentateur.stages(stageService.listerParEnseignant(enseignant.getId())));
        }
        Stage stage = stageService.stageDeLEtudiant(securiteService.etudiantCourant().getId());
        return new Dtos.TableauDto(
                profil,
                null,
                List.of(),
                List.of(),
                List.of(),
                stage == null ? List.of() : List.of(presentateur.stage(stage)));
    }
}
