package fm.mrc.campusride.model;

import java.io.Serializable;

public class NotificationItem implements Serializable {
    public String idNotification = "";
    public String idUtilisateur = "";
    public String message = "";
    public String dateNotification = "";
    public boolean read = false;
}
