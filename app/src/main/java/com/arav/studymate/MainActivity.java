package com.arav.studymate;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.content.SharedPreferences;
import android.text.InputType;
import android.widget.ImageView;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.FrameLayout;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader;
import com.tom_roush.pdfbox.pdmodel.PDDocument;
import com.tom_roush.pdfbox.text.PDFTextStripper;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    private static final int PICK_FILE = 42;
    private EditText inputBox;
    private LinearLayout chatContainer;
    private ScrollView chatScroll;
    private SharedPreferences prefs;
    private String lastMaterial = "";
    private String pendingOtp = "";

    private static final Set<String> STOP = new HashSet<>(Arrays.asList(
            "the","a","an","and","or","of","to","in","is","are","was","were","for","on","with","as","by","at","from",
            "that","this","it","its","be","can","will","which","their","they","these","those","into","also","such",
            "than","then","there","when","where","what","how","all","each","other","more","most","some","any","has",
            "have","had","not","but","if","so","we","you","our","your","about","between","through","during","after",
            "before","over","under","per","via","used","using","use","one","two","first","second"));

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        PDFBoxResourceLoader.init(getApplicationContext());
        prefs = getSharedPreferences("studymate", MODE_PRIVATE);
        if (prefs.getString("email", null) == null) { showLogin(); return; }
        showChat();

    }

    private EditText field(String hint, boolean password) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setTextColor(Color.parseColor("#111827"));
        e.setHintTextColor(Color.parseColor("#9CA3AF"));
        e.setPadding(36, 32, 36, 32);
        if (password) e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(36); bg.setColor(Color.WHITE);
        bg.setStroke(2, Color.parseColor("#F9A8D4"));
        e.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 14, 0, 14);
        e.setLayoutParams(lp);
        return e;
    }

    private Button pinkButton(String text) {
        Button b = new Button(this);
        b.setText(text); b.setTextColor(Color.WHITE); b.setTextSize(17);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(40); bg.setColor(Color.parseColor("#EC4899"));
        b.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 150);
        lp.setMargins(0, 18, 0, 18);
        b.setLayoutParams(lp);
        return b;
    }

    private void showLogin() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setPadding(64, 64, 64, 64);
        root.setBackgroundColor(Color.parseColor("#FFF7ED"));

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_logo);
        root.addView(logo, new LinearLayout.LayoutParams(280, 280));

        TextView title = new TextView(this);
        title.setText("StudyMate AI");
        title.setTextSize(32); title.setGravity(Gravity.CENTER);
        title.setTextColor(Color.parseColor("#111827"));
        root.addView(title);
        TextView sub = new TextView(this);
        sub.setText("Create your profile to start learning");
        sub.setGravity(Gravity.CENTER);
        sub.setTextColor(Color.parseColor("#6B7280"));
        root.addView(sub);

        EditText name = field("Your name", false);
        EditText email = field("Gmail address", false);
        EditText pass = field("Password", true);
        root.addView(name); root.addView(email); root.addView(pass);

        Button create = pinkButton("Create Profile");
        create.setOnClickListener(v -> {
            String em = email.getText().toString().trim();
            String pw = pass.getText().toString();
            if (!em.contains("@") || pw.length() < 6) {
                Toast.makeText(this, "Valid Gmail + password (6+ letters) podunga", Toast.LENGTH_LONG).show();
                return;
            }
            prefs.edit().putString("name", name.getText().toString().trim())
                    .putString("email", em).putString("pass", pw).putString("savedEmail", em).putString("savedPass", pw).apply();
            showChat();
        });
        root.addView(create);

        Button login = pinkButton("Login");
        login.setOnClickListener(v -> {
            String em = email.getText().toString().trim();
            String pw = pass.getText().toString();
            if (em.equals(prefs.getString("savedEmail", "")) && pw.equals(prefs.getString("savedPass", ""))) {
                prefs.edit().putString("email", em).apply(); showChat();
            } else if (prefs.getString("savedEmail", null) == null) {
                // first time: treat as profile creation
                create.performClick();
            } else Toast.makeText(this, "Wrong Gmail or password", Toast.LENGTH_LONG).show();
        });
        root.addView(login);

        TextView forgot = new TextView(this);
        forgot.setText("Forgot password?");
        forgot.setGravity(Gravity.CENTER);
        forgot.setTextColor(Color.parseColor("#EC4899"));
        forgot.setPadding(0, 24, 0, 24);
        root.addView(forgot);

        EditText otpBox = field("Enter OTP", false);
        otpBox.setVisibility(View.GONE);
        EditText newPass = field("New password", true);
        newPass.setVisibility(View.GONE);
        Button reset = pinkButton("Change Password");
        reset.setVisibility(View.GONE);
        root.addView(otpBox); root.addView(newPass); root.addView(reset);

        forgot.setOnClickListener(v -> {
            pendingOtp = String.valueOf(100000 + new java.util.Random().nextInt(900000));
            otpBox.setVisibility(View.VISIBLE);
            newPass.setVisibility(View.VISIBLE);
            reset.setVisibility(View.VISIBLE);
            // Demo OTP: real email OTP needs a mail server/backend.
            Toast.makeText(this, "OTP sent to your Gmail (demo): " + pendingOtp, Toast.LENGTH_LONG).show();
        });
        reset.setOnClickListener(v -> {
            if (otpBox.getText().toString().trim().equals(pendingOtp)
                    && newPass.getText().toString().length() >= 6) {
                prefs.edit().putString("savedPass", newPass.getText().toString())
                        .putString("pass", newPass.getText().toString()).apply();
                Toast.makeText(this, "Password changed! Login pannunga", Toast.LENGTH_LONG).show();
            } else Toast.makeText(this, "Wrong OTP or short password", Toast.LENGTH_LONG).show();
        });

        ScrollView scroll = new ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);
    }

    private void showChat() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#FFF7ED"));

        // Header like a chat app
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(40, 36, 40, 28);
        header.setBackgroundColor(Color.WHITE);

        ImageView avatar = new ImageView(this);
        avatar.setImageResource(R.drawable.ic_logo);
        header.addView(avatar, new LinearLayout.LayoutParams(120, 120));

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(28, 0, 0, 0);
        TextView title = new TextView(this);
        title.setText("StudyMate AI");
        title.setTextSize(22);
        title.setTextColor(Color.parseColor("#111827"));
        titles.addView(title);
        TextView sub = new TextView(this);
        sub.setText("● Online · your study buddy");
        sub.setTextColor(Color.parseColor("#16A34A"));
        sub.setTextSize(14);
        titles.addView(sub);
        header.addView(titles);
        root.addView(header);

        // Chat area with scroll + visible scrollbar
        chatContainer = new LinearLayout(this);
        chatContainer.setOrientation(LinearLayout.VERTICAL);
        chatContainer.setPadding(32, 32, 32, 32);

        chatScroll = new ScrollView(this);
        chatScroll.setFillViewport(true);
        chatScroll.setVerticalScrollBarEnabled(true);
        chatScroll.setScrollbarFadingEnabled(false);
        chatScroll.addView(chatContainer);
        root.addView(chatScroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        addBubble("Hi! Naan StudyMate 👋\n\nPDF, text illa image notes upload pannunga. Naan simple summary, important keywords, exam-la varum questions + answers tharen.", false);

        // Bottom input bar
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(24, 20, 24, 28);
        bar.setBackgroundColor(Color.WHITE);

        Button upload = new Button(this);
        upload.setText("+");
        upload.setTextSize(22);
        upload.setOnClickListener(v -> pickFile());
        bar.addView(upload, new LinearLayout.LayoutParams(130, 130));

        inputBox = new EditText(this);
        inputBox.setHint("Message StudyMate...");
        inputBox.setTextColor(Color.parseColor("#111827"));
        inputBox.setHintTextColor(Color.parseColor("#9CA3AF"));
        inputBox.setPadding(36, 28, 36, 28);
        GradientDrawable inputBg = new GradientDrawable();
        inputBg.setCornerRadius(60);
        inputBg.setColor(Color.parseColor("#FFF7ED"));
        inputBg.setStroke(2, Color.parseColor("#F9A8D4"));
        inputBox.setBackground(inputBg);
        inputBox.setMaxLines(4);
        bar.addView(inputBox, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Button send = new Button(this);
        send.setText("➤");
        send.setTextSize(20);
        send.setOnClickListener(v -> {
            String text = inputBox.getText().toString().trim();
            if (!text.isEmpty()) {
                addBubble(text.length() > 300 ? text.substring(0, 300) + "..." : text, true);
                inputBox.setText("");
                botReply(text);
            }
        });
        bar.addView(send, new LinearLayout.LayoutParams(130, 130));
        root.addView(bar);

        setContentView(root);
    }

    private void addBubble(String message, boolean mine) {
        TextView bubble = new TextView(this);
        bubble.setText(message);
        bubble.setTextSize(16);
        bubble.setTextIsSelectable(true);
        bubble.setPadding(36, 28, 36, 28);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(48);
        if (mine) {
            bg.setColor(Color.parseColor("#EC4899"));
            bubble.setTextColor(Color.WHITE);
        } else {
            bg.setColor(Color.WHITE);
            bubble.setTextColor(Color.parseColor("#111827"));
        }
        bubble.setBackground(bg);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(mine ? Gravity.END : Gravity.START);
        row.setPadding(0, 10, 0, 10);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.width = (int) (getResources().getDisplayMetrics().widthPixels * 0.82);
        row.addView(bubble, lp);
        chatContainer.addView(row);
        chatScroll.post(() -> chatScroll.fullScroll(View.FOCUS_DOWN));
    }

    private void botReply(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        if (text.length() > 250) { analyse(text); return; }
        if (lower.contains("puriyala") || lower.contains("explain") || lower.contains("enna") || lower.contains("what is")) {
            if (!lastMaterial.isEmpty()) {
                String topic = lower.replace("puriyala", "").replace("explain", "")
                        .replace("enna", "").replace("what is", "").trim();
                StringBuilder found = new StringBuilder();
                for (String sentence : splitSentences(lastMaterial)) {
                    if (!topic.isEmpty() && sentence.toLowerCase(Locale.ROOT).contains(topic)) {
                        found.append("• ").append(sentence.trim()).append("\n");
                        if (found.length() > 600) break;
                    }
                }
                if (found.length() > 0) {
                    addBubble("Simple-ah solren 👇\n" + found + "\nInnum puriyalana, andha word mattum anupunga.", false);
                    return;
                }
            }
            addBubble("Andha topic notes-la irundha, material upload panni apram andha word-a kelunga, simple-ah explain pandren 😊", false);
            return;
        }
        if (lower.contains("hi") || lower.contains("hello") || lower.contains("hey")) {
            String name = prefs.getString("name", "");
            addBubble("Hi " + name + "! 👋 Notes upload pannunga, illa edhachu kelunga.", false);
        } else if (lower.contains("exam") || lower.contains("question")) {
            addBubble("Exam questions predict panna, unga material upload pannunga. Summary + keywords + Q&A tharen 📚", false);
        } else if (lower.contains("thank")) {
            addBubble("Welcome! All the best for your exam 💪", false);
        } else {
            addBubble("Puriyudhu 😊 Idha pathi detail-ah notes irundha upload pannunga, summary + exam Q&A ready pandren. Illa oru specific topic explain panna 'explain <topic>' nu kelunga.", false);
        }
    }

    private void pickFile() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES,
                new String[]{"application/pdf", "text/plain", "image/*"});
        startActivityForResult(intent, PICK_FILE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != PICK_FILE || resultCode != RESULT_OK || data == null) return;
        Uri uri = data.getData();
        if (uri == null) return;
        String type = getContentResolver().getType(uri);
        addBubble("Reading your material... ⏳", false);
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                if (type != null && type.startsWith("image/")) {
                    ocrImage(uri);
                } else if (type != null && type.contains("pdf")) {
                    String text = readPdf(uri);
                    runOnUiThread(() -> analyse(text));
                } else {
                    String text = readText(uri);
                    runOnUiThread(() -> analyse(text));
                }
            } catch (Exception e) {
                runOnUiThread(() -> addBubble("Could not read that file: " + e.getMessage(), false));
            }
        });
    }

    private String readText(Uri uri) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (InputStream in = getContentResolver().openInputStream(uri);
             BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) sb.append(line).append('\n');
        }
        return sb.toString();
    }

    private String readPdf(Uri uri) throws Exception {
        try (InputStream in = getContentResolver().openInputStream(uri);
             PDDocument doc = PDDocument.load(in)) {
            return new PDFTextStripper().getText(doc);
        }
    }

    private void ocrImage(Uri uri) throws Exception {
        Bitmap bitmap;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            bitmap = BitmapFactory.decodeStream(in);
        }
        if (bitmap == null) throw new Exception("Could not open image");
        InputImage image = InputImage.fromBitmap(bitmap, 0);
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                .process(image)
                .addOnSuccessListener(result -> {
                    String text = result.getText();
                    if (text.trim().isEmpty()) {
                        addBubble("No text found in that image. Try a clearer photo of your notes.", false);
                    } else {
                        analyse(text);
                    }
                })
                .addOnFailureListener(e ->
                        addBubble("OCR failed: " + e.getMessage(), false));
    }

    // ---------- Study engine (on-device) ----------

    private void analyse(String raw) {
        lastMaterial = raw;
        String text = raw == null ? "" : raw.trim();
        if (text.length() < 80) {
            Toast.makeText(this, "Please add more material first", Toast.LENGTH_LONG).show();
            return;
        }
        List<String> sentences = splitSentences(text);
        Map<String, Integer> freq = wordFreq(text);
        List<String> keywords = topKeywords(freq, 12);
        List<String> summary = summarise(sentences, freq);
        List<String[]> qa = predictQuestions(sentences, keywords);

        StringBuilder out = new StringBuilder();
        out.append("📌 SIMPLE SUMMARY\n\n");
        for (String s : summary) out.append("• ").append(s).append("\n\n");
        out.append("🔑 IMPORTANT KEYWORDS\n\n");
        out.append(String.join("  •  ", keywords)).append("\n\n");
        out.append("🎓 PREDICTED EXAM QUESTIONS\n\n");
        int i = 1;
        for (String[] pair : qa) {
            out.append("Q").append(i++).append(". ").append(pair[0]).append("\n");
            out.append("Ans: ").append(pair[1]).append("\n\n");
        }
        addBubble(out.toString(), false);
    }

    private List<String> splitSentences(String text) {
        List<String> list = new ArrayList<>();
        for (String s : text.replaceAll("\\s+", " ").split("(?<=[.!?])\\s+")) {
            String t = s.trim();
            if (t.length() >= 30 && t.length() <= 400) list.add(t);
        }
        if (list.isEmpty()) list.add(text.substring(0, Math.min(400, text.length())));
        return list;
    }

    private Map<String, Integer> wordFreq(String text) {
        Map<String, Integer> freq = new HashMap<>();
        for (String w : text.toLowerCase().replaceAll("[^a-z0-9 ]", " ").split("\\s+")) {
            if (w.length() >= 4 && !STOP.contains(w)) freq.merge(w, 1, Integer::sum);
        }
        return freq;
    }

    private List<String> topKeywords(Map<String, Integer> freq, int n) {
        List<Map.Entry<String, Integer>> entries = new ArrayList<>(freq.entrySet());
        entries.sort((a, b) -> b.getValue() - a.getValue());
        List<String> keys = new ArrayList<>();
        for (Map.Entry<String, Integer> e : entries) {
            if (keys.size() >= n) break;
            keys.add(e.getKey());
        }
        return keys;
    }

    private List<String> summarise(List<String> sentences, Map<String, Integer> freq) {
        List<String> ranked = new ArrayList<>(sentences);
        ranked.sort(Comparator.comparingInt((String s) -> score(s, freq)).reversed());
        int take = Math.min(6, ranked.size());
        List<String> picked = new ArrayList<>(ranked.subList(0, take));
        picked.sort(Comparator.comparingInt(sentences::indexOf));
        return picked;
    }

    private int score(String sentence, Map<String, Integer> freq) {
        int score = 0;
        for (String w : sentence.toLowerCase().replaceAll("[^a-z0-9 ]", " ").split("\\s+")) {
            score += freq.getOrDefault(w, 0);
        }
        String lower = sentence.toLowerCase();
        if (lower.contains(" is ") || lower.contains(" are ") || lower.contains("defined")
                || lower.contains("important") || lower.contains("because")) score += 10;
        return score;
    }

    private List<String[]> predictQuestions(List<String> sentences, List<String> keywords) {
        List<String[]> qa = new ArrayList<>();
        Set<String> used = new HashSet<>();
        for (String s : sentences) {
            if (qa.size() >= 8) break;
            String lower = s.toLowerCase();
            int isIdx = lower.indexOf(" is ");
            if (isIdx > 3 && isIdx < 60) {
                String subject = s.substring(0, isIdx).trim();
                if (subject.split("\\s+").length <= 6 && used.add(subject.toLowerCase())) {
                    qa.add(new String[]{"What is " + subject + "?", s});
                }
            } else if (lower.contains("because") || lower.contains("therefore") || lower.contains("advantage")) {
                if (used.add(s.substring(0, Math.min(30, s.length())))) {
                    qa.add(new String[]{"Explain the following with reasons: \"" + shorten(s) + "\"", s});
                }
            }
        }
        for (String key : keywords) {
            if (qa.size() >= 8) break;
            for (String s : sentences) {
                if (s.toLowerCase().contains(key) && used.add("k:" + key)) {
                    qa.add(new String[]{"Write short notes on \"" + key + "\".", s});
                    break;
                }
            }
        }
        if (qa.isEmpty() && !sentences.isEmpty()) {
            qa.add(new String[]{"Summarise the main idea of this material.", sentences.get(0)});
        }
        return qa;
    }

    private String shorten(String s) {
        return s.length() <= 80 ? s : s.substring(0, 80) + "...";
    }
}
