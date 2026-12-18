package com.Notes;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AIAdapter extends RecyclerView.Adapter<AIAdapter.AIViewHolder> {

    private List<AIActivity.AIChatMessage> messages;

    public AIAdapter(List<AIActivity.AIChatMessage> messages) {
        this.messages = messages;
    }

    @NonNull
    @Override
    public AIViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_ai_bubble, parent, false);
        return new AIViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AIViewHolder holder, int position) {
        AIActivity.AIChatMessage msg = messages.get(position);
        SimpleDateFormat sdf = new SimpleDateFormat("hh:mm a", Locale.getDefault());

        if (msg.fromUser) {
            holder.userContainer.setVisibility(View.VISIBLE);
            holder.botContainer.setVisibility(View.GONE);
            holder.tvUserMessage.setText(msg.message);
            holder.tvUserTime.setText(sdf.format(new Date(msg.timestamp)));
            holder.ivUserAvatar.setImageResource(R.drawable.ic_person);
        } else {
            holder.userContainer.setVisibility(View.GONE);
            holder.botContainer.setVisibility(View.VISIBLE);
            holder.tvBotMessage.setText(msg.message);
            holder.tvBotTime.setText(sdf.format(new Date(msg.timestamp)));
            holder.ivBotAvatar.setImageResource(R.drawable.ic_ai_bot);
        }
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    static class AIViewHolder extends RecyclerView.ViewHolder {
        LinearLayout userContainer, botContainer;
        TextView tvUserMessage, tvUserTime, tvBotMessage, tvBotTime;
        ImageView ivUserAvatar, ivBotAvatar;

        AIViewHolder(@NonNull View itemView) {
            super(itemView);
            userContainer = itemView.findViewById(R.id.userMessageContainer);
            botContainer = itemView.findViewById(R.id.botMessageContainer);
            tvUserMessage = itemView.findViewById(R.id.tvUserMessage);
            tvUserTime = itemView.findViewById(R.id.tvUserTime);
            ivUserAvatar = itemView.findViewById(R.id.ivUserAvatar);
            tvBotMessage = itemView.findViewById(R.id.tvBotMessage);
            tvBotTime = itemView.findViewById(R.id.tvBotTime);
            ivBotAvatar = itemView.findViewById(R.id.ivBotAvatar);
        }
    }
}