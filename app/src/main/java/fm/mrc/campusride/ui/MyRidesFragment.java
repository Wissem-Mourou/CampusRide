package fm.mrc.campusride.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.firebase.firestore.ListenerRegistration;

import fm.mrc.campusride.databinding.FragmentMyRidesBinding;
import fm.mrc.campusride.model.DriverRide;
import fm.mrc.campusride.model.DriverRideBooking;
import fm.mrc.campusride.model.UserProfile;
import fm.mrc.campusride.service.FirebaseRepository;
import fm.mrc.campusride.ui.adapter.DriverRideAdapter;

public class MyRidesFragment extends Fragment implements DriverRideAdapter.Listener {

    private FragmentMyRidesBinding binding;
    private FirebaseRepository repo;
    private DriverRideAdapter adapter;
    private ListenerRegistration ridesReg;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentMyRidesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repo = FirebaseRepository.getInstance(requireContext());

        adapter = new DriverRideAdapter(this);
        binding.rvMyRides.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvMyRides.setAdapter(adapter);

        HomeActivity home = (HomeActivity) getActivity();
        if (home == null) return;
        UserProfile driver = home.getCurrentUser();

        ridesReg = repo.subscribeDriverRides(driver.uid, list -> {
            if (binding == null) return;
            adapter.submitList(list);
            binding.emptyMyRidesPanel.setVisibility(list == null || list.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    @Override
    public void onEdit(DriverRide ride) {
        Intent i = new Intent(requireContext(), EditRideActivity.class);
        i.putExtra(EditRideActivity.EXTRA_RIDE, ride);
        startActivity(i);
    }

    @Override
    public void onFinish(DriverRide ride) {
        repo.updateRideStatusByDriver(ride, "termine", (success, message) ->
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show());
    }

    @Override
    public void onCancel(DriverRide ride) {
        repo.updateRideStatusByDriver(ride, "annule", (success, message) ->
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show());
    }

    @Override
    public void onOpenCoordination(DriverRide ride, DriverRideBooking acceptedBooking) {
        HomeActivity home = (HomeActivity) getActivity();
        if (home == null) return;
        Intent i = new Intent(requireContext(), CoordinationActivity.class);
        i.putExtra(CoordinationActivity.EXTRA_RIDE, ride);
        i.putExtra(CoordinationActivity.EXTRA_OTHER_UID, acceptedBooking.idPassager);
        i.putExtra(CoordinationActivity.EXTRA_OTHER_NAME, (acceptedBooking.prenom + " " + acceptedBooking.nom).trim());
        i.putExtra(HomeActivity.EXTRA_USER, home.getCurrentUser());
        startActivity(i);
    }

    @Override
    public void onRespondBooking(DriverRide ride, DriverRideBooking booking, String decision) {
        repo.respondToBooking(ride, booking, decision, (success, message) ->
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (ridesReg != null) ridesReg.remove();
        binding = null;
    }
}
