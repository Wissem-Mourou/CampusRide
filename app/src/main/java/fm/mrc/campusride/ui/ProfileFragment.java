package fm.mrc.campusride.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import fm.mrc.campusride.R;
import fm.mrc.campusride.databinding.FragmentProfileBinding;
import fm.mrc.campusride.model.UserProfile;
import fm.mrc.campusride.service.FirebaseRepository;

public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;
    private FirebaseRepository repo;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repo = FirebaseRepository.getInstance(requireContext());

        HomeActivity home = (HomeActivity) getActivity();
        if (home == null) return;

        bindUser(home.getCurrentUser());

        binding.btnSaveProfile.setOnClickListener(v -> saveChanges());
        binding.btnProfileBookings.setOnClickListener(v -> {
            Intent i = new Intent(requireContext(), MyBookingsActivity.class);
            i.putExtra(HomeActivity.EXTRA_USER, home.getCurrentUser());
            startActivity(i);
        });
        binding.btnProfileNotifications.setOnClickListener(v -> {
            Intent i = new Intent(requireContext(), NotificationsActivity.class);
            i.putExtra(HomeActivity.EXTRA_USER, home.getCurrentUser());
            startActivity(i);
        });
        binding.btnProfileAdmin.setOnClickListener(v -> {
            Intent i = new Intent(requireContext(), AdminActivity.class);
            i.putExtra(HomeActivity.EXTRA_USER, home.getCurrentUser());
            startActivity(i);
        });
        binding.btnProfileLogout.setOnClickListener(v -> home.performLogout());
    }

    private void bindUser(UserProfile u) {
        String init = "";
        if (!u.prenom.isEmpty()) init += u.prenom.substring(0, 1).toUpperCase();
        if (!u.nom.isEmpty()) init += u.nom.substring(0, 1).toUpperCase();
        binding.tvProfileInitials.setText(init.isEmpty() ? "CR" : init);
        binding.tvProfileFullName.setText(u.fullName());
        binding.tvProfileEmail.setText(u.email);
        binding.tvProfileRating.setText(u.moyenneNotes);
        binding.tvProfileUniBadge.setVisibility(u.isUniversityVerified ? View.VISIBLE : View.GONE);
        binding.btnProfileAdmin.setVisibility(u.isAdmin() ? View.VISIBLE : View.GONE);

        binding.etProfilePrenom.setText(u.prenom);
        binding.etProfileNom.setText(u.nom);
        binding.etProfilePhone.setText(u.telephone);
    }

    private void saveChanges() {
        HomeActivity home = (HomeActivity) getActivity();
        if (home == null) return;
        UserProfile current = home.getCurrentUser();

        String prenom = binding.etProfilePrenom.getText().toString().trim();
        String nom = binding.etProfileNom.getText().toString().trim();
        String tel = binding.etProfilePhone.getText().toString().trim();

        if (prenom.isEmpty() || nom.isEmpty() || tel.length() < 4) {
            showStatus("Veuillez remplir prénom, nom et téléphone (min. 4 chiffres).", true);
            return;
        }

        binding.btnSaveProfile.setEnabled(false);
        repo.updateStudentProfile(current, nom, prenom, tel,
                updated -> {
                    if (binding == null) return;
                    binding.btnSaveProfile.setEnabled(true);
                    home.updateCurrentUser(updated);
                    bindUser(updated);
                    showStatus("Profil mis à jour avec succès.", false);
                },
                err -> {
                    if (binding == null) return;
                    binding.btnSaveProfile.setEnabled(true);
                    showStatus(err, true);
                });
    }

    private void showStatus(String msg, boolean isError) {
        binding.tvProfileStatusMsg.setText(msg);
        binding.tvProfileStatusMsg.setTextColor(ContextCompat.getColor(
                requireContext(), isError ? R.color.cr_error : R.color.cr_success));
        binding.tvProfileStatusMsg.setVisibility(View.VISIBLE);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
