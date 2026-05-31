package project.mobileprogramming.fakefinder;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.util.Properties;

public class LoginActivity extends AppCompatActivity {

    private static final String tag = "LoginActivity";

    private static final String configFile = "us_dt.properties";
    private static final String keyUsername = "username";
    private static final String keyPassword = "password";
    private static final String keyLoggedIn = "logged_in";

    private EditText inputUsername;
    private EditText inputPassword;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (isUserAlreadyLoggedIn()) {
            navigateToHome();
            return;
        }

        setContentView(R.layout.activity_main);
        inputUsername = findViewById(R.id.usernameUser);
        inputPassword = findViewById(R.id.passwordUser);
    }

    // onClick method: 'new Account' Button
    public void CreationAccount(View view) {
        Intent intentRegistration = new Intent(this, RegistrationActivity.class);
        startActivity(intentRegistration);
    }

    // onClick method: 'Next' Button
    public void LoginVerification(View view) {
        String username = inputUsername.getText().toString().trim();
        String password = inputPassword.getText().toString().trim();

        if (username.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Inserisci le Credenziali", Toast.LENGTH_SHORT).show();
            return;
        }

        Properties properties = loadConfiguration();

        if (properties.isEmpty() || !properties.containsKey(keyUsername)) {
            Toast.makeText(this, "Utente non trovato!", Toast.LENGTH_LONG).show();
            return;
        }

        String savedUsername = properties.getProperty(keyUsername);
        String savedPasswordHash = properties.getProperty(keyPassword);
        String digest = SecurityTools.hashPassword(password);

        if (username.equals(savedUsername) && digest.equals(savedPasswordHash)) {
            updateLoginState(properties, "true");
            Toast.makeText(this, "Accesso consentito!", Toast.LENGTH_SHORT).show();
            navigateToHome();
        } else {
            Toast.makeText(this, "Credenziali Errate.", Toast.LENGTH_LONG).show();
        }
    }

    //----------------------------

    // Checking for skipping Login
    private boolean isUserAlreadyLoggedIn() {
        Properties properties = loadConfiguration();
        return "true".equals(properties.getProperty(keyLoggedIn));
    }

    private Properties loadConfiguration() {
        Properties properties = new Properties();
        File file = new File(getFilesDir(), configFile);

        if (file.exists()) {
            try (FileInputStream fintstr = new FileInputStream(file)) {
                properties.load(fintstr);
            } catch (Exception e) {
                Log.e(tag, "Error reading configFile", e);
            }
        }
        return properties;
    }

    // Updating or Saving configs
    private void updateLoginState(Properties properties, String state) {
        properties.setProperty(keyLoggedIn, state);
        File file = new File(getFilesDir(), configFile);

        try (FileOutputStream foutstr = new FileOutputStream(file)) {
            properties.store(foutstr, "Dati Utente FakeFinder");
        } catch (Exception e) {
            Log.e(tag, "Error saving login state", e);
        }
    }

    private void navigateToHome() {
        Intent intent = new Intent(this, ImageViewerActivity.class);
        startActivity(intent);
        finish();
    }
}