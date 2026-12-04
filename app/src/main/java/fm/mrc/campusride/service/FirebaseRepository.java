package fm.mrc.campusride.service;

import android.content.Context;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import fm.mrc.campusride.R;
import fm.mrc.campusride.model.AdminUserRow;
import fm.mrc.campusride.model.DriverRide;
import fm.mrc.campusride.model.DriverRideBooking;
import fm.mrc.campusride.model.NotificationItem;
import fm.mrc.campusride.model.PassengerBooking;
import fm.mrc.campusride.model.Ride;
import fm.mrc.campusride.model.RideMessage;
import fm.mrc.campusride.model.RideRating;
import fm.mrc.campusride.model.UserProfile;

public class FirebaseRepository {

    public interface DataCallback<T> {
        void onResult(T data);
    }

    public interface ActionCallback {
        void onResult(boolean success, String message);
    }

    public interface PublishCallback {
        void onSuccess(String rideId);
        void onError(String message);
    }

    private static FirebaseRepository instance;

    private final FirebaseAuth auth;
    private final FirebaseFirestore db;
    private final String webClientId;

    private FirebaseRepository(Context context) {
        Context appContext = context.getApplicationContext();
        FirebaseApp app = FirebaseApp.getInstance();
        this.auth = FirebaseAuth.getInstance(app);
        String dbId = appContext.getString(R.string.firestore_database_id);
        this.db = FirebaseFirestore.getInstance(app, dbId);
        this.webClientId = appContext.getString(R.string.firebase_web_client_id);
    }

    public static synchronized FirebaseRepository getInstance(Context context) {
        if (instance == null) {
            instance = new FirebaseRepository(context);
        }
        return instance;
    }

    public FirebaseAuth getAuth() {
        return auth;
    }

    public FirebaseUser getCurrentFirebaseUser() {
        return auth.getCurrentUser();
    }

    public GoogleSignInClient buildGoogleSignInClient(Context context) {
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(webClientId)
                .requestEmail()
                .build();
        return GoogleSignIn.getClient(context, gso);
    }

    public void signInWithGoogleToken(String idToken, DataCallback<Boolean> onSuccess, DataCallback<String> onError) {
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        auth.signInWithCredential(credential)
                .addOnSuccessListener(result -> onSuccess.onResult(true))
                .addOnFailureListener(e -> onError.onResult(friendlyError(e, "Connexion Google impossible.")));
    }

    public void signOut(Context context) {
        auth.signOut();
        try {
            buildGoogleSignInClient(context).signOut();
        } catch (Throwable ignored) {
        }
    }

    private static String makeId(String prefix) {
        String rand = UUID.randomUUID().toString().replace("-", "_");
        String combined = prefix + "_" + rand;
        return combined.length() > 120 ? combined.substring(0, 120) : combined;
    }

    private static String friendlyError(Exception e, String fallback) {
        if (e == null || e.getMessage() == null) return fallback;
        String msg = e.getMessage();
        if (msg.contains("PERMISSION_DENIED")) {
            return "Accès refusé par les règles de sécurité Firestore.";
        }
        if (msg.contains("UNAVAILABLE") || msg.contains("network")) {
            return "Erreur réseau. Vérifiez votre connexion Internet.";
        }
        return msg;
    }

    public void fetchUserProfile(FirebaseUser fbUser, DataCallback<UserProfile> onLoaded, DataCallback<String> onError) {
        String uid = fbUser.getUid();
        db.collection("users_public").document(uid).get()
                .addOnSuccessListener(pubSnap -> {
                    if (!pubSnap.exists()) {
                        onLoaded.onResult(null);
                        return;
                    }
                    db.collection("users_private").document(uid).get()
                            .addOnSuccessListener(privSnap -> {
                                UserProfile profile = mapUserProfile(fbUser, pubSnap, privSnap);
                                onLoaded.onResult(profile);
                            })
                            .addOnFailureListener(e -> {
                                UserProfile profile = mapUserProfile(fbUser, pubSnap, null);
                                onLoaded.onResult(profile);
                            });
                })
                .addOnFailureListener(e -> onError.onResult(friendlyError(e, "Impossible de charger le profil.")));
    }

    private UserProfile mapUserProfile(FirebaseUser fbUser, DocumentSnapshot pubSnap, DocumentSnapshot privSnap) {
        UserProfile u = new UserProfile();
        u.uid = fbUser.getUid();
        u.nom = safeStr(pubSnap.getString("nom"));
        u.prenom = safeStr(pubSnap.getString("prenom"));
        u.role = safeStrOr(pubSnap.getString("role"), "etudiant");
        u.statut = safeStrOr(pubSnap.getString("statut"), "actif");
        u.moyenneNotes = safeStrOr(pubSnap.getString("moyenne_notes"), "Nouveau conducteur");
        Long rc = pubSnap.getLong("ratingCount");
        u.ratingCount = rc != null ? rc.intValue() : 0;
        Double rs = pubSnap.getDouble("ratingSum");
        u.ratingSum = rs != null ? rs : 0.0;
        u.universityDomain = safeStr(pubSnap.getString("universityDomain"));
        Boolean uv = pubSnap.getBoolean("isUniversityVerified");
        u.isUniversityVerified = uv != null && uv;

        String privEmail = privSnap != null && privSnap.exists() ? safeStr(privSnap.getString("email")) : "";
        String privPhone = privSnap != null && privSnap.exists() ? safeStr(privSnap.getString("telephone")) : "";
        u.email = !privEmail.isEmpty() ? privEmail : safeStr(fbUser.getEmail());
        u.telephone = privPhone;

        boolean isBootstrappedAdmin = "wissemmourou7@gmail.com".equalsIgnoreCase(fbUser.getEmail())
                && fbUser.isEmailVerified();
        if (isBootstrappedAdmin) {
            u.role = "admin";
        }
        return u;
    }

