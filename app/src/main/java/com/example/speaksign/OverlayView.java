package com.example.speaksign;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import androidx.annotation.Nullable;
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult;
import java.util.List;

public class OverlayView extends View {
    private HandLandmarkerResult results;
    private Paint linePaint;
    private Paint pointPaint;

    private float scaleFactor = 1f;
    private int imageWidth = 1;
    private int imageHeight = 1;

    public OverlayView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        initPaints();
    }

    private void initPaints() {
        linePaint = new Paint();
        linePaint.setColor(Color.CYAN);
        linePaint.setStrokeWidth(8f);
        linePaint.setStyle(Paint.Style.STROKE);

        pointPaint = new Paint();
        pointPaint.setColor(Color.YELLOW);
        pointPaint.setStrokeWidth(12f);
        pointPaint.setStyle(Paint.Style.FILL);
    }

    public void setResults(HandLandmarkerResult results, int imageHeight, int imageWidth) {
        this.results = results;
        this.imageHeight = imageHeight;
        this.imageWidth = imageWidth;

        scaleFactor = Math.max(getWidth() * 1f / imageWidth, getHeight() * 1f / imageHeight);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (results == null || results.landmarks().isEmpty()) return;

        for (List<NormalizedLandmark> landmarks : results.landmarks()) {
            // Draw connections
            drawConnect(canvas, landmarks, 0, 1);
            drawConnect(canvas, landmarks, 1, 2);
            drawConnect(canvas, landmarks, 2, 3);
            drawConnect(canvas, landmarks, 3, 4);

            drawConnect(canvas, landmarks, 0, 5);
            drawConnect(canvas, landmarks, 5, 6);
            drawConnect(canvas, landmarks, 6, 7);
            drawConnect(canvas, landmarks, 7, 8);

            drawConnect(canvas, landmarks, 5, 9);
            drawConnect(canvas, landmarks, 9, 10);
            drawConnect(canvas, landmarks, 10, 11);
            drawConnect(canvas, landmarks, 11, 12);

            drawConnect(canvas, landmarks, 9, 13);
            drawConnect(canvas, landmarks, 13, 14);
            drawConnect(canvas, landmarks, 14, 15);
            drawConnect(canvas, landmarks, 15, 16);

            drawConnect(canvas, landmarks, 13, 17);
            drawConnect(canvas, landmarks, 0, 17);
            drawConnect(canvas, landmarks, 17, 18);
            drawConnect(canvas, landmarks, 18, 19);
            drawConnect(canvas, landmarks, 19, 20);

            // Draw points
            for (NormalizedLandmark landmark : landmarks) {
                canvas.drawPoint(landmark.x() * imageWidth * scaleFactor, landmark.y() * imageHeight * scaleFactor, pointPaint);
            }
        }
    }

    private void drawConnect(Canvas canvas, List<NormalizedLandmark> landmarks, int start, int end) {
        NormalizedLandmark startLandmark = landmarks.get(start);
        NormalizedLandmark endLandmark = landmarks.get(end);
        canvas.drawLine(
            startLandmark.x() * imageWidth * scaleFactor,
            startLandmark.y() * imageHeight * scaleFactor,
            endLandmark.x() * imageWidth * scaleFactor,
            endLandmark.y() * imageHeight * scaleFactor,
            linePaint
        );
    }
}