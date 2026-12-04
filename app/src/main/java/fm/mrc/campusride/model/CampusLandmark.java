package fm.mrc.campusride.model;

import java.io.Serializable;

public class CampusLandmark implements Serializable {
    public final String name;
    public final String city;
    public final double lat;
    public final double lng;

    public CampusLandmark(String name, String city, double lat, double lng) {
        this.name = name;
        this.city = city;
        this.lat = lat;
        this.lng = lng;
    }
}
