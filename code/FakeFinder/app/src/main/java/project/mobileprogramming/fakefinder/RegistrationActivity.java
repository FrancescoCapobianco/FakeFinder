package project.mobileprogramming.fakefinder;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.util.Properties;
import java.util.Calendar;

public class RegistrationActivity extends AppCompatActivity {

    private static final String tag = "RegistrationActivity";

    private static final String configFile = "us_dt.properties";
    private static final String keyUsername = "username";
    private static final String keyPassword = "password";
    private static final String keyLoggedIn = "logged_in";

    private EditText inputFullName, inputDob, inputUsername, inputPassword;
    private CheckBox checkGdpr;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_new_account);

        inputFullName = findViewById(R.id.FullnameUser);
        inputDob = findViewById(R.id.DobUser);
        inputUsername = findViewById(R.id.UsernameUser);
        inputPassword = findViewById(R.id.PasswdUser);
        checkGdpr = findViewById(R.id.checkGdpr);

        inputDob.setFocusable(false);
        inputDob.setClickable(true);
        inputDob.setOnClickListener(v -> openDatePicker());
    }

    // DatePicker for DoB
    private void openDatePicker() {
        Calendar c = Calendar.getInstance();
        int year = c.get(Calendar.YEAR);
        int month = c.get(Calendar.MONTH);
        int day = c.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(this,
                (view, yearSelected, monthOfYear, dayOfMonth) -> {
                    String chosenDate = dayOfMonth + "/" + (monthOfYear + 1) + "/" + yearSelected;
                    inputDob.setText(chosenDate);
                }, year, month, day);
        datePickerDialog.show();
    }

    // onClick method: 'Registrati' Button
    public void CompleteRegistration(View view) {
        String fullName = inputFullName.getText().toString().trim();
        String dob = inputDob.getText().toString().trim();
        String username = inputUsername.getText().toString().trim();
        String password = inputPassword.getText().toString().trim();

        if (fullName.isEmpty() || dob.isEmpty() || username.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Tutti i campi sono obbligatori!", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!checkGdpr.isChecked()) {
            Toast.makeText(this, "Devi accettare il trattamento dei dati (GDPR).", Toast.LENGTH_SHORT).show();
            return;
        }


        try {
            String digest = SecurityTools.hashPassword(password);
            saveUserData(username, digest);

            Toast.makeText(this, "Account creato! Ora puoi effettuare il Login.", Toast.LENGTH_LONG).show();
            finish();

        } catch (Exception e) {
            Log.e(tag, "System Error saving data", e);
            Toast.makeText(this, "Errore di sistema nel salvataggio dei dati.", Toast.LENGTH_LONG).show();
        }
    }


    // Saving data to Properties File
    private void saveUserData(String username, String passwordHash) throws Exception {
        Properties properties = new Properties();
        properties.setProperty(keyUsername, username);
        properties.setProperty(keyPassword, passwordHash);
        properties.setProperty(keyLoggedIn, "false");

        File file = new File(getFilesDir(), configFile);

        try (FileOutputStream fos = new FileOutputStream(file)) {
            properties.store(fos, "Dati Utente FakeFinder");
        }
    }
}