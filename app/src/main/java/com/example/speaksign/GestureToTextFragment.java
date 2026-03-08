package com.example.speaksign;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import com.google.android.material.button.MaterialButton;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark;
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class GestureToTextFragment extends Fragment implements HandLandmarkerHelper.LandmarkerListener {

    private static final String TAG = "GestureToTextFragment";

    private PreviewView previewView;
    private OverlayView overlayView;
    private TextView tvDetectedText;
    private MaterialButton btnStartDetection;
    
    private HandLandmarkerHelper handLandmarkerHelper;
    private ExecutorService backgroundExecutor;
    
    private int lensFacing = CameraSelector.LENS_FACING_BACK;
    private boolean isCameraRunning = false;
    private ProcessCameraProvider cameraProvider;

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    startCamera();
                } else {
                    Toast.makeText(getContext(), "Camera permission required", Toast.LENGTH_SHORT).show();
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_gesture_to_text, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        previewView = view.findViewById(R.id.previewView);
        overlayView = view.findViewById(R.id.overlayView);
        tvDetectedText = view.findViewById(R.id.tv_detected_text);
        btnStartDetection = view.findViewById(R.id.btn_start_detection);

        backgroundExecutor = Executors.newSingleThreadExecutor();
        handLandmarkerHelper = new HandLandmarkerHelper(requireContext(), this);

        view.findViewById(R.id.btn_back).setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).loadFragment(new HomeFragment());
            }
        });

        btnStartDetection.setOnClickListener(v -> {
            if (!isCameraRunning) {
                checkPermissionAndStartCamera();
            } else {
                stopCamera();
            }
        });

        view.findViewById(R.id.btn_switch_camera).setOnClickListener(v -> {
            lensFacing = (lensFacing == CameraSelector.LENS_FACING_BACK) ?
                    CameraSelector.LENS_FACING_FRONT : CameraSelector.LENS_FACING_BACK;
            if (isCameraRunning) {
                startCamera();
            }
        });
    }

    private void checkPermissionAndStartCamera() {
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> cameraProviderFuture =
                ProcessCameraProvider.getInstance(requireContext());

        cameraProviderFuture.addListener(() -> {
            try {
                cameraProvider = cameraProviderFuture.get();

                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(previewView.getSurfaceProvider());

                ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                        .build();

                imageAnalysis.setAnalyzer(backgroundExecutor, imageProxy -> {
                    handLandmarkerHelper.detectLiveStream(imageProxy, lensFacing == CameraSelector.LENS_FACING_FRONT);
                });

                CameraSelector cameraSelector = new CameraSelector.Builder()
                        .requireLensFacing(lensFacing)
                        .build();

                cameraProvider.unbindAll();
                cameraProvider.bindToLifecycle(getViewLifecycleOwner(), cameraSelector, preview, imageAnalysis);

                isCameraRunning = true;
                btnStartDetection.setText("Stop Detection");

            } catch (ExecutionException | InterruptedException e) {
                Log.e(TAG, "Camera initialisation failed", e);
            }
        }, ContextCompat.getMainExecutor(requireContext()));
    }

    private void stopCamera() {
        if (cameraProvider != null) {
            cameraProvider.unbindAll();
            isCameraRunning = false;
            btnStartDetection.setText("Start Detection");
            overlayView.setResults(null, 0, 0);
            tvDetectedText.setText("Text will appear here...");
        }
    }

    @Override
    public void onResults(HandLandmarkerHelper.ResultBundle resultBundle) {
        getActivity().runOnUiThread(() -> {
            if (overlayView != null) {
                overlayView.setResults(
                        resultBundle.result,
                        resultBundle.inputImageHeight,
                        resultBundle.inputImageWidth
                );
                
                String letter = classifyASL(resultBundle.result);
                if (!letter.isEmpty()) {
                    tvDetectedText.setText(letter);
                }
            }
        });
    }

    private String classifyASL(HandLandmarkerResult result) {
        if (result.landmarks().isEmpty()) return "";

        List<NormalizedLandmark> h = result.landmarks().get(0);

        // 1. Detect state of each finger (Tip Y vs Joint Y)
        boolean indexUp = h.get(8).y() < h.get(6).y();
        boolean middleUp = h.get(12).y() < h.get(10).y();
        boolean ringUp = h.get(16).y() < h.get(14).y();
        boolean pinkyUp = h.get(20).y() < h.get(18).y();
        
        // Finger "Extension" - distance between tip and MCP joint
        double indexExt = dist(h.get(8), h.get(5));
        double middleExt = dist(h.get(12), h.get(9));
        double ringExt = dist(h.get(16), h.get(13));
        double pinkyExt = dist(h.get(20), h.get(17));

        // Thumb state
        boolean thumbOut = Math.abs(h.get(4).x() - h.get(5).x()) > 0.12;
        boolean thumbUp = h.get(4).y() < h.get(5).y();

        // Key distances
        double thumbIndexDist = dist(h.get(4), h.get(8));
        double thumbMiddleDist = dist(h.get(4), h.get(12));
        double thumbRingDist = dist(h.get(4), h.get(16));
        double indexMiddleDist = dist(h.get(8), h.get(12));

        // --- O: Circle check (High priority) ---
        if (thumbIndexDist < 0.07 && thumbMiddleDist < 0.07 && thumbRingDist < 0.07) {
            if (!indexUp && !middleUp && !ringUp) return "O";
        }

        // --- P, Q: Downward orientation ---
        if (indexExt > 0.22 && h.get(8).y() > h.get(5).y() && !ringUp && !pinkyUp) {
            if (middleExt > 0.22 && h.get(12).y() > h.get(9).y() && dist(h.get(4), h.get(10)) < 0.1) return "P";
            if (middleExt < 0.12 && h.get(4).y() > h.get(2).y()) return "Q";
        }

        // --- G, H: Sideways orientation ---
        boolean indexHorizontal = Math.abs(h.get(8).x() - h.get(5).x()) > 0.15 && Math.abs(h.get(8).y() - h.get(5).y()) < 0.12;
        boolean middleHorizontal = Math.abs(h.get(12).x() - h.get(9).x()) > 0.15 && Math.abs(h.get(12).y() - h.get(9).y()) < 0.12;

        if (indexHorizontal && !ringUp && !pinkyUp) {
            if (middleHorizontal) return "H";
            return "G";
        }

        // --- C: Curved open hand ---
        if (thumbIndexDist > 0.15 && thumbIndexDist < 0.35 && indexMiddleDist < 0.12) {
            double indexArch = dist(h.get(8), h.get(5));
            if (indexArch > 0.12 && indexArch < 0.22) return "C";
        }

        // --- Upright Extended Fingers: B, 5, U, R, V, K, W ---
        // Stricter check for "Up" to avoid confusion with T
        boolean indexStrictlyUp = indexExt > 0.18 && indexUp;
        boolean middleStrictlyUp = middleExt > 0.18 && middleUp;

        if (indexStrictlyUp && middleStrictlyUp && ringUp && pinkyUp) {
            if (thumbOut) return "5";
            return "B";
        }

        if (indexStrictlyUp && middleStrictlyUp && !ringUp && !pinkyUp) {
            if (dist(h.get(4), h.get(10)) < 0.08) return "K";
            boolean isCrossed = (h.get(8).x() - h.get(12).x()) * (h.get(5).x() - h.get(9).x()) < 0;
            if (isCrossed) return "R";
            if (indexMiddleDist > 0.08) return "V";
            return "U";
        }

        if (indexStrictlyUp && middleStrictlyUp && ringUp && !pinkyUp) return "W";

        // --- Only Index up: D, L, X ---
        if (indexStrictlyUp && !middleUp && !ringUp && !pinkyUp) {
            if (thumbOut && thumbUp) return "L";
            if (h.get(8).y() > h.get(7).y()) return "X";
            return "D";
        }

        // --- F ---
        if (!indexUp && middleStrictlyUp && ringUp && pinkyUp) {
            if (thumbIndexDist < 0.07) return "F";
        }

        // --- I, Y, J ---
        if (pinkyUp && !indexUp && !middleUp && !ringUp) {
            if (thumbOut) return "Y";
            if (Math.abs(h.get(20).x() - h.get(17).x()) > 0.08) return "J";
            return "I";
        }

        // --- Fist signs: A, E, M, N, S, T ---
        if (indexExt < 0.15 && middleExt < 0.15 && ringExt < 0.15 && pinkyExt < 0.15) {
            if (h.get(4).y() > h.get(8).y() && h.get(4).y() > h.get(12).y()) return "E";
            
            float indexX = h.get(6).x();
            float middleX = h.get(10).x();
            if ((h.get(4).x() - indexX) * (h.get(4).x() - middleX) < 0) return "T";

            if (dist(h.get(4), h.get(17)) < 0.1) return "M";
            if (dist(h.get(4), h.get(13)) < 0.1) return "N";
            if (h.get(4).x() > h.get(5).x() + 0.05) return "A";
            if (h.get(4).y() < h.get(6).y() + 0.03) return "S";
            return "S";
        }

        return "Detecting...";
    }

    private double dist(NormalizedLandmark a, NormalizedLandmark b) {
        return Math.sqrt(Math.pow(a.x() - b.x(), 2) + Math.pow(a.y() - b.y(), 2));
    }

    @Override
    public void onError(String error) {
        getActivity().runOnUiThread(() -> 
            Toast.makeText(getContext(), error, Toast.LENGTH_SHORT).show()
        );
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        backgroundExecutor.shutdown();
        handLandmarkerHelper.clear();
    }
}
