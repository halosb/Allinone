package com.cdcas.allinone.chat;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.cdcas.allinone.R;

import java.util.ArrayList;
import java.util.List;

import io.noties.markwon.Markwon;
import io.noties.markwon.ext.tables.TablePlugin;

public class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.ViewHolder> {

    private final List<ChatMessage> messages = new ArrayList<>();
    private Markwon markwon;

    public void addMessage(ChatMessage message) {
        messages.add(message);
        notifyItemInserted(messages.size() - 1);
    }

    public void removeLastMessage() {
        if (!messages.isEmpty()) {
            int pos = messages.size() - 1;
            messages.remove(pos);
            notifyItemRemoved(pos);
        }
    }

    public void setMessages(List<ChatMessage> newMessages) {
        messages.clear();
        messages.addAll(newMessages);
        notifyDataSetChanged();
    }

    public List<ChatMessage> getMessages() {
        return messages;
    }

    public int getLastPosition() {
        return messages.size() - 1;
    }

    @Override
    public int getItemViewType(int position) {
        return messages.get(position).getRole();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layout = viewType == ChatMessage.ROLE_USER
                ? R.layout.item_chat_user
                : R.layout.item_chat_assistant;
        View view = LayoutInflater.from(parent.getContext()).inflate(layout, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ChatMessage msg = messages.get(position);

        // 助手消息统一走 Markdown 渲染
        if (!msg.isUser()) {
            if (markwon == null) {
                markwon = Markwon.builder(holder.itemView.getContext())
                        .usePlugin(TablePlugin.create(holder.itemView.getContext()))
                        .build();
            }
            markwon.setMarkdown(holder.tvContent, msg.getContent());
        } else {
            holder.tvContent.setText(msg.getContent());
        }

        // 助手消息显示思考时间
        if (holder.tvThinkingTime != null) {
            if (!msg.isUser() && msg.getThinkingTimeMs() > 0) {
                long ms = msg.getThinkingTimeMs();
                String timeText;
                if (ms < 1000) {
                    timeText = "思考了 " + ms + "ms";
                } else {
                    timeText = "思考了 " + String.format("%.1f", ms / 1000.0) + "s";
                }
                holder.tvThinkingTime.setText(timeText);
                holder.tvThinkingTime.setVisibility(View.VISIBLE);
            } else {
                holder.tvThinkingTime.setVisibility(View.GONE);
            }
        }
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvContent;
        TextView tvThinkingTime;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvContent = itemView.findViewById(R.id.tv_chat_content);
            tvThinkingTime = itemView.findViewById(R.id.tv_thinking_time);
        }
    }
}
