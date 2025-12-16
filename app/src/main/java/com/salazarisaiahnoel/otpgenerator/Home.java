package com.salazarisaiahnoel.otpgenerator;

import android.net.Uri;
import android.os.AsyncTask;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class Home extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        String[] split = codes.split("\n");
        String formDataBody = "";
        for (String item : split){
            if (!item.isEmpty()){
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

        System.out.println(formDataBody);

        new URLRequest().execute(Uri.parse("https://isaiahnoelsubaccount.pythonanywhere.com")
                .buildUpon()
                .appendPath("web_otp")
                .appendQueryParameter("qrdata", formDataBody)
                .build()
                .toString());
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
                    BufferedReader rd = new BufferedReader(new InputStreamReader((InputStream) connection.getContent()));
                    String line;
                    StringBuilder result = new StringBuilder();
                    while ((line = rd.readLine()) != null) {
                        result.append(line);
                    }
                    rd.close();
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
            System.out.println(s);
        }
    }
}