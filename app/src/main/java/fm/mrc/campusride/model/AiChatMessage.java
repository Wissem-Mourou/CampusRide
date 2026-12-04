package fm.mrc.campusride.model;

import java.util.ArrayList;
import java.util.List;

public class AiChatMessage {
    public String id = "";
    public String role = "model"; // "user" or "model"
    public String text = "";
    public List<Ride> recommendedRides = new ArrayList<>();
    public String suggestedDepart = "";
    public String suggestedArrivee = "";
    public String suggestedDate = "";

    public boolean hasSuggestedSearch() {
        return !suggestedDepart.isEmpty() || !suggestedArrivee.isEmpty() || !suggestedDate.isEmpty();
    }
}
