package com.example.ntl;

import android.content.ActivityNotFoundException;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.WriteBatch;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ChatRoom extends AppCompatActivity {

    private FirebaseFirestore db;
    private MessageAdapter adapter;
    private RecyclerView messagesRv;
    private EditText messageInput;

    private String myUid;
    private String chatId;

    // the live connection to the messages (started in onStart, stopped in onStop)
    private ListenerRegistration messagesListener;
    private int listenRetries = 0;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private File cameraFile;
    private Uri cameraUri;

    // shrinking a photo takes a moment, so it runs off the main thread
    private final ExecutorService imageExecutor = Executors.newSingleThreadExecutor();

    // camera: needs no CAMERA permission because the phone's own camera app takes the picture
    private final ActivityResultLauncher<Uri> takePicture =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (success && cameraUri != null) {
                    sendImage(cameraUri, cameraFile);
                } else if (cameraFile != null) {
                    cameraFile.delete();   // they cancelled, clean up the empty file
                }
            });

    // gallery: the system photo picker, also needs no permission
    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhoto =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) sendImage(uri, null);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_chat_room);

        // keeps the screen clear of the status bar and lifts the text box above the keyboard
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        // nobody logged in = no user to send as
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        chatId = getIntent().getStringExtra("chatId");
        if (user == null || chatId == null) {
            Toast.makeText(this, "Log in first", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        myUid = user.getUid();
        db = FirebaseFirestore.getInstance();

        // the camera app may kill us while it is open: restore where the photo is going
        if (savedInstanceState != null) {
            String path = savedInstanceState.getString("cameraPath");
            if (path != null) {
                cameraFile = new File(path);
                cameraUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", cameraFile);
            }
        }

        TextView chatNameTv = findViewById(R.id.chatNameTv);
        messagesRv = findViewById(R.id.messagesRv);
        messageInput = findViewById(R.id.messageInput);
        Button sendBt = findViewById(R.id.sendBt);
        Button backBtn = findViewById(R.id.backBtn);
        Button cameraButton = findViewById(R.id.cameraButton);

        String otherName = getIntent().getStringExtra("otherName");
        chatNameTv.setText(otherName != null ? otherName : "Me");

        adapter = new MessageAdapter(myUid);
        messagesRv.setLayoutManager(new LinearLayoutManager(this));
        messagesRv.setAdapter(adapter);

        sendBt.setOnClickListener(v -> sendText());
        backBtn.setOnClickListener(v -> finish());   // the home page is still underneath
        cameraButton.setContentDescription("Send a picture");
        cameraButton.setOnClickListener(v -> chooseImageSource());
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        if (cameraFile != null) outState.putString("cameraPath", cameraFile.getAbsolutePath());
    }

    @Override
    protected void onStart() {
        super.onStart();
        listenRetries = 0;
        listenForMessages();
    }

    @Override
    protected void onStop() {
        super.onStop();
        handler.removeCallbacksAndMessages(null);
        stopListening();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        imageExecutor.shutdown();   // finishes the picture being processed, then stops
    }

    private void stopListening() {
        if (messagesListener != null) {
            messagesListener.remove();
            messagesListener = null;
        }
    }

    // live updates: this runs again every time anyone (me or the other person) sends something.
    // if Firestore ever kills the connection (an error), it never comes back by itself,
    // that is why messages only appeared after leaving and re-entering. so on an error we
    // reconnect a few times, and only then tell the person what the error was
    private void listenForMessages() {
        if (db == null) return;
        stopListening();

        messagesListener = db.collection("chats").document(chatId).collection("messages")
                .orderBy("sentAt")
                .addSnapshotListener((snap, e) -> {
                    if (e != null) {
                        if (listenRetries < 5) {
                            listenRetries++;
                            handler.postDelayed(this::listenForMessages, 1000L * listenRetries);
                        } else {
                            Toast.makeText(this, "Can't load messages: " + e.getMessage(),
                                    Toast.LENGTH_LONG).show();
                        }
                        return;
                    }
                    if (snap == null) return;
                    listenRetries = 0;

                    List<Message> list = new ArrayList<>();
                    for (DocumentSnapshot d : snap.getDocuments()) {
                        Long t = d.getLong("sentAt");
                        list.add(new Message(d.getId(), d.getString("senderId"),
                                d.getString("text"), d.getString("image"), t == null ? 0 : t));
                    }
                    adapter.setMessages(list);
                    if (!list.isEmpty()) messagesRv.scrollToPosition(list.size() - 1);
                });
    }

    private void sendText() {
        String text = messageInput.getText().toString().trim();
        if (text.isEmpty()) return;
        messageInput.setText("");
        send(text, null);
    }

    // saves the message AND updates the chat's preview/time in one go (both happen or neither)
    private void send(String text, String imageBase64) {
        long now = System.currentTimeMillis();
        DocumentReference chatRef = db.collection("chats").document(chatId);
        DocumentReference msgRef = chatRef.collection("messages").document();

        Map<String, Object> msg = new HashMap<>();
        msg.put("senderId", myUid);
        msg.put("text", text == null ? "" : text);
        msg.put("sentAt", now);
        if (imageBase64 != null) msg.put("image", imageBase64);

        Map<String, Object> chatUpdate = new HashMap<>();
        chatUpdate.put("lastMessage", imageBase64 != null ? "\uD83D\uDCF7 Photo" : text);
        chatUpdate.put("lastMessageTime", now);

        WriteBatch batch = db.batch();
        batch.set(msgRef, msg);
        batch.update(chatRef, chatUpdate);
        batch.commit().addOnFailureListener(e ->
                Toast.makeText(this, "Couldn't send: " + e.getMessage(), Toast.LENGTH_LONG).show());
    }

    // ---------- pictures ----------

    private void chooseImageSource() {
        new AlertDialog.Builder(this)
                .setItems(new String[]{"Take a photo", "Choose from gallery"}, (dialog, which) -> {
                    if (which == 0) openCamera();
                    else pickPhoto.launch(new PickVisualMediaRequest.Builder()
                            .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                            .build());
                })
                .show();
    }

    private void openCamera() {
        File dir = new File(getFilesDir(), "chat_images");
        if (!dir.exists()) dir.mkdirs();

        cameraFile = new File(dir, "img_" + System.currentTimeMillis() + ".jpg");
        cameraUri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", cameraFile);
        try {
            takePicture.launch(cameraUri);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, "No camera app found", Toast.LENGTH_SHORT).show();
        }
    }

    private void sendImage(Uri uri, File fileToDelete) {
        imageExecutor.execute(() -> {
            String base64 = encodeImage(uri);
            if (fileToDelete != null) fileToDelete.delete();   // the copy in Firestore is enough
            runOnUiThread(() -> {
                if (base64 == null) {
                    Toast.makeText(this, "Couldn't read that picture", Toast.LENGTH_SHORT).show();
                } else {
                    send(null, base64);
                }
            });
        });
    }

    // shrinks the photo (max 800px, JPEG) and turns it into text so it fits inside a Firestore document
    private String encodeImage(Uri uri) {
        try {
            // 1) read only the size, so a huge photo is never fully loaded
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                BitmapFactory.decodeStream(in, null, bounds);
            }
            int sample = 1;
            while (Math.max(bounds.outWidth, bounds.outHeight) / sample > 1600) sample *= 2;

            // 2) load it at a reduced size
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            Bitmap bmp;
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                bmp = BitmapFactory.decodeStream(in, null, opts);
            }
            if (bmp == null) return null;

            // 3) phones store photos sideways + a rotation flag: undo that
            int orientation;
            try (InputStream in = getContentResolver().openInputStream(uri)) {
                orientation = new ExifInterface(in).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            }
            Matrix matrix = new Matrix();
            if (orientation == ExifInterface.ORIENTATION_ROTATE_90) matrix.postRotate(90);
            else if (orientation == ExifInterface.ORIENTATION_ROTATE_180) matrix.postRotate(180);
            else if (orientation == ExifInterface.ORIENTATION_ROTATE_270) matrix.postRotate(270);

            float scale = Math.min(1f, 800f / Math.max(bmp.getWidth(), bmp.getHeight()));
            matrix.postScale(scale, scale);
            Bitmap small = Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), matrix, true);

            // 4) compress; lower the quality if needed (a Firestore document is limited to 1 MiB)
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            int quality = 70;
            do {
                bytes.reset();
                small.compress(Bitmap.CompressFormat.JPEG, quality, bytes);
                quality -= 10;
            } while (bytes.size() > 600_000 && quality >= 30);

            return Base64.encodeToString(bytes.toByteArray(), Base64.NO_WRAP);
        } catch (Exception e) {
            return null;
        }
    }
}