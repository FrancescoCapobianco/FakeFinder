package project.mobileprogramming.fakefinder;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import org.opencv.android.OpenCVLoader;
import org.opencv.android.Utils;
import org.opencv.core.*;
import org.opencv.imgproc.Imgproc;

public class ResultActivity extends AppCompatActivity {

    public static Bitmap tempOriginalImage = null;

    private ImageView imageFftResult;
    private LinearLayout layoutLoading;
    private LinearLayout layoutResult;
    private TextView textVerdict;
    private TextView textConfidence;
    private Button btnClose;

    private ImageAnalyzer imageAnalyzer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_result);

        imageFftResult = findViewById(R.id.imageFftResult);
        layoutLoading = findViewById(R.id.layoutLoading);
        layoutResult = findViewById(R.id.layoutResult);
        textVerdict = findViewById(R.id.textVerdict);
        textConfidence = findViewById(R.id.textConfidence);
        btnClose = findViewById(R.id.btnClose);

        layoutLoading.setVisibility(View.VISIBLE);
        layoutResult.setVisibility(View.GONE);
        btnClose.setEnabled(false);

        btnClose.setOnClickListener(v -> {
            tempOriginalImage = null;
            finish();
        });

        if (tempOriginalImage == null) {
            Toast.makeText(this, "Errore: Immagine mancante.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // Starting Background Analysis
        imageAnalyzer = ImageAnalyzer.getInstance(this);
        startAnalysis();
    }

    private void startAnalysis() {
        imageAnalyzer.analyzeImage(tempOriginalImage, new ImageAnalyzer.AnalysisCallback() {
            @Override
            public void onAnalysisComplete(float fakePercentage, double[][] spectrum) {
                float realPercentage = 100.0f - fakePercentage;

                Bitmap fftVisual = convertSpectrumToBitmap(spectrum);
                if (fftVisual != null) {
                    int targetSize = 1024;
                    Bitmap highFFT = Bitmap.createScaledBitmap(fftVisual, targetSize, targetSize, false);
                    imageFftResult.setImageBitmap(highFFT);
                    fftVisual.recycle();
                }

                // homeMade Euristic
                if (realPercentage >= 96.0f) {
                    textVerdict.setText("Foto Autentica");
                    textVerdict.setTextColor(Color.parseColor("#4CAF50")); // Green
                } else if (realPercentage >= 70.0f) {
                    textVerdict.setText("Immagine Sospetta");
                    textVerdict.setTextColor(Color.parseColor("#FFC107")); // Yellow
                } else {
                    textVerdict.setText("Probabile Fake");
                    textVerdict.setTextColor(Color.parseColor("#FF5252")); // Red
                }

                String affidability = String.format("Confidenza Real: %.1f%%", realPercentage);
                textConfidence.setText(affidability);

                layoutLoading.setVisibility(View.GONE);
                layoutResult.setVisibility(View.VISIBLE);
                btnClose.setEnabled(true);

                tempOriginalImage = null;
            }

            @Override
            public void onError(String errorMsg) {
                Toast.makeText(ResultActivity.this, errorMsg, Toast.LENGTH_LONG).show();
                layoutLoading.setVisibility(View.GONE);
                textVerdict.setText("Errore di Analisi");
                textVerdict.setTextColor(Color.parseColor("#FF5252"));
                layoutResult.setVisibility(View.VISIBLE);
                btnClose.setEnabled(true);
                tempOriginalImage = null;
            }
        });
    }

    // Spectrum Generator: ColorMap Magma
    private Bitmap convertSpectrumToBitmap(double[][] spectrum) {
        int size = spectrum.length;
        if (size == 0) return null;

        int center = size / 2;

        // - Row-Major
        float[] dataFlatRowMajor = new float[size * size];
        for (int x = 0; x < size; x++) {
            for (int y = 0; y < size; y++) {
                // y=row, x=col
                dataFlatRowMajor[y * size + x] = (float) spectrum[x][y];
            }
        }

        // - DataAnalysis
        double somma = 0;
        int conteggioValidi = 0;
        int raggioEsclusione = 5;

        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                if (Math.hypot(x - center, y - center) > raggioEsclusione) {
                    somma += dataFlatRowMajor[y * size + x];
                    conteggioValidi++;
                }
            }
        }
        double media = somma / conteggioValidi;

        double sommaScarti = 0;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                if (Math.hypot(x - center, y - center) > raggioEsclusione) {
                    sommaScarti += Math.pow(dataFlatRowMajor[y * size + x] - media, 2);
                }
            }
        }
        double devStd = Math.sqrt(sommaScarti / conteggioValidi);

        // Dynamic Threshold, High-pass Filter & Gamma
        double minSoglia = media + (devStd * 1.0);
        double maxSoglia = media + (devStd * 5.0);
        byte[] outputDataRowMajor = new byte[size * size];

        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int i = y * size + x;
                double val = dataFlatRowMajor[i];
                double distanza = Math.hypot(x - center, y - center);

                // High-pass Filter Soft
                if (distanza < 12) {
                    val = val * (distanza / 12.0);
                }

                // A. Linear Normalization
                double norm = (val - minSoglia) / (maxSoglia - minSoglia);
                norm = Math.max(0.0, Math.min(1.0, norm));

                // B. Gamma Curve (0.8)
                norm = Math.pow(norm, 0.8);

                // C. Color Adjustment
                norm = norm * 0.85;

                outputDataRowMajor[i] = (byte) (norm * 255);
            }
        }

        Mat spettroFiltrato = new Mat(size, size, CvType.CV_8UC1);
        spettroFiltrato.put(0, 0, outputDataRowMajor);

        Mat spettroColorato = new Mat();
        Imgproc.applyColorMap(spettroFiltrato, spettroColorato, Imgproc.COLORMAP_MAGMA);

        int targetAltaRisoluzione = 1024;
        Mat spettroGrande = new Mat();

        Imgproc.resize(spettroColorato, spettroGrande, new Size(targetAltaRisoluzione, targetAltaRisoluzione), 0, 0, Imgproc.INTER_NEAREST);

        // Mat to Bitmap in the end
        Bitmap finalBitmap = Bitmap.createBitmap(targetAltaRisoluzione, targetAltaRisoluzione, Bitmap.Config.ARGB_8888);
        Utils.matToBitmap(spettroGrande, finalBitmap);

        // Memory CleanUp
        spettroFiltrato.release();
        spettroColorato.release();
        spettroGrande.release();
        return finalBitmap;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
    }

}