    public void completeStudentProfile(
            FirebaseUser fbUser,
            String nom,
            String prenom,
            String telephone,
            DataCallback<UserProfile> onSuccess,
            DataCallback<String> onError
    ) {
        String uid = fbUser.getUid();
        String email = CampusUtils.clampStr(safeStr(fbUser.getEmail()), 160);
        String cleanNom = CampusUtils.clampStr(nom, 80);
        String cleanPrenom = CampusUtils.clampStr(prenom, 80);
        String cleanTel = CampusUtils.clampStr(telephone, 30);
        String uniDomain = CampusUtils.clampStr(CampusUtils.extractUniversityDomain(email), 100);
        boolean uniVerified = CampusUtils.isUniversityVerifiedDomain(uniDomain);
        boolean isBootstrappedAdmin = "wissemmourou7@gmail.com".equalsIgnoreCase(email) && fbUser.isEmailVerified();
        String role = isBootstrappedAdmin ? "admin" : "etudiant";

        Map<String, Object> pubMap = new HashMap<>();
        pubMap.put("uid", uid);
        pubMap.put("nom", cleanNom);
        pubMap.put("prenom", cleanPrenom);
        pubMap.put("role", role);
        pubMap.put("statut", "actif");
        pubMap.put("moyenne_notes", "Nouveau conducteur");
        pubMap.put("ratingCount", 0);
        pubMap.put("ratingSum", 0);
        pubMap.put("universityDomain", uniDomain);
        pubMap.put("isUniversityVerified", uniVerified);
        pubMap.put("createdAt", FieldValue.serverTimestamp());
        pubMap.put("updatedAt", FieldValue.serverTimestamp());

        Map<String, Object> privMap = new HashMap<>();
        privMap.put("uid", uid);
        privMap.put("email", email);
        privMap.put("telephone", cleanTel);
        privMap.put("createdAt", FieldValue.serverTimestamp());
        privMap.put("updatedAt", FieldValue.serverTimestamp());

        String notifId = makeId("notif");
        Map<String, Object> notifMap = new HashMap<>();
        notifMap.put("id", notifId);
        notifMap.put("id_utilisateur", uid);
        notifMap.put("message", "Bienvenue sur CampusRide ! Votre profil étudiant est prêt.");
        notifMap.put("date_notification", CampusUtils.nowFormatted());
        notifMap.put("read", false);
        notifMap.put("createdAt", FieldValue.serverTimestamp());

        WriteBatch batch = db.batch();
        batch.set(db.collection("users_public").document(uid), pubMap);
        batch.set(db.collection("users_private").document(uid), privMap);
        batch.set(db.collection("notifications").document(notifId), notifMap);

        batch.commit()
                .addOnSuccessListener(unused -> {
                    UserProfile created = new UserProfile();
                    created.uid = uid;
                    created.nom = cleanNom;
                    created.prenom = cleanPrenom;
                    created.email = email;
                    created.telephone = cleanTel;
                    created.role = role;
                    created.statut = "actif";
                    created.moyenneNotes = "Nouveau conducteur";
                    created.universityDomain = uniDomain;
                    created.isUniversityVerified = uniVerified;
                    onSuccess.onResult(created);
                })
                .addOnFailureListener(e -> onError.onResult(friendlyError(e, "Impossible d'enregistrer le profil.")));
    }

    public void updateStudentProfile(
            UserProfile user,
            String nom,
            String prenom,
            String telephone,
            DataCallback<UserProfile> onSuccess,
            DataCallback<String> onError
    ) {
        String uid = user.uid;
        String cleanNom = CampusUtils.clampStr(nom, 80);
        String cleanPrenom = CampusUtils.clampStr(prenom, 80);
        String cleanTel = CampusUtils.clampStr(telephone, 30);
        String uniDomain = CampusUtils.clampStr(CampusUtils.extractUniversityDomain(user.email), 100);
        boolean uniVerified = CampusUtils.isUniversityVerifiedDomain(uniDomain);

        Map<String, Object> pubUpdate = new HashMap<>();
        pubUpdate.put("nom", cleanNom);
        pubUpdate.put("prenom", cleanPrenom);
        pubUpdate.put("universityDomain", uniDomain);
        pubUpdate.put("isUniversityVerified", uniVerified);
        pubUpdate.put("updatedAt", FieldValue.serverTimestamp());

        Map<String, Object> privUpdate = new HashMap<>();
        privUpdate.put("telephone", cleanTel);
        privUpdate.put("email", CampusUtils.clampStr(user.email, 160));
        privUpdate.put("updatedAt", FieldValue.serverTimestamp());

        WriteBatch batch = db.batch();
        batch.update(db.collection("users_public").document(uid), pubUpdate);
        batch.update(db.collection("users_private").document(uid), privUpdate);

        batch.commit()
                .addOnSuccessListener(unused -> {
                    UserProfile updated = new UserProfile();
                    updated.uid = user.uid;
                    updated.nom = cleanNom;
                    updated.prenom = cleanPrenom;
                    updated.email = user.email;
                    updated.telephone = cleanTel;
                    updated.role = user.role;
                    updated.statut = user.statut;
                    updated.moyenneNotes = user.moyenneNotes;
                    updated.ratingCount = user.ratingCount;
                    updated.ratingSum = user.ratingSum;
                    updated.universityDomain = uniDomain;
                    updated.isUniversityVerified = uniVerified;
                    onSuccess.onResult(updated);
                })
                .addOnFailureListener(e -> onError.onResult(friendlyError(e, "Mise à jour du profil impossible.")));
    }

    public ListenerRegistration subscribeOpenRides(DataCallback<List<Ride>> onData) {
        return db.collection("rides")
                .whereEqualTo("statut", "ouvert")
                .addSnapshotListener((snap, error) -> {
                    if (snap == null) return;
                    List<Ride> rides = new ArrayList<>();
                    for (QueryDocumentSnapshot d : snap) {
                        Ride r = mapRideDoc(d);
                        if (r.placesDisponibles > 0) {
                            rides.add(r);
                        }
                    }
                    Collections.sort(rides, Comparator.comparing(r -> r.dateTrajet + " " + r.heureDepart));
                    onData.onResult(rides);
                });
    }

    public ListenerRegistration subscribeRideById(String rideId, DataCallback<Ride> onData) {
        return db.collection("rides").document(rideId)
                .addSnapshotListener((snap, error) -> {
                    if (snap == null || !snap.exists()) {
                        onData.onResult(null);
                        return;
                    }
                    onData.onResult(mapRideDoc(snap));
                });
    }

    public ListenerRegistration subscribeDriverRatings(String driverUid, DataCallback<List<RideRating>> onData) {
        return db.collection("ratings")
                .whereEqualTo("id_conducteur", driverUid)
                .addSnapshotListener((snap, error) -> {
                    if (snap == null) return;
                    List<RideRating> list = new ArrayList<>();
                    for (QueryDocumentSnapshot d : snap) {
                        RideRating rr = new RideRating();
                        rr.id = d.getId();
                        rr.idTrajet = safeStr(d.getString("id_trajet"));
                        rr.idConducteur = safeStr(d.getString("id_conducteur"));
                        rr.idPassager = safeStr(d.getString("id_passager"));
                        rr.passagerPrenom = safeStrOr(d.getString("passager_prenom"), "Étudiant");
                        Long noteLong = d.getLong("note");
                        rr.note = noteLong != null ? noteLong.intValue() : 5;
                        rr.commentaire = safeStr(d.getString("commentaire"));
                        rr.createdAtLabel = CampusUtils.formatTimestampLabel(d.get("createdAt"));
                        list.add(rr);
                    }
                    onData.onResult(list);
                });
    }

