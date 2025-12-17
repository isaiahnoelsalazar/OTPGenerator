package com.salazarisaiahnoel.otpgenerator;

import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.github.isaiahnoelsalazar.simplefunctions.SimpleList;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

public class Home extends AppCompatActivity {

    SimpleList simpleList;
    ImageView uploadWebOTPSave;
    final int FILE_PICKER_REQUEST_CODE = 107;
    SharedPreferences preferences;
    List<String> otps = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        preferences = getSharedPreferences("com.salazarisaiahnoel.otpgenerator", MODE_PRIVATE);

        simpleList = findViewById(R.id.simpleList);
        simpleList.setItemPadding(16);

        uploadWebOTPSave = findViewById(R.id.upload);
        uploadWebOTPSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Toast.makeText(Home.this, "Upload a *.webotpsave file", Toast.LENGTH_SHORT).show();
                Intent chooseFile = new Intent(Intent.ACTION_GET_CONTENT);
                chooseFile.setType("*/*");
                chooseFile = Intent.createChooser(chooseFile, "Choose a file");
                startActivityForResult(chooseFile, FILE_PICKER_REQUEST_CODE);
            }
        });

        refreshOTPs();

        new Handler().postDelayed(new Runnable() {
            @Override
            public void run() {
                Toast.makeText(Home.this, "Refreshing OTPs...", Toast.LENGTH_SHORT).show();
                refreshOTPs();
                new Handler().postDelayed(this, 30000);
            }
        }, 30000);
    }

    void refreshOTPs(){
        simpleList.getData().clear();
        otps.clear();
        String[] split = preferences.getString("otp_data", "").split("\n");
        String formDataBody = "";
        for (String item : split){
            if (!item.isBlank()){
                String id = "";
                String account = "";
                String secret = "";
                String issuer = "";
                String description = "";
                String[] query = item.split("\\?");
                id = query[0].split("totp")[1].toLowerCase().replaceAll("%20", " ");
                account = query[0].split(":")[query[0].split(":").length - 1].replaceAll("%20", " ");
                String[] queries = query[1].split("&");
                for (String queryItem : queries){
                    if (queryItem.split("=")[0].equals("secret")){
                        secret = queryItem.split("=")[1];
                    }
                    if (queryItem.split("=")[0].equals("issuer")){
                        issuer = queryItem.split("=")[1];
                    }
                    if (queryItem.split("=")[0].equals("description")){
                        description = queryItem.split("=")[1];
                    }
                }
                formDataBody += id.replace("/", "(slash)").replace(":", "(colon)") + "()" + account + "()" + secret + "()" + issuer + "()" + description + "(nl)";
            }
        }
        if (!formDataBody.isBlank()){
            new URLRequest().execute(Uri.parse("https://isaiahnoelsubaccount.pythonanywhere.com")
                    .buildUpon()
                    .appendPath("web_otp")
                    .appendQueryParameter("qrdata", formDataBody)
                    .build()
                    .toString());
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == FILE_PICKER_REQUEST_CODE && resultCode == RESULT_OK){
            Uri uri = data.getData();
            String filepath = "";
            File tempFile = new File(getCacheDir(), "temp_file_" + System.currentTimeMillis());
            try (InputStream inputStream = getContentResolver().openInputStream(uri);
                 OutputStream outputStream = new FileOutputStream(tempFile)) {
                byte[] buffer = new byte[1024];
                int length;
                while ((length = inputStream.read(buffer)) > 0) {
                    outputStream.write(buffer, 0, length);
                }
                filepath = tempFile.getAbsolutePath();
            } catch (Exception ignored) {
            }
            String filename = uri.getLastPathSegment();
            String[] filename_split = filename.split("\\.");
            String extension = filename_split[filename_split.length - 1];
            if (extension.equals("webotpsave")){
                try {
                    BufferedReader br = new BufferedReader(new FileReader(filepath));
                    String line;
                    StringBuilder result = new StringBuilder();
                    while ((line = br.readLine()) != null) {
                        result.append(line);
                        result.append("\n");
                    }
                    br.close();
                    SharedPreferences.Editor editor = preferences.edit();
                    editor.putString("otp_data", result.toString());
                    editor.apply();
                    refreshOTPs();
                } catch (Exception ignored){
                }
            } else {
                Toast.makeText(this, "This is not a valid *.webotpsave file", Toast.LENGTH_SHORT).show();
            }
        }
    }

    class URLRequest extends AsyncTask<String, Void, String> {

        @Override
        protected String doInBackground(String... strings) {
            try {
                URL url = new URL(strings[0]);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");

                int responseCode = connection.getResponseCode();
                if (responseCode == HttpURLConnection.HTTP_OK) {
                    BufferedReader br = new BufferedReader(new InputStreamReader((InputStream) connection.getContent()));
                    String line;
                    StringBuilder result = new StringBuilder();
                    while ((line = br.readLine()) != null) {
                        result.append(line);
                    }
                    br.close();
                    return result.toString();
                } else {
                    return "Error: " + responseCode;
                }
            } catch (Exception e) {
                e.printStackTrace();
                return "Error: " + e.getMessage();
            }
        }

        @Override
        protected void onPostExecute(String s) {
            if (!s.startsWith("Error")){
                String[] split = s.split("<br>");
                for (String a : split){
                    String[] value_split = a.split(":");
                    otps.add(value_split[0] + ": " + value_split[1]);
                }
                for (String a : otps){
                    simpleList.addItem(a);
                }
            } else {
                Toast.makeText(Home.this, "Please check your internet connection.", Toast.LENGTH_SHORT).show();
            }
        }
    }
}