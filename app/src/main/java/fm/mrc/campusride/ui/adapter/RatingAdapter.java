package fm.mrc.campusride.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import fm.mrc.campusride.R;
import fm.mrc.campusride.model.RideRating;

public class RatingAdapter extends RecyclerView.Adapter<RatingAdapter.RatingVH> {

    private final List<RideRating> items = new ArrayList<>();

    public void submitList(List<RideRating> ratings) {
        items.clear();
        if (ratings != null) items.addAll(ratings);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public RatingVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_rating, parent, false);
        return new RatingVH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull RatingVH holder, int position) {
        RideRating r = items.get(position);
        holder.tvAuthor.setText(r.passagerPrenom);
        holder.tvScore.setText(r.note + " / 5 ★");
        if (r.commentaire != null && !r.commentaire.trim().isEmpty()) {
            holder.tvComment.setVisibility(View.VISIBLE);
            holder.tvComment.setText(r.commentaire);
        } else {
            holder.tvComment.setVisibility(View.GONE);
        }
        holder.tvDate.setText(r.createdAtLabel);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class RatingVH extends RecyclerView.ViewHolder {
        final TextView tvAuthor, tvScore, tvComment, tvDate;

        RatingVH(@NonNull View itemView) {
            super(itemView);
            tvAuthor = itemView.findViewById(R.id.tvRatingAuthor);
            tvScore = itemView.findViewById(R.id.tvRatingScore);
            tvComment = itemView.findViewById(R.id.tvRatingComment);
            tvDate = itemView.findViewById(R.id.tvRatingDate);
        }
    }
}
