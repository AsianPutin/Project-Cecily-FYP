package com.app.projectcecily;

import android.app.AlarmManager;
import android.app.DatePickerDialog;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import android.graphics.Bitmap;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;
import android.provider.Settings;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.gson.JsonObject;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class FlightTrackerActivity extends AppCompatActivity implements FlightAdapter.OnFlightActionListener {

    public static String getPairKey(Context context) {
        String uId = UserManager.getUserId(context);
        String pId = UserManager.getPartnerId(context);
        if (pId == null || pId.trim().isEmpty()) return uId;
        return uId.compareTo(pId) < 0 ? uId + "_" + pId : pId + "_" + uId;
    }

    public static String resolveIataFromCity(String text) {
        if (text == null || text.trim().isEmpty()) return "KUL";
        String clean = text.toUpperCase();
        if (clean.contains("KUCHING") || clean.contains("KCH")) return "KCH";
        if (clean.contains("KUALA LUMPUR") || clean.contains("KUL") || clean.contains("KLIA")) return "KUL";
        if (clean.contains("KOTA KINABALU") || clean.contains("BKI")) return "BKI";
        if (clean.contains("SINGAPORE") || clean.contains("SIN") || clean.contains("CHANGI")) return "SIN";
        if (clean.contains("PENANG") || clean.contains("PEN")) return "PEN";
        if (clean.length() == 3) return clean;
        return "KUL";
    }

    public static String resolveIataCityName(String iata) {
        if (iata == null || iata.trim().isEmpty()) return "Kuala Lumpur";
        String clean = iata.trim().toUpperCase();
        if ("KCH".equals(clean)) return "Kuching";
        if ("KUL".equals(clean)) return "Kuala Lumpur";
        if ("BKI".equals(clean)) return "Kota Kinabalu";
        if ("SIN".equals(clean)) return "Singapore";
        if ("PEN".equals(clean)) return "Penang";
        return clean;
    }

    private static class ParsedFlightData {
        String flightNumber;
        String airlineName = "Airline";
        String depIata = "KCH";
        String arrIata = "KUL";
        String depCity = "Kuching";
        String arrCity = "Kuala Lumpur";
        long timeMillis;

        ParsedFlightData(String flightNumber, long timeMillis) {
            this.flightNumber = flightNumber;
            this.timeMillis = timeMillis;
            this.airlineName = getAirlineNameFromCode(flightNumber);
        }
    }

    public static String getAirlineNameFromCode(String flightNum) {
        if (flightNum == null || flightNum.trim().isEmpty()) return "";
        String fn = flightNum.replaceAll("\\s+", "").toUpperCase();

        // Malaysia & Borneo Regional
        if (fn.startsWith("MH")) return "Malaysia Airlines";
        if (fn.startsWith("MY")) return "AirBorneo";
        if (fn.startsWith("AK") || fn.startsWith("D7") || fn.startsWith("QZ")) return "AirAsia";
        if (fn.startsWith("OD") || fn.startsWith("SL")) return "Batik Air";
        if (fn.startsWith("FY")) return "Firefly";

        // Singapore & Regional SEA
        if (fn.startsWith("SQ")) return "Singapore Airlines";
        if (fn.startsWith("TR")) return "Scoot";
        if (fn.startsWith("3K")) return "Jetstar Asia";
        if (fn.startsWith("JQ")) return "Jetstar Airways";
        if (fn.startsWith("FD") || fn.startsWith("XJ") || fn.startsWith("Z2")) return "AirAsia";
        if (fn.startsWith("TG")) return "Thai Airways";
        if (fn.startsWith("PG")) return "Bangkok Airways";
        if (fn.startsWith("VN")) return "Vietnam Airlines";
        if (fn.startsWith("VJ")) return "VietJet Air";
        if (fn.startsWith("PR")) return "Philippine Airlines";
        if (fn.startsWith("GA")) return "Garuda Indonesia";
        if (fn.startsWith("QG")) return "Citilink";

        // East Asia
        if (fn.startsWith("CX")) return "Cathay Pacific";
        if (fn.startsWith("NH")) return "ANA";
        if (fn.startsWith("JL")) return "Japan Airlines";
        if (fn.startsWith("CI")) return "China Airlines";
        if (fn.startsWith("BR")) return "EVA Air";
        if (fn.startsWith("JX")) return "STARLUX Airlines";
        if (fn.startsWith("CZ")) return "China Southern";
        if (fn.startsWith("MU")) return "China Eastern";
        if (fn.startsWith("CA")) return "Air China";
        if (fn.startsWith("MF")) return "XiamenAir";

        // Middle East & International
        if (fn.startsWith("EK")) return "Emirates";
        if (fn.startsWith("QR")) return "Qatar Airways";
        if (fn.startsWith("EY")) return "Etihad Airways";
        if (fn.startsWith("AA")) return "American Airlines";
        if (fn.startsWith("DL")) return "Delta Air Lines";
        if (fn.startsWith("UA")) return "United Airlines";
        if (fn.startsWith("BA")) return "British Airways";
        if (fn.startsWith("LH")) return "Lufthansa";
        if (fn.startsWith("AF")) return "Air France";
        if (fn.startsWith("KL")) return "KLM";
        if (fn.startsWith("QF")) return "Qantas";

        return "";
    }

    private FlightAdapter adapter;
    private List<FlightInfo> flightList = new ArrayList<>();
    private DatabaseReference activeRef, historyRef;
    private String userId;
    private String partnerId = "";
    private String partnerName = "Partner";
    private String partnerTimeZoneId = "";
    private String partnerAccentColor = "";
    private android.os.Handler timezoneHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private Runnable timezoneRunnable;
    private Calendar selectedDateTime = Calendar.getInstance();
    private AviationStackHelper apiHelper = new AviationStackHelper();
    
    private TextInputEditText currentEtFlight;

    private final ActivityResultLauncher<Intent> ocrLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    Uri imageUri = result.getData().getData();
                    performOcr(imageUri);
                }
            }
    );

    private final ActivityResultLauncher<Intent> cameraLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == RESULT_OK) {
                    if (result.getData() != null && result.getData().getData() != null) {
                        performOcr(result.getData().getData());
                    } else if (result.getData() != null && result.getData().getExtras() != null) {
                        Bitmap photo = (Bitmap) result.getData().getExtras().get("data");
                        if (photo != null) performOcrBitmap(photo);
                    }
                }
            }
    );

    private final ActivityResultLauncher<String> pdfPickerLauncher = registerForActivityResult(
            new ActivityResultContracts.GetContent(),
            uri -> {
                if (uri != null) {
                    processPdfItinerary(uri);
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_flight);

        View cardBannerAd = findViewById(R.id.cardBannerAd);
        View btnDismissAd = findViewById(R.id.btnDismissAd);
        TextView tvAdText = findViewById(R.id.tvAdBannerText);
        View fabAddFlight = findViewById(R.id.fabAddFlight);

        BannerAdHelper.setupBanner(this, cardBannerAd, btnDismissAd, tvAdText, () -> {
            if (fabAddFlight != null) {
                androidx.constraintlayout.widget.ConstraintLayout.LayoutParams lp =
                        (androidx.constraintlayout.widget.ConstraintLayout.LayoutParams) fabAddFlight.getLayoutParams();
                lp.bottomToTop = androidx.constraintlayout.widget.ConstraintLayout.LayoutParams.UNSET;
                lp.bottomToBottom = androidx.constraintlayout.widget.ConstraintLayout.LayoutParams.PARENT_ID;
                lp.bottomMargin = (int) (24 * getResources().getDisplayMetrics().density);
                fabAddFlight.setLayoutParams(lp);
            }
        });

        userId = UserManager.getUserId(this);
        partnerId = UserManager.getPartnerId(this);
        String pairKey = getPairKey(this);

        activeRef = FirebaseDatabase.getInstance("https://i-must-finish-this-in-2026-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference("flights").child(pairKey);
        historyRef = activeRef;

        listenForPartnerName();

        // Auto-migrate legacy single-user flights
        DatabaseReference legacyRef = FirebaseDatabase.getInstance("https://i-must-finish-this-in-2026-default-rtdb.asia-southeast1.firebasedatabase.app/").getReference("flight_history").child(userId);
        legacyRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    for (DataSnapshot ds : snapshot.getChildren()) {
                        FlightInfo oldInfo = null;
                        try {
                            oldInfo = ds.getValue(FlightInfo.class);
                        } catch (Exception ignored) {}
                        if (oldInfo != null && oldInfo.id != null) {
                            activeRef.child(oldInfo.id).setValue(oldInfo);
                        }
                    }
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });

        checkExactAlarmPermission();

        View appBarView = findViewById(R.id.appBarLayout);
        UIUtils.applyTopInsetToAppBar(appBarView);

        View toolbarView = findViewById(R.id.toolbar);
        if (toolbarView instanceof com.google.android.material.appbar.MaterialToolbar) {
            setSupportActionBar((com.google.android.material.appbar.MaterialToolbar) toolbarView);
            if (getSupportActionBar() != null) {
                getSupportActionBar().setDisplayHomeAsUpEnabled(true);
                getSupportActionBar().setTitle("Flight Tracker");
            }
        }

        RecyclerView rv = findViewById(R.id.rvFlights);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new FlightAdapter(flightList, userId, this);
        rv.setAdapter(adapter);

        View fab = findViewById(R.id.fabAddFlight);
        fab.setOnClickListener(v -> showAddOrEditFlightDialog(null));
        
        UIUtils.applyBottomMargin(fab);
        UIUtils.applyBottomPadding(rv);

        listenForPartnerProfile();
        setupHeaderTimezoneTicker();

        checkNotificationPermissions();
        checkExactAlarmPermission();
        listenForFlights();
    }

    private void setupHeaderTimezoneTicker() {
        timezoneRunnable = new Runnable() {
            @Override
            public void run() {
                updateHeaderTimezoneCard();
                timezoneHandler.postDelayed(this, 10000L);
            }
        };
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (timezoneHandler != null && timezoneRunnable != null) {
            timezoneHandler.removeCallbacks(timezoneRunnable);
        }
    }

    private void listenForPartnerProfile() {
        if (partnerId == null || partnerId.isEmpty()) {
            updateHeaderTimezoneCard();
            return;
        }

        FirebaseDatabase.getInstance("https://i-must-finish-this-in-2026-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("profiles").child(partnerId)
                .addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    String pName = snapshot.child("name").getValue(String.class);
                    if (pName != null && !pName.trim().isEmpty()) partnerName = pName.trim();

                    String pColor = snapshot.child("accentColor").getValue(String.class);
                    if (pColor != null && !pColor.trim().isEmpty()) partnerAccentColor = pColor.trim();

                    String pTz = snapshot.child("timeZone").getValue(String.class);
                    if (pTz != null && !pTz.trim().isEmpty()) partnerTimeZoneId = pTz.trim();

                    updateHeaderTimezoneCard();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void updateHeaderTimezoneCard() {
        View layoutDual = findViewById(R.id.layoutDualTimezone);
        View layoutSingle = findViewById(R.id.layoutSingleTimezone);

        if (layoutDual == null || layoutSingle == null) return;

        // My Timezone
        java.util.TimeZone myTz = java.util.TimeZone.getDefault();
        Calendar myCal = Calendar.getInstance(myTz);
        java.text.SimpleDateFormat clockFormat = new java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault());
        clockFormat.setTimeZone(myTz);
        String myClockStr = clockFormat.format(myCal.getTime());

        java.text.SimpleDateFormat dateFormat = new java.text.SimpleDateFormat("EEE, d MMM", java.util.Locale.getDefault());
        dateFormat.setTimeZone(myTz);
        String myDateStr = dateFormat.format(myCal.getTime());

        int myOffsetHrs = myTz.getRawOffset() / (3600 * 1000);
        String myTzOffsetStr = "GMT" + (myOffsetHrs >= 0 ? "+" + myOffsetHrs : myOffsetHrs);

        boolean isPaired = partnerId != null && !partnerId.isEmpty();
        java.util.TimeZone partnerTz = null;
        if (isPaired && partnerTimeZoneId != null && !partnerTimeZoneId.trim().isEmpty()) {
            try {
                partnerTz = java.util.TimeZone.getTimeZone(partnerTimeZoneId);
            } catch (Exception ignored) {}
        }

        int myAccentColor = ThemeUtils.getAccentColor(this);

        long now = System.currentTimeMillis();
        boolean isSameOffset = partnerTz != null && (partnerTz.getOffset(now) == myTz.getOffset(now));

        if (!isPaired || partnerTz == null || isSameOffset) {
            // Case 2: Single Centered Timezone View
            layoutDual.setVisibility(View.GONE);
            layoutSingle.setVisibility(View.VISIBLE);

            TextView tvSingleClock = findViewById(R.id.tvSingleTimeClock);
            TextView tvSingleDate = findViewById(R.id.tvSingleDateInfo);

            if (tvSingleClock != null) tvSingleClock.setText(myClockStr + " (" + myTzOffsetStr + ")");
            if (tvSingleDate != null) {
                tvSingleDate.setTextColor(myAccentColor);
                if (!isPaired) {
                    tvSingleDate.setText("Pair up in Account Settings");
                } else {
                    tvSingleDate.setText(myDateStr);
                }
            }
        } else {
            // Case 1: Dual Timezone 2-Column View
            layoutDual.setVisibility(View.VISIBLE);
            layoutSingle.setVisibility(View.GONE);

            // My Left Column
            TextView tvMyTitle = findViewById(R.id.tvMyTzTitle);
            TextView tvMyClock = findViewById(R.id.tvMyTimeClock);
            TextView tvMyDate = findViewById(R.id.tvMyDateInfo);

            if (tvMyTitle != null) tvMyTitle.setText("My Time");
            if (tvMyClock != null) {
                tvMyClock.setText(myClockStr);
                tvMyClock.setTextColor(myAccentColor);
            }
            if (tvMyDate != null) tvMyDate.setText(myDateStr + " (" + myTzOffsetStr + ")");

            // Partner Right Column
            Calendar partnerCal = Calendar.getInstance(partnerTz);
            java.text.SimpleDateFormat partnerClockFormat = new java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault());
            partnerClockFormat.setTimeZone(partnerTz);
            String partnerClockStr = partnerClockFormat.format(partnerCal.getTime());

            java.text.SimpleDateFormat partnerDateFormat = new java.text.SimpleDateFormat("EEE, d MMM", java.util.Locale.getDefault());
            partnerDateFormat.setTimeZone(partnerTz);
            String partnerDateStr = partnerDateFormat.format(partnerCal.getTime());

            int myOffsetHrsNow = myTz.getOffset(now) / (3600 * 1000);
            int partnerOffsetHrs = partnerTz.getOffset(now) / (3600 * 1000);
            int diffHrs = partnerOffsetHrs - myOffsetHrsNow;
            String diffStr = (diffHrs >= 0 ? "+" + diffHrs : String.valueOf(diffHrs)) + " hrs";

            TextView tvPartnerTitle = findViewById(R.id.tvPartnerTzTitle);
            TextView tvPartnerClock = findViewById(R.id.tvPartnerTimeClock);
            TextView tvPartnerDate = findViewById(R.id.tvPartnerDateInfo);

            if (tvPartnerTitle != null) tvPartnerTitle.setText(partnerName + "'s Time");
            if (tvPartnerClock != null) {
                tvPartnerClock.setText(partnerClockStr);
                if (partnerAccentColor != null && !partnerAccentColor.isEmpty()) {
                    try {
                        tvPartnerClock.setTextColor(android.graphics.Color.parseColor(partnerAccentColor));
                    } catch (Exception ignored) {
                        tvPartnerClock.setTextColor(myAccentColor);
                    }
                } else {
                    tvPartnerClock.setTextColor(myAccentColor);
                }
            }
            if (tvPartnerDate != null) tvPartnerDate.setText(partnerDateStr + " (" + diffStr + ")");
        }
    }

    private void checkNotificationPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (androidx.core.app.ActivityCompat.checkSelfPermission(this, android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                androidx.core.app.ActivityCompat.requestPermissions(this, new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 1003);
            }
        }
    }

    private void listenForPartnerName() {
        if (partnerId == null || partnerId.isEmpty()) return;
        FirebaseDatabase.getInstance("https://i-must-finish-this-in-2026-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("profiles").child(partnerId).child("name")
                .addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                String pName = snapshot.getValue(String.class);
                if (pName != null && !pName.trim().isEmpty()) {
                    partnerName = pName.trim();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void checkExactAlarmPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
            if (am != null && !am.canScheduleExactAlarms()) {
                startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM));
            }
        }
    }

    public void sanitizeFlightRoute(FlightInfo info) {
        if (info == null) return;
        boolean needsFix = false;

        String cleanFn = info.flightNumber != null ? info.flightNumber.replaceAll("\\s+", "").toUpperCase() : "";

        if (info.depAirport == null || info.depAirport.trim().isEmpty() || info.arrAirport == null || info.arrAirport.trim().isEmpty()) {
            FlightRouteDatabase.Route route = FlightRouteDatabase.getRoute(cleanFn);
            if (route != null) {
                if (info.depAirport == null || info.depAirport.trim().isEmpty()) {
                    info.depAirport = route.depIata;
                    info.depCity = route.depCity;
                    needsFix = true;
                }
                if (info.arrAirport == null || info.arrAirport.trim().isEmpty()) {
                    info.arrAirport = route.arrIata;
                    info.arrCity = route.arrCity;
                    needsFix = true;
                }
            }
        }

        String resolvedDepCity = AirportResolver.getCity(info.depAirport, info.depCity);
        if (resolvedDepCity != null && !resolvedDepCity.equalsIgnoreCase(info.depCity)) {
            info.depCity = resolvedDepCity;
            needsFix = true;
        }

        String resolvedArrCity = AirportResolver.getCity(info.arrAirport, info.arrCity);
        if (resolvedArrCity != null && !resolvedArrCity.equalsIgnoreCase(info.arrCity)) {
            info.arrCity = resolvedArrCity;
            needsFix = true;
        }

        if (needsFix && info.id != null && activeRef != null) {
            activeRef.child(info.id).setValue(info);
        }
    }

    private void listenForFlights() {
        activeRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                flightList.clear();
                for (DataSnapshot ds : snapshot.getChildren()) {
                    FlightInfo info = null;
                    try {
                        info = ds.getValue(FlightInfo.class);
                    } catch (Exception ignored) {}
                    if (info != null) {
                        sanitizeFlightRoute(info);
                        flightList.add(info);
                        scheduleReminders(info);
                    }
                }
                sortFlightList();
                adapter.notifyDataSetChanged();
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void sortFlightList() {
        long now = System.currentTimeMillis();
        Collections.sort(flightList, (a, b) -> {
            boolean aLanded = isLanded(a, now);
            boolean bLanded = isLanded(b, now);

            if (aLanded != bLanded) {
                return Boolean.compare(aLanded, bLanded);
            }

            boolean aFlying = isFlying(a, now);
            boolean bFlying = isFlying(b, now);

            if (aFlying != bFlying) {
                return Boolean.compare(!aFlying, !bFlying);
            }

            return Long.compare(a.depTimeMillis, b.depTimeMillis);
        });
    }

    private boolean isLanded(FlightInfo info, long now) {
        if ("LANDED".equalsIgnoreCase(info.status)) return true;
        long arrTime = info.depTimeMillis + (110 * 60 * 1000L);
        return now > arrTime + (30 * 60 * 1000L);
    }

    private boolean isFlying(FlightInfo info, long now) {
        if ("FLYING".equalsIgnoreCase(info.status) || "ACTIVE".equalsIgnoreCase(info.status)) return true;
        long arrTime = info.depTimeMillis + (110 * 60 * 1000L);
        return now >= info.depTimeMillis && now <= arrTime + (30 * 60 * 1000L);
    }

    private void showAddOrEditFlightDialog(FlightInfo existingFlight) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_flight, null);
        currentEtFlight = view.findViewById(R.id.etFlightNum);
        TextInputEditText etDate = view.findViewById(R.id.etFlightDate);

        MaterialButtonToggleGroup toggleFlightOwner = view.findViewById(R.id.toggleFlightOwner);
        Button btnOwnerPartner = view.findViewById(R.id.btnOwnerPartner);
        if (partnerName != null && !partnerName.trim().isEmpty() && !"Partner".equalsIgnoreCase(partnerName.trim())) {
            btnOwnerPartner.setText(partnerName + "'s Flight");
        } else {
            btnOwnerPartner.setText("Partner's Flight");
        }

        if (existingFlight != null) {
            currentEtFlight.setText(existingFlight.flightNumber);
            if ("PARTNER".equalsIgnoreCase(existingFlight.passengerType)) {
                toggleFlightOwner.check(R.id.btnOwnerPartner);
            } else {
                toggleFlightOwner.check(R.id.btnOwnerMe);
            }
        } else {
            toggleFlightOwner.check(R.id.btnOwnerMe);
        }

        final Calendar editDateTime = Calendar.getInstance();

        if (existingFlight != null) {
            editDateTime.setTimeInMillis(existingFlight.depTimeMillis);
            etDate.setText(android.text.format.DateFormat.format("MMM dd, HH:mm", editDateTime));
        }

        view.findViewById(R.id.btnScanTicket).setOnClickListener(v -> showScanSourceOptions());

        etDate.setOnClickListener(v -> {
            Calendar now = Calendar.getInstance();
            new DatePickerDialog(this, (view1, year, month, dayOfMonth) -> {
                editDateTime.set(Calendar.YEAR, year);
                editDateTime.set(Calendar.MONTH, month);
                editDateTime.set(Calendar.DAY_OF_MONTH, dayOfMonth);
                new TimePickerDialog(this, (view2, h, m) -> {
                    editDateTime.set(Calendar.HOUR_OF_DAY, h);
                    editDateTime.set(Calendar.MINUTE, m);
                    etDate.setText(android.text.format.DateFormat.format("MMM dd, HH:mm", editDateTime));
                }, 12, 0, true).show();
            }, now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH)).show();
        });

        String initialFn = currentEtFlight.getText() != null ? currentEtFlight.getText().toString().trim() : "";
        long initialTime = existingFlight != null ? existingFlight.depTimeMillis : 0;

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(existingFlight == null ? "Add Flight" : "Edit Flight")
                .setView(view)
                .setPositiveButton(existingFlight == null ? "Auto-Fetch & Add" : "Save", null)
                .setNegativeButton("Cancel", null)
                .create();

        java.util.function.Supplier<Boolean> hasUnsavedChanges = () -> {
            String curFn = currentEtFlight.getText() != null ? currentEtFlight.getText().toString().trim() : "";
            long curTime = editDateTime.getTimeInMillis();
            return !curFn.equals(initialFn) || curTime != initialTime;
        };

        Runnable promptDiscard = () -> {
            if (hasUnsavedChanges.get()) {
                new MaterialAlertDialogBuilder(FlightTrackerActivity.this)
                        .setTitle("Discard Unsaved Changes?")
                        .setMessage("You have unsaved changes. Are you sure you want to discard them?")
                        .setPositiveButton("Discard", (d, which) -> dialog.dismiss())
                        .setNegativeButton("Keep Editing", null)
                        .show();
            } else {
                dialog.dismiss();
            }
        };

        dialog.show();

        Button btnSave = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
        btnSave.setOnClickListener(v -> {
            String fn = currentEtFlight.getText().toString().toUpperCase().replace(" ", "");
            String selectedPassengerType = (toggleFlightOwner.getCheckedButtonId() == R.id.btnOwnerPartner) ? "PARTNER" : "ME";

            if (!fn.isEmpty()) {
                if (existingFlight != null) {
                    existingFlight.flightNumber = fn;
                    existingFlight.depTimeMillis = editDateTime.getTimeInMillis();
                    existingFlight.airlineName = getAirlineNameFromCode(fn);
                    existingFlight.passengerType = selectedPassengerType;
                    activeRef.child(existingFlight.id).setValue(existingFlight);
                    scheduleReminders(existingFlight);
                    Toast.makeText(FlightTrackerActivity.this, "Flight updated!", Toast.LENGTH_SHORT).show();
                } else {
                    fetchAndSaveFlight(fn, editDateTime.getTimeInMillis(), selectedPassengerType);
                }
            }
            dialog.dismiss();
        });

        Button btnCancel = dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
        btnCancel.setOnClickListener(v -> promptDiscard.run());

        dialog.setOnKeyListener((d, keyCode, event) -> {
            if (keyCode == KeyEvent.KEYCODE_BACK && event.getAction() == KeyEvent.ACTION_UP) {
                promptDiscard.run();
                return true;
            }
            return false;
        });
    }

    private void showScanSourceOptions() {
        String[] options = {"Take Photo (Camera)", "Choose Image (Gallery)", "Upload PDF Itinerary (.pdf)"};
        new MaterialAlertDialogBuilder(this)
                .setTitle("Scan Ticket / Itinerary")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
                        cameraLauncher.launch(intent);
                    } else if (which == 1) {
                        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
                        ocrLauncher.launch(intent);
                    } else {
                        pdfPickerLauncher.launch("application/pdf");
                    }
                })
                .show();
    }

    private void processPdfItinerary(Uri pdfUri) {
        Toast.makeText(this, "Processing PDF Itinerary...", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            StringBuilder fullText = new StringBuilder();
            try {
                ParcelFileDescriptor pfd = getContentResolver().openFileDescriptor(pdfUri, "r");
                if (pfd != null) {
                    PdfRenderer renderer = new PdfRenderer(pfd);
                    int pageCount = renderer.getPageCount();

                    for (int i = 0; i < pageCount; i++) {
                        PdfRenderer.Page page = renderer.openPage(i);
                        Bitmap bitmap = Bitmap.createBitmap(page.getWidth() * 2, page.getHeight() * 2, Bitmap.Config.ARGB_8888);
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                        page.close();

                        InputImage image = InputImage.fromBitmap(bitmap, 0);
                        TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);

                        com.google.android.gms.tasks.Task<Text> task = recognizer.process(image);
                        Text textResult = com.google.android.gms.tasks.Tasks.await(task);
                        if (textResult != null && textResult.getText() != null) {
                            fullText.append("\n").append(textResult.getText());
                        }
                    }
                    renderer.close();
                    pfd.close();
                }
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this, "Failed to read PDF file.", Toast.LENGTH_SHORT).show());
                return;
            }

            final String extractedText = fullText.toString();
            runOnUiThread(() -> performOcrMultiFlight(extractedText));
        }).start();
    }

    private boolean isDuplicateFlight(String flightNum, long depTimeMillis) {
        if (flightList == null || flightList.isEmpty()) return false;
        String cleanNewFn = flightNum.replaceAll("\\s+", "").toUpperCase();

        for (FlightInfo existing : flightList) {
            if (existing.flightNumber != null) {
                String cleanExistFn = existing.flightNumber.replaceAll("\\s+", "").toUpperCase();
                if (cleanExistFn.equals(cleanNewFn)) {
                    if (depTimeMillis > 0 && existing.depTimeMillis > 0) {
                        long diff = Math.abs(existing.depTimeMillis - depTimeMillis);
                        if (diff < 24 * 60 * 60 * 1000L) {
                            return true;
                        }
                    } else {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private List<ParsedFlightData> parseFlightEntriesFromPdf(String text) {
        List<ParsedFlightData> results = new ArrayList<>();
        if (text == null || text.trim().isEmpty()) return results;

        Pattern flightPattern = Pattern.compile("\\b([A-Z0-9]{2,3})\\s?(\\d{3,4})\\b");
        Pattern depPattern = Pattern.compile("Departure:\\s*(\\d{1,2}:\\d{2})\\s*,?\\s*([A-Za-z]+)\\s+(\\d{1,2})\\s*,?\\s*(\\d{4})");

        String[] lines = text.split("\n");
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            Matcher fm = flightPattern.matcher(line);
            if (fm.find()) {
                String matchStr = fm.group(0);
                if (matchStr == null) continue;
                String flightNum = matchStr.replaceAll("\\s+", "").toUpperCase();
                if (flightNum.startsWith("NO") || flightNum.startsWith("PNR") || flightNum.startsWith("REF") || flightNum.startsWith("ID")) {
                    continue;
                }

                long extractedMillis = 0;
                String depCity = "Kuching";
                String arrCity = "Kuala Lumpur";
                int startLine = Math.max(0, i - 6);
                int endLine = Math.min(lines.length - 1, i + 6);

                for (int j = startLine; j <= endLine; j++) {
                    String checkLine = lines[j];
                    if (checkLine.toLowerCase().contains("departure:")) {
                        Matcher dm = depPattern.matcher(checkLine);
                        if (dm.find()) {
                            String timePart = dm.group(1);
                            String monthPart = dm.group(2);
                            String dayPart = dm.group(3);
                            String yearPart = dm.group(4);

                            extractedMillis = parseDateAndTimeToMillis(timePart, monthPart, dayPart, yearPart);
                        }
                    } else if (checkLine.contains("-") && !checkLine.contains("2026") && !checkLine.contains("Booking")) {
                        String[] parts = checkLine.split("-");
                        if (parts.length >= 2) {
                            depCity = parts[0].trim();
                            arrCity = parts[1].trim();
                        }
                    }
                }

                boolean exists = false;
                for (ParsedFlightData p : results) {
                    if (p.flightNumber.equals(flightNum)) {
                        exists = true;
                        break;
                    }
                }

                if (!exists) {
                    ParsedFlightData pData = new ParsedFlightData(flightNum, extractedMillis);
                    pData.airlineName = getAirlineNameFromCode(flightNum);
                    pData.depCity = depCity;
                    pData.arrCity = arrCity;
                    pData.depIata = resolveIataFromCity(depCity);
                    pData.arrIata = resolveIataFromCity(arrCity);
                    results.add(pData);
                }
            }
        }
        return results;
    }

    private long parseDateAndTimeToMillis(String timeStr, String monthStr, String dayStr, String yearStr) {
        try {
            String fullStr = monthStr + " " + dayStr + " " + yearStr + " " + timeStr;
            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("MMMM d yyyy HH:mm", java.util.Locale.US);
            java.util.Date date = sdf.parse(fullStr);
            if (date != null) return date.getTime();
        } catch (Exception e1) {
            try {
                String fullStr = monthStr + " " + dayStr + " " + yearStr + " " + timeStr;
                java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("MMM d yyyy HH:mm", java.util.Locale.US);
                java.util.Date date = sdf.parse(fullStr);
                if (date != null) return date.getTime();
            } catch (Exception ignored) {}
        }
        return 0;
    }

    private long parseIsoTimeToMillis(String isoStr) {
        if (isoStr == null || isoStr.trim().isEmpty()) return 0;
        try {
            String cleanIso = isoStr.contains("+") ? isoStr.split("\\+")[0] : isoStr;
            java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US);
            java.util.Date date = sdf.parse(cleanIso);
            if (date != null) return date.getTime();
        } catch (Exception ignored) {}
        return 0;
    }

    private void performOcrMultiFlight(String text) {
        List<ParsedFlightData> parsedFlights = parseFlightEntriesFromPdf(text);

        if (parsedFlights.isEmpty()) {
            Toast.makeText(this, "No valid flight numbers detected in PDF.", Toast.LENGTH_SHORT).show();
            return;
        }

        List<ParsedFlightData> newFlights = new ArrayList<>();
        for (ParsedFlightData p : parsedFlights) {
            if (isDuplicateFlight(p.flightNumber, p.timeMillis)) {
                Toast.makeText(this, "Duplicate flight " + p.flightNumber + " skipped.", Toast.LENGTH_SHORT).show();
            } else {
                newFlights.add(p);
            }
        }

        if (newFlights.isEmpty()) {
            Toast.makeText(this, "All detected flights are already in your list!", Toast.LENGTH_SHORT).show();
            return;
        }

        if (newFlights.size() == 1) {
            ParsedFlightData target = newFlights.get(0);
            if (currentEtFlight != null) currentEtFlight.setText(target.flightNumber);
            fetchAndSaveFlight(target.flightNumber, target.timeMillis, target.airlineName, target.depIata, target.arrIata, target.depCity, target.arrCity, "ME");
        } else {
            showMultipleFlightsDetectedDialog(newFlights);
        }
    }

    private void showMultipleFlightsDetectedDialog(List<ParsedFlightData> flightsData) {
        String[] items = new String[flightsData.size() + 1];
        for (int i = 0; i < flightsData.size(); i++) {
            ParsedFlightData p = flightsData.get(i);
            String dateLabel = p.timeMillis > 0 ? android.text.format.DateFormat.format("MMM dd, HH:mm", p.timeMillis).toString() : "Date pending";
            items[i] = "Flight " + (i + 1) + ": " + p.flightNumber + " (" + dateLabel + ")";
        }
        items[flightsData.size()] = "★ Add All " + flightsData.size() + " Flights Automatically";

        new MaterialAlertDialogBuilder(this)
                .setTitle("Multiple Flights Detected in PDF!")
                .setItems(items, (dialog, which) -> {
                    if (which == flightsData.size()) {
                        for (ParsedFlightData p : flightsData) {
                            fetchAndSaveFlight(p.flightNumber, p.timeMillis, p.airlineName, p.depIata, p.arrIata, p.depCity, p.arrCity, "ME");
                        }
                        Toast.makeText(this, "Adding all " + flightsData.size() + " flights...", Toast.LENGTH_SHORT).show();
                    } else {
                        ParsedFlightData target = flightsData.get(which);
                        if (currentEtFlight != null) currentEtFlight.setText(target.flightNumber);
                        fetchAndSaveFlight(target.flightNumber, target.timeMillis, target.airlineName, target.depIata, target.arrIata, target.depCity, target.arrCity, "ME");
                    }
                })
                .show();
    }

    private void fetchAndSaveFlight(String flightNum, long targetTimeMillis, String passengerType) {
        fetchAndSaveFlight(flightNum, targetTimeMillis, getAirlineNameFromCode(flightNum), "", "", "", "", passengerType);
    }

    private void fetchAndSaveFlight(String flightNum, long targetTimeMillis, String defaultAirlineName, String depIata, String arrIata, String depCity, String arrCity, String passengerType) {
        final long initialTime = targetTimeMillis > 0 ? targetTimeMillis : selectedDateTime.getTimeInMillis();
        final String knownAirline = (defaultAirlineName != null && !defaultAirlineName.equals("Airline")) ? defaultAirlineName : getAirlineNameFromCode(flightNum);

        final String finalDepIata = (depIata != null && !depIata.trim().isEmpty()) ? depIata.trim().toUpperCase() : "";
        final String finalArrIata = (arrIata != null && !arrIata.trim().isEmpty()) ? arrIata.trim().toUpperCase() : "";
        final String finalDepCity = (depCity != null && !depCity.trim().isEmpty()) ? depCity.trim() : "";
        final String finalArrCity = (arrCity != null && !arrCity.trim().isEmpty()) ? arrCity.trim() : "";

        Toast.makeText(this, "Fetching route details...", Toast.LENGTH_SHORT).show();

        String dateYmd = null;
        if (initialTime > 0) {
            dateYmd = android.text.format.DateFormat.format("yyyy-MM-dd", initialTime).toString();
        }

        apiHelper.getFlightStatus(flightNum, dateYmd, new AviationStackHelper.FlightCallback() {
            @Override
            public void onSuccess(JsonObject data) {
                try {
                    JsonObject depObj = data.has("departure") && !data.get("departure").isJsonNull() ? data.getAsJsonObject("departure") : new JsonObject();
                    JsonObject arrObj = data.has("arrival") && !data.get("arrival").isJsonNull() ? data.getAsJsonObject("arrival") : new JsonObject();
                    JsonObject airlineObj = data.has("airline") && !data.get("airline").isJsonNull() ? data.getAsJsonObject("airline") : new JsonObject();

                    String apiDepIata = depObj.has("iata") && !depObj.get("iata").isJsonNull() ? depObj.get("iata").getAsString() : "";
                    String apiArrIata = arrObj.has("iata") && !arrObj.get("iata").isJsonNull() ? arrObj.get("iata").getAsString() : "";
                    String apiDepAirport = depObj.has("airport") && !depObj.get("airport").isJsonNull() ? depObj.get("airport").getAsString() : "";
                    String apiArrAirport = arrObj.has("airport") && !arrObj.get("airport").isJsonNull() ? arrObj.get("airport").getAsString() : "";

                    String depIataCode = !apiDepIata.trim().isEmpty() ? apiDepIata.trim().toUpperCase() : (!finalDepIata.isEmpty() ? finalDepIata : "");
                    String arrIataCode = !apiArrIata.trim().isEmpty() ? apiArrIata.trim().toUpperCase() : (!finalArrIata.isEmpty() ? finalArrIata : "");

                    if (depIataCode.isEmpty() || arrIataCode.isEmpty()) {
                        FlightRouteDatabase.Route r = FlightRouteDatabase.getRoute(flightNum);
                        if (r != null) {
                            if (depIataCode.isEmpty()) depIataCode = r.depIata;
                            if (arrIataCode.isEmpty()) arrIataCode = r.arrIata;
                        }
                    }

                    String depAirportName = AirportResolver.getCity(depIataCode, !apiDepAirport.trim().isEmpty() ? apiDepAirport : finalDepCity);
                    String arrAirportName = AirportResolver.getCity(arrIataCode, !apiArrAirport.trim().isEmpty() ? apiArrAirport : finalArrCity);

                    String status = data.has("flight_status") && !data.get("flight_status").isJsonNull() ? data.get("flight_status").getAsString().toUpperCase() : "AWAITING";
                    String apiAirline = airlineObj.has("name") && !airlineObj.get("name").isJsonNull() ? airlineObj.get("name").getAsString() : knownAirline;

                    String depTerm = depObj.has("terminal") && !depObj.get("terminal").isJsonNull() ? depObj.get("terminal").getAsString() : "-";
                    String depGate = depObj.has("gate") && !depObj.get("gate").isJsonNull() ? depObj.get("gate").getAsString() : "-";
                    String arrTerm = arrObj.has("terminal") && !arrObj.get("terminal").isJsonNull() ? arrObj.get("terminal").getAsString() : "-";
                    String arrGate = arrObj.has("gate") && !arrObj.get("gate").isJsonNull() ? arrObj.get("gate").getAsString() : "-";

                    long finalDepTime = initialTime;
                    if (finalDepTime <= 0 && depObj.has("scheduled") && !depObj.get("scheduled").isJsonNull()) {
                        long apiSchedTime = parseIsoTimeToMillis(depObj.get("scheduled").getAsString());
                        if (apiSchedTime > 0) finalDepTime = apiSchedTime;
                    }

                    long finalArrTime = 0;
                    if (arrObj.has("estimated") && !arrObj.get("estimated").isJsonNull()) {
                        finalArrTime = parseIsoTimeToMillis(arrObj.get("estimated").getAsString());
                    }
                    if (finalArrTime <= 0 && arrObj.has("scheduled") && !arrObj.get("scheduled").isJsonNull()) {
                        finalArrTime = parseIsoTimeToMillis(arrObj.get("scheduled").getAsString());
                    }
                    if (finalArrTime <= 0 && finalDepTime > 0) {
                        finalArrTime = finalDepTime + (110 * 60 * 1000L);
                    }

                    String id = activeRef.push().getKey();
                    FlightInfo flight = new FlightInfo(id, flightNum, depIataCode, arrIataCode, finalDepTime, userId);
                    flight.estimatedArrivalMillis = finalArrTime;
                    flight.airlineName = knownAirline.equals("Airline") ? apiAirline : knownAirline;
                    flight.depCity = depAirportName;
                    flight.arrCity = arrAirportName;
                    flight.status = status;
                    flight.passengerType = passengerType;
                    flight.creatorId = userId;
                    flight.depTerminal = depTerm;
                    flight.depGate = depGate;
                    flight.arrTerminal = arrTerm;
                    flight.arrGate = arrGate;

                    activeRef.child(id).setValue(flight);
                    historyRef.child(id).setValue(flight);
                    scheduleReminders(flight);

                    Toast.makeText(FlightTrackerActivity.this, "Flight Added: " + depIataCode + " -> " + arrIataCode, Toast.LENGTH_LONG).show();
                } catch (Exception e) {
                    saveFallback(flightNum, initialTime, knownAirline, finalDepIata, finalArrIata, finalDepCity, finalArrCity, passengerType);
                }
            }

            @Override
            public void onError(String message) {
                saveFallback(flightNum, initialTime, knownAirline, finalDepIata, finalArrIata, finalDepCity, finalArrCity, passengerType);
            }
        });
    }

    private void saveFallback(String flightNum, long targetTimeMillis, String knownAirline, String depIata, String arrIata, String depCity, String arrCity, String passengerType) {
        String id = activeRef.push().getKey();
        long depTime = targetTimeMillis > 0 ? targetTimeMillis : selectedDateTime.getTimeInMillis();
        long arrTime = depTime + (110 * 60 * 1000L);

        String cleanFn = flightNum != null ? flightNum.replaceAll("\\s+", "").toUpperCase() : "";

        String finalDepIata = (depIata != null && !depIata.trim().isEmpty()) ? depIata.trim().toUpperCase() : "";
        String finalArrIata = (arrIata != null && !arrIata.trim().isEmpty()) ? arrIata.trim().toUpperCase() : "";

        if (finalDepIata.isEmpty() || finalArrIata.isEmpty()) {
            FlightRouteDatabase.Route route = FlightRouteDatabase.getRoute(cleanFn);
            if (route != null) {
                if (finalDepIata.isEmpty()) finalDepIata = route.depIata;
                if (finalArrIata.isEmpty()) finalArrIata = route.arrIata;
            }
        }

        if (finalDepIata.isEmpty()) finalDepIata = "KCH";
        if (finalArrIata.isEmpty()) finalArrIata = "SIN";

        String finalDepCity = AirportResolver.getCity(finalDepIata, depCity);
        String finalArrCity = AirportResolver.getCity(finalArrIata, arrCity);

        FlightInfo flight = new FlightInfo(id, flightNum, finalDepIata, finalArrIata, depTime, userId);
        flight.estimatedArrivalMillis = arrTime;
        flight.airlineName = knownAirline;
        flight.depCity = finalDepCity;
        flight.arrCity = finalArrCity;
        flight.passengerType = passengerType;
        flight.creatorId = userId;
        flight.depTerminal = "-";
        flight.depGate = "-";
        flight.arrTerminal = "-";
        flight.arrGate = "-";
        activeRef.child(id).setValue(flight);
        historyRef.child(id).setValue(flight);
        scheduleReminders(flight);
        Toast.makeText(this, "Route info saved (" + finalDepIata + " -> " + finalArrIata + ")", Toast.LENGTH_SHORT).show();
    }

    private void performOcr(Uri uri) {
        try {
            InputImage image = InputImage.fromFilePath(this, uri);
            TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            recognizer.process(image).addOnSuccessListener(text -> {
                Pattern p = Pattern.compile("([A-Z]{2,3})\\s?(\\d{3,4})");
                Matcher m = p.matcher(text.getText());
                if (m.find()) {
                    if (currentEtFlight != null) currentEtFlight.setText(m.group(0));
                    Toast.makeText(this, "Found Flight: " + m.group(0), Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "No flight number detected.", Toast.LENGTH_SHORT).show();
                }
            });
        } catch (Exception ignored) {}
    }

    private void performOcrBitmap(Bitmap bitmap) {
        try {
            InputImage image = InputImage.fromBitmap(bitmap, 0);
            TextRecognizer recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);
            recognizer.process(image).addOnSuccessListener(text -> {
                Pattern p = Pattern.compile("([A-Z]{2,3})\\s?(\\d{3,4})");
                Matcher m = p.matcher(text.getText());
                if (m.find()) {
                    if (currentEtFlight != null) currentEtFlight.setText(m.group(0));
                    Toast.makeText(this, "Found Flight: " + m.group(0), Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(this, "No flight number detected.", Toast.LENGTH_SHORT).show();
                }
            });
        } catch (Exception ignored) {}
    }

    private long parseScheduleToMillis(String scheduleStr) {
        if (scheduleStr == null || scheduleStr.trim().isEmpty()) return 0L;
        String s = scheduleStr.toLowerCase().trim();
        try {
            String[] parts = s.split(" ");
            long amount = Long.parseLong(parts[0]);
            String unit = parts[1];
            if (unit.startsWith("minute")) {
                return amount * 60 * 1000L;
            } else if (unit.startsWith("hour")) {
                return amount * 60 * 60 * 1000L;
            } else if (unit.startsWith("day")) {
                return amount * 24 * 60 * 60 * 1000L;
            } else if (unit.startsWith("week")) {
                return amount * 7 * 24 * 60 * 60 * 1000L;
            }
        } catch (Exception ignored) {}
        return 0L;
    }

    private void scheduleReminders(FlightInfo flight) {
        if (flight == null || flight.id == null) return;
        long dep = flight.depTimeMillis;
        long arr = dep + (110 * 60 * 1000L); // Estimated arrival

        String destCity = flight.arrCity;
        if (destCity == null || destCity.trim().isEmpty() || "Arrival".equalsIgnoreCase(destCity.trim())) {
            destCity = resolveIataCityName(flight.arrAirport);
        }

        String pName = (partnerName != null && !partnerName.trim().isEmpty() && !"Partner".equalsIgnoreCase(partnerName.trim())) ? partnerName.trim() : "Partner";

        boolean isCreator = userId.equals(flight.creatorId);
        boolean isPassengerMe = "ME".equalsIgnoreCase(flight.passengerType);
        boolean isFlyingUser = (isCreator && isPassengerMe) || (!isCreator && !isPassengerMe);

        String prefsName = "notification_settings_" + (userId.isEmpty() ? "local" : userId);
        SharedPreferences prefs = getSharedPreferences(prefsName, MODE_PRIVATE);

        Set<String> defaultSchedules = new HashSet<>(Arrays.asList("1 day before", "5 hours before", "1 hour before", "30 minutes before"));
        Set<String> schedulesToUse;

        if (isFlyingUser) {
            schedulesToUse = prefs.getStringSet(NotificationSettingsActivity.KEY_MY_SCHEDULES, defaultSchedules);
        } else {
            schedulesToUse = prefs.getStringSet(NotificationSettingsActivity.KEY_PARTNER_SCHEDULES, defaultSchedules);
        }

        int offsetIndex = 1;
        if (schedulesToUse != null) {
            for (String schedStr : schedulesToUse) {
                long offsetMillis = parseScheduleToMillis(schedStr);
                if (offsetMillis > 0) {
                    long triggerTime = dep - offsetMillis;
                    String msg = isFlyingUser
                            ? (schedStr + " your flight " + flight.flightNumber + " to " + destCity + "!")
                            : (schedStr + " " + pName + "'s flight " + flight.flightNumber + " to " + destCity + "!");
                    scheduleReminder(flight.id, flight.flightNumber, triggerTime, msg, offsetIndex++, false);
                }
            }
        }

        // Landing / Touchdown Alert at arrival time
        String landingMsg = isFlyingUser
                ? ("Touchdown! Welcome to " + destCity + ".")
                : ("Touchdown! " + pName + "'s flight " + flight.flightNumber + " has landed in " + destCity + ".");
        scheduleReminder(flight.id, flight.flightNumber, arr, landingMsg, 999, true);
    }

    private void scheduleReminder(String flightId, String fn, long time, String msg, int offset, boolean isLanding) {
        if (time < System.currentTimeMillis()) return;
        AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;

        Intent intent = new Intent(this, FlightReminderReceiver.class);
        intent.putExtra("flight_num", fn);
        intent.putExtra("message", msg);
        intent.putExtra("is_landing", isLanding);

        int requestCode = Math.abs((flightId + "_" + offset).hashCode());
        intent.putExtra("id", requestCode);

        PendingIntent pi = PendingIntent.getBroadcast(this, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (am.canScheduleExactAlarms()) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pi);
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pi);
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pi);
            } else {
                am.setExact(AlarmManager.RTC_WAKEUP, time, pi);
            }
        } catch (Exception e) {
            try {
                am.set(AlarmManager.RTC_WAKEUP, time, pi);
            } catch (Exception ignored) {}
        }
    }

    @Override
    public void onEdit(FlightInfo flight) {
        showAddOrEditFlightDialog(flight);
    }

    @Override
    public void onDelete(FlightInfo flight) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete Flight?")
                .setMessage("Are you sure you want to delete flight '" + flight.flightNumber + "'?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    activeRef.child(flight.id).removeValue();
                    Toast.makeText(FlightTrackerActivity.this, "Flight deleted", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        ThemeUtils.applyAccentToActivity(this);
        if (timezoneHandler != null && timezoneRunnable != null) {
            timezoneHandler.removeCallbacks(timezoneRunnable);
            timezoneHandler.post(timezoneRunnable);
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) { finish(); return true; }
        return super.onOptionsItemSelected(item);
    }
}
