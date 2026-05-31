package project.mobileprogramming.fakefinder;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore.Images.Media;
import android.transition.Slide;
import android.transition.TransitionManager;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import org.opencv.android.OpenCVLoader;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.Properties;

public class ImageViewerActivity extends AppCompatActivity {

    private static final String tag = "ImageViewerActivity";

    private static final String configFile = "us_dt.properties";
    private static final String keyUsername = "username";
    private static final String keyLoggedIn = "logged_in";

    private ImageView imagePreview;
    private TextView textPlaceholder;
    private Bitmap currentBitmap;

    // FileChooser of Android: SAF (Storage Access Framework)
    private final ActivityResultLauncher<Intent> fileChooserLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Uri imageUri = result.getData().getData();
                    imagePreview.setImageURI(imageUri);
                    textPlaceholder.setVisibility(View.GONE);
                    try {
                        currentBitmap = Media.getBitmap(this.getContentResolver(), imageUri);
                    } catch (Exception e) {
                        Log.e(tag, "Error loading image", e);
                        Toast.makeText(this, "Errore nel caricamento dell'immagine", Toast.LENGTH_SHORT).show();
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_image_viewer);

        imagePreview = findViewById(R.id.imagePreview);
        textPlaceholder = findViewById(R.id.textPlaceholder);
        Button btnCheck = findViewById(R.id.btnCheck);
        TextView btnLogout = findViewById(R.id.btnLogout);
        TextView textInitials = findViewById(R.id.iconProfile);

        setInitials(textInitials);

        ViewGroup mainLayout = findViewById(R.id.mainLayout);
        TextView iconProfile = findViewById(R.id.iconProfile);
        LinearLayout sidebarMenu = findViewById(R.id.sidebarMenu);

        ImageAnalyzer.getInstance(this).warmUp();
        OpenCVLoader.initLocal();

        // Anonymous onClickMethod: 'iconProfile' Sliding Animation
        iconProfile.setOnClickListener(v -> {
            Slide slideAnimation = new Slide(Gravity.START);
            slideAnimation.setDuration(300);
            TransitionManager.beginDelayedTransition(mainLayout, slideAnimation);
            sidebarMenu.setVisibility(sidebarMenu.getVisibility() == View.GONE ? View.VISIBLE : View.GONE);
        });

        // Anonymous onClickMethod: 'Check' Button
        btnCheck.setOnClickListener(v -> {
            if (currentBitmap == null) {
                Toast.makeText(this, "Seleziona prima un'immagine!", Toast.LENGTH_SHORT).show();
                return;
            }

            ResultActivity.tempOriginalImage = currentBitmap;

            Intent intent = new Intent(ImageViewerActivity.this, ResultActivity.class);
            startActivity(intent);
        });

    }

    // onClick method: 'Load' Button
    public void checkPermissionAndPickImage(View view) {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/jpeg");
        fileChooserLauncher.launch(Intent.createChooser(intent, "Seleziona Immagine JPEG"));
    }

    // for the icon Profile
    private void setInitials(TextView textView) {
        String savedUsername = "";
        File file = new File(getFilesDir(), configFile);

        if (file.exists()) {
            try (FileInputStream fis = new FileInputStream(file)) {
                Properties properties = new Properties();
                properties.load(fis);
                savedUsername = properties.getProperty(keyUsername, "");
            } catch (Exception e) {
                Log.e(tag, "Error reading username initials", e);
            }
        }

        String[] parts = savedUsername.trim().split("[\\s_]+");
        StringBuilder initials = new StringBuilder();

        if (parts.length > 0 && !parts[0].isEmpty())
            initials.append(parts[0].substring(0, 1).toUpperCase());

        if (parts.length > 1 && !parts[1].isEmpty())
            initials.append(parts[1].substring(0, 1).toUpperCase());

        textView.setText(initials.toString());
    }

    // onClick method: 'Logout' Button
    public void performLogout(View v) {
        File file = new File(getFilesDir(), configFile);

        if (file.exists()) {
            try {
                Properties properties = new Properties();
                try (FileInputStream fis = new FileInputStream(file)) {
                    properties.load(fis);
                }

                properties.setProperty(keyLoggedIn, "false");

                try (FileOutputStream fos = new FileOutputStream(file)) {
                    properties.store(fos, "Dati Utente FakeFinder");
                }
            } catch (Exception e) {
                Log.e(tag, "Error during logout", e);
            }
        }

        Toast.makeText(this, "Disconnesso!", Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(this, LoginActivity.class);
        startActivity(intent);
        finish();
    }

}