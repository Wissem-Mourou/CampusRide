package fm.mrc.campusride.model;

import java.io.Serializable;

public class PassengerBooking implements Serializable {
    public String idDemande = "";
    public String idTrajet = "";
    public String idConducteur = "";
    public String villeDepart = "";
    public String villeArrivee = "";
    public String pickupPoint = "";
    public String dropoffPoint = "";
    public String dateTrajet = "";
    public String heureDepart = "";
    public String nom = "";
    public String prenom = "";
    public String statutDemande = "en_attente";
    public String statutTrajet = "ouvert";
    public int nbPlaces = 1;
    public String prix = "0";
    public boolean hasRated = false;
}
