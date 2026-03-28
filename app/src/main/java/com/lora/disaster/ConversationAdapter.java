package com.lora.disaster;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public class ConversationAdapter extends RecyclerView.Adapter<ConversationAdapter.VH> {

    private List<ConversationEntity> fullList = new ArrayList<>();
    private List<ConversationEntity> filteredList = new ArrayList<>();
    private final Consumer<ConversationEntity> onClick;

    public ConversationAdapter(Consumer<ConversationEntity> onClick) {
        this.onClick = onClick;
    }

    public void submitList(List<ConversationEntity> list) {
        fullList = new ArrayList<>(list);
        filteredList = new ArrayList<>(list);
        notifyDataSetChanged();
    }

    public void filter(String query) {
        if (query.isEmpty()) {
            filteredList = new ArrayList<>(fullList);
        } else {
            String q = query.toLowerCase();
            filteredList = fullList.stream()
                    .filter(c -> c.displayName.toLowerCase().contains(q)
                            || (c.lastMessage != null && c.lastMessage.toLowerCase().contains(q)))
                    .collect(Collectors.toList());
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_conversation, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        ConversationEntity c = filteredList.get(pos);
        h.bind(c);
        h.itemView.setOnClickListener(v -> onClick.accept(c));
    }

    @Override public int getItemCount() { return filteredList.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView avatar, name, lastMsg, time, badge;

        VH(View v) {
            super(v);
            avatar  = v.findViewById(R.id.tv_avatar);
            name    = v.findViewById(R.id.tv_name);
            lastMsg = v.findViewById(R.id.tv_last_message);
            time    = v.findViewById(R.id.tv_time);
            badge   = v.findViewById(R.id.tv_badge);
        }

        void bind(ConversationEntity c) {
            name.setText(c.displayName);
            lastMsg.setText(c.lastMessage != null ? c.lastMessage : "");
            time.setText(formatTime(c.lastTimestamp));

            // Avatar initials + color
            String initials = getInitials(c.displayName);
            avatar.setText(initials);
            avatar.setBackgroundTintList(ColorStateList.valueOf(avatarColor(c.conversationId)));

            // Unread badge
            if (c.unreadCount > 0) {
                badge.setVisibility(View.VISIBLE);
                badge.setText(String.valueOf(c.unreadCount));
            } else {
                badge.setVisibility(View.GONE);
            }
        }

        private String getInitials(String name) {
            if (name == null || name.isEmpty()) return "?";
            // "LORA_RESCUE_01" → "R1"
            String[] parts = name.replace("LORA_", "").split("_");
            if (parts.length >= 2) {
                return parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1);
            }
            return name.substring(0, Math.min(2, name.length())).toUpperCase();
        }

        private int avatarColor(String id) {
            if ("GROUP".equals(id)) return 0xFF534AB7;
            if ("AI".equals(id))    return 0xFF7F77DD;
            int[] colors = {0xFF185FA5, 0xFF0F6E56, 0xFF3B6D11, 0xFF993C1D};
            return colors[Math.abs(id.hashCode()) % colors.length];
        }

        private String formatTime(long ts) {
            if (ts == 0) return "";
            return new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(ts));
        }
    }
}