package fm.mrc.campusride.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class Ride implements Serializable {
    public String id = "";
    public String idConducteur = "";
    public String conducteurNom = "";
    public String conducteurPrenom = "";
    public String conducteurNote = "Nouveau conducteur";
    public String villeDepart = "";
    public String villeArrivee = "";
    public String pickupPoint = "";
    public String dropoffPoint = "";
    public Double originLat;
    public Double originLng;
    public Double destinationLat;
    public Double destinationLng;
    public String distanceText;
    public String durationText;
    public String dateTrajet = "";
    public String heureDepart = "";
    public int placesTotales = 1;
    public int placesDisponibles = 1;
    public String prix = "0";
    public String statut = "ouvert";
    public boolean estRecurrent = false;
    public List<String> joursRecurrence = new ArrayList<>();
}
