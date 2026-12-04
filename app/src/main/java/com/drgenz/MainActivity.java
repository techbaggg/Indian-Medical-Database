package com.drgenz;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * Indian Medical Database & Indian Medicine Prices.
 * Direct launch with no login required.
 * Displays offline Indian medicines, compositions, uses, side-effects, and medicine prices.
 */
public class MainActivity extends Activity {
    int teal, navy;
    LinearLayout root, body; TextView title;
    static final int REQ_GOOGLE_SPEECH = 9301;
    int screenKind = 0;            // 0 main screen, 1 sub-screen
    Object backCb;                 // back callback (Android 13+), registered only on sub-screens

    static final String CONTACT_NAME = "Jagdish Krishanlal Arora";
    static final String CONTACT_MOBILE_SHOWN = "091-8446411131";
    static final String CONTACT_MOBILE_DIAL = "+918446411131";
    static final String CONTACT_EMAIL = "atlantisjagdish@gmail.com";
    static final String CONTACT_WEBSITE = "https://amazon.com/author/jagdisharora";
    static final String CONTACT_WEBSITE_INFO = "https://drgenz.info";

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        try {
            teal = getColor(R.color.teal); navy = getColor(R.color.navy);
            askWarmTts();
            showHome();
            AppUpdateHelper.checkForAppUpdate(this, null);
        } catch (Throwable t) {
            android.util.Log.e("DrGenZ", "Error in onCreate", t);
            showHome();
        }
    }

    Button btnUpdateApp;

    @Override protected void onResume() {
        super.onResume();
        AppUpdateHelper.onResume(this);
        if (btnUpdateApp != null && screenKind == 0) {
            AppUpdateHelper.checkAvailabilityForBanner(this, launchUpdate -> {
                if (btnUpdateApp != null) {
                    btnUpdateApp.setVisibility(View.VISIBLE);
                    btnUpdateApp.setOnClickListener(v -> launchUpdate.run());
                }
            });
        }
    }

    // ---------------- Main Screen ----------------
    void showHome() {
        askStopAudio();
        shell("Indian Medical Database"); setKind(0);

        // Header Branding with Logo
        LinearLayout brandBox = new LinearLayout(this);
        brandBox.setOrientation(LinearLayout.VERTICAL);
        brandBox.setGravity(Gravity.CENTER_HORIZONTAL);
        brandBox.setPadding(0, dp(4), 0, dp(8));

        ImageView logoView = new ImageView(this);
        logoView.setImageResource(R.drawable.drjk_logo);
        int logoSize = dp(72);
        LinearLayout.LayoutParams logoLp = new LinearLayout.LayoutParams(logoSize, logoSize);
        logoLp.gravity = Gravity.CENTER_HORIZONTAL;
        logoView.setLayoutParams(logoLp);
        brandBox.addView(logoView);

        TextView headerTitle = tv("Indian Medical Database", 22);
        headerTitle.setTypeface(null, 1);
        headerTitle.setGravity(Gravity.CENTER);
        headerTitle.setTextColor(teal);
        brandBox.addView(headerTitle);

        TextView subTitle = tv("Inbuilt Indian Medicines Reference & Prices", 14);
        subTitle.setGravity(Gravity.CENTER);
        subTitle.setTextColor(getColor(R.color.muted));
        brandBox.addView(subTitle);

        TextView verBadge = tv("Version " + BuildConfig.VERSION_NAME + " (Build " + BuildConfig.VERSION_CODE + ")", 12);
        verBadge.setTypeface(null, 1);
        verBadge.setGravity(Gravity.CENTER);
        verBadge.setTextColor(navy);
        verBadge.setPadding(0, dp(2), 0, dp(4));
        brandBox.addView(verBadge);

        body.addView(brandBox);

        // Quick Horizontal Search Bar above all buttons
        body.addView(mainSearchBar());

        // Smart Update Available button (hidden until a newer version is detected)
        btnUpdateApp = styledBtn("Update Available — Tap to Upgrade", 0xFFD97706);
        btnUpdateApp.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_system_update, 0, 0, 0);
        btnUpdateApp.setCompoundDrawablePadding(dp(8));
        btnUpdateApp.setVisibility(View.GONE);
        LinearLayout.LayoutParams ulp = new LinearLayout.LayoutParams(-1, -2);
        ulp.setMargins(0, 0, 0, dp(10));
        btnUpdateApp.setLayoutParams(ulp);
        body.addView(btnUpdateApp);

        // Two Primary Navigation Tiles: Indian Medical Database & Indian Medicine Prices
        LinearLayout row1 = new LinearLayout(this); row1.setOrientation(LinearLayout.HORIZONTAL); row1.setWeightSum(2f); row1.setBaselineAligned(false);
        row1.addView(menuTile("🇮🇳", "Indian Medical Database", 0xFF00796B, 0xFFFFFFFF, v -> indianDatabaseSearch()), new LinearLayout.LayoutParams(0, -1, 1f));
        row1.addView(menuTile("💰", "Indian Medicine Prices", 0xFF2E7D32, 0xFFFFFFFF, v -> pricesScreen()), new LinearLayout.LayoutParams(0, -1, 1f));
        LinearLayout.LayoutParams lpRow1 = new LinearLayout.LayoutParams(-1, -2);
        lpRow1.setMargins(0, 0, 0, dp(10));
        body.addView(row1, lpRow1);

        // Help & About + Health & Safety Tips Tiles (2-column row)
        LinearLayout row2 = new LinearLayout(this); row2.setOrientation(LinearLayout.HORIZONTAL); row2.setWeightSum(2f); row2.setBaselineAligned(false);
        row2.addView(menuTile("ℹ️", "Help & About", 0xFF00838F, 0xFFFFFFFF, v -> helpAndAboutScreen()), new LinearLayout.LayoutParams(0, -1, 1f));
        row2.addView(menuTile("🛡️", "Health & Safety Tips", 0xFF9A3412, 0xFFFFFFFF, v -> safetyGuideScreen()), new LinearLayout.LayoutParams(0, -1, 1f));
        LinearLayout.LayoutParams lpRow2 = new LinearLayout.LayoutParams(-1, -2);
        lpRow2.setMargins(0, 0, 0, dp(10));
        body.addView(row2, lpRow2);

        // Instruction Video + Check Contradictions Tiles (2-column row)
        LinearLayout row3 = new LinearLayout(this); row3.setOrientation(LinearLayout.HORIZONTAL); row3.setWeightSum(2f); row3.setBaselineAligned(false);
        row3.addView(menuTile("🎬", "Instruction Video", 0xFF1E3A8A, 0xFFFFFFFF, v -> instructionVideoScreen()), new LinearLayout.LayoutParams(0, -1, 1f));
        row3.addView(menuTile("⚖️", "Check Contradictions", 0xFF7C2D12, 0xFFFFFFFF, v -> openContradictionsDialog("")), new LinearLayout.LayoutParams(0, -1, 1f));
        LinearLayout.LayoutParams lpRow3 = new LinearLayout.LayoutParams(-1, -2);
        lpRow3.setMargins(0, 0, 0, dp(10));
        body.addView(row3, lpRow3);

        // Search By Capabilities
        body.addView(section("Search Features"));
        body.addView(tv("• Illness or health condition\n"
                + "• Medicine or brand name\n"
                + "• Chemical composition & active salt ingredients\n"
                + "• Manufacturer, packaging & price in ₹\n"
                + "• Dosage forms (tablets, syrups, capsules, injections)\n"
                + "• Spoken or typed queries with Voice Assistant", 14));

        // Inbuilt Data Note
        body.addView(section("Offline Clinical Database"));
        body.addView(tv("All medicine details and price records are pre-compiled and built into the application. No internet connection is needed for database lookups (internet is only required if using Google Voice Recognition).", 13));

        // Disclaimer
        body.addView(section("Important Medical Disclaimer"));
        body.addView(tv("For reference and educational purposes only. Not actual medical advice, diagnosis, or treatment. Always consult a qualified physician or registered medical practitioner before administering any medicine.", 13));

        // Full Developer & Contact Details on Main Screen
        body.addView(section("Share & Feedback"));
        LinearLayout shareRow = new LinearLayout(this);
        shareRow.setOrientation(LinearLayout.HORIZONTAL);
        shareRow.setWeightSum(2f);
        Button homeShareBtn = styledBtn("📤 Share App", 0xFF00796B);
        homeShareBtn.setOnClickListener(v -> shareApp());
        Button homeRateBtn = styledBtn("⭐ Rate Your App", 0xFFD97706);
        homeRateBtn.setOnClickListener(v -> openPlayStoreRating());
        LinearLayout.LayoutParams srLp1 = new LinearLayout.LayoutParams(0, -2, 1f); srLp1.setMarginEnd(dp(6));
        LinearLayout.LayoutParams srLp2 = new LinearLayout.LayoutParams(0, -2, 1f); srLp2.setMarginStart(dp(6));
        shareRow.addView(homeShareBtn, srLp1);
        shareRow.addView(homeRateBtn, srLp2);
        LinearLayout.LayoutParams srWrap = new LinearLayout.LayoutParams(-1, -2);
        srWrap.setMargins(0, dp(4), 0, dp(10));
        body.addView(shareRow, srWrap);

        body.addView(section("Developer & Contact Information"));
        body.addView(mainContactBox());
    }

    View mainContactBox() {
        LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_HORIZONTAL); c.setPadding(0, dp(8), 0, dp(12));

        TextView dev = tv("Built by: " + CONTACT_NAME, 15);
        dev.setTypeface(null, 1);
        dev.setGravity(Gravity.CENTER);
        c.addView(dev);

        c.addView(linkLine("Mobile: " + CONTACT_MOBILE_SHOWN, new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + CONTACT_MOBILE_DIAL))));
        c.addView(linkLine("Email: " + CONTACT_EMAIL, new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + CONTACT_EMAIL))
                .putExtra(Intent.EXTRA_SUBJECT, "Indian Medical Database Inquiry")));
        c.addView(linkLine("Website: DrGenz.info", new Intent(Intent.ACTION_VIEW, Uri.parse(CONTACT_WEBSITE_INFO))));
        c.addView(linkLine("Author: " + CONTACT_WEBSITE, new Intent(Intent.ACTION_VIEW, Uri.parse(CONTACT_WEBSITE))));

        TextView ver = tv("Version " + BuildConfig.VERSION_NAME + " (Build " + BuildConfig.VERSION_CODE + ")", 12);
        ver.setGravity(Gravity.CENTER);
        ver.setTextColor(getColor(R.color.muted));
        ver.setPadding(0, 0, 0, dp(4));
        c.addView(ver);

        TextView copy = tv("© 2026 " + CONTACT_NAME + ". All rights reserved.", 13);
        copy.setGravity(Gravity.CENTER);
        copy.setPadding(0, dp(4), 0, dp(2));
        c.addView(copy);
        return c;
    }

    // A tappable line (opens dialer / email / browser)
    TextView linkLine(String text, final Intent intent) {
        TextView t = tv(text, 14); t.setGravity(Gravity.CENTER); t.setTextColor(0xFF00695C);
        t.setPaintFlags(t.getPaintFlags() | android.graphics.Paint.UNDERLINE_TEXT_FLAG);
        t.setMinHeight(dp(isTvDevice() ? 60 : 48)); t.setFocusable(true);
        t.setOnClickListener(v -> { try { startActivity(intent); } catch (ActivityNotFoundException ex) { toast("No app found to open link"); } });
        return t;
    }

    // ---------------- Help & About Combined Screen ----------------
    void helpAndAboutScreen() {
        shell("Help & About");
        body.addView(section("About Indian Medical Database"));
        body.addView(tv("Version " + BuildConfig.VERSION_NAME + " (Build " + BuildConfig.VERSION_CODE + ")", 13));
        Button checkUpdateBtn = styledBtn("Check for Updates (Google Play)", 0xFFD97706);
        checkUpdateBtn.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_system_update, 0, 0, 0);
        checkUpdateBtn.setCompoundDrawablePadding(dp(8));
        checkUpdateBtn.setOnClickListener(v -> AppUpdateHelper.openPlayStoreListing(this));
        body.addView(checkUpdateBtn);

        LinearLayout haShareRow = new LinearLayout(this);
        haShareRow.setOrientation(LinearLayout.HORIZONTAL);
        haShareRow.setWeightSum(2f);
        Button haShareBtn = styledBtn("📤 Share App", 0xFF00796B);
        haShareBtn.setOnClickListener(v -> shareApp());
        Button haRateBtn = styledBtn("⭐ Rate Your App", 0xFF1E3A8A);
        haRateBtn.setOnClickListener(v -> openPlayStoreRating());
        LinearLayout.LayoutParams haLp1 = new LinearLayout.LayoutParams(0, -2, 1f); haLp1.setMarginEnd(dp(6));
        LinearLayout.LayoutParams haLp2 = new LinearLayout.LayoutParams(0, -2, 1f); haLp2.setMarginStart(dp(6));
        haShareRow.addView(haShareBtn, haLp1);
        haShareRow.addView(haRateBtn, haLp2);
        LinearLayout.LayoutParams haWrap = new LinearLayout.LayoutParams(-1, -2);
        haWrap.setMargins(0, dp(8), 0, dp(8));
        body.addView(haShareRow, haWrap);
        body.addView(tv("Indian Medical Database is an offline medical reference and educational tool providing comprehensive details on Indian medicines, chemical compositions, therapeutic classes, therapeutic indications, side-effects, and retail prices in Indian Rupees (₹).", 14));

        body.addView(section("How to Search"));
        body.addView(tv("• Tap 'Indian Medical Database' to browse medicines by illness, brand name, or active ingredients.\n"
                + "• Tap 'Indian Medicine Prices' to search, compare prices, find cheaper substitutes, or sort by cost.\n"
                + "• Type at least 3 letters into the search box and tap 'Type and Ask', or tap the microphone button to ask by voice.", 14));

        body.addView(section("Voice Assistant"));
        body.addView(tv("• Tap the 🎙 button and speak your query.\n"
                + "• Examples: \"Tell me about paracetamol\", \"Side effects of metformin\", \"Medicines for fever\", \"Price of Dolo 650\", \"Cheapest azithromycin tablets\".\n"
                + "• The answer will be displayed on screen and read aloud naturally.", 14));

        body.addView(section("Important Disclaimer"));
        body.addView(tv("All information is provided for reference and educational use only. It is not a substitute for professional clinical judgment or medical diagnosis. Always consult a qualified medical doctor or pharmacist.", 14));

        body.addView(section("Developer & Contact Information"));
        body.addView(mainContactBox());

        Button back = secondaryBtn("Back to Main Screen"); body.addView(back); back.setOnClickListener(v -> showHome());
    }

    // ---------------- Main Screen Search Bar & Instruction Video ----------------
    View mainSearchBar() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(14), dp(8), dp(8), dp(8));
        card.setMinimumHeight(dp(isTvDevice() ? 60 : 52));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.WHITE);
        bg.setCornerRadius(dp(14));
        bg.setStroke(dp(1), 0xFFCBD5E1);
        android.graphics.drawable.RippleDrawable rp = new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x18087F8C), bg, null);
        card.setBackground(rp);
        card.setElevation(dp(5));
        card.setClickable(true);
        card.setFocusable(true);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
        clp.setMargins(dp(4), dp(6), dp(4), dp(14));
        card.setLayoutParams(clp);

        ImageView searchIcon = new ImageView(this);
        searchIcon.setImageResource(R.drawable.ic_search);
        searchIcon.setContentDescription("Search");
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(dp(22), dp(22));
        ilp.setMarginEnd(dp(10));
        card.addView(searchIcon, ilp);

        TextView hint = tv("Search medicine, brand, or illness...", 14);
        hint.setTextColor(0xFF64748B);
        hint.setSingleLine(true);
        hint.setEllipsize(android.text.TextUtils.TruncateAt.END);
        hint.setPadding(0, 0, dp(8), 0);
        card.addView(hint, new LinearLayout.LayoutParams(0, -2, 1f));

        ImageButton micBtn = new ImageButton(this);
        micBtn.setImageResource(R.drawable.ic_mic);
        micBtn.setColorFilter(teal);
        micBtn.setContentDescription("Voice search");
        android.util.TypedValue tvAttr = new android.util.TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless, tvAttr, true);
        micBtn.setBackgroundResource(tvAttr.resourceId);
        micBtn.setPadding(dp(8), dp(8), dp(8), dp(8));
        micBtn.setOnClickListener(v -> indianDatabaseSearch(false, true));
        card.addView(micBtn, new LinearLayout.LayoutParams(dp(40), dp(40)));

        card.setOnClickListener(v -> indianDatabaseSearch(true, false));
        return card;
    }

    final class GuideVoiceBridge {
        @android.webkit.JavascriptInterface
        public void speak(final String text) {
            postUi(() -> askSay(text));
        }
        @android.webkit.JavascriptInterface
        public void stop() {
            postUi(MainActivity.this::askStopAudio);
        }
    }

    android.webkit.WebView activeGuideWebView;
    EditText pendingVoiceTargetBox;

    void openContradictionsDialog(String prefillMedA) {
        askWarmTts();
        ScrollView sv = new ScrollView(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(12), dp(16), dp(12));
        sv.addView(box);

        box.addView(tv("Compare two brands or generic salts for CDSCO-banned FDCs, duplicate active ingredients, and major drug interactions.", 13));

        LinearLayout rowA = new LinearLayout(this); rowA.setOrientation(LinearLayout.HORIZONTAL); rowA.setGravity(Gravity.CENTER_VERTICAL);
        final EditText etA = input("Medicine A (Brand or Generic)");
        if (prefillMedA != null && !prefillMedA.trim().isEmpty()) etA.setText(prefillMedA.trim());
        ImageButton micA = new ImageButton(this);
        micA.setImageResource(R.drawable.ic_mic); micA.setColorFilter(teal);
        micA.setContentDescription("Speak Medicine A");
        micA.setOnClickListener(v -> { pendingVoiceTargetBox = etA; startVoiceInput("Speak Medicine A"); });
        rowA.addView(etA, new LinearLayout.LayoutParams(0, -2, 1f));
        rowA.addView(micA, new LinearLayout.LayoutParams(dp(44), dp(44)));
        box.addView(rowA);

        LinearLayout rowB = new LinearLayout(this); rowB.setOrientation(LinearLayout.HORIZONTAL); rowB.setGravity(Gravity.CENTER_VERTICAL);
        final EditText etB = input("Medicine B (Brand or Generic)");
        ImageButton micB = new ImageButton(this);
        micB.setImageResource(R.drawable.ic_mic); micB.setColorFilter(teal);
        micB.setContentDescription("Speak Medicine B");
        micB.setOnClickListener(v -> { pendingVoiceTargetBox = etB; startVoiceInput("Speak Medicine B"); });
        rowB.addView(etB, new LinearLayout.LayoutParams(0, -2, 1f));
        rowB.addView(micB, new LinearLayout.LayoutParams(dp(44), dp(44)));
        LinearLayout.LayoutParams rowBLp = new LinearLayout.LayoutParams(-1, -2); rowBLp.setMargins(0, dp(8), 0, dp(8));
        box.addView(rowB, rowBLp);

        final Button checkBtn = styledBtn("Compare Medicine A & B", 0xFF9A3412);
        box.addView(checkBtn);

        final TextView tvResult = tv("", 13);
        tvResult.setTypeface(null, 1);
        tvResult.setPadding(dp(12), dp(12), dp(12), dp(12));
        tvResult.setVisibility(View.GONE);
        LinearLayout.LayoutParams resLp = new LinearLayout.LayoutParams(-1, -2);
        resLp.setMargins(0, dp(12), 0, dp(4));
        box.addView(tvResult, resLp);

        checkBtn.setOnClickListener(v -> {
            final String rawA = VoiceHelper.normalizeSearchQuery(etA.getText().toString());
            final String rawB = VoiceHelper.normalizeSearchQuery(etB.getText().toString());
            if (rawA.length() < 3 || rawB.length() < 3) {
                toast("Enter at least 3 letters for both Medicine A and Medicine B.");
                return;
            }
            tvResult.setVisibility(View.VISIBLE);
            tvResult.setTextColor(0xFF1E293B);
            GradientDrawable waitBg = new GradientDrawable();
            waitBg.setColor(0xFFF1F5F9); waitBg.setCornerRadius(dp(10));
            tvResult.setBackground(waitBg);
            tvResult.setText("Checking active ingredients and banned combinations…");

            priceExec.execute(() -> {
                final String compA = resolveCompositionForChecker(rawA);
                final String compB = resolveCompositionForChecker(rawB);
                final BannedCombinations.PairResult res = BannedCombinations.checkPairContradiction(this, compA, compB);
                final String header = "Medicine A: " + rawA + " (" + compA + ")\nMedicine B: " + rawB + " (" + compB + ")\n\n";
                postUi(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    GradientDrawable rBg = new GradientDrawable();
                    rBg.setCornerRadius(dp(10));
                    if (res.hasConflict) {
                        rBg.setColor(0xFFFFF3CD);
                        rBg.setStroke(dp(1), 0xFFD97706);
                        tvResult.setTextColor(0xFF850000);
                    } else {
                        rBg.setColor(0xFFECFDF5);
                        rBg.setStroke(dp(1), 0xFF047857);
                        tvResult.setTextColor(0xFF065F46);
                    }
                    tvResult.setBackground(rBg);
                    tvResult.setText(header + res.text);
                    askSay(res.hasConflict ? "Contradiction or banned combination detected. " + res.text.replace("*", "") : "No banned combination found in local database.");
                });
            });
        });

        showDlg(new AlertDialog.Builder(this).setTitle("Check Contradictions").setView(sv).setPositiveButton("Close", null), false);
    }

    String resolveCompositionForChecker(String query) {
        List<PriceItem> exact = PriceCatalog.search(this, query, "", 0, 50);
        if (exact != null && !exact.isEmpty()) {
            BrandTierRanker.sort(exact, query);
            for (PriceItem it : exact) {
                if (!nz(it.comp).isEmpty()) return it.comp;
            }
        }
        List<PriceItem> smart = PriceCatalog.searchAllSmart(this, query, "", 0, 100, null);
        if (smart != null && !smart.isEmpty()) {
            for (PriceItem it : smart) {
                if (it.key.contains(query) && !nz(it.comp).isEmpty()) return it.comp;
            }
        }
        return query;
    }

    void instructionVideoScreen() {
        shell("Instruction Video");
        askWarmTts();
        body.addView(tv("3.5-minute guided walkthrough with voice narration covering search, illness queries, 3-tab cards, and price comparisons.", 14));
        final android.webkit.WebView wv = new android.webkit.WebView(this);
        activeGuideWebView = wv;
        android.webkit.WebSettings ws = wv.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setAllowFileAccess(true);
        wv.setBackgroundColor(Color.TRANSPARENT);
        wv.addJavascriptInterface(new GuideVoiceBridge(), "AndroidGuide");
        wv.loadUrl("file:///android_asset/app_guide.html");
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(-1, dp(isPhone() ? 470 : 540));
        wlp.setMargins(0, dp(8), 0, dp(10));
        body.addView(wv, wlp);

        Button back = secondaryBtn("Back to Main Screen");
        back.setOnClickListener(v -> {
            askStopAudio();
            activeGuideWebView = null;
            try { wv.loadUrl("about:blank"); wv.destroy(); } catch (Throwable ignored) { }
            showHome();
        });
        body.addView(back);
    }

    void safetyGuideScreen() {
        shell("Health & Safety Tips");
        askWarmTts();

        // Prominent Google Play-compliant Medical Disclaimer at the top
        body.addView(medDisclaimerView());
        body.addView(tv("Educational Reference Only: Diet, nutrition, lifestyle, and medicine information does not diagnose, cure, or replace a registered physician's advice.", 13));

        final android.webkit.WebView wv = new android.webkit.WebView(this);
        activeGuideWebView = wv;
        android.webkit.WebSettings ws = wv.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setAllowFileAccess(true);
        wv.setBackgroundColor(Color.TRANSPARENT);
        wv.addJavascriptInterface(new GuideVoiceBridge(), "AndroidGuide");
        wv.loadUrl("file:///android_asset/safety_guide.html");
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(-1, dp(isPhone() ? 470 : 520));
        wlp.setMargins(0, dp(6), 0, dp(8));

        final Button toggleVideoBtn = styledBtn("🎬 Hide 5-Min Video Guide", 0xFF7C2D12);
        toggleVideoBtn.setOnClickListener(v -> {
            if (wv.getVisibility() == View.VISIBLE) {
                try { wv.evaluateJavascript("if(window.pauseGuide)pauseGuide();", null); } catch (Throwable ignored) { }
                askStopAudio();
                wv.setVisibility(View.GONE);
                toggleVideoBtn.setText("🎬 Show 5-Min Video Guide");
            } else {
                wv.setVisibility(View.VISIBLE);
                toggleVideoBtn.setText("🎬 Hide 5-Min Video Guide");
            }
        });
        body.addView(toggleVideoBtn);
        body.addView(wv, wlp);

        // 4 Clean Filter Tabs (2x2 Grid so labels stay readable on all phones)
        final Button tabSafety = styledBtn("🛡️ Medication Safety", 0xFF9A3412);
        final Button tabNutrition = styledBtn("🥗 Nutrition & Diet", 0xFF64748B);
        final Button tabLifestyle = styledBtn("🌿 Lifestyle & Checkups", 0xFF64748B);
        final Button tabTools = styledBtn("🧮 Offline Tools", 0xFF64748B);
        for (Button b : new Button[]{tabSafety, tabNutrition, tabLifestyle, tabTools}) {
            b.setTextSize(13);
            b.setMinHeight(dp(44));
        }

        LinearLayout tabRow1 = new LinearLayout(this); tabRow1.setOrientation(LinearLayout.HORIZONTAL); tabRow1.setWeightSum(2f);
        LinearLayout.LayoutParams trLp1 = new LinearLayout.LayoutParams(0, -2, 1f); trLp1.setMarginEnd(dp(4));
        LinearLayout.LayoutParams trLp2 = new LinearLayout.LayoutParams(0, -2, 1f); trLp2.setMarginStart(dp(4));
        tabRow1.addView(tabSafety, trLp1);
        tabRow1.addView(tabNutrition, trLp2);
        LinearLayout.LayoutParams rowWrap1 = new LinearLayout.LayoutParams(-1, -2); rowWrap1.setMargins(0, dp(4), 0, dp(6));
        body.addView(tabRow1, rowWrap1);

        LinearLayout tabRow2 = new LinearLayout(this); tabRow2.setOrientation(LinearLayout.HORIZONTAL); tabRow2.setWeightSum(2f);
        LinearLayout.LayoutParams trLp3 = new LinearLayout.LayoutParams(0, -2, 1f); trLp3.setMarginEnd(dp(4));
        LinearLayout.LayoutParams trLp4 = new LinearLayout.LayoutParams(0, -2, 1f); trLp4.setMarginStart(dp(4));
        tabRow2.addView(tabLifestyle, trLp3);
        tabRow2.addView(tabTools, trLp4);
        LinearLayout.LayoutParams rowWrap2 = new LinearLayout.LayoutParams(-1, -2); rowWrap2.setMargins(0, 0, 0, dp(10));
        body.addView(tabRow2, rowWrap2);

        final LinearLayout tabContent = new LinearLayout(this);
        tabContent.setOrientation(LinearLayout.VERTICAL);
        body.addView(tabContent);

        final String[][] medSafetyCards = new String[][]{
            {"1. Empty Stomach vs. After Food Timing",
             "Take acidity medicines (Pantoprazole, Rabeprazole, Omeprazole) and thyroid tablets (Levothyroxine / Thyronorm) on an empty stomach 30–45 minutes before breakfast so they absorb properly, while painkillers (Ibuprofen, Diclofenac, Aceclofenac) and antibiotics (Augmentin, Azithromycin) should be taken after food to prevent gastritis."},
            {"2. Avoid Accidental Double-Dosing & Hidden Duplicate Salts",
             "Never double your next dose if you forget a pill, and always check active ingredients before combining brands—for example, taking Dolo 650 alongside Combiflam or Sinarest stacks multiple doses of Paracetamol, risking liver overload."},
            {"3. Stop Immediately on Severe Adverse Reactions",
             "Discontinue a medicine right away and seek urgent medical care if you develop skin rashes, itching, swelling of the lips or face, wheezing, severe dizziness, or unusual bleeding—even if the medicine was prescribed by a doctor."},
            {"4. Never Stop Chronic Medications Abruptly",
             "Blood pressure, diabetes, thyroid, cardiac, and anti-seizure medicines control conditions rather than curing them; stopping them suddenly without a doctor's supervision can cause dangerous rebound spikes in BP, blood sugar, or seizures."},
            {"5. Swallow Extended-Release & Enteric-Coated Tablets Whole",
             "Do not crush, split, or chew tablets labeled SR, XR, ER, CR, or EC (such as Metolar XR or Ecosprin), as breaking the coating releases the entire dose at once or irritates the stomach lining."},
            {"6. Verify Expiry Dates, Storage & Child Safety",
             "Store medicines in a cool, dry place away from kitchen heat and bathroom humidity, mark the opening date on eye drops and liquid syrups (most expire 28 days after opening), and keep all medicines locked out of children's reach."},
            {"7. Consult a Registered Physician & Seek a Second Opinion",
             "Treat this app strictly as an educational reference—always consult a qualified doctor before starting, changing, or stopping any medicine, carry your complete list of current tablets and lab reports to every appointment, and seek a second opinion when a diagnosis or surgery recommendation feels unclear."}
        };

        final String[][] nutritionCards = new String[][]{
            {"1. Diabetes & Blood Sugar Meal Swaps (With Metformin / Glimepiride)",
             "Prefer high-fiber Indian whole grains (jowar, bajra, ragi, whole wheat rotis, hand-pounded/brown rice, methi, and sprouted pulses) over polished white rice, maida, fruit juices, and jaggery/sugar. Eat meals on time—especially if taking Glimepiride or insulin—to avoid sudden low blood sugar (hypoglycemia)."},
            {"2. Hidden Sodium & Potassium for High BP (With Telmisartan / Amlodipine)",
             "High BP management requires cutting more than table salt—limit high-sodium Indian staples like pickles (achaar), papads, salted namkeen, packaged chutneys, and baking soda (meetha soda). Add potassium-rich foods (coconut water, banana, spinach, dal) unless restricted by kidney disease."},
            {"3. Thyroid & Anemia Spacing (With Levothyroxine / Iron / Calcium)",
             "Keep at least a 4-hour gap between morning thyroid tablets (Thyronorm / Levothyroxine) and calcium, iron supplements, antacids, or chai/coffee. Pair plant-based iron (spinach, moringa, rajma, kala chana, dates) with Vitamin C (amla, lemon juice) to triple absorption, and avoid tea/coffee within 1 hour of meals."},
            {"4. Acidity, Gas & GERD Meal Habits (With Pantoprazole / Rabeprazole)",
             "Eat smaller, timely meals, avoid lying flat for at least 2 hours after dinner, and reduce late-evening chai/coffee, deep-fried snacks, and excess red chili; soothe mild acidity with plain buttermilk (chaas) or jeera water."},
            {"5. Heart-Healthy Cooking Oils & Food-Medicine Interactions",
             "Avoid repeatedly reheated oils and trans-fat-heavy vanaspati; use cold-pressed groundnut, mustard, sesame, or rice bran oil in moderation (3–4 teaspoons per person daily) alongside a small amount of pure ghee. Avoid grapefruit/citrus juice with certain statins (like Atorvastatin) unless cleared by your doctor."},
            {"6. Protein Balance in Everyday Vegetarian Meals",
             "Ensure every main meal includes a clear protein source—such as dal, curd or paneer, sprouts, soya chunks, nuts, or eggs/fish—to preserve muscle mass, support immunity, and stabilize post-meal energy."}
        };

        final String[][] lifestyleCards = new String[][]{
            {"1. Safe Hydration & Proper WHO ORS Preparation",
             "Drink 2.5–3 liters of water daily (unless fluid-restricted by a heart or kidney specialist). During summer heat, fever, or diarrhea, mix one full WHO ORS packet in 1 full liter of clean boiled or filtered water—never add extra sugar or salt, and discard unused solution after 24 hours."},
            {"2. 20–30 Minute Post-Meal Walk & Desk Posture",
             "A brisk 15-to-30-minute walk after lunch and dinner naturally blunts post-meal blood sugar spikes, aids digestion, and reduces bloating. Take short posture breaks every 45 minutes when working at a desk or phone to prevent neck and lower-back strain."},
            {"3. Sunlight, Vitamin D & Restorative Sleep Hygiene",
             "Aim for 15–20 minutes of morning sunlight on arms and face 3–4 times a week alongside calcium-rich foods (milk, curd, ragi, sesame seeds). Keep a fixed wake-up time, get 7–8 hours of sleep, and avoid bright screens 45 minutes before bed."},
            {"4. Antibiotic Stewardship (Never Self-Medicate for Viral Fever)",
             "Antibiotics (Azithromycin, Amoxicillin, Cefixime) only kill bacteria—they do not cure viral colds, flu, or dengue; taking unprescribed antibiotics causes resistance and harms gut health."},
            {"5. Routine Annual Preventive Screenings (By Age)",
             "After age 30 (or earlier with family history), ask your doctor about an annual checkup: Blood Pressure, Fasting/PP Blood Sugar, HbA1c, Lipid Profile, Liver & Kidney Function, Thyroid (TSH), Vitamin B12, and Vitamin D."},
            {"6. Adult & Senior Vaccination Checklist (Consult Your Physician)",
             "Ask your doctor which adult vaccines apply to you: annual Influenza (flu) shot, Pneumococcal vaccine (for seniors 60+ or people with diabetes/asthma/heart disease), Tetanus/Tdap booster every 10 years, and Hepatitis B."}
        };

        final Runnable addEmergencyCard = () -> {
            LinearLayout em = new LinearLayout(this);
            em.setOrientation(LinearLayout.VERTICAL);
            em.setPadding(dp(14), dp(12), dp(14), dp(12));
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(0xFFFEF2F2);
            bg.setCornerRadius(dp(12));
            bg.setStroke(dp(2), 0xFFB91C1C);
            em.setBackground(bg);
            em.setElevation(dp(5));
            TextView et = tv("🚨 Emergency Red-Flag Symptoms — Seek Immediate Hospital Care", 15);
            et.setTypeface(null, 1);
            et.setTextColor(0xFF991B1B);
            em.addView(et);
            String emMsg = "Do NOT wait or self-medicate if anyone has: chest pain radiating to arm/jaw, sudden slurred speech or one-sided weakness, high fever with stiff neck or spreading rash, severe difficulty breathing, facial/throat swelling, or vomiting blood. Go to the nearest emergency hospital immediately.";
            TextView eb = tv(emMsg, 14);
            eb.setTextColor(0xFF7F1D1D);
            eb.setPadding(0, dp(4), 0, dp(8));
            em.addView(eb);
            em.addView(miniAction("🔊", "Read Emergency Warning", v -> {
                try { wv.evaluateJavascript("if(window.pauseGuide)pauseGuide();", null); } catch (Throwable ignored) { }
                askSay("Emergency red flag symptoms. " + emMsg);
            }), new LinearLayout.LayoutParams(-2, -2));
            LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(-1, -2);
            elp.setMargins(dp(2), dp(4), dp(2), dp(12));
            tabContent.addView(em, elp);
        };

        final java.util.function.BiConsumer<String, String[][]> renderCardsTab = (headerText, cards) -> {
            tabContent.removeAllViews();
            final StringBuilder allSpeech = new StringBuilder(headerText).append(". ");
            for (String[] sc : cards) allSpeech.append(sc[0]).append(". ").append(sc[1]).append(" ");

            LinearLayout voiceBar = new LinearLayout(this);
            voiceBar.setOrientation(LinearLayout.HORIZONTAL);
            voiceBar.setWeightSum(2f);
            Button readAllBtn = styledBtn("🔊 Read All in Tab", 0xFF047857);
            Button pauseVoiceBtn = styledBtn("⏸ Pause Voice", 0xFF334155);
            readAllBtn.setOnClickListener(v -> {
                try { wv.evaluateJavascript("if(window.pauseGuide)pauseGuide();", null); } catch (Throwable ignored) { }
                askSay(allSpeech.toString());
            });
            pauseVoiceBtn.setOnClickListener(v -> {
                askStopAudio();
                try { wv.evaluateJavascript("if(window.pauseGuide)pauseGuide();", null); } catch (Throwable ignored) { }
            });
            LinearLayout.LayoutParams vbLp1 = new LinearLayout.LayoutParams(0, -2, 1f); vbLp1.setMarginEnd(dp(6));
            LinearLayout.LayoutParams vbLp2 = new LinearLayout.LayoutParams(0, -2, 1f); vbLp2.setMarginStart(dp(6));
            voiceBar.addView(readAllBtn, vbLp1);
            voiceBar.addView(pauseVoiceBtn, vbLp2);
            LinearLayout.LayoutParams vbWrap = new LinearLayout.LayoutParams(-1, -2); vbWrap.setMargins(0, 0, 0, dp(10));
            tabContent.addView(voiceBar, vbWrap);

            tabContent.addView(section(headerText));
            for (final String[] sc : cards) {
                LinearLayout card = new LinearLayout(this);
                card.setOrientation(LinearLayout.VERTICAL);
                card.setPadding(dp(14), dp(12), dp(14), dp(12));
                GradientDrawable bg = new GradientDrawable();
                bg.setColor(Color.WHITE);
                bg.setCornerRadius(dp(12));
                bg.setStroke(dp(1), 0xFFCBD5E1);
                card.setBackground(bg);
                card.setElevation(dp(4));

                TextView cTitle = tv(sc[0], 15);
                cTitle.setTypeface(null, 1);
                cTitle.setTextColor(0xFF123A63);
                card.addView(cTitle);

                TextView cBody = tv(sc[1], 14);
                cBody.setTextColor(0xFF1E293B);
                cBody.setPadding(0, dp(4), 0, dp(8));
                card.addView(cBody);

                card.addView(miniAction("🔊", "Read Aloud", v -> {
                    try { wv.evaluateJavascript("if(window.pauseGuide)pauseGuide();", null); } catch (Throwable ignored) { }
                    askSay(sc[0] + ". " + sc[1]);
                }), new LinearLayout.LayoutParams(-2, -2));

                LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
                clp.setMargins(dp(2), 0, dp(2), dp(10));
                tabContent.addView(card, clp);
            }
            addEmergencyCard.run();
        };

        final Runnable renderToolsTab = () -> {
            tabContent.removeAllViews();
            tabContent.addView(section("1. Asian / Indian BMI & Ideal Weight Calculator"));
            LinearLayout bmiCard = new LinearLayout(this);
            bmiCard.setOrientation(LinearLayout.VERTICAL);
            bmiCard.setPadding(dp(14), dp(12), dp(14), dp(12));
            GradientDrawable bBg = new GradientDrawable();
            bBg.setColor(Color.WHITE); bBg.setCornerRadius(dp(12)); bBg.setStroke(dp(1), 0xFFCBD5E1);
            bmiCard.setBackground(bBg); bmiCard.setElevation(dp(4));
            bmiCard.addView(tv("Uses Asian/Indian BMI cutoffs (Overweight ≥ 23.0, Obese ≥ 25.0). Enter height in cm OR feet + inches.", 13));

            final EditText wtBox = input("Weight (kg), e.g. 68");
            wtBox.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
            bmiCard.addView(wtBox);

            final EditText cmBox = input("Height in cm (e.g. 170) — OR leave blank & enter ft/in below");
            cmBox.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
            bmiCard.addView(cmBox);

            LinearLayout ftRow = new LinearLayout(this); ftRow.setOrientation(LinearLayout.HORIZONTAL); ftRow.setWeightSum(2f);
            final EditText ftBox = input("Feet (e.g. 5)");
            ftBox.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
            final EditText inBox = input("Inches (e.g. 7)");
            inBox.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
            LinearLayout.LayoutParams flp1 = new LinearLayout.LayoutParams(0, -2, 1f); flp1.setMarginEnd(dp(4));
            LinearLayout.LayoutParams flp2 = new LinearLayout.LayoutParams(0, -2, 1f); flp2.setMarginStart(dp(4));
            ftRow.addView(ftBox, flp1); ftRow.addView(inBox, flp2);
            bmiCard.addView(ftRow);

            final TextView bmiOut = tv("", 14);
            bmiOut.setTypeface(null, 1);
            bmiOut.setTextColor(0xFF123A63);
            bmiOut.setPadding(0, dp(8), 0, dp(4));

            Button calcBtn = styledBtn("Calculate Asian/Indian BMI", teal);
            calcBtn.setOnClickListener(v -> {
                try {
                    double w = Double.parseDouble(wtBox.getText().toString().trim());
                    double hCm;
                    String cmStr = cmBox.getText().toString().trim();
                    if (!cmStr.isEmpty()) {
                        hCm = Double.parseDouble(cmStr);
                    } else {
                        double ft = ftBox.getText().toString().trim().isEmpty() ? 0 : Double.parseDouble(ftBox.getText().toString().trim());
                        double inc = inBox.getText().toString().trim().isEmpty() ? 0 : Double.parseDouble(inBox.getText().toString().trim());
                        hCm = HealthTools.feetInchesToCm(ft, inc);
                    }
                    HealthTools.BmiResult res = HealthTools.calculateAsianBmi(w, hCm);
                    if (res == null) { toast("Enter valid weight (kg) and height."); return; }
                    bmiOut.setText(res.summary());
                    askSay(res.summary().replace("kg/m²", "kilograms per meter squared"));
                } catch (NumberFormatException ex) {
                    toast("Please enter valid numbers for weight and height.");
                }
            });
            bmiCard.addView(calcBtn);
            bmiCard.addView(bmiOut);
            LinearLayout.LayoutParams bWrap = new LinearLayout.LayoutParams(-1, -2); bWrap.setMargins(dp(2), 0, dp(2), dp(12));
            tabContent.addView(bmiCard, bWrap);

            // 2. Daily Water & Medicine Checklist (persisted per day in SharedPreferences)
            tabContent.addView(section("2. Daily Water & Medicine Checklist (Today)"));
            LinearLayout chkCard = new LinearLayout(this);
            chkCard.setOrientation(LinearLayout.VERTICAL);
            chkCard.setPadding(dp(14), dp(12), dp(14), dp(12));
            GradientDrawable cBg = new GradientDrawable();
            cBg.setColor(Color.WHITE); cBg.setCornerRadius(dp(12)); cBg.setStroke(dp(1), 0xFFCBD5E1);
            chkCard.setBackground(cBg); chkCard.setElevation(dp(4));
            chkCard.addView(tv("Helps prevent double-dosing or skipped pills. Resets automatically each new day.", 13));

            final android.content.SharedPreferences sp = getSharedPreferences("daily_health_chk", MODE_PRIVATE);
            final String today = new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(new java.util.Date());
            if (!today.equals(sp.getString("date", ""))) {
                sp.edit().clear().putString("date", today).apply();
            }
            final String[][] slots = new String[][]{
                {"slot_empty", "☀️ Morning Empty Stomach (e.g., Thyronorm, Pan 40)"},
                {"slot_bfast", "🍳 After Breakfast (Morning BP / Diabetes / Vitamins)"},
                {"slot_lunch", "🍛 After Lunch (Afternoon Dose + 15-Min Walk)"},
                {"slot_night", "🌙 Before Sleep (Night Dose, away from screens)"},
                {"slot_water", "💧 Drank 8–10 Glasses of Water Today (2.5–3L)"}
            };
            for (final String[] sl : slots) {
                android.widget.CheckBox cb = new android.widget.CheckBox(this);
                cb.setText(sl[1]);
                cb.setTextSize(14);
                cb.setTextColor(0xFF1E293B);
                cb.setPadding(dp(4), dp(8), dp(4), dp(8));
                cb.setChecked(sp.getBoolean(sl[0], false));
                cb.setOnCheckedChangeListener((buttonView, isChecked) -> sp.edit().putBoolean(sl[0], isChecked).apply());
                chkCard.addView(cb);
            }
            LinearLayout.LayoutParams cWrap = new LinearLayout.LayoutParams(-1, -2); cWrap.setMargins(dp(2), 0, dp(2), dp(12));
            tabContent.addView(chkCard, cWrap);

            addEmergencyCard.run();
        };

        final java.util.function.BiConsumer<Button, Integer> activateTab = (activeBtn, color) -> {
            applyBtnColor(tabSafety, tabSafety == activeBtn ? color : 0xFF64748B);
            applyBtnColor(tabNutrition, tabNutrition == activeBtn ? color : 0xFF64748B);
            applyBtnColor(tabLifestyle, tabLifestyle == activeBtn ? color : 0xFF64748B);
            applyBtnColor(tabTools, tabTools == activeBtn ? color : 0xFF64748B);
        };

        tabSafety.setOnClickListener(v -> { activateTab.accept(tabSafety, 0xFF9A3412); renderCardsTab.accept("Safe Medication Habits & Food-Drug Timing", medSafetyCards); });
        tabNutrition.setOnClickListener(v -> { activateTab.accept(tabNutrition, 0xFF047857); renderCardsTab.accept("Nutrition & Condition-Specific Diet (Indian Staples)", nutritionCards); });
        tabLifestyle.setOnClickListener(v -> { activateTab.accept(tabLifestyle, 0xFF1E3A8A); renderCardsTab.accept("Daily Lifestyle, Hydration & Preventive Checkups", lifestyleCards); });
        tabTools.setOnClickListener(v -> { activateTab.accept(tabTools, teal); renderToolsTab.run(); });

        // Default initial tab: Medication Safety
        renderCardsTab.accept("Safe Medication Habits & Food-Drug Timing", medSafetyCards);

        Button back = secondaryBtn("Back to Main Screen");
        back.setOnClickListener(v -> {
            askStopAudio();
            activeGuideWebView = null;
            try { wv.loadUrl("about:blank"); wv.destroy(); } catch (Throwable ignored) { }
            showHome();
        });
        body.addView(back);
    }

    // ---------------- Indian Medical Database Screen ----------------
    void indianDatabaseSearch() {
        indianDatabaseSearch(false, false);
    }

    void indianDatabaseSearch(boolean autoFocus, boolean startVoice) {
        shell("Indian Medical Database");
        body.addView(tv("Indian Medical Database - Complete offline clinical catalogue.", 15));
        body.addView(medDisclaimerView());
        body.addView(tv(EXAMPLES_MEDICAL, 14));
        body.addView(tv("Internet is required only for voice recognition.", 13));

        final EditText q = input("Search medicine / brand / active ingredient (3+ letters)");
        body.addView(q);
        body.addView(typeAndAskButton(0, q));

        Button mic = voiceBtn("Voice Assistant: ask about a medicine");
        body.addView(mic);
        mic.setOnClickListener(v -> medicineVoiceStart(0));

        final LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        body.addView(list);
        medList = list;

        final Runnable load = () -> {
            list.removeAllViews();
            String rawQuery = q.getText().toString().trim();
            if (rawQuery.length() < 3) { list.addView(tv("Enter at least 3 letters.", 15)); return; }
            String query = VoiceHelper.normalizeSearchQuery(rawQuery);
            if (query.length() < 3) { list.addView(tv("Enter at least 3 letters.", 15)); return; }
            if (PriceQuery.looksLikePrice(query)) {
                priceVoiceAnswer(query);
                return;
            }
            IllnessSynonyms.Match syn = IllnessSynonyms.lookup(this, query);
            if (syn != null) {
                illnessSynonymSearch(syn, false);
                return;
            }
            final String term = medVoiceTerm(query);
            final String searchTerm = term.length() >= 3 ? term : query;
            list.addView(tv("Searching Indian medicine catalogue…", 14));
            catalogSearchAsync(searchTerm, 100, res -> {
                priceExec.execute(() -> {
                    final List<PriceItem> extra = PriceCatalog.searchAllSmart(this, searchTerm, "", 0, 5000, null);
                    postUi(() -> { if (!isFinishing() && !isDestroyed()) showIndianList(list, searchTerm, res, extra); });
                });
            });
        };

        q.setOnEditorActionListener((v, action, event) -> { typeAndAsk(0, q); return true; });
        Button searchBtn = btn("Search Catalogue"); body.addView(searchBtn); searchBtn.setOnClickListener(v -> load.run());
        medVoiceDb = 0; medVoiceBox = q; medVoiceRun = load;

        Button back = secondaryBtn("Back to Main Screen"); body.addView(back); back.setOnClickListener(v -> showHome());

        if (startVoice) {
            q.post(() -> medicineVoiceStart(0));
        } else if (autoFocus) {
            q.requestFocus();
            q.post(() -> {
                android.view.inputmethod.InputMethodManager imm =
                        (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
                if (imm != null) imm.showSoftInput(q, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
            });
        }
    }

    // ---------------- Questions: spoken or typed ----------------
    /**
     * Same workflow on the Indian Medical Database screen and the Indian Medicine Prices screen:
     * a money question goes to the price answer; an illness ("medicines for fever") goes to the illness list (form question,
     * then medicines with strength, maker and MRP); anything else is a medicine / brand / ingredient name, which gives a list
     * to choose from and then ONE details card (uses, composition, side effects, price).
     */
    void askQuestion(int db, String text) {
        String norm = VoiceHelper.normalizeSearchQuery(text);
        if (norm.length() < 3) norm = nz(text).trim();
        boolean money = PriceQuery.looksLikePrice(norm);
        if (money) db = 3;
        medVoiceDb = db;
        if (money) { priceVoiceAnswer(norm); return; }
        IllnessSynonyms.Match syn = IllnessSynonyms.lookup(this, norm);
        if (syn != null && db != 3) {
            if (medVoiceBox != null) medVoiceBox.setText(syn.keyword);
            illnessSynonymSearch(syn, true);
            return;
        }
        String mapped = VoiceHelper.mapAndClean(norm);
        if (!mapped.equals(norm) && db != 3) {
            IllnessSynonyms.Match synMapped = IllnessSynonyms.lookup(this, mapped);
            if (synMapped != null) {
                if (medVoiceBox != null) medVoiceBox.setText(synMapped.keyword);
                illnessSynonymSearch(synMapped, true);
                return;
            }
        }
        if (routeIllness(norm, 0)) return;
        if (db == 3) priceVoiceAnswer(mapped.isEmpty() ? norm : mapped);
        else medicineVoiceAnswer(0, mapped.isEmpty() ? norm : mapped);
    }

    void illnessSynonymSearch(final IllnessSynonyms.Match syn, final boolean speak) {
        if (medList != null) {
            medList.removeAllViews();
            medList.addView(tv("Searching medicines for " + syn.displayCategory + "…", 14));
        }
        if (speak) schedulePleaseWaitSpeech();
        final String[] generics = syn.generics();
        priceExec.execute(() -> {
            List<PriceItem> merged = new ArrayList<>();
            Set<String> seen = new HashSet<>();
            for (String g : generics) {
                List<PriceItem> found = PriceCatalog.searchAllSmart(this, g, "", 0, 1500, null);
                if (found != null) {
                    for (PriceItem it : found) {
                        if (seen.add(it.key)) {
                            merged.add(it);
                            if (merged.size() >= 300) break;
                        }
                    }
                }
                if (merged.size() >= 300) break;
            }
            // Sort across all mapped generics with blockbuster OTC brands first
            merged.sort((a, b) -> BrandTierRanker.compare(a, b, syn.keyword));
            final List<PriceItem> finalItems = merged;
            postUi(() -> {
                if (speak) cancelPleaseWaitSpeech();
                if (isFinishing() || isDestroyed()) return;
                if (medList != null) {
                    medList.removeAllViews();
                    if (finalItems.isEmpty()) {
                        medList.addView(tv("No matches found for " + syn.displayCategory + ".", 15));
                        if (speak) askSay("I could not find medicines for " + syn.displayCategory + ".");
                        return;
                    }
                    medList.addView(tv(syn.displayCategory + " · Showing " + finalItems.size() + " matches. Top OTC & blockbuster brands shown first (5 at a time).", 13));
                    List<java.util.function.Supplier<View>> rows = new ArrayList<>();
                    for (final PriceItem it : finalItems) rows.add(() -> priceListRow(it, true));
                    addRowsPaged(medList, rows);
                }
                if (speak && !finalItems.isEmpty()) {
                    StringBuilder say = new StringBuilder("Found " + finalItems.size() + " medicines for " + syn.keyword + ". Top options include ");
                    for (int i = 0; i < Math.min(2, finalItems.size()); i++) {
                        if (i > 0) say.append(" and ");
                        say.append(MedSpeech.speakable(finalItems.get(i).name)).append(" at ").append(PriceLogic.speakRupees(finalItems.get(i).mrp));
                    }
                    say.append(". Tap Details on any card.");
                    askSay(say.toString());
                }
            });
        });
    }

    boolean routeIllness(String spoken, int db) {
        String lc = IllnessSynonyms.cleanSpokenIllness(nz(spoken));
        String forParse = lc.replaceAll("\\b(indian|india|database|databases|catalogue|catalog)\\b", " ")
                .replaceAll("\\s+(in|from|on|using|the|of|by)\\s*$", "").replaceAll("\\s+", " ").trim();
        List<String> conds = MedCondition.parse(forParse);
        if (conds.isEmpty()) return false;
        String form = MedCondition.parseForm(forParse);
        indianIllness(conds, form);
        return true;
    }

    AlertDialog followDialog;
    List<String> followConds; int followHint; boolean followVoice = false;

    // ---- Dialog stack: a details card opened from a list dialog used to sit ON TOP of that list, so two "Close" buttons were
    // on screen and the person had to press Close twice. Now the dialog underneath is hidden while a newer one is open (so there
    // is exactly one Close), and it comes back when the newer one is closed.
    final ArrayList<android.app.Dialog> dlgStack = new ArrayList<>();

    AlertDialog showDlg(AlertDialog.Builder b, boolean follow) {
        final AlertDialog d = b.create();
        d.setCanceledOnTouchOutside(false);
        d.setCancelable(true);
        d.setOnDismissListener(x -> {
            askStopAudio();
            dlgStack.remove(x);
            if (followDialog == x) followDialog = null;
            if (!dlgStack.isEmpty() && !isFinishing() && !isDestroyed()) {
                try { dlgStack.get(dlgStack.size() - 1).show(); } catch (Throwable ignored) { }
            }
        });
        if (!dlgStack.isEmpty()) { try { dlgStack.get(dlgStack.size() - 1).hide(); } catch (Throwable ignored) { } }
        dlgStack.add(d);
        if (follow) followDialog = d;
        d.show();
        return d;
    }

    void indianIllness(List<String> conds, String form) {
        if (form.isEmpty()) {
            checkConditionFormsAndShow(conds);
        } else {
            medicineList(conds, form);
        }
    }

    void checkConditionFormsAndShow(final List<String> conds) {
        askWarmTts();
        schedulePleaseWaitSpeech();
        final java.util.concurrent.atomic.AtomicBoolean cancel = new java.util.concurrent.atomic.AtomicBoolean(false);
        catalogExec.execute(() -> {
            List<String[]> cands = null;
            try {
                List<MedCondition.Query> qs = new ArrayList<>();
                for (String c : conds) qs.add(MedCondition.query(c, ""));
                final MedCondition.IndianScan sc = new MedCondition.IndianScan(qs);
                if (sc.needles().isEmpty() || MedicineCatalog.scanRows(this, sc.needles(), (name, action, uses) -> sc.accept(name, action, uses), cancel)) {
                    cands = MedCondition.candidates(sc, 50);
                }
            } catch (Throwable ignored) { }
            final List<String[]> fcands = cands;
            postUi(() -> {
                cancelPleaseWaitSpeech();
                if (isFinishing() || isDestroyed()) return;
                if (fcands == null || fcands.isEmpty()) {
                    medicineList(conds, "");
                    return;
                }
                // NOTE: a candidate is {name, group label}: only two elements. (Reading a third one used to throw
                // ArrayIndexOutOfBoundsException here and closed the app on every illness question.)
                List<String> names = new ArrayList<>();
                for (String[] c : fcands) names.add(c[0]);
                Set<String> forms = MedForms.found(names).keySet();
                if (forms.size() <= 1) {
                    medicineList(conds, forms.isEmpty() ? "" : forms.iterator().next());
                } else {
                    formQuestion(conds);
                }
            });
        });
    }

    void formQuestion(final List<String> conds) {
        askWarmTts();
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(dp(16), dp(8), dp(16), dp(8));
        box.setClipToPadding(false); box.setClipChildren(false);
        String label = String.join(" and ", conds);
        TextView lab = tv(MedCondition.capitalize(label), 16); lab.setTypeface(null, 1); box.addView(lab);
        box.addView(tv("Which form would you like?", 15));
        String[][] fs = {{"Tablet / Capsule", "tabcap"}, {"Syrup", "syrup"}, {"Injection", "injection"}, {"Drops", "drops"},
                {"Cream", "cream"}, {"Ointment", "ointment"}, {"Gel", "gel"}, {"All forms", ""}};
        for (int i = 0; i < fs.length; i += 2) {
            LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); row.setWeightSum(2f);
            row.setClipToPadding(false); row.setClipChildren(false);
            for (int j = i; j < i + 2 && j < fs.length; j++) {
                LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(0, -2, 1f);
                glp.setMargins(dp(5), dp(5), dp(5), dp(5));
                row.addView(formButton(fs[j][0], fs[j][1], conds, 0, "?"), glp);
            }
            box.addView(row);
        }
        Button mic = voiceBtn("Say the form");
        mic.setOnClickListener(v -> {
            followConds = conds; followHint = 0; followVoice = true;
            startVoiceInput("Say syrup, tablet or injection");
        });
        box.addView(mic);
        ScrollView formScroll = new ScrollView(this); formScroll.addView(box);
        final AlertDialog dlg = showDlg(new AlertDialog.Builder(this).setTitle("Medicines by illness").setView(formScroll)
                .setPositiveButton("Close", null).setNeutralButton("Speak again", null), true);
        dlg.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> askSay(ASK_FORM_SPOKEN));
        askSay(ASK_FORM_SPOKEN);
    }

    void medicineList(final List<String> conds, final String form) {
        askWarmTts();
        schedulePleaseWaitSpeech();
        final java.util.concurrent.atomic.AtomicBoolean cancel = new java.util.concurrent.atomic.AtomicBoolean(false);
        final AlertDialog wait = new AlertDialog.Builder(this).setTitle("Searching…")
                .setMessage("Looking for medicines listed for " + String.join(" and ", conds) + ". The first search can take a few seconds.")
                .setNegativeButton("Cancel", (d, w) -> { cancel.set(true); cancelPleaseWaitSpeech(); askStopAudio(); }).setCancelable(false).create();
        wait.setCanceledOnTouchOutside(false);
        wait.show();
        catalogExec.execute(() -> {
            List<String[]> cands = null; Map<String, List<PriceItem>> prices = null; boolean ok = false;
            final Map<String, String[]> sides = new HashMap<>();   // side effects of the matching medicines, read in the same pass
            try {
                List<MedCondition.Query> qs = new ArrayList<>();
                for (String c : conds) qs.add(MedCondition.query(c, form));
                final MedCondition.IndianScan sc = new MedCondition.IndianScan(qs);
                ok = sc.needles().isEmpty() || MedicineCatalog.scanRowsFull(this, sc.needles(), (name, action, uses, se) -> {
                    sc.accept(name, action, uses);
                    if (sides.size() < 40000) sides.put(PriceLogic.norm(name), Arrays.copyOf(se, 8));   // 8 is plenty for a list line
                }, cancel);
                if (ok) {
                    cands = MedCondition.candidates(sc, 150);
                    if (!cands.isEmpty()) {
                        Set<String> keys = new HashSet<>();
                        for (String[] c : cands) keys.add(PriceLogic.norm(c[0]));
                        prices = PriceCatalog.lookup(this, keys, cancel);
                    }
                }
            } catch (Throwable ignored) { ok = false; }
            final boolean fok = ok; final List<String[]> fc = cands; final Map<String, List<PriceItem>> fp = prices; final Map<String, String[]> fs = sides;
            postUi(() -> {
                cancelPleaseWaitSpeech();
                try { wait.dismiss(); } catch (Throwable ignored) { }
                if (isFinishing() || isDestroyed() || cancel.get()) return;
                if (!fok) { toast("The search could not be completed. Please try again."); return; }
                if (fc == null || fc.isEmpty()) {
                    String msg = "No medicines listed for " + String.join(" and ", conds) + " in the chosen form.";
                    showDlg(new AlertDialog.Builder(this).setTitle("Medicines by illness").setMessage(msg).setPositiveButton("Close", null), false);
                    return;
                }
                showMedicineList(conds, form, fc, fp, fs);
            });
        });
    }

    void showMedicineList(List<String> conds, String form, List<String[]> cands, Map<String, List<PriceItem>> prices, Map<String, String[]> sides) {
        String what = String.join(" and ", conds);
        String heading = "Medicines for " + what + (form.isEmpty() ? "" : " (" + form + ")");
        if (medList != null) {
            medList.removeAllViews();
            medList.addView(tv(heading + " · Showing " + cands.size() + " matches (5 at a time).", 13));
            List<java.util.function.Supplier<View>> rows = new ArrayList<>();
            for (final String[] c : cands) {
                final String nm = c[0];
                final String grp = c.length > 1 ? c[1] : "";
                final PriceItem pi = prices == null ? null : MedList.pick(prices.get(PriceLogic.norm(nm)));
                final String line1 = pi != null ? PriceLogic.listLine(pi) : (grp.isEmpty() ? "" : "Category: " + grp);
                final String line2 = pi != null && !pi.maker.isEmpty() ? "Manufacturer: " + pi.maker : "";
                final View.OnClickListener open = v -> {
                    if (pi != null) openCard(pi.name, null, pi);
                    else openCard(nm, null, null);
                };
                if (pi != null) {
                    rows.add(() -> compactRow(nm, line1, line2, open,
                            miniAction("👁", "Details", open),
                            miniAction("💸", "Cheaper", v -> priceCheaperAsync(pi))));
                } else {
                    rows.add(() -> compactRow(nm, line1, line2, open, miniAction("👁", "Details", open)));
                }
            }
            addRowsPaged(medList, rows);
            StringBuilder say = new StringBuilder("Found " + cands.size() + " medicines for " + what + ". Top options include ");
            for (int i = 0; i < Math.min(2, cands.size()); i++) {
                if (i > 0) say.append(" and ");
                say.append(MedSpeech.speakable(cands.get(i)[0]));
                PriceItem pi = prices == null ? null : MedList.pick(prices.get(PriceLogic.norm(cands.get(i)[0])));
                if (pi != null) say.append(" at ").append(PriceLogic.speakRupees(pi.mrp));
            }
            say.append(". Tap Details on any card. ").append(MedCondition.ADVICE);
            askSay(say.toString());
            return;
        }
        boolean priced = MedList.anyPriced(cands, prices);
        List<String[]> entries = MedList.entries(cands, prices, sides);
        String footer = "To see uses, chemical composition, side effects and price of one medicine, type or say its name.\n\n"
                + MED_DISCLAIMER + (priced ? " " + PriceLogic.PRICE_DISCLAIMER : "");
        List<String[]> pages = MedPages.pages(entries, 0, 5, 10, footer, MedCondition.SAFETY_SPOKEN + " " + MedCondition.ADVICE);
        String intro = "Medicines for " + what + (form.isEmpty() ? "" : ", " + form) + ". ";
        answerDialog(heading, pages.get(0)[0], intro + pages.get(0)[1], pages.subList(1, pages.size()), 0);
    }

    Button formButton(String label, final String formKey, final List<String> conds, final int hint, String currentForm) {
        Button b = btn(label); b.setTextSize(14); b.setPadding(6, 12, 6, 12);
        if (formKey.equals(currentForm)) { b.setEnabled(false); b.setAlpha(0.45f); }
        b.setOnClickListener(v -> chooseForm(conds, hint, formKey));
        return b;
    }

    void chooseForm(List<String> conds, int hint, String formKey) {
        askStopAudio();
        if (followDialog != null) { try { followDialog.dismiss(); } catch (Throwable ignored) { } followDialog = null; }
        medicineList(conds, formKey);
    }

    void medicineCard(String title, String message, final String speech) {
        medicineCard(new MedCard.Card(title, message, speech));
    }

    void medicineCard(final MedCard.Card card) {
        askWarmTts();
        LinearLayout cardRoot = new LinearLayout(this);
        cardRoot.setOrientation(LinearLayout.VERTICAL);
        cardRoot.setPadding(dp(16), dp(8), dp(16), dp(8));
        cardRoot.setClipToPadding(false);
        cardRoot.setClipChildren(false);

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        topBar.setPadding(0, dp(2), 0, dp(8));
        topBar.setClipToPadding(false);
        topBar.setClipChildren(false);

        final boolean[] speaking = {true};
        final Button toggleVoice = styledBtn("Pause Voice", 0xFFB91C1C);
        toggleVoice.setMinHeight(dp(44));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, -2, 1f);
        tlp.setMarginEnd(dp(10));
        toggleVoice.setLayoutParams(tlp);

        Button closeBtn = secondaryBtn("Close");
        closeBtn.setMinHeight(dp(44));
        closeBtn.setLayoutParams(new LinearLayout.LayoutParams(-2, -2));

        topBar.addView(toggleVoice);
        topBar.addView(closeBtn);
        cardRoot.addView(topBar);

        final Runnable setIdleUi = () -> {
            speaking[0] = false;
            toggleVoice.setText("Read Aloud");
            applyBtnColor(toggleVoice, teal);
        };
        final Runnable setSpeakingUi = () -> {
            speaking[0] = true;
            toggleVoice.setText("Pause Voice");
            applyBtnColor(toggleVoice, 0xFFB91C1C);
        };

        final ScrollView sv = new ScrollView(this);
        final LinearLayout contentBox = new LinearLayout(this);
        contentBox.setOrientation(LinearLayout.VERTICAL);
        final Button readSafetyBtn = styledBtn("Read Safety Warnings", 0xFFB45309);
        readSafetyBtn.setMinHeight(dp(44));
        readSafetyBtn.setVisibility(View.GONE);
        readSafetyBtn.setOnClickListener(v -> {
            setSpeakingUi.run();
            askOnSpeechDone = () -> postUi(setIdleUi);
            askSay(card.safetySpoken);
        });
        contentBox.addView(readSafetyBtn);

        final TextView bodyTv = tv(card.screen, 15);
        bodyTv.setTextIsSelectable(true);
        bodyTv.setPadding(0, dp(4), 0, dp(8));
        contentBox.addView(bodyTv);

        final TextView tvComboWarning = tv(card.comboWarning, 13);
        tvComboWarning.setTypeface(null, 1);
        tvComboWarning.setTextColor(0xFF850000);
        tvComboWarning.setPadding(dp(10), dp(10), dp(10), dp(10));
        GradientDrawable cwBg = new GradientDrawable();
        cwBg.setColor(0xFFFFF3CD);
        cwBg.setCornerRadius(dp(10));
        cwBg.setStroke(dp(1), 0xFFD97706);
        tvComboWarning.setBackground(cwBg);
        LinearLayout.LayoutParams cwLp = new LinearLayout.LayoutParams(-1, -2);
        cwLp.setMargins(0, dp(10), 0, dp(4));
        tvComboWarning.setLayoutParams(cwLp);
        tvComboWarning.setVisibility(card.comboWarning != null && !card.comboWarning.isEmpty() ? View.VISIBLE : View.GONE);
        contentBox.addView(tvComboWarning);

        Button compareBtn = styledBtn("⚖️ Compare with another drug", 0xFF7C2D12);
        compareBtn.setTextSize(13);
        compareBtn.setMinHeight(dp(40));
        LinearLayout.LayoutParams cmpLp = new LinearLayout.LayoutParams(-1, -2);
        cmpLp.setMargins(0, dp(8), 0, dp(4));
        compareBtn.setLayoutParams(cmpLp);
        compareBtn.setOnClickListener(v -> openContradictionsDialog(card.title));
        contentBox.addView(compareBtn);

        sv.addView(contentBox);

        final boolean hasSafety = card.safetyText != null && !card.safetyText.isEmpty();
        final boolean hasPharm = card.pharmacologyText != null && !card.pharmacologyText.isEmpty();
        if (hasSafety || hasPharm) {
            LinearLayout tabBar = new LinearLayout(this);
            tabBar.setOrientation(LinearLayout.HORIZONTAL);
            tabBar.setPadding(0, 0, 0, dp(8));
            tabBar.setClipToPadding(false);
            tabBar.setClipChildren(false);

            final List<Button> tabs = new ArrayList<>();
            final Button tOverview = styledBtn("Overview", teal);
            tOverview.setTextSize(13);
            tOverview.setMinHeight(dp(38));
            tOverview.setPadding(dp(10), dp(6), dp(10), dp(6));
            LinearLayout.LayoutParams lp0 = new LinearLayout.LayoutParams(0, -2, 1f);
            lp0.setMarginEnd(dp(6));
            tOverview.setLayoutParams(lp0);
            tabs.add(tOverview);
            tabBar.addView(tOverview);

            final Button tSafety = hasSafety ? styledBtn("Safety", 0xFF64748B) : null;
            if (tSafety != null) {
                tSafety.setTextSize(13);
                tSafety.setMinHeight(dp(38));
                tSafety.setPadding(dp(10), dp(6), dp(10), dp(6));
                LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, -2, 1f);
                if (hasPharm) lp1.setMarginEnd(dp(6));
                tSafety.setLayoutParams(lp1);
                tabs.add(tSafety);
                tabBar.addView(tSafety);
            }

            final Button tPharm = hasPharm ? styledBtn("Pharmacology", 0xFF64748B) : null;
            if (tPharm != null) {
                tPharm.setTextSize(13);
                tPharm.setMinHeight(dp(38));
                tPharm.setPadding(dp(10), dp(6), dp(10), dp(6));
                tPharm.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
                tabs.add(tPharm);
                tabBar.addView(tPharm);
            }

            final java.util.function.Consumer<Button> selectTab = active -> {
                for (Button b : tabs) applyBtnColor(b, b == active ? teal : 0xFF64748B);
                sv.scrollTo(0, 0);
            };
            tOverview.setOnClickListener(v -> {
                selectTab.accept(tOverview);
                readSafetyBtn.setVisibility(View.GONE);
                bodyTv.setText(card.screen);
            });
            if (tSafety != null) {
                tSafety.setOnClickListener(v -> {
                    selectTab.accept(tSafety);
                    readSafetyBtn.setVisibility(card.safetySpoken != null && !card.safetySpoken.isEmpty() ? View.VISIBLE : View.GONE);
                    bodyTv.setText(card.safetyText);
                });
            }
            if (tPharm != null) {
                tPharm.setOnClickListener(v -> {
                    selectTab.accept(tPharm);
                    readSafetyBtn.setVisibility(View.GONE);
                    bodyTv.setText(card.pharmacologyText);
                });
            }
            cardRoot.addView(tabBar);
        }

        cardRoot.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        final AlertDialog dlg = showDlg(new AlertDialog.Builder(this).setTitle(card.title).setView(cardRoot), false);
        closeBtn.setOnClickListener(v -> dlg.dismiss());
        toggleVoice.setOnClickListener(v -> {
            if (speaking[0]) {
                askStopAudio();
                setIdleUi.run();
            } else if (card.spoken != null && !card.spoken.trim().isEmpty() && !askTtsFailed) {
                setSpeakingUi.run();
                askOnSpeechDone = () -> postUi(setIdleUi);
                askSay(card.spoken);
            }
        });
        if (card.spoken != null && !card.spoken.trim().isEmpty() && !askTtsFailed) {
            setSpeakingUi.run();
            askOnSpeechDone = () -> postUi(setIdleUi);
            askSay(card.spoken);
        } else {
            setIdleUi.run();
        }
    }

    void applyBtnColor(Button b, int bgColor) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(bgColor);
        g.setCornerRadius(dp(12));
        android.graphics.drawable.RippleDrawable rp = new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x40FFFFFF), g, null);
        b.setBackground(rp);
    }

    static final String EXAMPLES_MEDICAL = "For example: • \"Tell me about paracetamol\" • \"Side effects of metformin\" • \"Medicines for fever\" "
            + "• \"I have cough and cold\" • \"Syrups to increase haemoglobin\" • \"Medicine to increase appetite\"";
    static final String EXAMPLES_PRICES = "For example: • \"Price of Dolo 650\" • \"Cheapest paracetamol tablets\" • \"Cough syrup under 100 rupees\" • \"Cheaper alternative to Azithral 500\"";
    static final String ASK_MORE = "Do you need more medicines information?";
    static final String ASK_FORM_SPOKEN = "Which form would you like: syrup, tablet, injection or all forms?";

    static List<String[]> pagesOf(String[] all) {
        List<String[]> out = new ArrayList<>();
        if (all == null || all.length < 5) return out;
        int n;
        try { n = Integer.parseInt(all[4]); } catch (NumberFormatException e) { return out; }
        for (int i = 0; i < n && 6 + 2 * i < all.length; i++) out.add(new String[]{all[5 + 2 * i], all[6 + 2 * i]});
        return out;
    }

    void openMorePage(List<String[]> more, int index) {
        askStopAudio();
        if (followDialog != null) { try { followDialog.dismiss(); } catch (Throwable ignored) { } followDialog = null; }
        if (index >= more.size()) return;
        String[] pg = more.get(index);
        answerDialog("More medicines", pg[0], pg[1], more, index + 1);
    }

    void answerDialog(final String title, final String screen, final String spoken, final List<String[]> more, final int next) {
        askWarmTts();
        final boolean hasMore = more != null && next < more.size();
        final String say = hasMore ? spoken + " " + ASK_MORE : spoken;
        final AlertDialog.Builder b = new AlertDialog.Builder(this).setTitle(title).setMessage(screen)
                .setPositiveButton("Close", null).setNeutralButton("Speak again", null);
        if (hasMore) b.setNegativeButton("Show more", null);
        final AlertDialog dlg = showDlg(b, true);
        dlg.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v -> askSay(say));
        if (hasMore) dlg.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(v -> openMorePage(more, next));
        askSay(say);
    }

    // ---------------- Voice Output (TTS) ----------------
    android.speech.tts.TextToSpeech askTts; boolean askTtsReady = false, askTtsFailed = false; String askPendingSpeech = null;
    Runnable askOnSpeechDone = null;
    volatile String askLastUtteranceId = null;

    void askWarmTts() {
        try {
            if (askTts != null || askTtsFailed) return;
            askTts = new android.speech.tts.TextToSpeech(getApplicationContext(), status -> {
                final android.speech.tts.TextToSpeech engine = askTts;
                if (engine == null) { askTtsReady = false; return; }
                askTtsReady = (status == android.speech.tts.TextToSpeech.SUCCESS);
                if (askTtsReady) {
                    VoiceHelper.applyEnglishSpeechLocale(engine);
                    engine.setPitch(1.0f);
                    engine.setOnUtteranceProgressListener(new android.speech.tts.UtteranceProgressListener() {
                        @Override public void onStart(String utteranceId) { }
                        @Override public void onDone(String utteranceId) {
                            if (utteranceId != null && utteranceId.equals(askLastUtteranceId)) {
                                Runnable cb = askOnSpeechDone;
                                askOnSpeechDone = null;
                                if (cb != null) cb.run();
                            }
                        }
                        @Override public void onError(String utteranceId) {
                            if (utteranceId != null && utteranceId.equals(askLastUtteranceId)) {
                                Runnable cb = askOnSpeechDone;
                                askOnSpeechDone = null;
                                if (cb != null) cb.run();
                            }
                        }
                    });
                    if (askPendingSpeech != null) { String t = askPendingSpeech; askPendingSpeech = null; askSpeakNow(t); }
                } else { askTtsFailed = true; askPendingSpeech = null; }
            });
        } catch (Throwable ex) { askTtsFailed = true; }
    }

    void askSay(String text) {
        if (text == null || text.trim().isEmpty() || askTtsFailed) return;
        text = VoiceHelper.formatCardTextForEnglishSpeech(text);
        try {
            if (askTts == null) { askPendingSpeech = text; askWarmTts(); return; }
            if (!askTtsReady) { askPendingSpeech = text; return; }
            askSpeakNow(text);
        } catch (Throwable ex) { askTtsFailed = true; }
    }

    void askSpeakNow(String text) {
        try {
            ArrayList<String> parts = new ArrayList<>();
            String seg = text.trim(); int max = 3500, pos = 0;
            while (pos < seg.length()) {
                int end = Math.min(seg.length(), pos + max);
                if (end < seg.length()) { int sp = seg.lastIndexOf(' ', end); if (sp > pos) end = sp; }
                parts.add(seg.substring(pos, end)); pos = end;
            }
            if (parts.isEmpty()) return;
            askTts.stop();
            askLastUtteranceId = "askc" + (parts.size() - 1);
            for (int n = 0; n < parts.size(); n++)
                askTts.speak(parts.get(n), n == 0 ? android.speech.tts.TextToSpeech.QUEUE_FLUSH : android.speech.tts.TextToSpeech.QUEUE_ADD, null, "askc" + n);
        } catch (Throwable ex) { }
    }

    void askStopAudio() { askPendingSpeech = null; askOnSpeechDone = null; askLastUtteranceId = null; try { if (askTts != null) askTts.stop(); } catch (Throwable ignored) { } }

    final android.os.Handler searchWaitHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    Runnable searchWaitSay;

    void schedulePleaseWaitSpeech() {
        cancelPleaseWaitSpeech();
        searchWaitSay = () -> {
            if (!isFinishing() && !isDestroyed()) {
                askSay("Please wait while I search.");
            }
        };
        searchWaitHandler.postDelayed(searchWaitSay, 1200);
    }

    void cancelPleaseWaitSpeech() {
        if (searchWaitSay != null) {
            searchWaitHandler.removeCallbacks(searchWaitSay);
            searchWaitSay = null;
        }
    }

    // ---------------- Layout & View Utilities ----------------
    int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    boolean isPhone() { return getResources().getConfiguration().smallestScreenWidthDp < 600; }
    boolean isTvDevice() {
        return (getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_TYPE_MASK) == android.content.res.Configuration.UI_MODE_TYPE_TELEVISION;
    }

    TextView tv(String text, int sizeSp) {
        TextView t = new TextView(this); t.setText(text); t.setTextSize(sizeSp);
        t.setTextColor(getColor(R.color.ink)); t.setPadding(0, dp(4), 0, dp(4));
        return t;
    }

    TextView section(String title) {
        TextView t = new TextView(this); t.setText(title); t.setTextSize(17);
        t.setTextColor(teal); t.setTypeface(null, android.graphics.Typeface.BOLD);
        t.setPadding(0, dp(14), 0, dp(4)); return t;
    }

    Button btn(String text) {
        return styledBtn(text, teal);
    }

    Button secondaryBtn(String text) {
        return styledBtn(text, 0xFF334155);
    }

    Button voiceBtn(String text) {
        Button b = styledBtn(text, teal);
        b.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_mic, 0, 0, 0);
        b.setCompoundDrawablePadding(dp(8));
        return b;
    }

    Button styledBtn(String text, int bgColor) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(15);
        b.setAllCaps(false);
        b.setTypeface(null, android.graphics.Typeface.BOLD);
        b.setTextColor(Color.WHITE);
        GradientDrawable g = new GradientDrawable();
        g.setColor(bgColor);
        g.setCornerRadius(dp(12));
        android.graphics.drawable.RippleDrawable rp = new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x40FFFFFF), g, null);
        b.setBackground(rp);
        b.setStateListAnimator(null);
        b.setElevation(dp(5));
        b.setMinHeight(dp(isTvDevice() ? 56 : 50));
        b.setPadding(dp(16), dp(10), dp(16), dp(10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(6), 0, dp(6));
        b.setLayoutParams(lp);
        return b;
    }

    EditText input(String hint) {
        EditText e = new EditText(this); e.setHint(hint); e.setTextSize(15);
        e.setPadding(dp(10), dp(10), dp(10), dp(10));
        GradientDrawable bg = new GradientDrawable(); bg.setColor(Color.WHITE);
        bg.setStroke(dp(1), getColor(R.color.border)); bg.setCornerRadius(dp(8));
        e.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(6), 0, dp(6)); e.setLayoutParams(lp);
        return e;
    }

    LinearLayout.LayoutParams mlp() { LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.setMargins(0, dp(6), 0, dp(6)); return lp; }

    void toast(String msg) { Toast.makeText(this, msg, Toast.LENGTH_SHORT).show(); }

    void setKind(int kind) {
        screenKind = kind;
        syncBack();
    }

    void syncBack() {
        if (Build.VERSION.SDK_INT < 33) return;
        if (backCb == null) backCb = BackCompat.register(this, this::handleBackAction);
    }

    void handleBackAction() {
        if (screenKind != 0) {
            showHome();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Exit App")
                .setMessage("Do you want to exit DrGenZ Indian Medical Database?")
                .setPositiveButton("Exit", (dialog, which) -> finish())
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override public void onBackPressed() {
        handleBackAction();
    }

    void shareApp() {
        String shareText = "Check out DrGenZ Indian Medical Database — offline lookup for 2,50,000+ Indian medicines, salt compositions, MRP prices, and drug contraindications:\n"
                + "https://play.google.com/store/apps/details?id=" + getPackageName();
        Intent sendIntent = new Intent(Intent.ACTION_SEND);
        sendIntent.setType("text/plain");
        sendIntent.putExtra(Intent.EXTRA_SUBJECT, "DrGenZ Indian Medical Database");
        sendIntent.putExtra(Intent.EXTRA_TEXT, shareText);
        try {
            startActivity(Intent.createChooser(sendIntent, "Share App via"));
        } catch (ActivityNotFoundException ignored) {
            toast("No sharing app found");
        }
    }

    void openPlayStoreRating() {
        String pkg = getPackageName();
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=" + pkg)));
        } catch (ActivityNotFoundException e) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://play.google.com/store/apps/details?id=" + pkg)));
            } catch (ActivityNotFoundException ignored) {
                toast("Unable to open Google Play Store");
            }
        }
    }

    void trackLookupForInAppReview() {
        try {
            android.content.SharedPreferences sp = getSharedPreferences("review_prefs", MODE_PRIVATE);
            if (sp.getBoolean("review_prompted", false)) return;
            int count = sp.getInt("lookup_count", 0) + 1;
            sp.edit().putInt("lookup_count", count).apply();
            if (count >= 5) {
                sp.edit().putBoolean("review_prompted", true).apply();
                triggerInAppReviewIfEligible();
            }
        } catch (Throwable ignored) { }
    }

    void triggerInAppReviewIfEligible() {
        try {
            com.google.android.play.core.review.ReviewManager manager =
                    com.google.android.play.core.review.ReviewManagerFactory.create(this);
            com.google.android.gms.tasks.Task<com.google.android.play.core.review.ReviewInfo> request =
                    manager.requestReviewFlow();
            request.addOnCompleteListener(task -> {
                if (task.isSuccessful() && !isFinishing() && !isDestroyed()) {
                    com.google.android.play.core.review.ReviewInfo reviewInfo = task.getResult();
                    manager.launchReviewFlow(this, reviewInfo);
                }
            });
        } catch (Throwable ignored) { }
    }

    @Override protected void onActivityResult(int r, int code, Intent data) {
        super.onActivityResult(r, code, data);
        if (r == AppUpdateHelper.REQ_CODE_APP_UPDATE) {
            if (code != RESULT_OK) {
                android.util.Log.d("DrGenZ", "In-app update result: " + code);
            }
            return;
        }
        if (r != REQ_GOOGLE_SPEECH) return;
        if (r != REQ_GOOGLE_SPEECH) return;
        if (code == RESULT_OK && data != null) {
            ArrayList<String> values = data.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS);
            if (values != null && !values.isEmpty()) {
                String primary = VoiceHelper.normalizeSearchQuery(values.get(0));
                if (pendingVoiceTargetBox != null) {
                    EditText target = pendingVoiceTargetBox;
                    pendingVoiceTargetBox = null;
                    if (!primary.isEmpty()) target.setText(primary);
                    return;
                }
                voiceCandidates = new ArrayList<>(values);
                if (!primary.isEmpty()) {
                    handleRecognizedVoice(primary);
                    return;
                }
            }
            pendingVoiceTargetBox = null;
            toast("Nothing heard. Please try again, or type and search.");
            askSay("I did not catch that. Please try again, or type and search.");
        }
        voiceCandidates = Collections.emptyList();
        followVoice = false;   // cancelled or nothing heard: the next question must not be taken as the answer to "which form?"
    }

    void shell(String name) {
        screenKind = 1; activeGuideWebView = null; priceBox = null; priceRun = null; priceList = null; medVoiceBox = null; medVoiceRun = null; medList = null; syncBack();
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(navy); root.setFocusableInTouchMode(true);
        LinearLayout head = new LinearLayout(this); head.setOrientation(LinearLayout.VERTICAL);
        head.setPadding(dp(8), dp(6), dp(8), dp(6)); head.setBackgroundColor(navy);
        title = tv(name, 19); title.setTextColor(Color.WHITE); title.setTypeface(null, 1); title.setGravity(Gravity.CENTER);
        title.setPadding(dp(4), dp(8), dp(4), dp(8)); head.addView(title);
        root.addView(head);
        ScrollView sv = new ScrollView(this); sv.setBackgroundColor(getColor(R.color.paper)); sv.setFillViewport(true); sv.setClipToPadding(false);
        body = new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL); body.setPadding(dp(14), dp(10), dp(14), dp(36));
        body.setClipToPadding(false); body.setClipChildren(false);
        sv.addView(body);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));

        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(root, (view, windowInsets) -> {
            androidx.core.graphics.Insets bars = windowInsets.getInsets(
                    androidx.core.view.WindowInsetsCompat.Type.systemBars()
                    | androidx.core.view.WindowInsetsCompat.Type.displayCutout());
            androidx.core.graphics.Insets ime = windowInsets.getInsets(androidx.core.view.WindowInsetsCompat.Type.ime());
            view.setPadding(bars.left, bars.top, bars.right, ime.bottom);
            sv.setPadding(sv.getPaddingLeft(), sv.getPaddingTop(), sv.getPaddingRight(), bars.bottom + dp(32));
            return androidx.core.view.WindowInsetsCompat.CONSUMED;
        });
        setContentView(root);
    }

    TextView miniAction(String glyph, String label, View.OnClickListener click) {
        TextView t = new TextView(this);
        t.setText(glyph + " " + label);
        t.setTextSize(isTvDevice() ? 14 : 11);
        t.setTypeface(null, android.graphics.Typeface.BOLD);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(10), dp(4), dp(10), dp(4));
        t.setFocusable(true);
        t.setClickable(true);
        boolean isDetails = label.equalsIgnoreCase("Details");
        if (isDetails) {
            t.setBackgroundResource(R.drawable.bg_btn_outline_teal);
            t.setTextColor(getColor(R.color.brand_teal_accent));
        } else {
            t.setBackgroundResource(R.drawable.bg_btn_tonal_action);
            t.setTextColor(getColor(R.color.price_emerald_text));
        }
        t.setOnClickListener(click);
        return t;
    }

    View compactRow(String titleText, String line1, String line2, View.OnClickListener open, View... actions) {
        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams outerLp = new LinearLayout.LayoutParams(-1, -2);
        outerLp.setMargins(dp(10), dp(5), dp(10), dp(5));
        outer.setLayoutParams(outerLp);
        outer.setPadding(dp(12), dp(10), dp(12), dp(10));
        outer.setBackgroundResource(R.drawable.bg_med_card);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(0, 0, dp(8), 0);

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);

        TextView a = tv(titleText, 15);
        a.setTypeface(null, 1);
        a.setTextColor(getColor(R.color.text_primary));
        titleRow.addView(a);

        int tier = BrandTierRanker.getBrandTier(titleText);
        if (tier >= 1 && tier <= 3) {
            TextView badge = new TextView(this);
            badge.setText("TOP BRAND");
            badge.setTextSize(9);
            badge.setTypeface(null, android.graphics.Typeface.BOLD);
            badge.setTextColor(getColor(R.color.brand_teal_accent));
            GradientDrawable badgeBg = new GradientDrawable();
            badgeBg.setColor(getColor(R.color.brand_teal_container));
            badgeBg.setCornerRadius(dp(4));
            badge.setBackground(badgeBg);
            badge.setPadding(dp(5), dp(1), dp(5), dp(1));
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-2, -2);
            blp.setMarginStart(dp(6));
            badge.setLayoutParams(blp);
            titleRow.addView(badge);
        }
        info.addView(titleRow);

        if (line1 != null && !line1.isEmpty()) {
            TextView l1 = tv(line1, 13);
            l1.setTextColor(getColor(R.color.price_emerald_text));
            l1.setTypeface(null, 1);
            info.addView(l1);
        }
        if (line2 != null && !line2.isEmpty()) {
            TextView l2 = tv(line2, 12);
            l2.setTextColor(getColor(R.color.text_muted));
            info.addView(l2);
        }
        row.addView(info, new LinearLayout.LayoutParams(0, -2, 1));

        LinearLayout acts = new LinearLayout(this);
        acts.setOrientation(LinearLayout.HORIZONTAL);
        acts.setGravity(Gravity.CENTER_VERTICAL);
        for (int i = 0; i < actions.length; i++) {
            View v = actions[i];
            LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                -2,
                dp(isTvDevice() ? 44 : 36)
            );
            if (i > 0) {
                alp.setMarginStart(dp(8)); // 8dp gap between Details and Speak / Cheaper pills!
            }
            acts.addView(v, alp);
        }
        row.addView(acts);
        row.setFocusable(true);
        row.setOnClickListener(open);
        outer.addView(row);
        return outer;
    }

    View menuTile(String icon, String label, int color, int textColor, View.OnClickListener l) {
        LinearLayout t = new LinearLayout(this); t.setOrientation(LinearLayout.VERTICAL); t.setGravity(Gravity.CENTER);
        t.setMinimumHeight(dp(isPhone() ? 104 : 118));
        t.setPadding(dp(10), dp(12), dp(10), dp(12));
        GradientDrawable g = new GradientDrawable(); g.setColor(color); g.setCornerRadius(dp(16)); g.setStroke(dp(1), 0xFFDCE5EF);
        android.graphics.drawable.RippleDrawable rp = new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x220F172A), g, null);
        t.setBackground(new android.graphics.drawable.InsetDrawable(rp, dp(4), dp(4), dp(4), dp(4))); t.setElevation(dp(2));
        TextView ic = new TextView(this); ic.setText(icon); ic.setTextSize(30); ic.setGravity(Gravity.CENTER); ic.setPadding(0, 0, 0, dp(4));
        TextView tx = new TextView(this); tx.setText(label); tx.setTypeface(null, android.graphics.Typeface.BOLD); tx.setTextColor(textColor); tx.setGravity(Gravity.CENTER);
        tx.setMaxLines(2); tx.setMinLines(2); tx.setPadding(dp(4), 0, dp(4), 0);
        tx.setAutoSizeTextTypeUniformWithConfiguration(11, isTvDevice() ? 22 : 15, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        if (isTvDevice()) { ic.setTextSize(44); }
        t.addView(ic); t.addView(tx, new LinearLayout.LayoutParams(-1, -2)); t.setClickable(true); t.setFocusable(true); t.setOnClickListener(l);
        t.setOnFocusChangeListener((view, focused) -> {
            GradientDrawable state = new GradientDrawable();
            state.setColor(color); state.setCornerRadius(dp(16)); state.setStroke(dp(focused ? 4 : 1), focused ? Color.WHITE : 0xFFDCE5EF); t.setBackground(state);
        });
        return t;
    }

    // ---------------- Background Search Execution ----------------
    /** One background thread; an error inside a task is logged instead of taking the whole app down. */
    static final class SafeExec extends java.util.concurrent.ThreadPoolExecutor {
        SafeExec() { super(1, 1, 0L, java.util.concurrent.TimeUnit.MILLISECONDS, new java.util.concurrent.LinkedBlockingQueue<Runnable>()); }
        @Override public void execute(final Runnable r) {
            super.execute(() -> {
                try { r.run(); } catch (Throwable t) { android.util.Log.e("DrGenZ", "Background task failed", t); }
            });
        }
    }
    final java.util.concurrent.ExecutorService catalogExec = new SafeExec();
    final java.util.concurrent.ExecutorService priceExec = new SafeExec();

    void postUi(final Runnable action) {
        runOnUiThread(() -> {
            try { action.run(); }
            catch (Throwable t) {
                android.util.Log.e("DrGenZ", "UI update failed", t);
                try { toast("Something went wrong. Please try again."); } catch (Throwable ignored) { }
            }
        });
    }

    void addRowsPaged(final LinearLayout list, final List<java.util.function.Supplier<View>> rows) {
        final int[] shown = {0};
        final Button more = btn("Show Next 5 Brands →");
        more.setLayoutParams(mlp());
        final Runnable add = () -> {
            list.removeView(more);
            int to = Math.min(rows.size(), shown[0] + 5);
            for (int i = shown[0]; i < to; i++) list.addView(rows.get(i).get());
            shown[0] = to;
            if (shown[0] < rows.size()) {
                more.setText("Show Next 5 Brands (" + (shown[0] + 1) + "–" + Math.min(rows.size(), shown[0] + 5) + ") →");
                list.addView(more);
            }
        };
        more.setOnClickListener(v -> add.run());
        add.run();
    }

    static final class ListRow {
        final String text; final java.util.function.Supplier<View> view;
        ListRow(String text, java.util.function.Supplier<View> view) { this.text = text; this.view = view; }
    }

    void showIndianList(LinearLayout list, String query, List<Map<String, String>> res, List<PriceItem> extra) {
        list.removeAllViews();
        List<ListRow> all = new ArrayList<>();
        Set<String> have = new HashSet<>();
        for (final Map<String, String> m : res) {
            have.add(PriceLogic.norm(nz(m.get("name"))));
            all.add(new ListRow(nz(m.get("name")), () -> indianRow(m)));
        }
        if (extra != null) for (final PriceItem it : extra) {
            if (!have.add(it.key)) continue;
            all.add(new ListRow(it.name + " " + it.pack, () -> priceListRow(it, true)));
            if (all.size() >= 200) break;
        }
        if (all.isEmpty()) { list.addView(tv("No catalogue matches found for \"" + query + "\".", 15)); return; }
        final String q = query == null ? "" : query.toLowerCase(Locale.ROOT).trim();
        all.sort((r1, r2) -> {
            int f1 = MedOrder.formRank(r1.text), f2 = MedOrder.formRank(r2.text);
            if (f1 != f2) return Integer.compare(f1, f2);
            String k1 = PriceLogic.norm(r1.text), k2 = PriceLogic.norm(r2.text);
            int s1 = BrandTierRanker.computeRankScore(k1, "", q, k1.contains(q));
            int s2 = BrandTierRanker.computeRankScore(k2, "", q, k2.contains(q));
            if (s1 != s2) return Integer.compare(s1, s2);
            return k1.compareTo(k2);
        });
        list.addView(tv("Found " + all.size() + " matches. Top blockbuster brands shown first (5 at a time). Tap Show Next 5 Brands for more.", 13));
        List<java.util.function.Supplier<View>> rows = new ArrayList<>();
        for (ListRow r : all) rows.add(r.view);
        addRowsPaged(list, rows);
    }

    View indianRow(final Map<String, String> m) {
        final String name = nz(m.get("name"));
        String ther = nz(m.get("Therapeutic Class"));
        List<String> useList = new ArrayList<>();
        for (int i = 0; i < 2; i++) { String u = nz(m.get("use" + i)); if (!u.isEmpty() && !useList.contains(u)) useList.add(u); }
        String line1 = !useList.isEmpty() ? "Used for: " + String.join(", ", useList) : (ther.isEmpty() ? "" : "Therapeutic: " + ther);
        String action = nz(m.get("Action Class"));
        String chem = nz(m.get("Chemical Class"));
        String line2 = (!useList.isEmpty() && !ther.isEmpty() ? "Therapeutic: " + ther + " · " : "")
                + (!action.isEmpty() ? "Action: " + MedCondition.groupLabel(action) : "") + (!chem.isEmpty() ? " · Chemical: " + chem : "");
        View.OnClickListener open = v -> indianCardAsync(m);
        return compactRow(name, line1, line2, open, miniAction("👁", "Details", open));
    }

    View priceListRow(final PriceItem it, final boolean showAdvice) {
        View.OnClickListener open = v -> priceCardAsync(it, showAdvice);
        return compactRow(it.name, PriceLogic.listLine(it), it.maker.isEmpty() ? "" : "Manufacturer: " + it.maker, open,
                miniAction("👁", "Details", open), miniAction("💸", "Cheaper", v -> priceCheaperAsync(it)));
    }

    /** Details of a medicine chosen on the Indian Medical Database screen: the same card as the Prices screen. */
    void indianCardAsync(final Map<String, String> m) { openCard(nz(m.get("name")), m, null); }

    /** Catalogue record whose name is exactly this name (uses, side effects, classes), or null. Call on a background thread. */
    Map<String, String> exactRecord(String name) {
        String want = PriceLogic.norm(name);
        if (want.isEmpty()) return null;
        try {
            for (Map<String, String> r : MedicineCatalog.search(this, name.trim(), 100))
                if (PriceLogic.norm(nz(r.get("name"))).equals(want)) return r;
        } catch (Throwable ignored) { }
        return null;
    }

    /**
     * THE details card, used by both screens, the voice assistant and the choose lists. Whichever half the caller already has
     * (catalogue record and/or price listing), the other half is looked up here, so the card always shows: what it is used for,
     * chemical composition, side effects, classes, price, pack and manufacturer.
     */
    void openCard(final String name, final Map<String, String> rec0, final PriceItem p0) {
        askWarmTts();
        VoiceHelper.recordUsage(this, name);
        trackLookupForInAppReview();
        catalogExec.execute(() -> {
            Map<String, String> rec = rec0; PriceItem p = p0; int same = 0; double lo = 0, hi = 0;
            try {
                if (rec == null) rec = exactRecord(name);
                if (p == null) {
                    String norm = PriceLogic.norm(name);
                    Map<String, List<PriceItem>> pm = PriceCatalog.lookup(this, Collections.singleton(norm), null);   // null when the scan failed
                    if (pm != null) p = MedList.pick(pm.get(norm));
                }
                if (p != null) { double[] sn = PriceCatalog.sameName(this, p); same = (int) sn[0]; lo = sn[1]; hi = sn[2]; }
            } catch (Throwable ignored) { }
            final String compSrc = (p != null && !nz(p.comp).isEmpty()) ? p.comp : name;
            final List<ClinicalMonograph.Entry> monographs = ClinicalMonograph.lookupForMedicine(this, p != null ? p.comp : "", name);
            final String comboWarning = BannedCombinations.getComboWarningText(this, compSrc);
            final MedCard.Card card = MedCard.build(name, rec, p, same, lo, hi, MED_DISCLAIMER, PriceLogic.PRICE_DISCLAIMER, monographs, comboWarning);
            postUi(() -> { if (!isFinishing() && !isDestroyed()) medicineCard(card); });
        });
    }

    void catalogSearchAsync(final String query, final int limit, final java.util.function.Consumer<List<Map<String, String>>> done) {
        catalogExec.execute(() -> {
            List<Map<String, String>> r = new ArrayList<>();
            try {
                r = MedicineCatalog.search(MainActivity.this, query, limit);
                r = MedOrder.tabletsFirst(r, m -> nz(m.get("name")));
                if (r.size() > limit) r = new ArrayList<>(r.subList(0, limit));
            } catch (Throwable ignored) { }
            final List<Map<String, String>> fr = r;
            postUi(() -> { if (!isFinishing() && !isDestroyed()) done.accept(fr); });
        });
    }

    Button typeAndAskButton(final int db, final EditText q) {
        Button b = btn("Type and Ask"); b.setLayoutParams(mlp());
        b.setOnClickListener(v -> typeAndAsk(db, q)); return b;
    }

    void typeAndAsk(int db, EditText q) {
        String t = q.getText().toString().trim();
        if (t.length() < 3) { toast("Please type at least 3 letters."); return; }
        voiceCandidates = Collections.emptyList();
        askQuestion(db, t);
    }

    // ---------------- Voice Assistant ----------------
    static final String MED_DISCLAIMER = "The Medical Database is provided for reference only and is not actual medical advice. " + MedCondition.ADVICE;
    int medVoiceDb = 0; EditText medVoiceBox; Runnable medVoiceRun; LinearLayout medList;
    List<String> voiceCandidates = Collections.emptyList();

    View medDisclaimerView() { TextView t = tv("⚠ " + MED_DISCLAIMER, 13); t.setTextColor(0xFFB71C1C); t.setTypeface(null, 3); return t; }

    void medicineVoiceStart(int selected) {
        medVoiceDb = selected; followVoice = false; askWarmTts();
        startVoiceInput(selected == 3 ? "Ask about a medicine price, or type and search" : "Which medicine would you like to look up? Or type and search");
    }

    void startVoiceInput(String prompt) {
        askStopAudio();   // never let the microphone listen to our own voice
        if (!VoiceHelper.isVoiceRecognitionAvailable(this)) {
            toast("Google Voice Services not available on this device. Please type and search.");
            askSay("Voice recognition is not available. Please type and search.");
            return;
        }
        try {
            Intent intent = VoiceHelper.buildEnglishVoiceIntent(this, prompt);
            startActivityForResult(intent, REQ_GOOGLE_SPEECH);
        } catch (ActivityNotFoundException ex) {
            toast("Voice recognition is not available on this device. Please type and search.");
            askSay("Voice recognition is not available. Please type and search.");
        }
    }

    void handleRecognizedVoice(String spoken) {
        if (followVoice) {
            followVoice = false;
            String said = nz(spoken).toLowerCase(Locale.ROOT);
            String f = MedCondition.parseForm(said);
            if (f.isEmpty() && voiceCandidates != null) {
                for (String cand : voiceCandidates) {
                    String cf = MedCondition.parseForm(nz(cand).toLowerCase(Locale.ROOT));
                    if (!cf.isEmpty()) { f = cf; break; }
                }
            }
            if (followHint == 3) {
                if (!f.isEmpty()) pickForm(f, MedForms.LABELS.containsKey(f) ? MedForms.LABELS.get(f) : f);
                else if (said.matches(".*\\b(all|any|every|both|either|whatever|no preference|doesn't matter|does not matter)\\b.*")) pickForm("", "");
                else { followVoice = false; toast("Heard: \"" + said + "\". Please choose a form."); askSay("Please choose a medicine form."); }
                return;
            }
            if (!f.isEmpty()) chooseForm(followConds, followHint, f);
            else if (said.matches(".*\\b(all|any|every|both|either|whatever|no preference|doesn't matter|does not matter)\\b.*")) chooseForm(followConds, followHint, "");
            else { toast("Heard: \"" + said + "\". Please choose a form."); askSay("Please choose a medicine form."); }
            return;
        }
        askQuestion(medVoiceDb, spoken);
    }

    static final HashSet<String> MED_VOICE_STOP = new HashSet<>(Arrays.asList("tell","me","about","what","is","are","whats","what's","the","a","an","of","for","on","in","info","information","details","detail","give","show","search","find","look","up","lookup","please","medicine","medicines","drug","drugs","tablet","tablets","capsule","capsules","syrup","injection","uses","use","used","side","effects","effect","dose","dosage","how","does","do","work","works","can","you","i","want","to","know","need","and","it","its","this","that","by","with","explain","describe","any"));

    String medVoiceTerm(String spoken) {
        String x = nz(spoken).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9 '-]", " ");
        StringBuilder b = new StringBuilder();
        for (String w : x.split("\\s+")) { if (w.isEmpty() || MED_VOICE_STOP.contains(w)) continue; if (b.length() > 0) b.append(' '); b.append(w); }
        return b.toString().trim();
    }

    void medicineVoiceAnswer(final int selected, final String spoken) {
        if (selected == 3) { priceVoiceAnswer(spoken); return; }
        final String term = medVoiceTerm(spoken);
        if (term.length() < 3) { toast("Heard: \"" + nz(spoken) + "\". Please say a medicine name, or type and search."); askSay("Sorry, I could not catch a medicine name. Please try again, or type and search."); return; }
        if (medVoiceBox != null) medVoiceBox.setText(term);
        if (medList != null) {
            medList.removeAllViews();
            medList.addView(tv("Searching Indian medicine catalogue…", 14));
        }
        final List<String> fallbacks = new ArrayList<>(voiceCandidates);
        schedulePleaseWaitSpeech();
        catalogSearchAsync(term, 100, res0 -> {
            final List<Map<String, String>> initialRes = res0 == null ? new ArrayList<>() : res0;
            priceExec.execute(() -> {
                String matchedTerm = term;
                List<Map<String, String>> res = initialRes;
                Set<String> keys = new HashSet<>();
                for (Map<String, String> m : res) keys.add(PriceLogic.norm(nz(m.get("name"))));
                Map<String, List<PriceItem>> pm = PriceCatalog.lookup(this, keys, null);
                List<PriceItem> extra = PriceCatalog.searchAllSmart(this, matchedTerm, "", 0, 5000, null);

                // Try remaining voice recognition candidates (up to 5) if primary had 0 hits
                if (res.isEmpty() && (extra == null || extra.isEmpty())) {
                    for (String cand : fallbacks) {
                        String alt = medVoiceTerm(cand);
                        if (alt.length() < 3 || alt.equals(matchedTerm)) continue;
                        List<Map<String, String>> altRes = new ArrayList<>();
                        try {
                            altRes = MedicineCatalog.search(MainActivity.this, alt, 100);
                            altRes = MedOrder.tabletsFirst(altRes, m -> nz(m.get("name")));
                        } catch (Throwable ignored) { }
                        List<PriceItem> altExtra = altRes.size() < 10 ? PriceCatalog.searchAllSmart(this, alt, "", 0, 5000, null) : null;
                        if (!altRes.isEmpty() || (altExtra != null && !altExtra.isEmpty())) {
                            matchedTerm = alt;
                            res = altRes;
                            extra = altExtra;
                            keys.clear();
                            for (Map<String, String> m : res) keys.add(PriceLogic.norm(nz(m.get("name"))));
                            pm = PriceCatalog.lookup(this, keys, null);
                            break;
                        }
                    }
                }

                final String fTerm = matchedTerm;
                final List<Map<String, String>> fRes = res;
                final Map<String, List<PriceItem>> fPm = pm;
                final List<PriceItem> fExtra = extra;
                postUi(() -> { cancelPleaseWaitSpeech(); if (!isFinishing() && !isDestroyed()) medicineVoiceSpeak(fTerm, fRes, fPm, fExtra); });
            });
        });
    }

    static final class Hit {
        final Map<String, String> m; final PriceItem p;
        Hit(Map<String, String> m, PriceItem p) { this.m = m; this.p = p; }
    }

    void medicineVoiceSpeak(String term, List<Map<String, String>> res, final Map<String, List<PriceItem>> pm, List<PriceItem> extra) {
        List<Hit> found = new ArrayList<>();
        Set<String> have = new HashSet<>();
        if (res != null) for (Map<String, String> r : res) { found.add(new Hit(r, null)); have.add(PriceLogic.norm(nz(r.get("name")))); }
        if (extra != null) for (PriceItem it : extra) { if (have.add(it.key)) found.add(new Hit(null, it)); }
        final Map<String, List<PriceItem>> prices = pm;
        final String q = term == null ? "" : term.toLowerCase(Locale.ROOT).trim();
        found.sort((h1, h2) -> {
            String name1 = h1.p != null ? h1.p.name : nz(h1.m.get("name"));
            String pack1 = h1.p != null ? h1.p.pack : "";
            String maker1 = h1.p != null ? h1.p.maker : "";
            String name2 = h2.p != null ? h2.p.name : nz(h2.m.get("name"));
            String pack2 = h2.p != null ? h2.p.pack : "";
            String maker2 = h2.p != null ? h2.p.maker : "";
            if (maker1.isEmpty() && prices != null) {
                PriceItem pi1 = MedList.pick(prices.get(PriceLogic.norm(name1)));
                if (pi1 != null) { maker1 = pi1.maker; if (pack1.isEmpty()) pack1 = pi1.pack; }
            }
            if (maker2.isEmpty() && prices != null) {
                PriceItem pi2 = MedList.pick(prices.get(PriceLogic.norm(name2)));
                if (pi2 != null) { maker2 = pi2.maker; if (pack2.isEmpty()) pack2 = pi2.pack; }
            }
            int f1 = MedOrder.formRank(name1 + " " + pack1), f2 = MedOrder.formRank(name2 + " " + pack2);
            if (f1 != f2) return Integer.compare(f1, f2);
            String k1 = PriceLogic.norm(name1), k2 = PriceLogic.norm(name2);
            int s1 = BrandTierRanker.computeRankScore(k1, maker1, q, k1.contains(q));
            int s2 = BrandTierRanker.computeRankScore(k2, maker2, q, k2.contains(q));
            if (s1 != s2) return Integer.compare(s1, s2);
            return k1.compareTo(k2);
        });
        if (medList != null) {
            if (medVoiceBox != null) medVoiceBox.setText(term);
            showIndianList(medList, term, res == null ? new ArrayList<>() : res, extra);
            if (found.isEmpty()) {
                askSay("I could not find " + MedSpeech.speakable(term) + " in the Indian Medical Database. Please check the spelling or type and search.");
            } else {
                StringBuilder say = new StringBuilder("Found " + found.size() + " matches for " + MedSpeech.speakable(term) + ". Top options include ");
                for (int i = 0; i < Math.min(2, found.size()); i++) {
                    if (i > 0) say.append(" and ");
                    Hit h = found.get(i);
                    String nm = h.p != null ? h.p.name : nz(h.m.get("name"));
                    say.append(MedSpeech.speakable(nm));
                    if (h.p != null) {
                        say.append(" at ").append(PriceLogic.speakRupees(h.p.mrp));
                    } else if (prices != null) {
                        PriceItem pi = MedList.pick(prices.get(PriceLogic.norm(nm)));
                        if (pi != null) say.append(" at ").append(PriceLogic.speakRupees(pi.mrp));
                    }
                }
                say.append(". Tap Details on any card.");
                askSay(say.toString());
            }
            return;
        }
        showHits(term, found, pm, !MedCondition.parseForm(q).isEmpty());
    }

    void openHit(Hit h) {
        if (h.p != null) openCard(h.p.name, null, h.p);
        else openCard(nz(h.m.get("name")), h.m, null);
    }

    /**
     * The ONE answer flow for a medicine name, spoken or typed, on both screens: nothing found -> say so; exactly one match ->
     * its card straight away; several -> a list to choose from (tablets and capsules first), and the chosen one opens its card.
     */
    void showHits(final String term, final List<Hit> hits, final Map<String, List<PriceItem>> pm, boolean formGiven) {
        if (!formGiven && hits.size() > 1) {
            List<String> names = new ArrayList<>();
            for (Hit h : hits) names.add(h.p != null ? h.p.name : nz(h.m.get("name")));
            Map<String, String> forms = MedForms.found(names);
            if (forms.size() > 1) { promptForm(term, hits, pm, forms); return; }   // "Which form: tablet, syrup ...?"
        }
        showHitList(term, hits, pm);
    }

    // The question "Which form would you like?" for a medicine name: same on the Medical Database and Prices screens.
    List<Hit> pendingHits; Map<String, List<PriceItem>> pendingPm; String pendingTerm = "";

    void promptForm(final String term, final List<Hit> hits, final Map<String, List<PriceItem>> pm, Map<String, String> forms) {
        askWarmTts();
        pendingHits = hits; pendingPm = pm; pendingTerm = term;
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(dp(16), dp(10), dp(16), dp(10));
        TextView head = tv("Which form would you like for " + term + "?", 16); head.setTypeface(null, 1); box.addView(head);
        for (Map.Entry<String, String> e : forms.entrySet()) {
            final String key = e.getKey(), label = e.getValue();
            Button b = btn(label); b.setLayoutParams(mlp());
            b.setOnClickListener(v -> pickForm(key, label));
            box.addView(b);
        }
        Button all = btn("All forms (" + hits.size() + " medicines)"); all.setLayoutParams(mlp());
        all.setOnClickListener(v -> pickForm("", ""));
        box.addView(all);
        Button mic = voiceBtn("Say the form"); mic.setLayoutParams(mlp());
        mic.setOnClickListener(v -> { followHint = 3; followVoice = true; startVoiceInput("Say syrup, tablet or injection for " + term); });
        box.addView(mic);
        ScrollView sv = new ScrollView(this); sv.addView(box);
        showDlg(new AlertDialog.Builder(this).setTitle("Select form: " + term).setView(sv).setPositiveButton("Close", null), true);
        askSay("Which form would you like for " + term + "? Say tablet, syrup, or injection.");
    }

    /** The person chose a form ("" = all forms): show only those medicines. */
    void pickForm(String key, String label) {
        askStopAudio();
        if (followDialog != null) { try { followDialog.dismiss(); } catch (Throwable ignored) { } followDialog = null; }
        followVoice = false;
        List<Hit> all = pendingHits; Map<String, List<PriceItem>> pm = pendingPm; String term = pendingTerm;
        if (all == null) return;
        List<Hit> use = new ArrayList<>();
        for (Hit h : all) if (MedForms.matches(h.p != null ? h.p.name : nz(h.m.get("name")), key)) use.add(h);
        showHitList(label.isEmpty() ? term : term + " (" + label + ")", use.isEmpty() ? all : use, pm);
    }

    void showHitList(final String term, final List<Hit> hits, final Map<String, List<PriceItem>> pm) {
        if (hits.isEmpty()) {
            String msg = "I could not find " + term + " in the Indian Medical Database. Please check the spelling, try the active ingredient, or type and search.";
            showDlg(new AlertDialog.Builder(this).setTitle("Indian Medical Database").setMessage(msg + "  " + MED_DISCLAIMER).setPositiveButton("Close", null), false);
            askSay(msg + " " + MED_DISCLAIMER); return;
        }
        if (hits.size() == 1) { openHit(hits.get(0)); return; }
        LinearLayout choices = new LinearLayout(this); choices.setOrientation(LinearLayout.VERTICAL);
        choices.addView(tv("Select a medicine to see what it is used for, its chemical composition, side effects and price.", 14));
        List<java.util.function.Supplier<View>> choiceRows = new ArrayList<>();
        for (final Hit hit : hits) {
            final String nm = hit.p != null ? hit.p.name : nz(hit.m.get("name"));
            String meta;
            if (hit.p != null) meta = PriceLogic.listLine(hit.p);
            else {
                PriceItem pi = pm == null ? null : MedList.pick(pm.get(PriceLogic.norm(nm)));
                String ther = nz(hit.m.get("Therapeutic Class"));
                meta = (ther.isEmpty() ? "" : ther) + (pi == null ? "" : (ther.isEmpty() ? "" : " · ") + PriceLogic.listLine(pi));
            }
            final String line2 = hit.p != null && !hit.p.maker.isEmpty() ? "Manufacturer: " + hit.p.maker : "";
            final View.OnClickListener open = v -> openHit(hit);
            if (hit.p != null) {   // price listings keep their "Cheaper" button, as on the Prices screen
                final PriceItem ref = hit.p;
                choiceRows.add(() -> compactRow(nm, meta, line2, open, miniAction("👁", "Details", open), miniAction("💸", "Cheaper", v -> priceCheaperAsync(ref))));
            } else {
                choiceRows.add(() -> compactRow(nm, meta, line2, open, miniAction("👁", "Details", open)));
            }
        }
        addRowsPaged(choices, choiceRows);
        ScrollView sv = new ScrollView(this); sv.addView(choices);
        showDlg(new AlertDialog.Builder(this).setTitle("Choose a medicine").setView(sv).setPositiveButton("Close", null), false);
        askSay("I found " + hits.size() + " matching medicines. Please select one from the list.");
    }

    // ---------------- Indian Medicine Prices Screen ----------------
    EditText priceBox; Runnable priceRun; LinearLayout priceList;
    static final String[] PRICE_FORM_LABELS = new String[]{"All forms", "Tablets & capsules", "Syrups & liquids", "Injections", "Drops (eye / ear)", "Creams & ointments", "Inhalers & respules"};
    static final String[] PRICE_FORM_KEYS = new String[]{"", "tablet", "syrup", "injection", "drop", "cream", "inhaler"};

    void pricesScreen() {
        shell("Indian Medicine Prices");
        body.addView(tv("Indian Medicine Prices — Search by brand name, salt composition or generic name.", 14));
        body.addView(tv("• Tablet and capsule products are shown first. Tap 💸 Cheaper to view lower-cost alternatives with the same composition.", 14));
        final EditText q = input("Search medicine / brand (3+ letters)"); body.addView(q);
        body.addView(typeAndAskButton(3, q));
        body.addView(tv("Form", 13));
        final Spinner form = new Spinner(this);
        form.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, PRICE_FORM_LABELS)); body.addView(form);
        body.addView(tv("Sort by", 13));
        final Spinner sort = new Spinner(this);
        sort.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{"Best match", "Price: low to high", "Price: high to low", "Name A to Z"})); body.addView(sort);
        final EditText max = input("Maximum price in ₹ (optional)");
        max.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL); body.addView(max);
        Button mic = voiceBtn("Voice Assistant: ask about a price"); body.addView(mic); mic.setOnClickListener(v -> medicineVoiceStart(3));
        final LinearLayout list = new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL); body.addView(list);
        priceList = list;

        final java.util.concurrent.atomic.AtomicBoolean[] current = {new java.util.concurrent.atomic.AtomicBoolean(true)};
        final Runnable run = () -> {
            list.removeAllViews();
            final String query = q.getText().toString().trim();
            if (query.length() < 3) { list.addView(tv("Enter at least 3 letters.", 15)); return; }
            double mx = 0;
            try { String t = max.getText().toString().trim(); if (!t.isEmpty()) mx = Double.parseDouble(t); }
            catch (NumberFormatException e) { toast("Maximum price must be a number"); return; }
            final double maxP = mx;
            final String f = PRICE_FORM_KEYS[Math.max(0, Math.min(PRICE_FORM_KEYS.length - 1, form.getSelectedItemPosition()))];
            final int mode = sort.getSelectedItemPosition();
            current[0].set(true);
            final java.util.concurrent.atomic.AtomicBoolean cancel = new java.util.concurrent.atomic.AtomicBoolean(false);
            current[0] = cancel;
            list.addView(tv("Searching prices…", 14));
            priceExec.execute(() -> {
                List<PriceItem> res = PriceCatalog.search(this, query, f, maxP, 3000);
                if ((res == null || res.size() < 25) && !cancel.get()) {
                    List<PriceItem> smart = PriceCatalog.searchAllSmart(this, query, f, maxP, 3000, cancel);
                    if (smart != null && !smart.isEmpty()) {
                        Set<String> seen = new HashSet<>();
                        List<PriceItem> merged = new ArrayList<>();
                        if (res != null) {
                            for (PriceItem it : res) { seen.add(it.key + "|" + it.pack + "|" + it.mrp); merged.add(it); }
                        }
                        for (PriceItem it : smart) {
                            if (seen.add(it.key + "|" + it.pack + "|" + it.mrp)) merged.add(it);
                        }
                        res = merged;
                    }
                }
                final boolean failed = res == null;
                final List<PriceItem> fres = failed ? new ArrayList<>() : PriceLogic.sort(res, mode);
                postUi(() -> {
                    if (isFinishing() || isDestroyed() || cancel.get()) return;
                    if (failed) { list.removeAllViews(); list.addView(tv("Could not read price list.", 15)); return; }
                    showPriceResults(list, fres, query);
                });
            });
        };
        q.setOnEditorActionListener((v, a, e) -> { typeAndAsk(3, q); return true; });
        max.setOnEditorActionListener((v, a, e) -> { run.run(); return true; });
        AdapterView.OnItemSelectedListener refresh = new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) { if (list.getChildCount() > 0) run.run(); }
            @Override public void onNothingSelected(AdapterView<?> parent) { }
        };
        form.setOnItemSelectedListener(refresh); sort.setOnItemSelectedListener(refresh);
        medVoiceDb = 3; priceBox = q; priceRun = run;
        Button back = secondaryBtn("Back to Main Screen"); body.addView(back); back.setOnClickListener(v -> showHome());
    }

    void showPriceResults(LinearLayout list, List<PriceItem> res, String query) {
        list.removeAllViews();
        if (res.isEmpty()) { list.addView(tv("No prices found for \"" + query + "\".", 15)); return; }
        list.addView(tv("Showing " + res.size() + (res.size() >= 3000 ? "+" : "") + " matches. Top blockbuster brands shown first (5 at a time).", 13));
        List<java.util.function.Supplier<View>> rows = new ArrayList<>();
        for (final PriceItem it : res) {
            rows.add(() -> compactRow(it.name, PriceLogic.listLine(it), it.maker.isEmpty() ? "" : "Manufacturer: " + it.maker, v -> priceCardAsync(it, false),
                    miniAction("👁", "Details", v -> priceCardAsync(it, false)),
                    miniAction("💸", "Cheaper", v -> priceCheaperAsync(it))));
        }
        addRowsPaged(list, rows);
    }

    /** Details of a price listing: the same card as the Indian Medical Database screen (uses, composition, side effects, price). */
    void priceCardAsync(final PriceItem it, final boolean medicineScreen) { openCard(it.name, null, it); }

    void priceCheaperAsync(final PriceItem ref) {
        if (ref.comp.isEmpty()) { showCheaper(ref, new PriceLogic.CheaperFinder(ref)); return; }
        final java.util.concurrent.atomic.AtomicBoolean cancel = new java.util.concurrent.atomic.AtomicBoolean(false);
        final AlertDialog wait = new AlertDialog.Builder(this).setTitle("Cheaper options")
                .setMessage("Finding alternatives with identical composition…")
                .setNegativeButton("Cancel", (d, w) -> cancel.set(true)).setOnCancelListener(d -> cancel.set(true)).create();
        wait.setCanceledOnTouchOutside(false);
        wait.show();
        priceExec.execute(() -> {
            final PriceLogic.CheaperFinder f = PriceCatalog.cheaper(this, ref, cancel);
            postUi(() -> {
                try { wait.dismiss(); } catch (Throwable ignored) { }
                if (cancel.get() || isFinishing() || isDestroyed()) return;
                if (f == null) toast("The price list could not be read completely. Please try again.");
                else showCheaper(ref, f);
            });
        });
    }

    void showCheaper(PriceItem ref, PriceLogic.CheaperFinder f) {
        List<PriceItem> best = f.possible() ? f.best(50) : new ArrayList<>();
        if (best.isEmpty()) {
            String m = "No cheaper options found for " + ref.name + ".";
            answerDialog("Cheaper options", m + "  " + PriceLogic.PRICE_DISCLAIMER, m + " " + PriceLogic.PRICE_DISCLAIMER, null, 0);
            return;
        }
        String text = ref.name + ": " + PriceLogic.listLine(ref) + "  " + PriceLogic.listText(best, 5);
        String say = "Cheaper options for " + MedSpeech.speakable(ref.name) + ". " + PriceLogic.rankSpeech(best, 5, f.isPerUnit()) + ". " + PriceLogic.PRICE_DISCLAIMER;
        List<String[]> morePages = PriceLogic.morePages(best, 5, 9, f.isPerUnit(), "Cheaper than " + ref.name, PriceLogic.PRICE_DISCLAIMER, PriceLogic.PRICE_DISCLAIMER);
        answerDialog("Cheaper than " + ref.name, text + "  " + PriceLogic.PRICE_DISCLAIMER, say, morePages, 0);
    }

    void priceVoiceAnswer(final String spoken) {
        askWarmTts();
        final PriceQuery q = PriceQuery.parse(spoken);
        if (q.term.length() < 3) {
            toast("Heard: \"" + nz(spoken) + "\". Please say a medicine name or type and search, for example \"price of Dolo 650\".");
            askSay("Sorry, I could not catch a medicine name. Please try again, or type and search.");
            return;
        }
        if (priceBox != null) priceBox.setText(q.term);
        if (priceList != null) {
            priceList.removeAllViews();
            priceList.addView(tv("Searching prices…", 14));
        }
        final List<String> fallbacks = new ArrayList<>(voiceCandidates);
        schedulePleaseWaitSpeech();
        final java.util.concurrent.atomic.AtomicBoolean cancel = new java.util.concurrent.atomic.AtomicBoolean(false);
        priceExec.execute(() -> {
            PriceQuery activeQ = q;
            List<PriceItem> res = null; PriceItem ref = null; PriceLogic.CheaperFinder finder = null; PriceLogic.Ranked ranked = null; double[] same = null;
            for (int attempt = -1; attempt < fallbacks.size(); attempt++) {
                PriceQuery curQ = q;
                if (attempt >= 0) {
                    String cand = fallbacks.get(attempt);
                    curQ = PriceQuery.parse(cand);
                    if (curQ.term.length() < 3 || curQ.term.equals(q.term)) continue;
                }
                List<PriceItem> curRes;
                PriceLogic.Ranked curRanked = null;
                if (curQ.intent == PriceQuery.CHEAPEST || curQ.intent == PriceQuery.COSTLIEST) {
                    curRes = PriceCatalog.searchAllSmart(this, curQ.term, curQ.form, curQ.maxPrice, 300000, cancel);
                    if (curRes != null) curRanked = PriceLogic.rankForQuestion(curRes, curQ.intent == PriceQuery.CHEAPEST);
                } else {
                    curRes = PriceCatalog.search(this, curQ.term, curQ.form, 0, 3000);
                    if ((curRes == null || curRes.size() < 25) && !cancel.get()) {
                        List<PriceItem> smart = PriceCatalog.searchAllSmart(this, curQ.term, curQ.form, 0, 3000, cancel);
                        if (smart != null && !smart.isEmpty()) {
                            Set<String> seen = new HashSet<>();
                            List<PriceItem> merged = new ArrayList<>();
                            if (curRes != null) {
                                for (PriceItem it : curRes) { seen.add(it.key + "|" + it.pack + "|" + it.mrp); merged.add(it); }
                            }
                            for (PriceItem it : smart) {
                                if (seen.add(it.key + "|" + it.pack + "|" + it.mrp)) merged.add(it);
                            }
                            curRes = merged;
                        }
                    }
                    if (curRes != null) curRes = MedOrder.tabletsFirst(curRes, it -> it.name + " " + it.pack);
                }
                activeQ = curQ;
                res = curRes;
                ranked = curRanked;
                if (res != null && !res.isEmpty() && (ranked == null || !ranked.items.isEmpty())) break;
                if (cancel.get()) break;
            }
            if (activeQ.intent != PriceQuery.CHEAPEST && activeQ.intent != PriceQuery.COSTLIEST && res != null && !res.isEmpty()) {
                ref = res.get(0);
                if (activeQ.intent == PriceQuery.CHEAPER) { finder = PriceCatalog.cheaper(this, ref, cancel); if (finder == null) res = null; }
                else same = PriceCatalog.sameName(this, ref);
            }
            final PriceQuery fq = activeQ;
            final List<PriceItem> fres = res; final PriceItem fref = ref; final PriceLogic.CheaperFinder ffinder = finder;
            final PriceLogic.Ranked franked = ranked; final double[] fsame = same;
            postUi(() -> { cancelPleaseWaitSpeech(); if (!isFinishing() && !isDestroyed()) priceVoiceSpeak(fq, fres, fref, ffinder, franked, fsame); });
        });
    }

    void priceVoiceSpeak(PriceQuery q, List<PriceItem> res, PriceItem ref, PriceLogic.CheaperFinder finder, PriceLogic.Ranked ranked, double[] same) {
        String whatSpoken = MedSpeech.speakable(q.term + (q.form.isEmpty() ? "" : " " + q.form)) + (q.maxPrice > 0 ? " under " + PriceLogic.speakRupees(q.maxPrice) : "");
        if (priceList != null) {
            if (priceBox != null) priceBox.setText(q.term);
            if (res == null) {
                priceList.removeAllViews();
                priceList.addView(tv("Could not read price list.", 15));
                askSay("The price list could not be read completely. Please try again.");
                return;
            }
            if (res.isEmpty() || (ranked != null && ranked.items.isEmpty())) {
                priceList.removeAllViews();
                priceList.addView(tv("No prices found for \"" + q.term + "\".", 15));
                askSay("I could not find a price for " + whatSpoken + ". Please check the spelling or type and search.");
                return;
            }
            if (q.intent == PriceQuery.CHEAPEST || q.intent == PriceQuery.COSTLIEST) {
                showPriceResults(priceList, ranked.items, q.term);
                boolean cheap = q.intent == PriceQuery.CHEAPEST;
                askSay((cheap ? "The cheapest options are: " : "The most expensive options are: ")
                        + PriceLogic.rankSpeech(ranked.items, 2, ranked.perUnit) + ". Tap Details on any card.");
                return;
            }
            if (q.intent == PriceQuery.CHEAPER) {
                List<PriceItem> best = finder != null && finder.possible() ? finder.best(50) : new ArrayList<>();
                showPriceResults(priceList, best, ref.name);
                if (best.isEmpty()) {
                    askSay("No cheaper options found for " + MedSpeech.speakable(ref.name) + ".");
                } else {
                    askSay("Cheaper options for " + MedSpeech.speakable(ref.name) + " include "
                            + PriceLogic.rankSpeech(best, 2, finder.isPerUnit()) + ". Tap Details on any card.");
                }
                return;
            }
            showPriceResults(priceList, res, q.term);
            StringBuilder say = new StringBuilder("Found " + res.size() + " price matches for " + whatSpoken + ". Top options include ");
            for (int i = 0; i < Math.min(2, res.size()); i++) {
                if (i > 0) say.append(" and ");
                say.append(MedSpeech.speakable(res.get(i).name)).append(" at ").append(PriceLogic.speakRupees(res.get(i).mrp));
            }
            say.append(". Tap Details or Cheaper on any card.");
            askSay(say.toString());
            return;
        }
        if (res == null) {
            String m = "The price list could not be read completely. Please try again.";
            answerDialog("Indian Medicine Prices", m, m, null, 0);
            return;
        }
        if (res.isEmpty() || (ranked != null && ranked.items.isEmpty())) {
            String m = "I could not find a price for " + q.term + " in Indian Medicine Prices. Please check the spelling, try the active ingredient, or type and search.";
            answerDialog("Indian Medicine Prices", m, m.replace(q.term, whatSpoken), null, 0);
            return;
        }
        if (q.intent == PriceQuery.CHEAPEST || q.intent == PriceQuery.COSTLIEST) {
            boolean cheap = q.intent == PriceQuery.CHEAPEST;
            String title = (cheap ? "Cheapest: " : "Most expensive: ") + q.term;
            String text = PriceLogic.listText(ranked.items, 5) + "  " + PriceLogic.PRICE_DISCLAIMER;
            String say = (cheap ? "The cheapest are: " : "The most expensive are: ") + PriceLogic.rankSpeech(ranked.items, 5, ranked.perUnit) + ". " + PriceLogic.PRICE_DISCLAIMER;
            List<String[]> morePages = PriceLogic.morePages(ranked.items, 5, 9, ranked.perUnit, title, PriceLogic.PRICE_DISCLAIMER, PriceLogic.PRICE_DISCLAIMER);
            answerDialog(title, text, say, morePages, 0);
            return;
        }
        if (q.intent == PriceQuery.CHEAPER) { showCheaper(ref, finder); return; }

        // Same flow as the Indian Medical Database: one match opens its card, several give a list to choose from.
        List<Hit> hits = new ArrayList<>();
        for (PriceItem it : res) hits.add(new Hit(null, it));
        showHits(q.term, hits, null, !q.form.isEmpty());
    }

    static String nz(String s) { return s == null ? "" : s.trim(); }

    @Override protected void onPause() {
        super.onPause();
        if (activeGuideWebView != null) {
            try { activeGuideWebView.evaluateJavascript("if(window.pauseGuide)pauseGuide();", null); } catch (Throwable ignored) { }
        }
        askStopAudio();
    }

    @Override protected void onStop() {
        super.onStop(); cancelPleaseWaitSpeech(); askStopAudio();
    }

    @Override protected void onDestroy() {
        cancelPleaseWaitSpeech();
        try { catalogExec.shutdownNow(); } catch (Throwable ignored) { }
        try { priceExec.shutdownNow(); } catch (Throwable ignored) { }
        if (askTts != null) { try { askTts.shutdown(); } catch (Throwable ignored) { } }
        super.onDestroy();
    }
}
