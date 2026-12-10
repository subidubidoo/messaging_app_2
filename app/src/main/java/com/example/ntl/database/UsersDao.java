package com.example.ntl.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Upsert;

import com.example.ntl.modules.Users;

import java.util.List;

@Dao
public interface UsersDao {

    @Insert
    long insertUser(Users user);

    @Delete
    void deleteUser(Users user);

    @Query("SELECT * FROM Users " +
            "WHERE userName LIKE '%' || :search || '%' " +
            "OR phoneNumber LIKE '%' || :search || '%' " +
            "ORDER BY userName ASC")
    LiveData<List<Users>> searchUsers(String search);

    @Query("SELECT COUNT(*) FROM users WHERE email = :email OR phoneNumber = :phone")
    int countByEmailOrPhone(String email, String phone);

    @Query("SELECT * FROM Users WHERE userId = :id LIMIT 1")
    Users getUserById(int id);

    @Query("SELECT * FROM Users WHERE email = :input OR userName = :input LIMIT 1")
    Users getUserByEmailOrName(String input);

    @Query("SELECT * FROM Users WHERE firebaseUid = :uid LIMIT 1")
    Users getUserByUid(String uid);
}