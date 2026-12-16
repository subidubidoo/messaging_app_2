package com.example.ntl;

// One row of the chat list on the home page.
public class ChatMessage {

    private final String chatId;   // Firestore document id (was an int with Room)
    private final String name;
    private final String message;
    private final String date;
    private final int image;

    public ChatMessage(String chatId, String name, String message, String date, int image) {
        this.chatId = chatId;
        this.name = name;
        this.message = message;
        this.date = date;
        this.image = image;
    }

    public String getChatId() { return chatId; }
    public String getName() { return name; }
    public String getMessage() { return message; }
    public String getDate() { return date; }
    public int getImage() { return image; }
}