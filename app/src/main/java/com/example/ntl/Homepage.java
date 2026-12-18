package com.example.ntl;

import android.content.Intent;
import android.os.Bundle;
import android.text.format.DateUtils;
import android.view.View;
import android.widget.ImageButton;
import android.widget.SearchView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.FragmentManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class Homepage extends AppCompatActivity {
ImageButton chatbtn , profilebtn;
    private RecyclerView messagesRecyclerView;
    private ChatAdapter chatAdapter;
    private SearchView searchView;
    private FirebaseFirestore db;
    private String myUid;
    private String myEmail;

    // the chat list as last received from Firestore (kept so we can switch back to it after a search)
    private List<ChatMessage> chatItems = new ArrayList<>();

    // true while the search bar has text in it: the list then shows people instead of chats
    private boolean searching = false;
    private String currentQuery = "";

    // everybody in the "users" collection, loaded once and filtered on the phone while typing
    private final List<UserHit> allUsers = new ArrayList<>();
    private long usersLoadedAt = 0;

    // one person in the search results
    private static class UserHit {
        final String uid, name, email;
        int score;

        UserHit(String uid, String name, String email) {
            this.uid = uid;
            this.name = name;
            this.email = email;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_homepage);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // who is logged in? (Firebase remembers this by itself)
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }
        myUid = user.getUid();
        myEmail = user.getEmail();
        db = FirebaseFirestore.getInstance();

        messagesRecyclerView = findViewById(R.id.messagesRecyclerView);
        messagesRecyclerView.setLayoutManager(new LinearLayoutManager(this));

        // tapping a row: in search mode it is a person (start a chat), otherwise it is an existing chat
        chatAdapter = new ChatAdapter(item -> {
            if (item.getChatId() == null || item.getChatId().isEmpty()) return;   // "no users found" row
            if (searching) startChatWithUser(item.getChatId(), item.getName());
            else openChat(item.getChatId(), item.getName());
        });
        messagesRecyclerView.setAdapter(chatAdapter);

        setupSearch();

        // "+" button: just jumps into the search bar
        findViewById(R.id.button).setOnClickListener(v -> {
            searchView.setIconified(false);
            searchView.requestFocus();
        });
        profilebtn =  findViewById(R.id.myImageButton);
       profilebtn.setOnClickListener(v -> openProfileFragment());
        chatbtn = findViewById(R.id.chatButton);
        chatbtn.setOnClickListener(v -> showChatsList());
        ensureMyProfile();
        ensureSelfChat();
        listenForChats();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // refresh the people list now and then so new sign-ups can be found
        if (db != null && System.currentTimeMillis() - usersLoadedAt > 30_000) loadUsers();
    }

    // ---------- profile (so other people can find ME) ----------

    // accounts made before the profile was saved (or when saving it failed) exist in
    // Firebase Authentication but have no "users" document, so nobody could find them.
    // this fills the document in on every start. merge = never wipes what is already there
    private void ensureMyProfile() {
        db.collection("users").document(myUid).get().addOnSuccessListener(doc -> {
            Map<String, Object> profile = new HashMap<>();
            if (myEmail != null) profile.put("email", myEmail.toLowerCase(Locale.ROOT));
            String name = doc.getString("userName");
            if (name == null || name.trim().isEmpty()) {
                String fallback = (myEmail != null) ? myEmail.split("@")[0] : "User";
                profile.put("userName", fallback);
            }
            db.collection("users").document(myUid).set(profile, SetOptions.merge());
        });
    }

    // every account has a chat with itself ("Me"). merge = safe to run every time
    private void ensureSelfChat() {
        Map<String, Object> names = new HashMap<>();
        names.put(myUid, "Me");
        Map<String, Object> chat = new HashMap<>();
        chat.put("members", Arrays.asList(myUid));
        chat.put("names", names);
        db.collection("chats").document(chatIdFor(myUid, myUid)).set(chat, SetOptions.merge());
    }

    // ---------- chat list ----------

    // the list updates by itself whenever any of my chats change (new message, new chat)
    @SuppressWarnings("unchecked")
    private void listenForChats() {
        db.collection("chats")
                .whereArrayContains("members", myUid)
                .addSnapshotListener(this, (snap, e) -> {
                    if (e != null) {
                        Toast.makeText(this, "Can't load chats: " + e.getMessage(),
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    if (snap == null) return;

                    // newest chat first (done here so Firestore needs no extra index)
                    List<DocumentSnapshot> docs = new ArrayList<>(snap.getDocuments());
                    Collections.sort(docs, (a, b) -> Long.compare(timeOf(b), timeOf(a)));

                    List<ChatMessage> items = new ArrayList<>();
                    for (DocumentSnapshot d : docs) {
                        List<String> members = (List<String>) d.get("members");
                        Map<String, Object> names = (Map<String, Object>) d.get("names");

                        String otherUid = myUid;
                        if (members != null) {
                            for (String m : members) if (!m.equals(myUid)) otherUid = m;
                        }

                        String name;
                        if (otherUid.equals(myUid)) {
                            name = "Me";
                        } else if (names != null && names.get(otherUid) != null) {
                            name = names.get(otherUid).toString();
                        } else {
                            name = "Unknown";
                        }

                        String last = d.getString("lastMessage");
                        String preview = (last != null) ? last : "No messages yet";
                        long time = timeOf(d);
                        String date = (time == 0) ? "" : DateUtils.getRelativeTimeSpanString(
                                time, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS).toString();

                        items.add(new ChatMessage(d.getId(), name, preview, date, R.drawable.pfp));
                    }
                    chatItems = items;
                    if (!searching) chatAdapter.setChats(chatItems);   // don't wipe search results
                });
    }

    private long timeOf(DocumentSnapshot d) {
        Long t = d.getLong("lastMessageTime");
        return (t == null) ? 0 : t;
    }

    // ---------- search ----------

    private void setupSearch() {
        searchView = findViewById(R.id.searchView);
        searchView.setIconifiedByDefault(false);          // always show the text box
        searchView.setQueryHint("Search people by name or email");

        // SearchView's text colour can't be set in XML, so do it here
        android.widget.EditText searchText = searchView.findViewById(
                searchView.getContext().getResources()
                        .getIdentifier("android:id/search_src_text", null, null));
        if (searchText != null) {
            searchText.setTextColor(android.graphics.Color.BLACK);
            searchText.setHintTextColor(android.graphics.Color.parseColor("#555555"));
        }
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                runSearch(query);
                searchView.clearFocus();   // hides the keyboard, results stay
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                runSearch(newText);        // filters on the phone, so it is instant
                return true;
            }
        });
    }

    // downloads the people list once; searching then happens locally (instant, ignores capital letters)
    private void loadUsers() {
        db.collection("users").limit(1000).get()
                .addOnSuccessListener(snap -> {
                    allUsers.clear();
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        if (d.getId().equals(myUid)) continue;   // not myself
                        String email = d.getString("email");
                        String name = d.getString("userName");
                        if (email == null) email = "";
                        if (name == null || name.trim().isEmpty()) {
                            name = email.contains("@") ? email.split("@")[0] : "Unknown";
                        }
                        allUsers.add(new UserHit(d.getId(), name, email));
                    }
                    usersLoadedAt = System.currentTimeMillis();
                    if (searching) runSearch(currentQuery);   // the list arrived while they were typing
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Couldn't load people: " + e.getMessage(),
                                Toast.LENGTH_LONG).show());
    }

    private void runSearch(String raw) {
        currentQuery = (raw == null) ? "" : raw;
        String q = currentQuery.trim().toLowerCase(Locale.ROOT);

        if (q.isEmpty()) {            // nothing typed: back to the normal chat list
            searching = false;
            chatAdapter.setChats(chatItems);
            return;
        }
        searching = true;

        List<UserHit> hits = new ArrayList<>();
        for (UserHit u : allUsers) {
            String name = u.name.toLowerCase(Locale.ROOT);
            String email = u.email.toLowerCase(Locale.ROOT);

            if (name.startsWith(q) || email.startsWith(q)) u.score = 0;        // best match
            else if (name.contains(" " + q)) u.score = 1;                      // a later word of the name
            else if (name.contains(q) || email.contains(q)) u.score = 2;       // anywhere inside
            else continue;
            hits.add(u);
        }
        Collections.sort(hits, (a, b) -> a.score != b.score
                ? Integer.compare(a.score, b.score)
                : a.name.compareToIgnoreCase(b.name));

        List<ChatMessage> rows = new ArrayList<>();
        for (UserHit u : hits) {
            // chatId holds the person's uid while searching (the click handler knows the difference)
            rows.add(new ChatMessage(u.uid, u.name, u.email, "", R.drawable.pfp));
            if (rows.size() >= 30) break;
        }
        if (rows.isEmpty()) {
            String msg = allUsers.isEmpty() && System.currentTimeMillis() - usersLoadedAt > 30_000
                    ? "Couldn't load people yet" : "Try a different name or email";
            rows.add(new ChatMessage("", "No users found", msg, "", R.drawable.pfp));
        }
        chatAdapter.setChats(rows);
    }

    // ---------- starting chats ----------

    private void startChatWithUser(String otherUid, String otherName) {
        searchView.setQuery("", false);   // leave search mode so the list is normal when they come back
        searchView.clearFocus();

        if (otherUid.equals(myUid)) {
            openChat(chatIdFor(myUid, myUid), "Me");
            return;
        }
        createChatAndOpen(otherUid, otherName);
    }

    private void createChatAndOpen(String otherUid, String otherName) {
        // I need my own name too, so the other person sees it in their list
        db.collection("users").document(myUid).get().addOnCompleteListener(task -> {
            String myName = null;
            if (task.isSuccessful() && task.getResult() != null) {
                myName = task.getResult().getString("userName");
            }
            if (myName == null) myName = (myEmail != null) ? myEmail : "Unknown";

            Map<String, Object> names = new HashMap<>();
            names.put(myUid, myName);
            names.put(otherUid, otherName);
            Map<String, Object> chat = new HashMap<>();
            chat.put("members", Arrays.asList(myUid, otherUid));
            chat.put("names", names);

            String chatId = chatIdFor(myUid, otherUid);
            // merge: if the chat already exists nothing important is overwritten.
            // we open the chat only AFTER the server has it, otherwise the chat screen starts
            // listening to a chat that "doesn't exist yet" and Firestore refuses it
            db.collection("chats").document(chatId).set(chat, SetOptions.merge())
                    .addOnSuccessListener(v -> openChat(chatId, otherName))
                    .addOnFailureListener(e ->
                            Toast.makeText(this, "Couldn't start chat: " + e.getMessage(),
                                    Toast.LENGTH_LONG).show());
        });
    }

    // same two people always get the same chat id (the smaller uid goes first)
    private String chatIdFor(String a, String b) {
        return (a.compareTo(b) < 0) ? a + "_" + b : b + "_" + a;
    }

    private void openChat(String chatId, String otherName) {
        Intent intent = new Intent(this, ChatRoom.class);
        intent.putExtra("chatId", chatId);
        intent.putExtra("otherName", otherName);
        startActivity(intent);
    }

    // profile button: sign out (handy for testing with two accounts)
    private void openProfileFragment() {
        View container = findViewById(R.id.profileFragmentContainer);
        container.setVisibility(android.view.View.VISIBLE);
        profilebtn.setBackgroundResource(R.drawable.selected_rounded);
        chatbtn.setBackgroundResource(R.drawable.rounded);
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.profileFragmentContainer, new ProfileFragment())
                .addToBackStack("profile")
                .commit();
    }
    private void showChatsList() {
        FragmentManager fm = getSupportFragmentManager();
        if (fm.getBackStackEntryCount() > 0) {
            fm.popBackStack("profile", FragmentManager.POP_BACK_STACK_INCLUSIVE);
        }

        View container = findViewById(R.id.profileFragmentContainer);
        if (container != null) {
            container.setVisibility(View.GONE);
        }

        if (profilebtn != null) {
            profilebtn.setBackgroundResource(R.drawable.rounded);
        }
        if (chatbtn != null) {
            chatbtn.setBackgroundResource(R.drawable.selected_rounded);
        }
    }
}