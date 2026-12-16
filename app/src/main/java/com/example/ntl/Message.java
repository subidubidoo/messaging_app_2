package com.example.ntl;

// One message, as read from Firestore: chats/{chatId}/messages/{messageId}
public class Message {
    public final String id;
    public final String senderId;
    public final String text;
    public final String image;    // picture as base64 text, or null for a normal text message
    public final long sentAt;

    public Message(String id, String senderId, String text, String image, long sentAt) {
        this.id = id;
        this.senderId = senderId;
        this.text = text;
        this.image = image;
        this.sentAt = sentAt;
    }
}