package fm.mrc.campusride.model;

import java.io.Serializable;

public class UserProfile implements Serializable {
    public String uid = "";
    public String nom = "";
    public String prenom = "";
    public String email = "";
    public String telephone = "";
    public String role = "etudiant";
    public String statut = "actif";
    public String moyenneNotes = "Nouveau conducteur";
    public int ratingCount = 0;
    public double ratingSum = 0.0;
    public String universityDomain = "";
    public boolean isUniversityVerified = false;

    public boolean isAdmin() {
        return "admin".equalsIgnoreCase(role);
    }

    public boolean isSuspended() {
        return "suspendu".equalsIgnoreCase(statut);
    }

    public String fullName() {
        return (prenom + " " + nom).trim();
    }
}
