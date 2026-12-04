package fm.mrc.campusride.model;

import java.io.Serializable;

public class DriverRideBooking implements Serializable {
    public String idDemande = "";
    public String idPassager = "";
    public String nom = "";
    public String prenom = "";
    public int nbPlaces = 1;
    public String statut = "en_attente";
}
