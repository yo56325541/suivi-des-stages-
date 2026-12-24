package com.iit.gestionstages.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;

@Entity
@Table(name = "notification")
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "destinataire_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Utilisateur destinataire;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stage_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Stage stage;

    @Column(name = "type_notification", nullable = false, length = 20)
    private String type;

    @Column(nullable = false, length = 200)
    private String titre;

    @Column(nullable = false, length = 400)
    private String detail;

    @Column(name = "date_creation", nullable = false)
    private LocalDateTime dateCreation;

    @Column(nullable = false)
    private boolean lue;

    protected Notification() {
    }

    public Notification(Utilisateur destinataire, Stage stage, String type, String titre, String detail, LocalDateTime dateCreation) {
        this.destinataire = destinataire;
        this.stage = stage;
        this.type = type;
        this.titre = titre;
        this.detail = detail;
        this.dateCreation = dateCreation;
    }

    public Long getId() {
        return id;
    }

    public Stage getStage() {
        return stage;
    }

    public String getType() {
        return type;
    }

    public String getTitre() {
        return titre;
    }

    public String getDetail() {
        return detail;
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public boolean isLue() {
        return lue;
    }
}
