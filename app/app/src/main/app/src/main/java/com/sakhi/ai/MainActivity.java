
package com.sakhi.ai;

import android.app.Activity;
import android.os.Bundle;
import android.Manifest;
import android.content.pm.PackageManager;
import android.content.Intent;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.speech.RecognitionListener;
import android.speech.tts.TextToSpeech;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.text.InputType;
import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.OutputStream;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends Activity {

    LinearLayout chat;
    EditText input;
    TextToSpeech tts;
    SpeechRecognizer recognizer;

    final String API_URL =
    "https://sakhi-ai-brain.jugnulive3.workers.dev/";

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        getWindow().setStatusBarColor(Color.rgb(6,23,47));
        getWindow().setNavigationBarColor(Color.rgb(2,8,23));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(18,20,18,15);
        root.setBackgroundColor(Color.rgb(6,23,47));

        TextView title = new TextView(this);
        title.setText("✦ SAKHI AI");
        title.setTextSize(28);
        title.setTextColor(Color.rgb(84,202,255));
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText("YOUR PERSONAL AI ASSISTANT");
        subtitle.setTextColor(Color.LTGRAY);
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setPadding(0,5,0,20);
        root.addView(subtitle);

        chat = new LinearLayout(this);
        chat.setOrientation(LinearLayout.VERTICAL);
        chat.setPadding(12,12,12,12);
        chat.setBackgroundColor(Color.rgb(7,27,53));

        ScrollView scroll = new ScrollView(this);
        scroll.addView(chat);
        root.addView(scroll,new LinearLayout.LayoutParams(
            -1,0,1
        ));

        addMessage("नमस्ते! ❤️ मैं सखी हूँ। मुझसे बात कीजिए।", false);

        input = new EditText(this);
        input.setSingleLine(true);
        input.setHint("सखी से कुछ पूछिए...");
        input.setHintTextColor(Color.LTGRAY);
        input.setTextColor(Color.WHITE);
        input.setInputType(InputType.TYPE_CLASS_TEXT
            | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        root.addView(input);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);

        Button send = new Button(this);
        send.setText("SEND");
        buttons.addView(send,new LinearLayout.LayoutParams(0,-2,1));

        Button mic = new Button(this);
        mic.setText("🎤 बोलें");
        buttons.addView(mic,new LinearLayout.LayoutParams(0,-2,1));

        root.addView(buttons);
        setContentView(root);

        send.setOnClickListener(v -> sendMessage());
        mic.setOnClickListener(v -> startListening());

        tts = new TextToSpeech(this, status -> {
            if(status == TextToSpeech.SUCCESS) {
                tts.setLanguage(new Locale("hi","IN"));
            }
        });

        if(checkSelfPermission(Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(
                new String[]{Manifest.permission.RECORD_AUDIO},101
            );
        }
    }

    void addMessage(String message, boolean user) {
        TextView text = new TextView(this);
        text.setText(message);
        text.setTextSize(16);
        text.setTextColor(Color.WHITE);
        text.setPadding(14,12,14,12);

        text.setBackgroundColor(user
            ? Color.rgb(7,91,145)
            : Color.rgb(18,62,105));

        LinearLayout.LayoutParams params =
            new LinearLayout.LayoutParams(-2,-2);

        params.setMargins(0,8,0,8);

        if(user) params.gravity = Gravity.RIGHT;

        chat.addView(text,params);
    }

    void sendMessage() {
        String message = input.getText().toString().trim();

        if(message.isEmpty()) return;

        input.setText("");
        addMessage(message,true);
        addMessage("सखी सोच रही है... ❤️",false);

        new Thread(() -> {
            String answer = "";

            try {
                URL url = new URL(API_URL);
                HttpURLConnection connection =
                    (HttpURLConnection) url.openConnection();

                connection.setRequestMethod("POST");
                connection.setRequestProperty(
                    "Content-Type","application/json"
                );
                connection.setDoOutput(true);
                connection.setConnectTimeout(20000);
                connection.setReadTimeout(30000);

                JSONObject body = new JSONObject();
                body.put("message",message);

                OutputStream output = connection.getOutputStream();
                output.write(body.toString().getBytes("UTF-8"));
                output.close();

                BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream())
                );

                StringBuilder result = new StringBuilder();
                String line;

                while((line = reader.readLine()) != null) {
                    result.append(line);
                }

                reader.close();

                JSONObject response =
                    new JSONObject(result.toString());

                answer = response.optString("reply","जवाब नहीं मिला।");

                connection.disconnect();

            } catch(Exception e) {
                answer = "कनेक्शन में समस्या है। इंटरनेट जाँचिए।";
            }

            final String reply = answer;

            runOnUiThread(() -> {
                addMessage(reply,false);
                if(tts != null) {
                    tts.speak(reply,TextToSpeech.QUEUE_FLUSH,null,"sakhi");
                }
            });

        }).start();
    }

    void startListening() {
        if(!SpeechRecognizer.isRecognitionAvailable(this)) {
            addMessage("Voice Recognition उपलब्ध नहीं है।",false);
            return;
        }

        try {
            if(recognizer != null) recognizer.destroy();

            recognizer = SpeechRecognizer.createSpeechRecognizer(this);

            recognizer.setRecognitionListener(new RecognitionListener() {
                public void onReadyForSpeech(Bundle b) {}
                public void onBeginningOfSpeech() {}
                public void onRmsChanged(float r) {}
                public void onBufferReceived(byte[] b) {}
                public void onEndOfSpeech() {}

                public void onError(int e) {
                    addMessage("आवाज पहचानने में परेशानी हुई।",false);
                }

                public void onResults(Bundle results) {
                    ArrayList<String> words =
                        results.getStringArrayList(
                            SpeechRecognizer.RESULTS_RECOGNITION
                        );

                    if(words != null && !words.isEmpty()) {
                        input.setText(words.get(0));
                        sendMessage();
                    }
                }

                public void onPartialResults(Bundle b) {}
                public void onEvent(int t, Bundle b) {}
            });

            Intent intent = new Intent(
                RecognizerIntent.ACTION_RECOGNIZE_SPEECH
            );

            intent.putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            );

            intent.putExtra(
                RecognizerIntent.EXTRA_LANGUAGE,"hi-IN"
            );

            recognizer.startListening(intent);

        } catch(Exception e) {
            addMessage("Microphone शुरू नहीं हो पाया।",false);
        }
    }

    @Override
    protected void onDestroy() {
        if(recognizer != null) recognizer.destroy();
        if(tts != null) tts.shutdown();
        super.onDestroy();
    }
}
