package com.example.speaksign;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.speaksign.TutorialsFragment.Tutorial;
import com.google.android.material.button.MaterialButton;
import java.util.List;

public class TutorialAdapter extends RecyclerView.Adapter<TutorialAdapter.ViewHolder> {

    private final List<Tutorial> tutorials;
    private final OnWatchClickListener listener;

    public interface OnWatchClickListener {
        void onWatchClick(String url);
    }

    public TutorialAdapter(List<Tutorial> tutorials, OnWatchClickListener listener) {
        this.tutorials = tutorials;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_tutorial, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Tutorial tutorial = tutorials.get(position);
        holder.tvTitle.setText(tutorial.title);
        holder.tvDescription.setText(tutorial.description);
        holder.tvTag.setText(tutorial.tag);
        holder.tvDuration.setText(tutorial.duration);
        holder.btnWatch.setOnClickListener(v -> listener.onWatchClick(tutorial.videoUrl));
    }

    @Override
    public int getItemCount() {
        return tutorials.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvDescription, tvTag, tvDuration;
        MaterialButton btnWatch;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tv_title);
            tvDescription = itemView.findViewById(R.id.tv_description);
            tvTag = itemView.findViewById(R.id.tv_tag);
            tvDuration = itemView.findViewById(R.id.tv_duration);
            btnWatch = itemView.findViewById(R.id.btn_watch);
        }
    }
}