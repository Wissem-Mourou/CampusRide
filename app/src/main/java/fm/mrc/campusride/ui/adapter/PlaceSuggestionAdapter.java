package fm.mrc.campusride.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.libraries.places.api.model.AutocompletePrediction;

import java.util.ArrayList;
import java.util.List;

import fm.mrc.campusride.R;

public class PlaceSuggestionAdapter extends RecyclerView.Adapter<PlaceSuggestionAdapter.SuggestVH> {

    public interface OnPredictionClickListener {
        void onPredictionClick(AutocompletePrediction prediction);
    }

    private final List<AutocompletePrediction> items = new ArrayList<>();
    private final OnPredictionClickListener listener;

    public PlaceSuggestionAdapter(OnPredictionClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<AutocompletePrediction> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public SuggestVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_place_suggestion, parent, false);
        return new SuggestVH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull SuggestVH holder, int position) {
        AutocompletePrediction p = items.get(position);
        holder.tvPrimary.setText(p.getPrimaryText(null));
        holder.tvSecondary.setText(p.getSecondaryText(null));
        holder.itemView.setOnClickListener(v -> listener.onPredictionClick(p));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class SuggestVH extends RecyclerView.ViewHolder {
        final TextView tvPrimary, tvSecondary;

        SuggestVH(@NonNull View itemView) {
            super(itemView);
            tvPrimary = itemView.findViewById(R.id.tvSuggestionPrimary);
            tvSecondary = itemView.findViewById(R.id.tvSuggestionSecondary);
        }
    }
}
