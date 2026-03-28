package com.lora.disaster;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.lora.disaster.R;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AiMessageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_USER    = 0;
    private static final int TYPE_AI      = 1;
    private static final int TYPE_TYPING  = 2;

    private final List<AiMessage> items = new ArrayList<>();

    // ── Public API ───────────────────────────────────────────────────────────

    public void addUserBubble(String text) {
        items.add(new AiMessage(text, TYPE_USER));
        notifyItemInserted(items.size() - 1);
    }

    public void addAiBubble(String text) {
        items.add(new AiMessage(text, TYPE_AI));
        notifyItemInserted(items.size() - 1);
    }

    public void showTypingIndicator() {
        // Remove any existing typing indicator first
        hideTypingIndicator();
        items.add(new AiMessage("...", TYPE_TYPING));
        notifyItemInserted(items.size() - 1);
    }

    public void hideTypingIndicator() {
        for (int i = items.size() - 1; i >= 0; i--) {
            if (items.get(i).type == TYPE_TYPING) {
                items.remove(i);
                notifyItemRemoved(i);
                return;
            }
        }
    }

    // Replaces typing indicator with live streaming text
    public void updateStreamingBubble(String text) {
        for (int i = items.size() - 1; i >= 0; i--) {
            if (items.get(i).type == TYPE_TYPING || items.get(i).isStreaming) {
                items.get(i).text      = text;
                items.get(i).type      = TYPE_AI;
                items.get(i).isStreaming = true;
                notifyItemChanged(i);
                return;
            }
        }
        // No existing streaming bubble — create one
        AiMessage m = new AiMessage(text, TYPE_AI);
        m.isStreaming = true;
        items.add(m);
        notifyItemInserted(items.size() - 1);
    }

    // Mark streaming bubble as complete
    public void finaliseStreamingBubble(String finalText) {
        for (int i = items.size() - 1; i >= 0; i--) {
            if (items.get(i).isStreaming) {
                items.get(i).text        = finalText;
                items.get(i).isStreaming = false;
                notifyItemChanged(i);
                return;
            }
        }
    }

    // ── RecyclerView ─────────────────────────────────────────────────────────

    @Override public int getItemViewType(int pos) { return items.get(pos).type; }
    @Override public int getItemCount() { return items.size(); }

    @NonNull @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inf = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_USER) {
            return new UserVH(inf.inflate(R.layout.item_message_out, parent, false));
        } else if (viewType == TYPE_TYPING) {
            return new TypingVH(inf.inflate(R.layout.item_typing, parent, false));
        } else {
            return new AiVH(inf.inflate(R.layout.item_message_ai, parent, false));
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int pos) {
        AiMessage msg = items.get(pos);
        String time = new SimpleDateFormat("HH:mm", Locale.getDefault())
                .format(new Date());

        if (holder instanceof TypingVH) {
            ((TypingVH) holder).startAnimation();

        } else if (holder instanceof UserVH) {
            UserVH h = (UserVH) holder;
            h.text.setText(msg.text);
            h.time.setText(time);

        } else if (holder instanceof AiVH) {
            AiVH h = (AiVH) holder;
            h.text.setText(msg.text);
            h.time.setText(time);
            if (msg.isStreaming) {
                h.cursor.setVisibility(View.VISIBLE);
                h.cursor.startAnimation(
                        AnimationUtils.loadAnimation(
                                h.cursor.getContext(), R.anim.cursor_blink));
            } else {
                h.cursor.clearAnimation();
                h.cursor.setVisibility(View.GONE);
            }
        }
    }

    @Override
    public void onViewRecycled(@NonNull RecyclerView.ViewHolder holder) {
        super.onViewRecycled(holder);
        if (holder instanceof TypingVH) {
            ((TypingVH) holder).stopAnimation();
        }
    }

    // ── ViewHolders ──────────────────────────────────────────────────────────

    static class UserVH extends RecyclerView.ViewHolder {
        TextView text, time;
        UserVH(View v) {
            super(v);
            text = v.findViewById(R.id.tv_text);
            time = v.findViewById(R.id.tv_time);
        }
    }

    static class AiVH extends RecyclerView.ViewHolder {
        TextView text, time, cursor;
        AiVH(View v) {
            super(v);
            text   = v.findViewById(R.id.tv_text);
            time   = v.findViewById(R.id.tv_time);
            cursor = v.findViewById(R.id.tv_cursor);
        }
    }

    static class TypingVH extends RecyclerView.ViewHolder {
        View dot1, dot2, dot3;
        Animation anim1, anim2, anim3;

        TypingVH(View v) {
            super(v);
            dot1 = v.findViewById(R.id.dot1);
            dot2 = v.findViewById(R.id.dot2);
            dot3 = v.findViewById(R.id.dot3);

            anim1 = AnimationUtils.loadAnimation(v.getContext(), R.anim.dot_pulse_1);
            anim2 = AnimationUtils.loadAnimation(v.getContext(), R.anim.dot_pulse_2);
            anim3 = AnimationUtils.loadAnimation(v.getContext(), R.anim.dot_pulse_3);
        }

        void startAnimation() {
            dot1.startAnimation(anim1);
            dot2.startAnimation(anim2);
            dot3.startAnimation(anim3);
        }

        void stopAnimation() {
            dot1.clearAnimation();
            dot2.clearAnimation();
            dot3.clearAnimation();
        }
    }

    // ── Data ─────────────────────────────────────────────────────────────────

    static class AiMessage {
        String text;
        int    type;
        boolean isStreaming = false;
        AiMessage(String text, int type) {
            this.text = text; this.type = type;
        }
    }
}