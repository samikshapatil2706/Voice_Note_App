package com.example.voicenoteapp.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.voicenoteapp.R;
import com.example.voicenoteapp.models.RecordingModel;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class RecordingAdapter extends RecyclerView.Adapter<RecordingAdapter.ViewHolder> {

    private List<RecordingModel> recordings = new ArrayList<>();
    private List<RecordingModel> filteredRecordings = new ArrayList<>();
    private OnRecordingClickListener listener;

    public interface OnRecordingClickListener {
        void onPlayClick(RecordingModel recording, int position);
        void onDeleteClick(RecordingModel recording, int position);
        void onRenameClick(RecordingModel recording, int position);
        void onShareClick(RecordingModel recording, int position);
    }

    public RecordingAdapter(OnRecordingClickListener listener) {
        this.listener = listener;
    }

    public void setRecordings(List<RecordingModel> recordings) {
        this.recordings = recordings;
        this.filteredRecordings = new ArrayList<>(recordings);
        notifyDataSetChanged();
    }

    public void filter(String query) {
        filteredRecordings.clear();
        if (query.isEmpty()) {
            filteredRecordings.addAll(recordings);
        } else {
            String lowerCaseQuery = query.toLowerCase();
            for (RecordingModel recording : recordings) {
                if (recording.getFileName().toLowerCase().contains(lowerCaseQuery) ||
                        (recording.getTextTranscript() != null &&
                                recording.getTextTranscript().toLowerCase().contains(lowerCaseQuery))) {
                    filteredRecordings.add(recording);
                }
            }
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_recording, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        RecordingModel recording = filteredRecordings.get(position);

        // Show icon based on type
        if (recording.getFilePath() == null || recording.getFilePath().isEmpty()) {
            holder.tvFileName.setText("📝 " + recording.getFileName());
        } else {
            holder.tvFileName.setText("🎵 " + recording.getFileName());
        }

        SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault());
        holder.tvDate.setText(sdf.format(recording.getDateCreated()));

        // Show file size for audio files
        if (recording.getFilePath() != null && !recording.getFilePath().isEmpty() && recording.getDuration() > 0) {
            long fileSizeKB = recording.getDuration() / 1024;
            holder.tvFileSize.setVisibility(View.VISIBLE);
            holder.tvFileSize.setText(fileSizeKB + " KB");
        } else {
            holder.tvFileSize.setVisibility(View.GONE);
        }

        // Show transcript preview for text notes
        if (recording.getTextTranscript() != null && !recording.getTextTranscript().isEmpty()) {
            holder.tvTranscript.setVisibility(View.VISIBLE);
            String transcript = recording.getTextTranscript();
            if (transcript.length() > 80) {
                transcript = transcript.substring(0, 80) + "...";
            }
            holder.tvTranscript.setText("💬 " + transcript);
        } else {
            holder.tvTranscript.setVisibility(View.GONE);
        }

        holder.btnPlay.setOnClickListener(v -> listener.onPlayClick(recording, position));
        holder.btnDelete.setOnClickListener(v -> listener.onDeleteClick(recording, position));
        holder.btnRename.setOnClickListener(v -> listener.onRenameClick(recording, position));
        holder.btnShare.setOnClickListener(v -> listener.onShareClick(recording, position));
    }

    @Override
    public int getItemCount() {
        return filteredRecordings.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvFileName, tvDate, tvFileSize, tvTranscript;
        ImageButton btnPlay, btnDelete, btnRename, btnShare;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvFileName = itemView.findViewById(R.id.tvFileName);
            tvDate = itemView.findViewById(R.id.tvDate);
            tvFileSize = itemView.findViewById(R.id.tvFileSize);
            tvTranscript = itemView.findViewById(R.id.tvTranscript);
            btnPlay = itemView.findViewById(R.id.btnPlay);
            btnDelete = itemView.findViewById(R.id.btnDelete);
            btnRename = itemView.findViewById(R.id.btnRename);
            btnShare = itemView.findViewById(R.id.btnShare);
        }
    }
}