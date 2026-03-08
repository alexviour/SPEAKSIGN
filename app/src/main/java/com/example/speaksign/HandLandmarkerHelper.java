package com.example.speaksign;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.os.SystemClock;
import android.util.Log;
import androidx.camera.core.ImageProxy;
import com.google.mediapipe.framework.image.BitmapImageBuilder;
import com.google.mediapipe.framework.image.MPImage;
import com.google.mediapipe.tasks.core.BaseOptions;
import com.google.mediapipe.tasks.core.Delegate;
import com.google.mediapipe.tasks.vision.core.RunningMode;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult;

public class HandLandmarkerHelper {
    private static final String TAG = "HandLandmarkerHelper";
    private static final String MP_HAND_LANDMARKER_TASK = "hand_landmarker.task";

    private HandLandmarker handLandmarker;
    private final Context context;
    private final LandmarkerListener listener;

    public interface LandmarkerListener {
        void onError(String error);
        void onResults(ResultBundle resultBundle);
    }

    public HandLandmarkerHelper(Context context, LandmarkerListener listener) {
        this.context = context;
        this.listener = listener;
        setupHandLandmarker();
    }

    private void setupHandLandmarker() {
        BaseOptions.Builder baseOptionsBuilder = BaseOptions.builder();
        baseOptionsBuilder.setDelegate(Delegate.CPU);
        baseOptionsBuilder.setModelAssetPath(MP_HAND_LANDMARKER_TASK);

        try {
            HandLandmarker.HandLandmarkerOptions options = HandLandmarker.HandLandmarkerOptions.builder()
                    .setBaseOptions(baseOptionsBuilder.build())
                    .setRunningMode(RunningMode.LIVE_STREAM)
                    .setNumHands(2)
                    .setMinHandDetectionConfidence(0.5f)
                    .setMinHandPresenceConfidence(0.5f)
                    .setMinTrackingConfidence(0.5f)
                    .setResultListener(this::returnLivestreamResult)
                    .setErrorListener(this::returnLivestreamError)
                    .build();
            handLandmarker = HandLandmarker.createFromOptions(context, options);
        } catch (IllegalStateException e) {
            listener.onError("Hand Landmarker failed to initialize. See error log for details");
            Log.e(TAG, "MediaPipe error: " + e.getMessage());
        } catch (RuntimeException e) {
            listener.onError("Hand Landmarker failed to initialize. See error log for details");
            Log.e(TAG, "MediaPipe error: " + e.getMessage());
        }
    }

    public void detectLiveStream(ImageProxy imageProxy, boolean isFrontCamera) {
        long frameTime = SystemClock.uptimeMillis();
        Bitmap bitmapBuffer = Bitmap.createBitmap(imageProxy.getWidth(), imageProxy.getHeight(), Bitmap.Config.ARGB_8888);
        
        // Convert ImageProxy to Bitmap
        imageProxy.toBitmap().copy(Bitmap.Config.ARGB_8888, true);
        
        Matrix matrix = new Matrix();
        matrix.postRotate(imageProxy.getImageInfo().getRotationDegrees());
        if (isFrontCamera) {
            matrix.postScale(-1f, 1f, imageProxy.getWidth() / 2f, imageProxy.getHeight() / 2f);
        }

        Bitmap rotatedBitmap = Bitmap.createBitmap(imageProxy.toBitmap(), 0, 0, imageProxy.getWidth(), imageProxy.getHeight(), matrix, true);
        MPImage mpImage = new BitmapImageBuilder(rotatedBitmap).build();

        if (handLandmarker != null) {
            handLandmarker.detectAsync(mpImage, frameTime);
        }
        imageProxy.close();
    }

    private void returnLivestreamResult(HandLandmarkerResult result, MPImage input) {
        long finishTimeMs = SystemClock.uptimeMillis();
        long inferenceTime = finishTimeMs - result.timestampMs();

        listener.onResults(new ResultBundle(result, inferenceTime, input.getHeight(), input.getWidth()));
    }

    private void returnLivestreamError(RuntimeException error) {
        listener.onError(error.getMessage());
    }

    public void clear() {
        if (handLandmarker != null) {
            handLandmarker.close();
            handLandmarker = null;
        }
    }

    public static class ResultBundle {
        public final HandLandmarkerResult result;
        public final long inferenceTime;
        public final int inputImageHeight;
        public final int inputImageWidth;

        public ResultBundle(HandLandmarkerResult result, long inferenceTime, int inputImageHeight, int inputImageWidth) {
            this.result = result;
            this.inferenceTime = inferenceTime;
            this.inputImageHeight = inputImageHeight;
            this.inputImageWidth = inputImageWidth;
        }
    }
}