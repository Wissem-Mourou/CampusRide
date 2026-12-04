package fm.mrc.campusride.model;

import java.io.Serializable;

public class RideMessage implements Serializable {
    public String id = "";
    public String rideId = "";
    public String senderId = "";
    public String senderName = "";
    public String text = "";
    public String createdAtLabel = "";
    public long sortMs = 0L;
}
