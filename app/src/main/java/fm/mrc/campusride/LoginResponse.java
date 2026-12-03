package fm.mrc.campusride;

public class LoginResponse {

    public boolean success;
    public String message;
    public User user;

    public static class User {
        public int id_utilisateur;
        public String nom;
        public String prenom;
        public String email;
        public String telephone;
        public String role;
    }
}