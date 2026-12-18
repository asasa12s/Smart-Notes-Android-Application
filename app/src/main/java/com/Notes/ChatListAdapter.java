package com.Notes;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class ChatListAdapter extends BaseAdapter {

    private Context context;
    private List<ChatConversation> chatList;
    private SimpleDateFormat timeFormat;
    private OnChatClickListener clickListener;

    public interface OnChatClickListener {
        void onChatClick(ChatConversation chat);
    }

    public ChatListAdapter(Context context, List<ChatConversation> chatList, OnChatClickListener listener) {
        this.context = context;
        this.chatList = chatList;
        this.timeFormat = new SimpleDateFormat("hh:mm a", Locale.getDefault());
        this.clickListener = listener;
    }

    @Override
    public int getCount() {
        return chatList.size();
    }

    @Override
    public Object getItem(int position) {
        return chatList.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;

        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_chat_list, parent, false);
            holder = new ViewHolder();
            holder.ivAvatar = convertView.findViewById(R.id.ivChatAvatar);
            holder.tvName = convertView.findViewById(R.id.tvChatName);
            holder.tvLastMessage = convertView.findViewById(R.id.tvChatLastMessage);
            holder.tvTime = convertView.findViewById(R.id.tvChatTime);
            holder.tvAvatarLetter = convertView.findViewById(R.id.tvAvatarLetter);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        ChatConversation chat = chatList.get(position);
        holder.tvName.setText(chat.contactName);
        holder.tvLastMessage.setText(chat.lastMessage);
        holder.tvTime.setText(timeFormat.format(new Date(chat.lastMessageTime)));

        // ✅ SHOW FIRST LETTER AS PROFILE PICTURE
        String firstLetter = chat.contactName != null && !chat.contactName.isEmpty()
                ? String.valueOf(chat.contactName.charAt(0)).toUpperCase()
                : "?";

        holder.tvAvatarLetter.setText(firstLetter);

        // Set random background color for each contact (consistent based on name)
        int color = getColorForName(chat.contactName);
        holder.tvAvatarLetter.setBackgroundColor(color);

        // Hide default avatar image
        holder.ivAvatar.setVisibility(View.GONE);
        holder.tvAvatarLetter.setVisibility(View.VISIBLE);

        // Click listener
        convertView.setOnClickListener(v -> {
            if (clickListener != null) {
                clickListener.onChatClick(chat);
            }
        });

        return convertView;
    }

    // ✅ Generate consistent color based on name
    private int getColorForName(String name) {
        if (name == null || name.isEmpty()) {
            return Color.parseColor("#9E9E9E");
        }

        String[] colors = {
                "#FF6B6B", "#4ECDC4", "#45B7D1", "#96CEB4", "#FFEAA7",
                "#DDA0DD", "#F0E68C", "#87CEEB", "#98D8C8", "#F7DC6F",
                "#BB8FCE", "#85C1E9", "#82E0AA", "#F8C471", "#AF7AC5",
                "#5DADE2", "#58D68D", "#F1948A", "#7FB3D8", "#82E0AA"
        };

        int index = Math.abs(name.hashCode()) % colors.length;
        return Color.parseColor(colors[index]);
    }

    static class ViewHolder {
        ImageView ivAvatar;
        TextView tvName, tvLastMessage, tvTime;
        TextView tvAvatarLetter;  // ✅ ADD THIS
    }
}