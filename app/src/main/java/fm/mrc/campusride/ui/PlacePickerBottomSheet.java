package fm.mrc.campusride.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.gms.maps.model.LatLng;
import com.google.android.libraries.places.api.Places;
import com.google.android.libraries.places.api.model.AddressComponent;
import com.google.android.libraries.places.api.model.AddressComponents;
import com.google.android.libraries.places.api.model.AutocompletePrediction;
import com.google.android.libraries.places.api.model.AutocompleteSessionToken;
import com.google.android.libraries.places.api.model.Place;
import com.google.android.libraries.places.api.net.FetchPlaceRequest;
import com.google.android.libraries.places.api.net.FindAutocompletePredictionsRequest;
import com.google.android.libraries.places.api.net.PlacesClient;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.util.Arrays;
import java.util.List;

import fm.mrc.campusride.R;
import fm.mrc.campusride.databinding.BottomSheetPlacePickerBinding;
import fm.mrc.campusride.model.CampusLandmark;
import fm.mrc.campusride.service.CampusUtils;
import fm.mrc.campusride.ui.adapter.PlaceSuggestionAdapter;

public class PlacePickerBottomSheet extends BottomSheetDialogFragment {

    public interface OnPlacePickedListener {
        void onPlacePicked(String city, String pointName, Double lat, Double lng);
    }

    private static final String ARG_TITLE = "arg_title";

    private BottomSheetPlacePickerBinding binding;
    private OnPlacePickedListener listener;
    private PlacesClient placesClient;
    private AutocompleteSessionToken sessionToken;
    private PlaceSuggestionAdapter suggestionAdapter;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean placesBlocked = false;

    public static PlacePickerBottomSheet newInstance(String title, OnPlacePickedListener listener) {
        PlacePickerBottomSheet sheet = new PlacePickerBottomSheet();
        Bundle args = new Bundle();
        args.putString(ARG_TITLE, title);
        sheet.setArguments(args);
        sheet.listener = listener;
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = BottomSheetPlacePickerBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        String title = getArguments() != null ? getArguments().getString(ARG_TITLE, "Choisir un lieu") : "Choisir un lieu";
        binding.tvPickerTitle.setText(title);

        if (Places.isInitialized()) {
            try {
                placesClient = Places.createClient(requireContext());
                sessionToken = AutocompleteSessionToken.newInstance();
            } catch (Throwable ignored) {
                placesBlocked = true;
            }
        } else {
            placesBlocked = true;
        }

        setupCampusPresets();
        setupSuggestionsList();
        setupQueryInput();
    }

    private void setupCampusPresets() {
        binding.campusPresetsContainer.removeAllViews();
        int padH = (int) (12 * getResources().getDisplayMetrics().density);
        int padV = (int) (8 * getResources().getDisplayMetrics().density);
        int marginEnd = (int) (8 * getResources().getDisplayMetrics().density);

        for (CampusLandmark lm : CampusUtils.CAMPUS_LANDMARKS) {
            TextView chip = new TextView(requireContext());
            chip.setText(lm.name);
            chip.setTextSize(12f);
            chip.setTextColor(ContextCompat.getColor(requireContext(), R.color.cr_navy));
            chip.setBackgroundResource(R.drawable.bg_chip_unselected);
            chip.setPadding(padH, padV, padH, padV);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );
            lp.setMarginEnd(marginEnd);
            chip.setLayoutParams(lp);
            chip.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onPlacePicked(lm.city, lm.name, lm.lat, lm.lng);
                }
                dismiss();
            });
            binding.campusPresetsContainer.addView(chip);
        }
    }

    private void setupSuggestionsList() {
        suggestionAdapter = new PlaceSuggestionAdapter(this::handlePredictionClick);
        binding.rvPlaceSuggestions.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvPlaceSuggestions.setAdapter(suggestionAdapter);
    }

    private void setupQueryInput() {
        if (placesBlocked) {
            binding.tvPlacesHint.setText("Sélectionnez un campus ci-dessus ou saisissez manuellement.");
        }
        binding.etPlaceQuery.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                handler.removeCallbacksAndMessages(null);
                String q = s != null ? s.toString().trim() : "";
                if (q.length() < 2 || placesBlocked || placesClient == null) {
                    suggestionAdapter.submitList(null);
                    return;
                }
                handler.postDelayed(() -> fetchPredictions(q), 300);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void fetchPredictions(String query) {
        if (placesClient == null || placesBlocked) return;
        FindAutocompletePredictionsRequest req = FindAutocompletePredictionsRequest.builder()
                .setQuery(query)
                .setCountries("TN")
                .setSessionToken(sessionToken)
                .build();

        placesClient.findAutocompletePredictions(req)
                .addOnSuccessListener(response -> {
                    if (binding == null) return;
                    suggestionAdapter.submitList(response.getAutocompletePredictions());
                })
                .addOnFailureListener(e -> {
                    placesBlocked = true;
                    if (binding != null) {
                        binding.tvPlacesHint.setText("Suggestions Google Places indisponibles. Utilisez les campus ci-dessus.");
                    }
                });
    }

    private void handlePredictionClick(AutocompletePrediction prediction) {
        if (placesClient == null) {
            if (listener != null) {
                listener.onPlacePicked(prediction.getPrimaryText(null).toString(),
                        prediction.getFullText(null).toString(), null, null);
            }
            dismiss();
            return;
        }

        List<Place.Field> fields = Arrays.asList(
                Place.Field.ID,
                Place.Field.DISPLAY_NAME,
                Place.Field.FORMATTED_ADDRESS,
                Place.Field.LOCATION,
                Place.Field.ADDRESS_COMPONENTS
        );

        FetchPlaceRequest req = FetchPlaceRequest.builder(prediction.getPlaceId(), fields)
                .setSessionToken(sessionToken)
                .build();

        placesClient.fetchPlace(req)
                .addOnSuccessListener(response -> {
                    sessionToken = AutocompleteSessionToken.newInstance();
                    Place place = response.getPlace();
                    LatLng loc = place.getLocation();
                    String pointName = place.getDisplayName() != null && !place.getDisplayName().isEmpty()
                            ? place.getDisplayName()
                            : prediction.getPrimaryText(null).toString();

                    String city = extractCity(place, prediction.getPrimaryText(null).toString());
                    if (listener != null) {
                        listener.onPlacePicked(
                                city,
                                pointName,
                                loc != null ? loc.latitude : null,
                                loc != null ? loc.longitude : null
                        );
                    }
                    dismiss();
                })
                .addOnFailureListener(e -> {
                    if (listener != null) {
                        listener.onPlacePicked(
                                prediction.getPrimaryText(null).toString(),
                                prediction.getPrimaryText(null).toString(),
                                null,
                                null
                        );
                    }
                    dismiss();
                });
    }

    private String extractCity(Place place, String fallback) {
        AddressComponents components = place.getAddressComponents();
        if (components != null) {
            for (AddressComponent comp : components.asList()) {
                List<String> types = comp.getTypes();
                if (types.contains("locality") || types.contains("administrative_area_level_1")) {
                    if (comp.getName() != null && !comp.getName().isEmpty()) {
                        return comp.getName();
                    }
                }
            }
        }
        return fallback;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacksAndMessages(null);
        binding = null;
    }
}
