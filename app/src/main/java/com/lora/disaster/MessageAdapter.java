package com.lora.disaster;

import android.graphics.Color;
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

public class MessageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int VIEW_TYPE_OUT = 1;
    private static final int VIEW_TYPE_IN  = 2;

    private List<MessageEntity> messages = new ArrayList<>();

    public void submitList(List<MessageEntity> list) {
        this.messages = list;
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return messages.get(position).isOutgoing ? VIEW_TYPE_OUT : VIEW_TYPE_IN;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inf = LayoutInflater.from(parent.getContext());
        if (viewType == VIEW_TYPE_OUT) {
            return new OutVH(inf.inflate(R.layout.item_message_out, parent, false));
        } else {
            return new InVH(inf.inflate(R.layout.item_message_in, parent, false));
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int pos) {
        MessageEntity msg = messages.get(pos);
        String time = new SimpleDateFormat("HH:mm", Locale.getDefault())
                .format(new Date(msg.timestamp));

        if (holder instanceof OutVH) {
            OutVH h = (OutVH) holder;
            h.text.setText(msg.text);
            h.time.setText(time);
            h.ack.setText(msg.acked ? "✓✓" : "✓");
            h.ack.setTextColor(msg.acked ? Color.parseColor("#4FC3F7") : Color.GRAY);
        } else {
            InVH h = (InVH) holder;
            h.text.setText(msg.text);
            h.time.setText(time);
            // Show sender name in group chats
            if (msg.isGroup) {
                h.sender.setVisibility(View.VISIBLE);
                h.sender.setText(msg.senderMac);
            } else {
                h.sender.setVisibility(View.GONE);
            }
        }
    }

    @Override public int getItemCount() { return messages.size(); }

    static class OutVH extends RecyclerView.ViewHolder {
        TextView text, time, ack;
        OutVH(View v) {
            super(v);
            text = v.findViewById(R.id.tv_text);
            time = v.findViewById(R.id.tv_time);
            ack  = v.findViewById(R.id.tv_ack);
        }
    }

    static class InVH extends RecyclerView.ViewHolder {
        TextView text, time, sender;
        InVH(View v) {
            super(v);
            text   = v.findViewById(R.id.tv_text);
            time   = v.findViewById(R.id.tv_time);
            sender = v.findViewById(R.id.tv_sender);
        }
    }
}