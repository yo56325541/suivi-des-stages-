package com.iit.gestionstages.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class EtudiantForm {

    @NotBlank(message = "Le matricule est obligatoire")
    @Size(max = 30, message = "Le matricule est trop long")
    private String matricule;

    @NotBlank(message = "Le nom est obligatoire")
    @Size(max = 80)
    private String nom;

    @NotBlank(message = "Le prénom est obligatoire")
    @Size(max = 80)
    private String prenom;

    @NotBlank(message = "L’e-mail est obligatoire")
    @Email(message = "L’e-mail n’est pas valide")
    private String email;

    @NotBlank(message = "La filière est obligatoire")
    private String filiere;

    @NotBlank(message = "Le niveau est obligatoire")
    private String niveau;

    @Size(max = 30)
    private String telephone;

    @Size(max = 80)
    private String motDePasse;

    public String getMatricule() {
        return matricule;
    }

    public void setMatricule(String matricule) {
        this.matricule = matricule;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getFiliere() {
        return filiere;
    }

    public void setFiliere(String filiere) {
        this.filiere = filiere;
    }

    public String getNiveau() {
        return niveau;
    }

    public void setNiveau(String niveau) {
        this.niveau = niveau;
    }

    public String getTelephone() {
        return telephone;
    }

    public void setTelephone(String telephone) {
        this.telephone = telephone;
    }

    public String getMotDePasse() {
        return motDePasse;
    }

    public void setMotDePasse(String motDePasse) {
        this.motDePasse = motDePasse;
    }
}
