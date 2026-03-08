package com.example.speaksign;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;

public class TutorialsFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_tutorials, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        RecyclerView rvTutorials = view.findViewById(R.id.rv_tutorials);
        rvTutorials.setLayoutManager(new LinearLayoutManager(getContext()));

        List<Tutorial> tutorialList = new ArrayList<>();
        tutorialList.add(new Tutorial("ASL Alphabet: Learn American Sign Language Letters", "Essential foundation for every beginner.", "BEGINNER", "12:45", "https://youtu.be/cGavOVNDj1s?si=4BWN4oI6rnTgYpUd"));
        tutorialList.add(new Tutorial("25 ASL Signs You Need to Know", "Learn how to say 'Hello', 'I or Me', etc.", "BEGINNER", "6:34", "https://www.youtube.com/watch?v=0FcwzMq4iWg"));
        tutorialList.add(new Tutorial("Greetings, Farewells and Introductions in ASL", "Introduction to Deaf culture and polite ways.", "CULTURE", "8:46", "https://youtu.be/y9Rj_X0IsKY?si=iSZ2Nei01LzOD1IS"));

        TutorialAdapter adapter = new TutorialAdapter(tutorialList, this::openYouTube);
        rvTutorials.setAdapter(adapter);
    }

    private void openYouTube(String url) {
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.setPackage("com.google.android.youtube");
        
        // Fallback if YouTube app is not installed
        if (intent.resolveActivity(getContext().getPackageManager()) == null) {
            intent.setPackage(null);
        }
        startActivity(intent);
    }

    // Simple Data Model
    public static class Tutorial {
        String title, description, tag, duration, videoUrl;
        public Tutorial(String title, String description, String tag, String duration, String videoUrl) {
            this.title = title;
            this.description = description;
            this.tag = tag;
            this.duration = duration;
            this.videoUrl = videoUrl;
        }
    }
}