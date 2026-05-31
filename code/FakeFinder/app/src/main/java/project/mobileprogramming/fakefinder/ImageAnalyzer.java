package project.mobileprogramming.fakefinder;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.Collections;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.List;
import java.util.ArrayList;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;
import org.opencv.android.Utils;
import org.opencv.core.*;
import org.opencv.imgproc.Imgproc;

public class ImageAnalyzer {

    private static final String tag = "ImageAnalyzer";
    private static final String onnxModel = "ai_detector_int8.onnx";

    // input Size: Onnx & FFT
    private static final int onnxInputSize = 224;
    private static final int fftInputSize = 1024;

    // Singleton:
    private static ImageAnalyzer instance = null;
    private final Context context;

    private final ExecutorService executor;
    private final Handler mainHandler;

    private OrtEnvironment ortEnv;
    private OrtSession ortSession;

    // Callback Interface:
    public interface AnalysisCallback {
        void onAnalysisComplete(float fakePercentage, double[][] spectrum);
        void onError(String errorMsg);
    }

    private ImageAnalyzer(Context contxt) {
        this.context = contxt.getApplicationContext();
        this.executor = Executors.newSingleThreadExecutor();
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    // Istance Method for Single Object:
    public static synchronized ImageAnalyzer getInstance(Context contxt) {
        if (instance == null) instance = new ImageAnalyzer(contxt);
        return instance;
    }

    // Fast setup for OnnxModel:
    public void warmUp() {
        executor.execute(() -> {
            try {
                if (ortSession == null) loadOnnxModel();
            } catch (Exception e) {
                Log.e(tag, "Error during pre-loading", e);
            }
        });
    }

    private void loadOnnxModel() {
        try {
            ortEnv = OrtEnvironment.getEnvironment();
            File modelFile = new File(context.getFilesDir(), onnxModel);

            if ( !modelFile.exists() ) {
                Log.d("ImageAnalyzer", "Extracting Onnx Model...");
                copyAssetToFile(context, onnxModel, modelFile);
            }

            ortSession = ortEnv.createSession(modelFile.getAbsolutePath(), new OrtSession.SessionOptions());
            Log.d("ImageAnalyzer", "Onnx Model loaded!");

        } catch (Exception e) {
            Log.e("ImageAnalyzer", "ONNX ERROR", e);
        }
    }

    private void copyAssetToFile(Context context, String assetName, File outFile) {
        try {
            InputStream inpstr = context.getAssets().open(assetName);
            FileOutputStream foutstr = new FileOutputStream(outFile);

            byte[] buffer = new byte[8192];
            int read;
            while ((read = inpstr.read(buffer)) != -1) {
                foutstr.write(buffer, 0, read);
            }
            foutstr.flush();
            foutstr.close();
            inpstr.close();
        } catch (Exception e) {
            Log.e(tag, "Error: ", e);
        }
    }

    public void analyzeImage(final Bitmap image, final AnalysisCallback callback) {
        executor.execute(() -> {
            try {

                if (ortSession == null)
                    loadOnnxModel();

                if (ortSession == null) {
                    throw new Exception("Error Onnx Model initialization.");
                }

                double[][] spectrum = FFT(image);

                float fakePerc = runOnnxInference(image);

                mainHandler.post(() -> {
                    if (callback != null)
                        callback.onAnalysisComplete(fakePerc, spectrum);
                });

            } catch (Exception e) {
                Log.e(tag, "Analysis Error: ", e);
                mainHandler.post(() -> callback.onError("Analysis Error: " + e.getMessage()));
            }
        });
    }

    // Onnx Model
    private float runOnnxInference(Bitmap image) throws Exception {
        Bitmap resizedBitmap = Bitmap.createScaledBitmap(image, onnxInputSize, onnxInputSize, true);

        ByteBuffer byteBuffer = ByteBuffer.allocateDirect(3 * onnxInputSize * onnxInputSize * 4);
        byteBuffer.order(ByteOrder.nativeOrder());
        FloatBuffer inputBuffer = byteBuffer.asFloatBuffer();

        float[] mean = {0.485f, 0.456f, 0.406f};
        float[] std = {0.229f, 0.224f, 0.225f};

        int[] pixels = new int[onnxInputSize * onnxInputSize];
        resizedBitmap.getPixels(pixels, 0, onnxInputSize, 0, 0, onnxInputSize, onnxInputSize);

        // Tensor in Buffer Format CHW
        for (int c = 0; c < 3; c++) {
            for (int i = 0; i < pixels.length; i++) {
                int pixel = pixels[i];
                float val;
                if (c == 0) val = Color.red(pixel) / 255.0f;
                else if (c == 1) val = Color.green(pixel) / 255.0f;
                else val = Color.blue(pixel) / 255.0f;

                inputBuffer.put((val - mean[c]) / std[c]);
            }
        }
        inputBuffer.rewind();
        resizedBitmap.recycle();

        long[] shape = new long[]{1, 3, onnxInputSize, onnxInputSize};
        OnnxTensor inputTensor = OnnxTensor.createTensor(ortEnv, inputBuffer, shape);
        OrtSession.Result result = ortSession.run(Collections.singletonMap("pixel_values", inputTensor));

        float[][] output = (float[][]) result.get(0).getValue();

        // Mapping Label: [0] = Fake, [1] = Real
        float logitFake = output[0][0];
        float logitReal = output[0][1];

        Log.e(tag, "real: " + logitReal);
        Log.e(tag, "fake: " + logitFake);

        // Softmax
        float maxLogit = Math.max(logitFake, logitReal);
        float expFake = (float) Math.exp(logitFake - maxLogit);
        float expReal = (float) Math.exp(logitReal - maxLogit);

        float fakePerc = (expFake / (expFake + expReal)) * 100f;

        inputTensor.close();
        result.close();

        return fakePerc;

    }

    // FFT Spectrum Generator: OpenCV on-device
    private double[][] FFT(Bitmap image) {
        // Bitmap -> Mat for OpenCV
        Mat src = new Mat();
        Utils.bitmapToMat(image, src);

        // Gray Scale & Resize
        Mat imgGrigia = new Mat();
        Imgproc.cvtColor(src, imgGrigia, Imgproc.COLOR_RGBA2GRAY);
        Imgproc.resize(imgGrigia, imgGrigia, new Size(fftInputSize, fftInputSize));

        Mat imgFloat = new Mat();
        imgGrigia.convertTo(imgFloat, CvType.CV_32F);

        // FFT by OpenCV:
        List<Mat> planes = new ArrayList<>();
        planes.add(imgFloat);
        planes.add(Mat.zeros(imgFloat.size(), CvType.CV_32F));
        Mat complexI = new Mat();
        Core.merge(planes, complexI);

        // - FFT Under the hood, due to fftInputSize
        Core.dft(complexI, complexI);

        // - Magnitude & Logarithmic Scale
        Core.split(complexI, planes);
        Mat mag = new Mat();
        Core.magnitude(planes.get(0), planes.get(1), mag);

        Core.add(Mat.ones(mag.size(), CvType.CV_32F), mag, mag);
        Core.log(mag, mag);

        shiftDFT(mag);

        // - Copy on Double[][] spectrum
        float[] dataRowMajor = new float[fftInputSize * fftInputSize];
        mag.get(0, 0, dataRowMajor);

        double[][] spectrum = new double[fftInputSize][fftInputSize];
        for (int y = 0; y < fftInputSize; y++) {
            for (int x = 0; x < fftInputSize; x++) {
                spectrum[x][y] = dataRowMajor[y * fftInputSize + x];
            }
        }

        // - Memory CleanUp
        src.release();
        imgGrigia.release();
        imgFloat.release();
        complexI.release();
        mag.release();
        for (Mat p : planes) p.release();

        return spectrum;
    }

    // Shift Quadrants (DC Frequency at center)
    private void shiftDFT(Mat mag) {
        int cx = mag.cols() / 2;
        int cy = mag.rows() / 2;

        Mat q0 = new Mat(mag, new Rect(0, 0, cx, cy)); // Top-Left
        Mat q1 = new Mat(mag, new Rect(cx, 0, cx, cy)); // Top-Right
        Mat q2 = new Mat(mag, new Rect(0, cy, cx, cy)); // Bottom-Left
        Mat q3 = new Mat(mag, new Rect(cx, cy, cx, cy)); // Bottom-Right

        Mat tmp = new Mat();
        q0.copyTo(tmp);
        q3.copyTo(q0);
        tmp.copyTo(q3);

        q1.copyTo(tmp);
        q2.copyTo(q1);
        tmp.copyTo(q2);

        tmp.release();
    }

    public void Close(){
        try {
            if (ortSession != null) ortSession.close();
            if (ortEnv != null) ortEnv.close();
        } catch (Exception e) {
            Log.e(tag, "Error Closing Onnx", e);
        }
    }

}