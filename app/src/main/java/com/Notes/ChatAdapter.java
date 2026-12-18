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

public class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.ChatViewHolder> {

    private List<ChatActivity.ChatMessage> messages;

    public ChatAdapter(List<ChatActivity.ChatMessage> messages) {
        this.messages = messages;
    }

    @NonNull
    @Override
    public ChatViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_chat_bubble, parent, false);
        return new ChatViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ChatViewHolder holder, int position) {
        ChatActivity.ChatMessage msg = messages.get(position);
        SimpleDateFormat sdf = new SimpleDateFormat("hh:mm a", Locale.getDefault());

        if (msg.fromUser) {
            // User message – right side with person icon
            holder.userContainer.setVisibility(View.VISIBLE);
            holder.botContainer.setVisibility(View.GONE);
            holder.tvUserMessage.setText(msg.message);
            holder.tvUserTime.setText(sdf.format(new Date(msg.timestamp)));
            holder.ivUserAvatar.setImageResource(R.drawable.ic_person);
        } else {
            // Bot message – left side with customer support headset icon
            holder.userContainer.setVisibility(View.GONE);
            holder.botContainer.setVisibility(View.VISIBLE);
            holder.tvBotMessage.setText(msg.message);
            holder.tvBotTime.setText(sdf.format(new Date(msg.timestamp)));
            holder.ivBotAvatar.setImageResource(R.drawable.ic_customer_support);
        }
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    static class ChatViewHolder extends RecyclerView.ViewHolder {
        LinearLayout userContainer, botContainer;
        TextView tvUserMessage, tvUserTime, tvBotMessage, tvBotTime;
        ImageView ivUserAvatar, ivBotAvatar;

        ChatViewHolder(@NonNull View itemView) {
            super(itemView);
            userContainer = itemView.findViewById(R.id.userMessageContainer);
            botContainer = itemView.findViewById(R.id.botMessageContainer);
            tvUserMessage = itemView.findViewById(R.id.tvChatMessage);
            tvUserTime = itemView.findViewById(R.id.tvChatTime);
            ivUserAvatar = itemView.findViewById(R.id.ivUserAvatar);
            tvBotMessage = itemView.findViewById(R.id.tvBotMessage);
            tvBotTime = itemView.findViewById(R.id.tvBotTime);
            ivBotAvatar = itemView.findViewById(R.id.ivBotAvatar);
        }
    }
}