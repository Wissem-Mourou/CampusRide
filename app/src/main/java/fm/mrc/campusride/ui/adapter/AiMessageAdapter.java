package fm.mrc.campusride.ui.adapter;

import android.content.Context;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

import fm.mrc.campusride.R;
import fm.mrc.campusride.model.AiChatMessage;
import fm.mrc.campusride.model.Ride;

public class AiMessageAdapter extends RecyclerView.Adapter<AiMessageAdapter.AiVH> {

    public interface Listener {
        void onSelectRide(Ride ride);
        void onApplySuggestedSearch(String depart, String arrivee, String date);
    }

    private final List<AiChatMessage> items = new ArrayList<>();
    private final Listener listener;

    public AiMessageAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submitList(List<AiChatMessage> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AiVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_ai_message, parent, false);
        return new AiVH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull AiVH holder, int position) {
        AiChatMessage msg = items.get(position);
        Context ctx = holder.itemView.getContext();
        boolean isUser = "user".equals(msg.role);

        holder.root.setGravity(isUser ? Gravity.END : Gravity.START);
        holder.tvText.setText(msg.text);
        if (isUser) {
            holder.bubble.setBackgroundResource(R.drawable.bg_bubble_user);
            holder.tvText.setTextColor(ContextCompat.getColor(ctx, R.color.cr_white));
        } else {
            holder.bubble.setBackgroundResource(R.drawable.bg_bubble_bot);
            holder.tvText.setTextColor(ContextCompat.getColor(ctx, R.color.cr_text));
        }

        holder.ridesContainer.removeAllViews();
        if (msg.recommendedRides != null && !msg.recommendedRides.isEmpty()) {
            holder.ridesContainer.setVisibility(View.VISIBLE);
            LayoutInflater inflater = LayoutInflater.from(ctx);
            for (Ride r : msg.recommendedRides) {
                View card = inflater.inflate(R.layout.item_ai_ride_card, holder.ridesContainer, false);
                TextView tvTitle = card.findViewById(R.id.tvAiRideTitle);
                TextView tvMeta = card.findViewById(R.id.tvAiRideMeta);
                TextView tvPrice = card.findViewById(R.id.tvAiRidePrice);

                tvTitle.setText(r.villeDepart + " → " + r.villeArrivee);
                tvMeta.setText(r.dateTrajet + " · " + r.heureDepart + " · "
                        + r.placesDisponibles + " place(s) · " + r.conducteurPrenom);
                tvPrice.setText(r.prix + " DT");
                card.setOnClickListener(v -> listener.onSelectRide(r));
                holder.ridesContainer.addView(card);
            }
        } else {
            holder.ridesContainer.setVisibility(View.GONE);
        }

        if (msg.hasSuggestedSearch()) {
            holder.btnApply.setVisibility(View.VISIBLE);
            holder.btnApply.setOnClickListener(v ->
                    listener.onApplySuggestedSearch(msg.suggestedDepart, msg.suggestedArrivee, msg.suggestedDate));
        } else {
            holder.btnApply.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class AiVH extends RecyclerView.ViewHolder {
        final LinearLayout root, bubble, ridesContainer;
        final TextView tvText;
        final MaterialButton btnApply;

        AiVH(@NonNull View itemView) {
            super(itemView);
            root = itemView.findViewById(R.id.llAiRoot);
            bubble = itemView.findViewById(R.id.llAiBubble);
            ridesContainer = itemView.findViewById(R.id.llAiRidesContainer);
            tvText = itemView.findViewById(R.id.tvAiText);
            btnApply = itemView.findViewById(R.id.btnAiApplyFilters);
        }
    }
}
