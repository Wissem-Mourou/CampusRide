package fm.mrc.campusride.model;

import java.io.Serializable;

public class AdminUserRow implements Serializable {
    public String uid = "";
    public String nom = "";
    public String prenom = "";
    public String role = "etudiant";
    public String statut = "actif";
    public String universityDomain = "";
    public boolean isUniversityVerified = false;
}
