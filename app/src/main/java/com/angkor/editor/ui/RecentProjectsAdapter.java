package com.angkor.editor.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.angkor.editor.model.EditorProject;
import com.angkor.editor.model.VideoClipItem;
import com.angkor.editor.util.VideoUtils;
import com.example.R;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class RecentProjectsAdapter extends RecyclerView.Adapter<RecentProjectsAdapter.ProjectViewHolder> {

    public interface OnProjectActionListener {
        void onProjectClicked(EditorProject project);
        void onProjectDeleteClicked(EditorProject project);
    }

    private final List<EditorProject> items = new ArrayList<EditorProject>();
    private final OnProjectActionListener listener;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public RecentProjectsAdapter(OnProjectActionListener listener) {
        this.listener = listener;
    }

    public void submitList(List<EditorProject> newItems) {
        items.clear();
        if (newItems != null) {
            items.addAll(newItems);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ProjectViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_project_card, parent, false);
        return new ProjectViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull final ProjectViewHolder holder, int position) {
        final EditorProject project = items.get(position);
        holder.tvTitle.setText(project.title);
        holder.tvTitle.setTypeface(com.angkor.editor.util.TranslationManager.getUiTypeface(holder.itemView.getContext()));
        String clipsUnit = com.angkor.editor.util.TranslationManager.get(holder.itemView.getContext(), "clips_unit");
        String meta = project.clips.size() + " " + clipsUnit + " • " + VideoUtils.formatDuration(project.getTotalDurationMs());
        holder.tvMeta.setText(meta);
        holder.tvMeta.setTypeface(com.angkor.editor.util.TranslationManager.getUiTypeface(holder.itemView.getContext()));
        holder.tvRes.setText(project.exportResolution + "p");
        holder.ivThumb.setImageResource(R.drawable.ic_angkor_brand);

        if (!project.clips.isEmpty()) {
            final VideoClipItem first = project.clips.get(0);
            if (!first.isImageClip && first.uriString != null && !first.uriString.isEmpty()) {
                final Context ctx = holder.itemView.getContext().getApplicationContext();
                executor.execute(new Runnable() {
                    @Override
                    public void run() {
                        final Bitmap bmp = loadThumb(ctx, first.uriString);
                        if (bmp != null) {
                            mainHandler.post(new Runnable() {
                                @Override
                                public void run() {
                                    holder.ivThumb.setImageBitmap(bmp);
                                }
                            });
                        }
                    }
                });
            }
        }

        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onProjectClicked(project);
                }
            }
        });

        holder.btnDelete.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onProjectDeleteClicked(project);
                }
            }
        });
    }

    private Bitmap loadThumb(Context context, String uriStr) {
        MediaMetadataRetriever retriever = new MediaMetadataRetriever();
        try {
            retriever.setDataSource(context, Uri.parse(uriStr));
            return retriever.getFrameAtTime(200000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
        } catch (Exception ignored) {
            return null;
        } finally {
            try {
                retriever.release();
            } catch (Exception ignored) {
            }
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ProjectViewHolder extends RecyclerView.ViewHolder {
        ImageView ivThumb;
        TextView tvTitle;
        TextView tvMeta;
        TextView tvRes;
        ImageButton btnDelete;

        ProjectViewHolder(@NonNull View itemView) {
            super(itemView);
            ivThumb = itemView.findViewById(R.id.iv_project_thumb);
            tvTitle = itemView.findViewById(R.id.tv_project_title);
            tvMeta = itemView.findViewById(R.id.tv_project_meta);
            tvRes = itemView.findViewById(R.id.tv_project_res);
            btnDelete = itemView.findViewById(R.id.btn_delete_project);
        }
    }
}
