package com.example.ntl.modules;


import androidx.room.Index;
import androidx.room.PrimaryKey;

import androidx.room.Entity;


@Entity(
        tableName = "Users",
        indices = {
                @Index(value = "phoneNumber", unique = true),
                @Index(value = "email", unique = true),
                @Index(value = "firebaseUid", unique = true)
        })
public class Users {

    @PrimaryKey(autoGenerate = true)
    public int userId;
    public String userName;
    public String phoneNumber;
    public String email;
    public String password;
    public String firebaseUid;



    public int getUserId() {
        return userId;
    }

    public String getUserName() {
        return userName;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }}



