package com.example.ntl;

import android.util.Base64;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.ArrayList;
import java.util.List;

public class MessageAdapter extends RecyclerView.Adapter<MessageAdapter.MessageViewHolder> {

    private List<Message> messages = new ArrayList<>();
    private final String myUid;

    public MessageAdapter(String myUid) {
        this.myUid = myUid;
    }

    // call this whenever the list of messages changes.
    // DiffUtil only redraws the bubbles that really changed (faster than notifyDataSetChanged)
    public void setMessages(List<Message> newMessages) {
        List<Message> old = messages;
        DiffUtil.DiffResult diff = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override public int getOldListSize() { return old.size(); }
            @Override public int getNewListSize() { return newMessages.size(); }
            @Override public boolean areItemsTheSame(int o, int n) {
                return old.get(o).id.equals(newMessages.get(n).id);
            }
            @Override public boolean areContentsTheSame(int o, int n) {
                return true;   // a sent message never changes
            }
        });
        messages = newMessages;
        diff.dispatchUpdatesTo(this);
    }

    @NonNull
    @Override
    public MessageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_message, parent, false);
        return new MessageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MessageViewHolder holder, int position) {
        Message message = messages.get(position);
        boolean mine = message.senderId != null && message.senderId.equals(myUid);

        // my messages on the right, the other person's on the left
        int gravity = mine ? Gravity.END : Gravity.START;
        FrameLayout.LayoutParams tvParams = (FrameLayout.LayoutParams) holder.messageTv.getLayoutParams();
        tvParams.gravity = gravity;
        holder.messageTv.setLayoutParams(tvParams);
        FrameLayout.LayoutParams ivParams = (FrameLayout.LayoutParams) holder.messageImageIv.getLayoutParams();
        ivParams.gravity = gravity;
        holder.messageImageIv.setLayoutParams(ivParams);
        holder.messageTv.setBackgroundResource(mine ? R.drawable.bubble_sent : R.drawable.rounded);

        if (message.image != null && !message.image.isEmpty()) {
            holder.messageTv.setVisibility(View.GONE);
            holder.messageImageIv.setVisibility(View.VISIBLE);
            byte[] bytes = Base64.decode(message.image, Base64.DEFAULT);
            Glide.with(holder.itemView).load(bytes).centerCrop().into(holder.messageImageIv);
        } else {
            holder.messageImageIv.setVisibility(View.GONE);
            holder.messageTv.setVisibility(View.VISIBLE);
            holder.messageTv.setText(message.text);
        }
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    static class MessageViewHolder extends RecyclerView.ViewHolder {
        TextView messageTv;
        ImageView messageImageIv;

        MessageViewHolder(@NonNull View itemView) {
            super(itemView);
            messageTv = itemView.findViewById(R.id.messageTv);
            messageImageIv = itemView.findViewById(R.id.messageImageIv);
        }
    }
}