    public void getDriverPublicProfile(String driverUid, DataCallback<UserProfile> onLoaded) {
        db.collection("users_public").document(driverUid).get()
                .addOnSuccessListener(snap -> {
                    if (!snap.exists()) {
                        onLoaded.onResult(null);
                        return;
                    }
                    UserProfile u = new UserProfile();
                    u.uid = driverUid;
                    u.nom = safeStr(snap.getString("nom"));
                    u.prenom = safeStr(snap.getString("prenom"));
                    u.role = safeStrOr(snap.getString("role"), "etudiant");
                    u.statut = safeStrOr(snap.getString("statut"), "actif");
                    u.moyenneNotes = safeStrOr(snap.getString("moyenne_notes"), "Nouveau conducteur");
                    u.universityDomain = safeStr(snap.getString("universityDomain"));
                    Boolean uv = snap.getBoolean("isUniversityVerified");
                    u.isUniversityVerified = uv != null && uv;
                    onLoaded.onResult(u);
                })
                .addOnFailureListener(e -> onLoaded.onResult(null));
    }

    public void publishRide(
            UserProfile driver,
            String depart,
            String arrivee,
            String pickupPoint,
            String dropoffPoint,
            Double originLat,
            Double originLng,
            Double destinationLat,
            Double destinationLng,
            String distanceText,
            String durationText,
            String date,
            String heure,
            int places,
            String prix,
            boolean estRecurrent,
            List<String> joursRecurrence,
            PublishCallback callback
    ) {
        String rideId = makeId("ride");
        List<String> cleanDays = new ArrayList<>();
        if (estRecurrent && joursRecurrence != null) {
            for (int i = 0; i < Math.min(7, joursRecurrence.size()); i++) {
                String day = CampusUtils.clampStr(joursRecurrence.get(i), 16);
                if (!day.isEmpty()) cleanDays.add(day);
            }
        }

        Map<String, Object> rideDoc = new HashMap<>();
        rideDoc.put("id", rideId);
        rideDoc.put("id_conducteur", driver.uid);
        rideDoc.put("conducteur_nom", CampusUtils.clampStr(driver.nom, 80));
        rideDoc.put("conducteur_prenom", CampusUtils.clampStr(driver.prenom, 80));
        rideDoc.put("conducteur_note", CampusUtils.clampStr(
                driver.moyenneNotes.isEmpty() ? "Nouveau conducteur" : driver.moyenneNotes, 40));
        rideDoc.put("ville_depart", CampusUtils.clampStr(depart, 120));
        rideDoc.put("ville_arrivee", CampusUtils.clampStr(arrivee, 120));
        rideDoc.put("pickup_point", CampusUtils.clampStr(pickupPoint, 200));
        rideDoc.put("dropoff_point", CampusUtils.clampStr(dropoffPoint, 200));
        rideDoc.put("date_trajet", CampusUtils.clampStr(date, 10));
        rideDoc.put("heure_depart", CampusUtils.clampStr(heure, 5));
        rideDoc.put("places_totales", places);
        rideDoc.put("places_disponibles", places);
        rideDoc.put("prix", CampusUtils.clampStr(prix, 20));
        rideDoc.put("statut", "ouvert");
        rideDoc.put("est_recurrent", estRecurrent);
        rideDoc.put("jours_recurrence", cleanDays);
        rideDoc.put("createdAt", FieldValue.serverTimestamp());
        rideDoc.put("updatedAt", FieldValue.serverTimestamp());

        if (originLat != null && originLng != null) {
            rideDoc.put("origin_lat", originLat);
            rideDoc.put("origin_lng", originLng);
        }
        if (destinationLat != null && destinationLng != null) {
            rideDoc.put("destination_lat", destinationLat);
            rideDoc.put("destination_lng", destinationLng);
        }
        if (distanceText != null && !distanceText.trim().isEmpty()) {
            rideDoc.put("distance_text", CampusUtils.clampStr(distanceText, 40));
        }
        if (durationText != null && !durationText.trim().isEmpty()) {
            rideDoc.put("duration_text", CampusUtils.clampStr(durationText, 40));
        }

        WriteBatch batch = db.batch();
        batch.set(db.collection("rides").document(rideId), rideDoc);

        if (driver.telephone != null && driver.telephone.trim().length() >= 4) {
            Map<String, Object> contactMap = new HashMap<>();
            contactMap.put("uid", driver.uid);
            contactMap.put("rideId", rideId);
            contactMap.put("telephone", CampusUtils.clampStr(driver.telephone, 30));
            contactMap.put("role", "conducteur");
            contactMap.put("updatedAt", FieldValue.serverTimestamp());
            batch.set(db.collection("rides").document(rideId)
                    .collection("contacts").document(driver.uid), contactMap);
        }

        String notifId = makeId("notif");
        Map<String, Object> notifMap = new HashMap<>();
        notifMap.put("id", notifId);
        notifMap.put("id_utilisateur", driver.uid);
        notifMap.put("message", CampusUtils.clampStr(
                "Vous avez publié le trajet " + depart + " → " + arrivee + " pour le " + date + ".", 400));
        notifMap.put("date_notification", CampusUtils.nowFormatted());
        notifMap.put("read", false);
        notifMap.put("createdAt", FieldValue.serverTimestamp());
        batch.set(db.collection("notifications").document(notifId), notifMap);

        batch.commit()
                .addOnSuccessListener(unused -> callback.onSuccess(rideId))
                .addOnFailureListener(e -> callback.onError(friendlyError(e, "Publication impossible.")));
    }

