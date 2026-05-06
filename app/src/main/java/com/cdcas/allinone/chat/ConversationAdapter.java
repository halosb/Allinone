package com.cdcas.allinone.chat;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.cdcas.allinone.R;

import java.util.ArrayList;
import java.util.List;

public class ConversationAdapter extends RecyclerView.Adapter<ConversationAdapter.ViewHolder> {

    public interface OnConversationClickListener {
        void onClick(ChatConversation conversation);
        void onDelete(ChatConversation conversation);
    }

    private final List<ChatConversation> conversations = new ArrayList<>();
    private OnConversationClickListener listener;

    public void setListener(OnConversationClickListener listener) {
        this.listener = listener;
    }

    public void setConversations(List<ChatConversation> list) {
        conversations.clear();
        conversations.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_chat_conversation, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ChatConversation conv = conversations.get(position);
        holder.tvTitle.setText(conv.getTitle());
        holder.tvTime.setText(conv.getUpdatedAt());

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onClick(conv);
        });

        holder.ivDelete.setOnClickListener(v -> {
            if (listener != null) listener.onDelete(conv);
        });
    }

    @Override
    public int getItemCount() {
        return conversations.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvTime;
        ImageView ivDelete;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tv_conv_title);
            tvTime = itemView.findViewById(R.id.tv_conv_time);
            ivDelete = itemView.findViewById(R.id.iv_delete_conv);
        }
    }
}
