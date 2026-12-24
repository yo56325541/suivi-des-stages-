package com.iit.gestionstages.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;

/** Photo d'un compte, toujours stockée en JPEG carré. Supprimée avec le compte. */
@Entity
@Table(name = "photo_profil")
public class PhotoProfil {

    @Id
    private Long id;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "utilisateur_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Utilisateur utilisateur;

    @Lob
    @Column(nullable = false, length = 1_000_000)
    private byte[] donnees;

    @Column(name = "mise_a_jour", nullable = false)
    private LocalDateTime miseAJour;

    public Long getId() {
        return id;
    }

    public void setUtilisateur(Utilisateur utilisateur) {
        this.utilisateur = utilisateur;
    }

    public byte[] getDonnees() {
        return donnees;
    }

    public void setDonnees(byte[] donnees) {
        this.donnees = donnees;
    }

    public LocalDateTime getMiseAJour() {
        return miseAJour;
    }

    public void setMiseAJour(LocalDateTime miseAJour) {
        this.miseAJour = miseAJour;
    }
}
