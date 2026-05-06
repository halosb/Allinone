package com.cdcas.textbook.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.cdcas.textbook.R;
import com.cdcas.textbook.model.Note;

import java.util.List;

public class NoteAdapter extends RecyclerView.Adapter<NoteAdapter.NoteViewHolder> {

    private List<Note> noteList;
    private OnNoteClickListener listener;

    public interface OnNoteClickListener {
        void onNoteClick(Note note);
        void onNoteLongClick(Note note);
    }

    public NoteAdapter(List<Note> noteList, OnNoteClickListener listener) {
        this.noteList = noteList;
        this.listener = listener;
    }

    @NonNull
    @Override
    public NoteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_note, parent, false);
        return new NoteViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NoteViewHolder holder, int position) {
        Note note = noteList.get(position);

        holder.tvTitle.setText(note.getTitle());

        if (note.getContent() != null && !note.getContent().isEmpty()) {
            holder.tvContent.setVisibility(View.VISIBLE);
            String content = note.isEncrypted() ? "🔒 加密内容" : note.getContent();
            if (content.length() > 100) {
                content = content.substring(0, 100) + "...";
            }
            holder.tvContent.setText(content);
        } else {
            holder.tvContent.setVisibility(View.GONE);
        }

        holder.tvTime.setText(note.getUpdatedAt());

        // 置顶标识
        if (note.isPinned()) {
            holder.ivPin.setVisibility(View.VISIBLE);
        } else {
            holder.ivPin.setVisibility(View.GONE);
        }

        // 加密标识
        if (note.isEncrypted()) {
            holder.ivLock.setVisibility(View.VISIBLE);
        } else {
            holder.ivLock.setVisibility(View.GONE);
        }

        // 提醒标识
        if (note.getReminderTime() != null && !note.getReminderTime().isEmpty()) {
            holder.ivReminder.setVisibility(View.VISIBLE);
        } else {
            holder.ivReminder.setVisibility(View.GONE);
        }

        holder.cardView.setOnClickListener(v -> {
            if (listener != null) listener.onNoteClick(note);
        });

        holder.cardView.setOnLongClickListener(v -> {
            if (listener != null) listener.onNoteLongClick(note);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return noteList.size();
    }

    static class NoteViewHolder extends RecyclerView.ViewHolder {
        CardView cardView;
        TextView tvTitle, tvContent, tvTime;
        ImageView ivPin, ivLock, ivReminder;

        public NoteViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = itemView.findViewById(R.id.card_note);
            tvTitle = itemView.findViewById(R.id.tv_note_title);
            tvContent = itemView.findViewById(R.id.tv_note_content);
            tvTime = itemView.findViewById(R.id.tv_note_time);
            ivPin = itemView.findViewById(R.id.iv_pin);
            ivLock = itemView.findViewById(R.id.iv_lock);
            ivReminder = itemView.findViewById(R.id.iv_reminder);
        }
    }
}
