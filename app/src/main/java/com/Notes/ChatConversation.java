package com.Notes;

public class ChatConversation {
    public String contactName;
    public String contactNumber;
    public String lastMessage;
    public long lastMessageTime;
    public String lastMessageType; // "Sent" or "Received"

    public ChatConversation(String contactName, String contactNumber,
                            String lastMessage, long lastMessageTime, String lastMessageType) {
        this.contactName = contactName;
        this.contactNumber = contactNumber;
        this.lastMessage = lastMessage;
        this.lastMessageTime = lastMessageTime;
        this.lastMessageType = lastMessageType;
    }
}