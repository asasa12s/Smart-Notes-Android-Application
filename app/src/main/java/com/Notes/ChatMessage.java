package com.Notes;

public class ChatMessage {
    public String message;
    public long time;
    public String type; // "Sent" or "Received"
    public String sender; // Name of sender

    public ChatMessage(String message, long time, String type, String sender) {
        this.message = message;
        this.time = time;
        this.type = type;
        this.sender = sender;
    }

    public ChatMessage(String message, long time, String type) {
        this.message = message;
        this.time = time;
        this.type = type;
        this.sender = "";
    }
}