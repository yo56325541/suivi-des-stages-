package com.iit.gestionstages.service;

import com.iit.gestionstages.dto.EntrepriseForm;
import com.iit.gestionstages.entity.Entreprise;
import com.iit.gestionstages.exception.IntrouvableException;
import com.iit.gestionstages.exception.RegleMetierException;
import com.iit.gestionstages.repository.EntrepriseRepository;
import com.iit.gestionstages.repository.StageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class EntrepriseService {

    private final EntrepriseRepository entrepriseRepository;
    private final StageRepository stageRepository;

    public EntrepriseService(EntrepriseRepository entrepriseRepository, StageRepository stageRepository) {
        this.entrepriseRepository = entrepriseRepository;
        this.stageRepository = stageRepository;
    }

    @Transactional(readOnly = true)
    public List<Entreprise> lister() {
        return entrepriseRepository.findAllByOrderByNomAsc();
    }

    @Transactional(readOnly = true)
    public Entreprise trouver(Long id) {
        return entrepriseRepository.findById(id)
                .orElseThrow(() -> new IntrouvableException("Entreprise introuvable."));
    }

    public Entreprise creer(EntrepriseForm form) {
        String nom = Textes.propre(form.getNom());
        if (entrepriseRepository.existsByNomIgnoreCase(nom)) {
            throw new RegleMetierException("Une entreprise porte déjà ce nom.");
        }
        Entreprise entreprise = new Entreprise();
        recopier(entreprise, form, nom);
        return entrepriseRepository.save(entreprise);
    }

    public Entreprise modifier(Long id, EntrepriseForm form) {
        Entreprise entreprise = trouver(id);
        String nom = Textes.propre(form.getNom());
        if (entrepriseRepository.existsByNomIgnoreCaseAndIdNot(nom, id)) {
            throw new RegleMetierException("Une entreprise porte déjà ce nom.");
        }
        recopier(entreprise, form, nom);
        return entrepriseRepository.save(entreprise);
    }

    public void supprimer(Long id) {
        if (stageRepository.existsByEntrepriseId(id)) {
            throw new RegleMetierException("Impossible de supprimer une entreprise qui accueille des stages.");
        }
        entrepriseRepository.delete(trouver(id));
    }

    private void recopier(Entreprise entreprise, EntrepriseForm form, String nom) {
        entreprise.setNom(nom);
        entreprise.setSecteur(Textes.propre(form.getSecteur()));
        entreprise.setAdresse(Textes.propre(form.getAdresse()));
        entreprise.setVille(Textes.propre(form.getVille()));
        entreprise.setTelephone(Textes.videCommeNul(form.getTelephone()));
        String email = Textes.videCommeNul(form.getEmail());
        if (email != null && !email.contains("@")) {
            throw new RegleMetierException("L'e-mail de l'entreprise n'est pas valide.");
        }
        entreprise.setEmail(email);
        entreprise.setNomTuteur(Textes.videCommeNul(form.getNomTuteur()));
    }
}
