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

import java.util.ArrayList;
import java.util.List;

import fm.mrc.campusride.R;
import fm.mrc.campusride.model.RideMessage;

public class RideMessageAdapter extends RecyclerView.Adapter<RideMessageAdapter.MsgVH> {

    private final List<RideMessage> items = new ArrayList<>();
    private final String currentUid;

    public RideMessageAdapter(String currentUid) {
        this.currentUid = currentUid != null ? currentUid : "";
    }

    public void submitList(List<RideMessage> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MsgVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_chat_message, parent, false);
        return new MsgVH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull MsgVH holder, int position) {
        RideMessage msg = items.get(position);
        Context ctx = holder.itemView.getContext();
        boolean isMine = currentUid.equals(msg.senderId);

        holder.root.setGravity(isMine ? Gravity.END : Gravity.START);
        holder.tvSender.setText(isMine ? "Vous" : msg.senderName);
        holder.tvBody.setText(msg.text);
        holder.tvTime.setText(msg.createdAtLabel);

        if (isMine) {
            holder.bubble.setBackgroundResource(R.drawable.bg_bubble_user);
            holder.tvBody.setTextColor(ContextCompat.getColor(ctx, R.color.cr_white));
            holder.tvTime.setTextColor(ContextCompat.getColor(ctx, R.color.cr_primary_soft));
        } else {
            holder.bubble.setBackgroundResource(R.drawable.bg_bubble_bot);
            holder.tvBody.setTextColor(ContextCompat.getColor(ctx, R.color.cr_text));
            holder.tvTime.setTextColor(ContextCompat.getColor(ctx, R.color.cr_text_muted));
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class MsgVH extends RecyclerView.ViewHolder {
        final LinearLayout root, bubble;
        final TextView tvSender, tvBody, tvTime;

        MsgVH(@NonNull View itemView) {
            super(itemView);
            root = itemView.findViewById(R.id.llChatRoot);
            bubble = itemView.findViewById(R.id.llChatBubble);
            tvSender = itemView.findViewById(R.id.tvChatSender);
            tvBody = itemView.findViewById(R.id.tvChatBody);
            tvTime = itemView.findViewById(R.id.tvChatTime);
        }
    }
}
