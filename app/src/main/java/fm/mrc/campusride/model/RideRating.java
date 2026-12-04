package fm.mrc.campusride.model;

import java.io.Serializable;

public class RideRating implements Serializable {
    public String id = "";
    public String idTrajet = "";
    public String idConducteur = "";
    public String idPassager = "";
    public String passagerPrenom = "Étudiant";
    public int note = 5;
    public String commentaire = "";
    public String createdAtLabel = "";
}
