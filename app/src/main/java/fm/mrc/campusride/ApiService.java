package fm.mrc.campusride;

import com.google.gson.JsonObject;

import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Field;
import retrofit2.http.FormUrlEncoded;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Query;
import retrofit2.http.Body;

public interface ApiService {

    // Authentification
    @POST("login.php")
    Call<JsonObject> login(@Body Map<String, String> data);

    @POST("register.php")
    Call<JsonObject> register(@Body Map<String, String> data);

    // Recherche et détails des trajets
    @GET("trajets_rechercher.php")
    Call<JsonObject> rechercherTrajets(
            @Query("depart") String depart,
            @Query("arrivee") String arrivee,
            @Query("date") String date
    );

    @GET("trajet_detail.php")
    Call<JsonObject> detailTrajet(@Query("id_trajet") int idTrajet);

    // Réservations
    @POST("demande_envoyer.php")
    Call<JsonObject> envoyerDemande(@Body Map<String, String> data);

    @POST("demande_repondre.php")
    Call<JsonObject> repondreDemande(@Body Map<String, String> data);

    // Publication et gestion des trajets
    @POST("trajet_publier.php")
    Call<JsonObject> publierTrajet(@Body Map<String, String> data);

    @GET("mes_trajets.php")
    Call<JsonObject> mesTrajets(
            @Query("id_conducteur") int idConducteur
    );

    @POST("trajet_modifier.php")
    Call<JsonObject> modifierTrajet(@Body Map<String, String> data);

    @POST("trajet_annuler.php")
    Call<JsonObject> annulerTrajet(@Body Map<String, String> data);

    // Profil
    @GET("profil.php")
    Call<JsonObject> getProfil(
            @Query("id_utilisateur") int idUtilisateur
    );

    @POST("profil.php")
    Call<JsonObject> modifierProfil(@Body Map<String, String> data);

    // Notifications
    @GET("notifications.php")
    Call<JsonObject> getNotifications(
            @Query("id_utilisateur") int idUtilisateur
    );
    @GET("mes_demandes.php")
    Call<JsonObject> mesDemandes(
            @Query("id_passager") int idPassager
    );
    @GET("admin_utilisateurs.php")
    Call<JsonObject> adminUtilisateurs(@Query("id_admin") int idAdmin);

    @POST("admin_statut.php")
    Call<JsonObject> adminModifierStatut(@Body Map<String, String> data);

    @GET("admin_trajets.php")
    Call<JsonObject> adminTrajets(@Query("id_admin") int idAdmin);

    @POST("admin_moderer_trajet.php")
    Call<JsonObject> adminModererTrajet(@Body Map<String, String> data);

    @FormUrlEncoded
    @POST("terminer_trajet.php")
    Call<JsonObject> terminerTrajet(
            @Field("id_trajet") int idTrajet,
            @Field("id_conducteur") int idConducteur
    );


}