package com.Notes;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MessageAdapter extends BaseAdapter {

    private Context context;
    private List<ChatMessage> messageList;
    private SimpleDateFormat timeFormat;

    public MessageAdapter(Context context, List<ChatMessage> messageList) {
        this.context = context;
        this.messageList = messageList;
        this.timeFormat = new SimpleDateFormat("hh:mm a", Locale.getDefault());
    }

    @Override
    public int getCount() {
        return messageList.size();
    }

    @Override
    public Object getItem(int position) {
        return messageList.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;

        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_chat_message, parent, false);
            holder = new ViewHolder();
            holder.layoutReceived = convertView.findViewById(R.id.layoutReceived);
            holder.layoutSent = convertView.findViewById(R.id.layoutSent);
            holder.tvMessageReceived = convertView.findViewById(R.id.tvMessageReceived);
            holder.tvMessageSent = convertView.findViewById(R.id.tvMessageSent);
            holder.tvTimeReceived = convertView.findViewById(R.id.tvTimeReceived);
            holder.tvTimeSent = convertView.findViewById(R.id.tvTimeSent);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        ChatMessage msg = messageList.get(position);

        if ("Sent".equals(msg.type)) {
            holder.layoutSent.setVisibility(View.VISIBLE);
            holder.layoutReceived.setVisibility(View.GONE);
            holder.tvMessageSent.setText(msg.message);
            holder.tvTimeSent.setText(timeFormat.format(new Date(msg.time)));
        } else {
            holder.layoutSent.setVisibility(View.GONE);
            holder.layoutReceived.setVisibility(View.VISIBLE);
            holder.tvMessageReceived.setText(msg.message);
            holder.tvTimeReceived.setText(timeFormat.format(new Date(msg.time)));
        }

        return convertView;
    }

    static class ViewHolder {
        LinearLayout layoutReceived, layoutSent;
        TextView tvMessageReceived, tvMessageSent, tvTimeReceived, tvTimeSent;
    }
}