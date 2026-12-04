package fm.mrc.campusride.ui;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import fm.mrc.campusride.databinding.FragmentSearchBinding;
import fm.mrc.campusride.model.Ride;
import fm.mrc.campusride.ui.adapter.RideAdapter;

public class SearchFragment extends Fragment {

    private FragmentSearchBinding binding;
    private RideAdapter adapter;
    private List<Ride> allOpenRides = new ArrayList<>();

    private String pendingDepart = null;
    private String pendingArrivee = null;
    private String pendingDate = null;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentSearchBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        adapter = new RideAdapter(ride -> {
            HomeActivity home = (HomeActivity) getActivity();
            if (home == null) return;
            Intent i = new Intent(requireContext(), DetailActivity.class);
            i.putExtra(DetailActivity.EXTRA_RIDE_ID, ride.id);
            i.putExtra(HomeActivity.EXTRA_USER, home.getCurrentUser());
            startActivity(i);
        });

        binding.rvSearchRides.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvSearchRides.setAdapter(adapter);

        binding.btnPickDepart.setOnClickListener(v ->
                PlacePickerBottomSheet.newInstance("Lieu de départ", (city, point, lat, lng) -> {
                    binding.etSearchDepart.setText(city);
                    applyFilters();
                }).show(getParentFragmentManager(), "pick_search_depart"));

        binding.btnPickArrivee.setOnClickListener(v ->
                PlacePickerBottomSheet.newInstance("Lieu d'arrivée", (city, point, lat, lng) -> {
                    binding.etSearchArrivee.setText(city);
                    applyFilters();
                }).show(getParentFragmentManager(), "pick_search_arrivee"));

        binding.etSearchDate.setOnClickListener(v -> showDatePicker());
        binding.etSearchDate.setOnLongClickListener(v -> {
            binding.etSearchDate.setText("");
            applyFilters();
            return true;
        });

        binding.btnResetFilters.setOnClickListener(v -> {
            binding.etSearchDepart.setText("");
            binding.etSearchArrivee.setText("");
            binding.etSearchDate.setText("");
            binding.etSearchMinSeats.setText("");
            binding.etSearchMaxPrice.setText("");
            applyFilters();
        });

        binding.btnOpenAiFromSearch.setOnClickListener(v -> {
            if (getActivity() instanceof HomeActivity) {
                ((HomeActivity) getActivity()).openAssistantAi();
            }
        });

        TextWatcher watcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        };

        binding.etSearchDepart.addTextChangedListener(watcher);
        binding.etSearchArrivee.addTextChangedListener(watcher);
        binding.etSearchMinSeats.addTextChangedListener(watcher);
        binding.etSearchMaxPrice.addTextChangedListener(watcher);

        if (getActivity() instanceof HomeActivity) {
            allOpenRides = ((HomeActivity) getActivity()).getOpenRidesCache();
        }
        if (pendingDepart != null || pendingArrivee != null || pendingDate != null) {
            binding.etSearchDepart.setText(pendingDepart != null ? pendingDepart : "");
            binding.etSearchArrivee.setText(pendingArrivee != null ? pendingArrivee : "");
            binding.etSearchDate.setText(pendingDate != null ? pendingDate : "");
            pendingDepart = null;
            pendingArrivee = null;
            pendingDate = null;
        }
        applyFilters();
    }

    public void onOpenRidesUpdated(List<Ride> rides) {
        allOpenRides = rides != null ? new ArrayList<>(rides) : new ArrayList<>();
        if (binding != null) {
            applyFilters();
        }
    }

    public void applyExternalFilters(String depart, String arrivee, String date) {
        if (binding == null) {
            pendingDepart = depart;
            pendingArrivee = arrivee;
            pendingDate = date;
            return;
        }
        if (depart != null) binding.etSearchDepart.setText(depart);
        if (arrivee != null) binding.etSearchArrivee.setText(arrivee);
        if (date != null) binding.etSearchDate.setText(date);
        applyFilters();
    }

    private void showDatePicker() {
        Calendar cal = Calendar.getInstance();
        new DatePickerDialog(requireContext(), (view, y, m, d) -> {
            String iso = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d);
            binding.etSearchDate.setText(iso);
            applyFilters();
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void applyFilters() {
        if (binding == null) return;
        String depQ = binding.etSearchDepart.getText().toString().trim().toLowerCase(Locale.ROOT);
        String arrQ = binding.etSearchArrivee.getText().toString().trim().toLowerCase(Locale.ROOT);
        String dateQ = binding.etSearchDate.getText().toString().trim();
        String minSeatsStr = binding.etSearchMinSeats.getText().toString().trim();
        String maxPriceStr = binding.etSearchMaxPrice.getText().toString().trim();

        int minSeats = 0;
        if (!minSeatsStr.isEmpty()) {
            try {
                minSeats = Integer.parseInt(minSeatsStr);
            } catch (NumberFormatException ignored) {
            }
        }
        double maxPrice = Double.MAX_VALUE;
        if (!maxPriceStr.isEmpty()) {
            try {
                maxPrice = Double.parseDouble(maxPriceStr.replace(",", "."));
            } catch (NumberFormatException ignored) {
            }
        }

        List<Ride> filtered = new ArrayList<>();
        for (Ride r : allOpenRides) {
            if (!depQ.isEmpty()) {
                String haystack = (r.villeDepart + " " + r.pickupPoint).toLowerCase(Locale.ROOT);
                if (!haystack.contains(depQ)) continue;
            }
            if (!arrQ.isEmpty()) {
                String haystack = (r.villeArrivee + " " + r.dropoffPoint).toLowerCase(Locale.ROOT);
                if (!haystack.contains(arrQ)) continue;
            }
            if (!dateQ.isEmpty() && !r.dateTrajet.equals(dateQ)) {
                continue;
            }
            if (minSeats > 0 && r.placesDisponibles < minSeats) {
                continue;
            }
            if (maxPrice < Double.MAX_VALUE) {
                try {
                    double p = Double.parseDouble(r.prix.replace(",", "."));
                    if (p > maxPrice) continue;
                } catch (NumberFormatException ignored) {
                }
            }
            filtered.add(r);
        }

        adapter.submitList(filtered);
        binding.tvResultsCount.setText("Trajets disponibles (" + filtered.size() + ")");
        binding.emptySearchPanel.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