    public void editRide(
            Ride ride,
            String depart,
            String arrivee,
            String pickupPoint,
            String dropoffPoint,
            Double originLat,
            Double originLng,
            Double destinationLat,
            Double destinationLng,
            String distanceText,
            String durationText,
            String date,
            String heure,
            int places,
            String prix,
            boolean estRecurrent,
            List<String> joursRecurrence,
            ActionCallback callback
    ) {
        int bookedSeats = Math.max(0, ride.placesTotales - ride.placesDisponibles);
        if (places < bookedSeats || places <= 0) {
            callback.onResult(false, "Le nombre de places doit être au moins égal aux places déjà réservées (" + bookedSeats + ").");
            return;
        }
        int remaining = places - bookedSeats;
        List<String> cleanDays = new ArrayList<>();
        if (estRecurrent && joursRecurrence != null) {
            for (int i = 0; i < Math.min(7, joursRecurrence.size()); i++) {
                String day = CampusUtils.clampStr(joursRecurrence.get(i), 16);
                if (!day.isEmpty()) cleanDays.add(day);
            }
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("ville_depart", CampusUtils.clampStr(depart, 120));
        updates.put("ville_arrivee", CampusUtils.clampStr(arrivee, 120));
        updates.put("pickup_point", CampusUtils.clampStr(pickupPoint, 200));
        updates.put("dropoff_point", CampusUtils.clampStr(dropoffPoint, 200));
        updates.put("date_trajet", CampusUtils.clampStr(date, 10));
        updates.put("heure_depart", CampusUtils.clampStr(heure, 5));
        updates.put("places_totales", places);
        updates.put("places_disponibles", remaining);
        updates.put("prix", CampusUtils.clampStr(prix, 20));
        updates.put("statut", remaining == 0 ? "complet" : "ouvert");
        updates.put("est_recurrent", estRecurrent);
        updates.put("jours_recurrence", cleanDays);
        updates.put("updatedAt", FieldValue.serverTimestamp());

        if (originLat != null && originLng != null) {
            updates.put("origin_lat", originLat);
            updates.put("origin_lng", originLng);
        }
        if (destinationLat != null && destinationLng != null) {
            updates.put("destination_lat", destinationLat);
            updates.put("destination_lng", destinationLng);
        }
        if (distanceText != null && !distanceText.trim().isEmpty()) {
            updates.put("distance_text", CampusUtils.clampStr(distanceText, 40));
        }
        if (durationText != null && !durationText.trim().isEmpty()) {
            updates.put("duration_text", CampusUtils.clampStr(durationText, 40));
        }

        db.collection("rides").document(ride.id)
                .update(updates)
                .addOnSuccessListener(unused -> callback.onResult(true, "Trajet modifié avec succès"))
                .addOnFailureListener(e -> callback.onResult(false, friendlyError(e, "Modification impossible.")));
    }

    public void updateRideStatusByDriver(DriverRide ride, String newStatus, ActionCallback callback) {
        WriteBatch batch = db.batch();
        Map<String, Object> rideUpdate = new HashMap<>();
        rideUpdate.put("statut", newStatus);
        rideUpdate.put("updatedAt", FieldValue.serverTimestamp());
        batch.update(db.collection("rides").document(ride.id), rideUpdate);

        for (DriverRideBooking demande : ride.demandes) {
            Map<String, Object> bUpdate = new HashMap<>();
            bUpdate.put("statut_trajet", newStatus);
            bUpdate.put("updatedAt", FieldValue.serverTimestamp());
            batch.update(db.collection("bookings").document(demande.idDemande), bUpdate);

            boolean shouldNotify = ("annule".equals(newStatus)
                    && ("en_attente".equals(demande.statut) || "acceptee".equals(demande.statut)))
                    || ("termine".equals(newStatus) && "acceptee".equals(demande.statut));

            if (shouldNotify) {
                String notifId = makeId("notif");
                String msg = "annule".equals(newStatus)
                        ? "Le trajet " + ride.villeDepart + " → " + ride.villeArrivee + " (" + ride.dateTrajet + ") a été annulé par le conducteur."
                        : "Le trajet " + ride.villeDepart + " → " + ride.villeArrivee + " (" + ride.dateTrajet + ") est terminé. Vous pouvez noter le conducteur.";
                Map<String, Object> notif = new HashMap<>();
                notif.put("id", notifId);
                notif.put("id_utilisateur", demande.idPassager);
                notif.put("message", CampusUtils.clampStr(msg, 400));
                notif.put("date_notification", CampusUtils.nowFormatted());
                notif.put("read", false);
                notif.put("createdAt", FieldValue.serverTimestamp());
                batch.set(db.collection("notifications").document(notifId), notif);
            }
        }

        batch.commit()
                .addOnSuccessListener(unused -> callback.onResult(true,
                        "annule".equals(newStatus) ? "Trajet annulé avec succès" : "Trajet marqué comme terminé"))
                .addOnFailureListener(e -> callback.onResult(false, friendlyError(e, "Action impossible.")));
    }

    public void sendBookingRequest(UserProfile passenger, Ride ride, int nbPlaces, ActionCallback callback) {
        if (ride.idConducteur.equals(passenger.uid)) {
            callback.onResult(false, "Vous ne pouvez pas réserver votre propre trajet");
            return;
        }
        if (!"ouvert".equals(ride.statut)) {
            callback.onResult(false, "Ce trajet n'est plus ouvert aux réservations");
            return;
        }
        if (nbPlaces <= 0 || nbPlaces > ride.placesDisponibles) {
            callback.onResult(false, "Nombre de places invalide (" + ride.placesDisponibles + " disponible(s))");
            return;
        }

        String bookingId = ride.id + "_" + passenger.uid;
        DocumentReference bookingRef = db.collection("bookings").document(bookingId);

        db.runTransaction(tx -> {
            DocumentSnapshot existingSnap = tx.get(bookingRef);
            if (existingSnap.exists()) {
                String status = safeStr(existingSnap.getString("statut_demande"));
                if (!"annulee_passager".equals(status)) {
                    throw new IllegalStateException("ALREADY_BOOKED");
                }
                Map<String, Object> rebook = new HashMap<>();
                rebook.put("nb_places", nbPlaces);
                rebook.put("statut_demande", "en_attente");
                rebook.put("statut_trajet", ride.statut);
                rebook.put("updatedAt", FieldValue.serverTimestamp());
                tx.update(bookingRef, rebook);
            } else {
                Map<String, Object> bMap = new HashMap<>();
                bMap.put("id", bookingId);
                bMap.put("id_trajet", ride.id);
                bMap.put("id_conducteur", ride.idConducteur);
                bMap.put("id_passager", passenger.uid);
                bMap.put("passager_nom", CampusUtils.clampStr(passenger.nom, 80));
                bMap.put("passager_prenom", CampusUtils.clampStr(passenger.prenom, 80));
                bMap.put("conducteur_nom", CampusUtils.clampStr(ride.conducteurNom, 80));
                bMap.put("conducteur_prenom", CampusUtils.clampStr(ride.conducteurPrenom, 80));
                bMap.put("ville_depart", CampusUtils.clampStr(ride.villeDepart, 120));
                bMap.put("ville_arrivee", CampusUtils.clampStr(ride.villeArrivee, 120));
                bMap.put("pickup_point", CampusUtils.clampStr(ride.pickupPoint, 200));
                bMap.put("dropoff_point", CampusUtils.clampStr(ride.dropoffPoint, 200));
                bMap.put("date_trajet", CampusUtils.clampStr(ride.dateTrajet, 10));
                bMap.put("heure_depart", CampusUtils.clampStr(ride.heureDepart, 5));
                bMap.put("prix", CampusUtils.clampStr(ride.prix, 20));
                bMap.put("nb_places", nbPlaces);
                bMap.put("statut_demande", "en_attente");
                bMap.put("statut_trajet", ride.statut);
                bMap.put("hasRated", false);
                bMap.put("createdAt", FieldValue.serverTimestamp());
                bMap.put("updatedAt", FieldValue.serverTimestamp());
                tx.set(bookingRef, bMap);
            }

            if (passenger.telephone != null && passenger.telephone.trim().length() >= 4) {
                Map<String, Object> contact = new HashMap<>();
                contact.put("uid", passenger.uid);
                contact.put("rideId", ride.id);
                contact.put("telephone", CampusUtils.clampStr(passenger.telephone, 30));
                contact.put("role", "passager");
                contact.put("updatedAt", FieldValue.serverTimestamp());
                tx.set(db.collection("rides").document(ride.id)
                        .collection("contacts").document(passenger.uid), contact);
            }

            String notifId = makeId("notif");
            Map<String, Object> notif = new HashMap<>();
            notif.put("id", notifId);
            notif.put("id_utilisateur", ride.idConducteur);
            notif.put("message", CampusUtils.clampStr(
                    passenger.prenom + " " + passenger.nom + " a demandé " + nbPlaces
                            + " place(s) pour votre trajet " + ride.villeDepart + " → " + ride.villeArrivee
                            + " (" + ride.dateTrajet + ").", 400));
            notif.put("date_notification", CampusUtils.nowFormatted());
            notif.put("read", false);
            notif.put("createdAt", FieldValue.serverTimestamp());
            tx.set(db.collection("notifications").document(notifId), notif);
            return null;
        }).addOnSuccessListener(unused -> callback.onResult(true, "Demande de réservation envoyée avec succès"))
          .addOnFailureListener(e -> {
              if (e.getMessage() != null && e.getMessage().contains("ALREADY_BOOKED")) {
                  callback.onResult(false, "Vous avez déjà une demande en cours ou traitée pour ce trajet");
              } else {
                  callback.onResult(false, friendlyError(e, "Impossible d'envoyer la demande."));
              }
          });
    }

    public void respondToBooking(DriverRide ride, DriverRideBooking demande, String decision, ActionCallback callback) {
        DocumentReference rideRef = db.collection("rides").document(ride.id);
        DocumentReference bookingRef = db.collection("bookings").document(demande.idDemande);

        db.runTransaction(tx -> {
            DocumentSnapshot rideSnap = tx.get(rideRef);
            DocumentSnapshot bookingSnap = tx.get(bookingRef);
            if (!rideSnap.exists() || !bookingSnap.exists()) {
                throw new IllegalStateException("NOT_FOUND");
            }

            String currentStatus = safeStr(bookingSnap.getString("statut_demande"));
            if (!"en_attente".equals(currentStatus)) {
                throw new IllegalStateException("ALREADY_PROCESSED");
            }

            String rideStatus = safeStr(rideSnap.getString("statut"));
            if ("acceptee".equals(decision)) {
                Long availLong = rideSnap.getLong("places_disponibles");
                Long reqLong = bookingSnap.getLong("nb_places");
                int available = availLong != null ? availLong.intValue() : 0;
                int requested = reqLong != null ? reqLong.intValue() : 1;
                if (!"ouvert".equals(rideStatus) || available < requested) {
                    throw new IllegalStateException("NO_SEATS");
                }
                int nextPlaces = available - requested;
                String nextStatus = nextPlaces == 0 ? "complet" : "ouvert";

                Map<String, Object> rideUp = new HashMap<>();
                rideUp.put("places_disponibles", nextPlaces);
                rideUp.put("statut", nextStatus);
                rideUp.put("updatedAt", FieldValue.serverTimestamp());
                tx.update(rideRef, rideUp);

                Map<String, Object> bUp = new HashMap<>();
                bUp.put("statut_demande", "acceptee");
                bUp.put("statut_trajet", nextStatus);
                bUp.put("updatedAt", FieldValue.serverTimestamp());
                tx.update(bookingRef, bUp);
            } else {
                Map<String, Object> bUp = new HashMap<>();
                bUp.put("statut_demande", "refusee");
                bUp.put("statut_trajet", rideStatus);
                bUp.put("updatedAt", FieldValue.serverTimestamp());
                tx.update(bookingRef, bUp);
            }

            String notifId = makeId("notif");
            String msg = "acceptee".equals(decision)
                    ? "Votre demande pour " + ride.villeDepart + " → " + ride.villeArrivee + " (" + ride.dateTrajet + ") a été acceptée."
                    : "Votre demande pour " + ride.villeDepart + " → " + ride.villeArrivee + " (" + ride.dateTrajet + ") a été refusée.";
            Map<String, Object> notif = new HashMap<>();
            notif.put("id", notifId);
            notif.put("id_utilisateur", demande.idPassager);
            notif.put("message", CampusUtils.clampStr(msg, 400));
            notif.put("date_notification", CampusUtils.nowFormatted());
            notif.put("read", false);
            notif.put("createdAt", FieldValue.serverTimestamp());
            tx.set(db.collection("notifications").document(notifId), notif);
            return null;
        }).addOnSuccessListener(unused -> callback.onResult(true,
                "acceptee".equals(decision) ? "Demande acceptée" : "Demande refusée"))
          .addOnFailureListener(e -> {
              String m = e.getMessage() != null ? e.getMessage() : "";
              if (m.contains("NOT_FOUND")) {
                  callback.onResult(false, "Trajet ou demande introuvable");
              } else if (m.contains("ALREADY_PROCESSED")) {
                  callback.onResult(false, "Cette demande a déjà été traitée");
              } else if (m.contains("NO_SEATS")) {
                  callback.onResult(false, "Nombre de places disponibles insuffisant");
              } else {
                  callback.onResult(false, friendlyError(e, "Traitement impossible."));
              }
          });
    }

    public void cancelPassengerBooking(UserProfile passenger, PassengerBooking booking, ActionCallback callback) {
        DocumentReference rideRef = db.collection("rides").document(booking.idTrajet);
        DocumentReference bookingRef = db.collection("bookings").document(booking.idDemande);

        db.runTransaction(tx -> {
            DocumentSnapshot bookingSnap = tx.get(bookingRef);
            DocumentSnapshot rideSnap = tx.get(rideRef);
            if (!bookingSnap.exists() || !rideSnap.exists()) {
                throw new IllegalStateException("NOT_FOUND");
            }
            String currentStatus = safeStr(bookingSnap.getString("statut_demande"));
            if (!"en_attente".equals(currentStatus) && !"acceptee".equals(currentStatus)) {
                throw new IllegalStateException("CANNOT_CANCEL");
            }

            Map<String, Object> bUp = new HashMap<>();
            bUp.put("statut_demande", "annulee_passager");
            bUp.put("updatedAt", FieldValue.serverTimestamp());
            tx.update(bookingRef, bUp);

            String rideStatus = safeStr(rideSnap.getString("statut"));
            if ("acceptee".equals(currentStatus) && ("ouvert".equals(rideStatus) || "complet".equals(rideStatus))) {
                Long totalLong = rideSnap.getLong("places_totales");
                Long availLong = rideSnap.getLong("places_disponibles");
                int total = totalLong != null ? totalLong.intValue() : 1;
                int avail = availLong != null ? availLong.intValue() : 0;
                int restored = Math.min(total, avail + booking.nbPlaces);

                Map<String, Object> rUp = new HashMap<>();
                rUp.put("places_disponibles", restored);
                rUp.put("statut", restored > 0 ? "ouvert" : rideStatus);
                rUp.put("updatedAt", FieldValue.serverTimestamp());
                tx.update(rideRef, rUp);
            }

            String notifId = makeId("notif");
            Map<String, Object> notif = new HashMap<>();
            notif.put("id", notifId);
            notif.put("id_utilisateur", booking.idConducteur);
            notif.put("message", CampusUtils.clampStr(
                    passenger.prenom + " " + passenger.nom + " a annulé sa réservation pour "
                            + booking.villeDepart + " → " + booking.villeArrivee
                            + " (" + booking.dateTrajet + ").", 400));
            notif.put("date_notification", CampusUtils.nowFormatted());
            notif.put("read", false);
            notif.put("createdAt", FieldValue.serverTimestamp());
            tx.set(db.collection("notifications").document(notifId), notif);
            return null;
        }).addOnSuccessListener(unused -> callback.onResult(true, "Réservation annulée et places mises à jour"))
          .addOnFailureListener(e -> {
              String m = e.getMessage() != null ? e.getMessage() : "";
              if (m.contains("NOT_FOUND")) {
                  callback.onResult(false, "Réservation introuvable");
              } else if (m.contains("CANNOT_CANCEL")) {
                  callback.onResult(false, "Cette réservation ne peut plus être annulée");
              } else {
                  callback.onResult(false, friendlyError(e, "Annulation impossible."));
              }
          });
    }

    public void submitDriverRating(
            UserProfile passenger,
            PassengerBooking booking,
            int note,
            String commentaire,
            ActionCallback callback
    ) {
        int cleanNote = Math.max(1, Math.min(5, note));
        String ratingId = booking.idTrajet + "_" + passenger.uid;

        WriteBatch batch = db.batch();
        Map<String, Object> ratingMap = new HashMap<>();
        ratingMap.put("id", ratingId);
        ratingMap.put("id_trajet", booking.idTrajet);
        ratingMap.put("id_conducteur", booking.idConducteur);
        ratingMap.put("id_passager", passenger.uid);
        ratingMap.put("passager_prenom", CampusUtils.clampStr(passenger.prenom, 80));
        ratingMap.put("note", cleanNote);
        ratingMap.put("commentaire", CampusUtils.clampStr(commentaire, 400));
        ratingMap.put("createdAt", FieldValue.serverTimestamp());
        batch.set(db.collection("ratings").document(ratingId), ratingMap);

        Map<String, Object> bUp = new HashMap<>();
        bUp.put("hasRated", true);
        bUp.put("updatedAt", FieldValue.serverTimestamp());
        batch.update(db.collection("bookings").document(booking.idDemande), bUp);

        String notifId = makeId("notif");
        Map<String, Object> notif = new HashMap<>();
        notif.put("id", notifId);
        notif.put("id_utilisateur", booking.idConducteur);
        notif.put("message", CampusUtils.clampStr(
                passenger.prenom + " vous a attribué la note de " + cleanNote
                        + "/5 pour le trajet " + booking.villeDepart + " → " + booking.villeArrivee + ".", 400));
        notif.put("date_notification", CampusUtils.nowFormatted());
        notif.put("read", false);
        notif.put("createdAt", FieldValue.serverTimestamp());
        batch.set(db.collection("notifications").document(notifId), notif);

        batch.commit()
                .addOnSuccessListener(unused -> callback.onResult(true, "Merci pour votre avis !"))
                .addOnFailureListener(e -> callback.onResult(false, friendlyError(e, "Envoi de l'avis impossible.")));
    }

    public ListenerRegistration subscribeDriverRides(String driverUid, DataCallback<List<DriverRide>> onData) {
        final List<DriverRide> latestRides = new ArrayList<>();
        final List<DriverRideBookingWithRide> bookingRows = new ArrayList<>();

        Runnable emit = () -> {
            List<DriverRide> merged = new ArrayList<>();
            for (DriverRide ride : latestRides) {
                DriverRide copy = copyAsDriverRide(ride);
                for (DriverRideBookingWithRide b : bookingRows) {
                    if (ride.id.equals(b.idTrajet)) {
                        copy.demandes.add(b.booking);
                    }
                }
                merged.add(copy);
            }
            onData.onResult(merged);
        };

        ListenerRegistration rReg = db.collection("rides")
                .whereEqualTo("id_conducteur", driverUid)
                .addSnapshotListener((snap, error) -> {
                    if (snap == null) return;
                    latestRides.clear();
                    for (QueryDocumentSnapshot d : snap) {
                        latestRides.add(copyAsDriverRide(mapRideDoc(d)));
                    }
                    Collections.sort(latestRides, (a, b) -> b.dateTrajet.compareTo(a.dateTrajet));
                    emit.run();
                });

        ListenerRegistration bReg = db.collection("bookings")
                .whereEqualTo("id_conducteur", driverUid)
                .addSnapshotListener((snap, error) -> {
                    if (snap == null) return;
                    bookingRows.clear();
                    for (QueryDocumentSnapshot d : snap) {
                        DriverRideBooking drb = new DriverRideBooking();
                        drb.idDemande = d.getId();
                        drb.idPassager = safeStr(d.getString("id_passager"));
                        drb.nom = safeStr(d.getString("passager_nom"));
                        drb.prenom = safeStr(d.getString("passager_prenom"));
                        Long pl = d.getLong("nb_places");
                        drb.nbPlaces = pl != null ? pl.intValue() : 1;
                        drb.statut = safeStrOr(d.getString("statut_demande"), "en_attente");
                        bookingRows.add(new DriverRideBookingWithRide(safeStr(d.getString("id_trajet")), drb));
                    }
                    emit.run();
                });

        return () -> {
            rReg.remove();
            bReg.remove();
        };
    }

    private static class DriverRideBookingWithRide {
        final String idTrajet;
        final DriverRideBooking booking;

        DriverRideBookingWithRide(String idTrajet, DriverRideBooking booking) {
            this.idTrajet = idTrajet;
            this.booking = booking;
        }
    }

    public ListenerRegistration subscribePassengerBookings(String passengerUid, DataCallback<List<PassengerBooking>> onData) {
        return db.collection("bookings")
                .whereEqualTo("id_passager", passengerUid)
                .addSnapshotListener((snap, error) -> {
                    if (snap == null) return;
                    List<PassengerBooking> list = new ArrayList<>();
                    for (QueryDocumentSnapshot d : snap) {
                        PassengerBooking pb = new PassengerBooking();
                        pb.idDemande = d.getId();
                        pb.idTrajet = safeStr(d.getString("id_trajet"));
                        pb.idConducteur = safeStr(d.getString("id_conducteur"));
                        pb.villeDepart = safeStr(d.getString("ville_depart"));
                        pb.villeArrivee = safeStr(d.getString("ville_arrivee"));
                        pb.pickupPoint = safeStr(d.getString("pickup_point"));
                        pb.dropoffPoint = safeStr(d.getString("dropoff_point"));
                        pb.dateTrajet = safeStr(d.getString("date_trajet"));
                        pb.heureDepart = safeStr(d.getString("heure_depart"));
                        pb.nom = safeStr(d.getString("conducteur_nom"));
                        pb.prenom = safeStr(d.getString("conducteur_prenom"));
                        pb.statutDemande = safeStrOr(d.getString("statut_demande"), "en_attente");
                        pb.statutTrajet = safeStrOr(d.getString("statut_trajet"), "ouvert");
                        Long pl = d.getLong("nb_places");
                        pb.nbPlaces = pl != null ? pl.intValue() : 1;
                        pb.prix = safeStrOr(d.getString("prix"), "0");
                        Boolean rated = d.getBoolean("hasRated");
                        pb.hasRated = rated != null && rated;
                        list.add(pb);
                    }
                    Collections.sort(list, (a, b) -> b.dateTrajet.compareTo(a.dateTrajet));
                    onData.onResult(list);
                });
    }

    public ListenerRegistration subscribeNotifications(String uid, DataCallback<List<NotificationItem>> onData) {
        return db.collection("notifications")
                .whereEqualTo("id_utilisateur", uid)
                .addSnapshotListener((snap, error) -> {
                    if (snap == null) return;
                    List<NotificationItem> list = new ArrayList<>();
                    for (QueryDocumentSnapshot d : snap) {
                        NotificationItem item = new NotificationItem();
                        item.idNotification = d.getId();
                        item.idUtilisateur = safeStr(d.getString("id_utilisateur"));
                        item.message = safeStr(d.getString("message"));
                        item.dateNotification = safeStr(d.getString("date_notification"));
                        Boolean rd = d.getBoolean("read");
                        item.read = rd != null && rd;
                        list.add(item);
                    }
                    Collections.sort(list, (a, b) -> b.dateNotification.compareTo(a.dateNotification));
                    onData.onResult(list);
                });
    }

    public void markNotificationRead(String notificationId) {
        db.collection("notifications").document(notificationId)
                .update("read", true);
    }

    public void getCoordinationContact(String rideId, String targetUid, DataCallback<String> onLoaded) {
        db.collection("rides").document(rideId)
                .collection("contacts").document(targetUid)
                .get()
                .addOnSuccessListener(snap -> {
                    if (!snap.exists()) {
                        onLoaded.onResult(null);
                        return;
                    }
                    String tel = snap.getString("telephone");
                    onLoaded.onResult(tel != null && !tel.isEmpty() ? tel : null);
                })
                .addOnFailureListener(e -> onLoaded.onResult(null));
    }

    public ListenerRegistration subscribeRideMessages(String rideId, DataCallback<List<RideMessage>> onData) {
        return db.collection("rides").document(rideId).collection("messages")
                .whereEqualTo("rideId", rideId)
                .addSnapshotListener((snap, error) -> {
                    if (snap == null) return;
                    List<RideMessage> list = new ArrayList<>();
                    for (QueryDocumentSnapshot d : snap) {
                        RideMessage msg = new RideMessage();
                        msg.id = d.getId();
                        msg.rideId = safeStr(d.getString("rideId"));
                        msg.senderId = safeStr(d.getString("senderId"));
                        msg.senderName = safeStr(d.getString("senderName"));
                        msg.text = safeStr(d.getString("text"));
                        Object createdObj = d.get("createdAt");
                        msg.createdAtLabel = CampusUtils.formatTimestampLabel(createdObj);
                        if (createdObj instanceof com.google.firebase.Timestamp) {
                            msg.sortMs = ((com.google.firebase.Timestamp) createdObj).toDate().getTime();
                        } else {
                            msg.sortMs = System.currentTimeMillis();
                        }
                        list.add(msg);
                    }
                    Collections.sort(list, Comparator.comparingLong(m -> m.sortMs));
                    onData.onResult(list);
                });
    }

    public void sendRideMessage(String rideId, UserProfile sender, String text, ActionCallback callback) {
        String clean = CampusUtils.clampStr(text, 500);
        if (clean.isEmpty()) {
            callback.onResult(false, "Message vide");
            return;
        }
        String msgId = makeId("msg");
        Map<String, Object> map = new HashMap<>();
        map.put("id", msgId);
        map.put("rideId", rideId);
        map.put("senderId", sender.uid);
        map.put("senderName", CampusUtils.clampStr(sender.prenom + " " + sender.nom, 100));
        map.put("text", clean);
        map.put("createdAt", FieldValue.serverTimestamp());

        db.collection("rides").document(rideId)
                .collection("messages").document(msgId)
                .set(map)
                .addOnSuccessListener(unused -> callback.onResult(true, "Envoyé"))
                .addOnFailureListener(e -> callback.onResult(false, friendlyError(e, "Envoi impossible.")));
    }

    public ListenerRegistration adminSubscribeUsers(DataCallback<List<AdminUserRow>> onData) {
        return db.collection("users_public")
                .addSnapshotListener((snap, error) -> {
                    if (snap == null) return;
                    List<AdminUserRow> list = new ArrayList<>();
                    for (QueryDocumentSnapshot d : snap) {
                        AdminUserRow row = new AdminUserRow();
                        row.uid = d.getId();
                        row.nom = safeStr(d.getString("nom"));
                        row.prenom = safeStr(d.getString("prenom"));
                        row.role = safeStrOr(d.getString("role"), "etudiant");
                        row.statut = safeStrOr(d.getString("statut"), "actif");
                        row.universityDomain = safeStr(d.getString("universityDomain"));
                        Boolean uv = d.getBoolean("isUniversityVerified");
                        row.isUniversityVerified = uv != null && uv;
                        list.add(row);
                    }
                    onData.onResult(list);
                });
    }

    public void adminUpdateUserStatus(String targetUid, String statut, ActionCallback callback) {
        Map<String, Object> up = new HashMap<>();
        up.put("statut", statut);
        up.put("updatedAt", FieldValue.serverTimestamp());
        db.collection("users_public").document(targetUid)
                .update(up)
                .addOnSuccessListener(unused -> callback.onResult(true, "Statut mis à jour"))
                .addOnFailureListener(e -> callback.onResult(false, friendlyError(e, "Mise à jour impossible.")));
    }

    public ListenerRegistration adminSubscribeRides(DataCallback<List<Ride>> onData) {
        return db.collection("rides")
                .addSnapshotListener((snap, error) -> {
                    if (snap == null) return;
                    List<Ride> list = new ArrayList<>();
                    for (QueryDocumentSnapshot d : snap) {
                        list.add(mapRideDoc(d));
                    }
                    Collections.sort(list, (a, b) -> b.dateTrajet.compareTo(a.dateTrajet));
                    onData.onResult(list);
                });
    }

    public void adminCancelRide(Ride ride, ActionCallback callback) {
        db.collection("bookings")
                .whereEqualTo("id_trajet", ride.id)
                .get()
                .addOnSuccessListener(bookingsSnap -> {
                    WriteBatch batch = db.batch();
                    Map<String, Object> rUp = new HashMap<>();
                    rUp.put("statut", "annule");
                    rUp.put("updatedAt", FieldValue.serverTimestamp());
                    batch.update(db.collection("rides").document(ride.id), rUp);

                    String notifDriverId = makeId("notif");
                    Map<String, Object> notifDriver = new HashMap<>();
                    notifDriver.put("id", notifDriverId);
                    notifDriver.put("id_utilisateur", ride.idConducteur);
                    notifDriver.put("message", CampusUtils.clampStr(
                            "Votre trajet " + ride.villeDepart + " → " + ride.villeArrivee
                                    + " (" + ride.dateTrajet + ") a été annulé par l'administrateur.", 400));
                    notifDriver.put("date_notification", CampusUtils.nowFormatted());
                    notifDriver.put("read", false);
                    notifDriver.put("createdAt", FieldValue.serverTimestamp());
                    batch.set(db.collection("notifications").document(notifDriverId), notifDriver);

                    for (QueryDocumentSnapshot bDoc : bookingsSnap) {
                        Map<String, Object> bUp = new HashMap<>();
                        bUp.put("statut_trajet", "annule");
                        bUp.put("updatedAt", FieldValue.serverTimestamp());
                        batch.update(bDoc.getReference(), bUp);

                        String bStatus = safeStr(bDoc.getString("statut_demande"));
                        if ("en_attente".equals(bStatus) || "acceptee".equals(bStatus)) {
                            String nId = makeId("notif");
                            Map<String, Object> nMap = new HashMap<>();
                            nMap.put("id", nId);
                            nMap.put("id_utilisateur", safeStr(bDoc.getString("id_passager")));
                            nMap.put("message", CampusUtils.clampStr(
                                    "Le trajet " + ride.villeDepart + " → " + ride.villeArrivee
                                            + " (" + ride.dateTrajet + ") a été annulé par la modération.", 400));
                            nMap.put("date_notification", CampusUtils.nowFormatted());
                            nMap.put("read", false);
                            nMap.put("createdAt", FieldValue.serverTimestamp());
                            batch.set(db.collection("notifications").document(nId), nMap);
                        }
                    }

                    batch.commit()
                            .addOnSuccessListener(unused -> callback.onResult(true, "Trajet annulé par l'administrateur"))
                            .addOnFailureListener(e -> callback.onResult(false, friendlyError(e, "Annulation impossible.")));
                })
                .addOnFailureListener(e -> callback.onResult(false, friendlyError(e, "Annulation impossible.")));
    }

    private Ride mapRideDoc(DocumentSnapshot d) {
        Ride r = new Ride();
        r.id = d.getId();
        r.idConducteur = safeStr(d.getString("id_conducteur"));
        r.conducteurNom = safeStr(d.getString("conducteur_nom"));
        r.conducteurPrenom = safeStr(d.getString("conducteur_prenom"));
        r.conducteurNote = safeStrOr(d.getString("conducteur_note"), "Nouveau conducteur");
        r.villeDepart = safeStr(d.getString("ville_depart"));
        r.villeArrivee = safeStr(d.getString("ville_arrivee"));
        r.pickupPoint = safeStr(d.getString("pickup_point"));
        r.dropoffPoint = safeStr(d.getString("dropoff_point"));
        r.originLat = d.getDouble("origin_lat");
        r.originLng = d.getDouble("origin_lng");
        r.destinationLat = d.getDouble("destination_lat");
        r.destinationLng = d.getDouble("destination_lng");
        r.distanceText = d.getString("distance_text");
        r.durationText = d.getString("duration_text");
        r.dateTrajet = safeStr(d.getString("date_trajet"));
        r.heureDepart = safeStr(d.getString("heure_depart"));
        Long pt = d.getLong("places_totales");
        r.placesTotales = pt != null ? pt.intValue() : 1;
        Long pd = d.getLong("places_disponibles");
        r.placesDisponibles = pd != null ? pd.intValue() : 0;
        r.prix = safeStrOr(d.getString("prix"), "0");
        r.statut = safeStrOr(d.getString("statut"), "ouvert");
        Boolean rec = d.getBoolean("est_recurrent");
        r.estRecurrent = rec != null && rec;
        Object joursObj = d.get("jours_recurrence");
        if (joursObj instanceof List<?>) {
            for (Object o : (List<?>) joursObj) {
                if (o != null) {
                    r.joursRecurrence.add(String.valueOf(o));
                }
            }
        }
        return r;
    }

    private DriverRide copyAsDriverRide(Ride r) {
        DriverRide dr = new DriverRide();
        dr.id = r.id;
        dr.idConducteur = r.idConducteur;
        dr.conducteurNom = r.conducteurNom;
        dr.conducteurPrenom = r.conducteurPrenom;
        dr.conducteurNote = r.conducteurNote;
        dr.villeDepart = r.villeDepart;
        dr.villeArrivee = r.villeArrivee;
        dr.pickupPoint = r.pickupPoint;
        dr.dropoffPoint = r.dropoffPoint;
        dr.originLat = r.originLat;
        dr.originLng = r.originLng;
        dr.destinationLat = r.destinationLat;
        dr.destinationLng = r.destinationLng;
        dr.distanceText = r.distanceText;
        dr.durationText = r.durationText;
        dr.dateTrajet = r.dateTrajet;
        dr.heureDepart = r.heureDepart;
        dr.placesTotales = r.placesTotales;
        dr.placesDisponibles = r.placesDisponibles;
        dr.prix = r.prix;
        dr.statut = r.statut;
        dr.estRecurrent = r.estRecurrent;
        dr.joursRecurrence = new ArrayList<>(r.joursRecurrence);
        return dr;
    }

    private static String safeStr(String v) {
        return v != null ? v : "";
    }

    private static String safeStrOr(String v, String fallback) {
        return v != null && !v.isEmpty() ? v : fallback;
    }
}
