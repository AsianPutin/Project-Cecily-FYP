package com.app.projectcecily;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import java.util.List;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;

import com.google.android.material.materialswitch.MaterialSwitch;

public class DeveloperActivity extends AppCompatActivity {

    private static final String CHANNEL_ID = "developer_debug_channel";
    private static final long[][] VIBRATION_PATTERNS = new long[][]{
        {0, 250, 150, 250},                      // Default Pulse
        {0, 100, 100, 100, 300, 100, 100, 100},  // Heartbeat
        {0, 100, 80, 100},                       // Double Tap
        {0, 600},                                // Long Buzz
        {0, 50, 200, 50}                         // Tick-Tock
    };

    private MaterialSwitch switchMonthlyDemo;
    private MaterialSwitch switchLifetimeDemo;
    private boolean isProgrammaticSwitching = false;

    // Photo Stream Controls State
    private com.google.android.material.button.MaterialButtonToggleGroup toggleDevPhotoStream;
    private androidx.viewpager2.widget.ViewPager2 viewPagerDevPhotos;
    private com.google.android.material.button.MaterialButton btnDevDeletePhoto;

    private boolean isViewingMyPhotos = true;
    private boolean isUpdatingViewPagerProgrammatically = false;
    private List<PhotoItem> myPhotosList = new java.util.ArrayList<>();
    private List<PhotoItem> partnerPhotosList = new java.util.ArrayList<>();
    private java.util.Set<Integer> selectedMySlots = new java.util.HashSet<>();
    private java.util.Set<Integer> selectedPartnerSlots = new java.util.HashSet<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_developer);

        View appBarView = findViewById(R.id.appBarLayout);
        UIUtils.applyTopInsetToAppBar(appBarView);

        com.google.android.material.appbar.MaterialToolbar toolbar = findViewById(R.id.toolbar);
        if (toolbar != null) {
            setSupportActionBar(toolbar);
            if (getSupportActionBar() != null) {
                getSupportActionBar().setDisplayHomeAsUpEnabled(true);
                getSupportActionBar().setTitle("Developer Debug Menu");
            }
        }

        createNotificationChannel();

        findViewById(R.id.btnForcePokeNotif).setOnClickListener(v -> postSystemNotification("Partner Poke 🔔", "Your partner poked you! Touch back to reply."));
        findViewById(R.id.btnForceFlightReminder).setOnClickListener(v -> postSystemNotification("Flight Departure Reminder ✈️", "Flight MH2522 to Kuching departs in 1 hour! Get ready to board."));
        findViewById(R.id.btnForceFlightTouchdown).setOnClickListener(v -> postSystemNotification("Flight Touchdown Alert 🛬", "Touchdown! Flight MH2522 has safely landed in Kuching."));
        findViewById(R.id.btnForceWishlistNotif).setOnClickListener(v -> postSystemNotification("Wishlist Update 🎁", "Your partner added a new secret gift to your shared wishlist!"));
        findViewById(R.id.btnForceProximityNotif).setOnClickListener(v -> postSystemNotification("Proximity Update 📍", "Your partner is currently 5.2 km away in Kuching."));

        findViewById(R.id.btnTestVibration).setOnClickListener(v -> triggerCurrentVibration());

        setupDevPhotoControls();

        switchMonthlyDemo = findViewById(R.id.switchMonthlyDemo);
        switchLifetimeDemo = findViewById(R.id.switchLifetimeDemo);
        Button btnEndSub = findViewById(R.id.btnEndSubscription);

        setupDevPhotoControls();
        setupSubscriptionSwitches();
        setupMonthlyDatePicker();
        setupTimezoneSimulationControls();
        applySwitchAccentTints();

        if (btnEndSub != null) {
            btnEndSub.setOnClickListener(v -> {
                isProgrammaticSwitching = true;
                if (switchMonthlyDemo != null) switchMonthlyDemo.setChecked(false);
                if (switchLifetimeDemo != null) switchLifetimeDemo.setChecked(false);
                isProgrammaticSwitching = false;

                SubscriptionDialogHelper.setSubscriptionMode(this, SubscriptionDialogHelper.MODE_FREE);
                updateMonthlyExpiryUi();
            });
        }
    }

    private void applySwitchAccentTints() {
        int accent = ThemeUtils.getAccentColor(this);
        int uncheckedTrack = android.graphics.Color.parseColor("#444444");

        int[][] states = new int[][]{
            new int[]{android.R.attr.state_checked},
            new int[]{-android.R.attr.state_checked}
        };

        int[] thumbColors = new int[]{
            android.graphics.Color.WHITE,
            android.graphics.Color.parseColor("#AAAAAA")
        };

        int[] trackColors = new int[]{
            accent,
            uncheckedTrack
        };

        android.content.res.ColorStateList thumbTintList = new android.content.res.ColorStateList(states, thumbColors);
        android.content.res.ColorStateList trackTintList = new android.content.res.ColorStateList(states, trackColors);

        if (switchMonthlyDemo != null) {
            switchMonthlyDemo.setThumbTintList(thumbTintList);
            switchMonthlyDemo.setTrackTintList(trackTintList);
        }
        if (switchLifetimeDemo != null) {
            switchLifetimeDemo.setThumbTintList(thumbTintList);
            switchLifetimeDemo.setTrackTintList(trackTintList);
        }
    }

    private void updateDevDeleteButtonText() {
        if (btnDevDeletePhoto == null) return;
        java.util.Set<Integer> activeSlots = isViewingMyPhotos ? selectedMySlots : selectedPartnerSlots;
        if (activeSlots.isEmpty()) {
            btnDevDeletePhoto.setText("Delete Selected Photo");
        } else if (activeSlots.size() == 1) {
            btnDevDeletePhoto.setText("Delete Selected Photo (1)");
        } else {
            btnDevDeletePhoto.setText("Delete Selected Photos (" + activeSlots.size() + ")");
        }
    }

    private void setupDevPhotoControls() {
        toggleDevPhotoStream = findViewById(R.id.toggleDevPhotoStream);
        viewPagerDevPhotos = findViewById(R.id.viewPagerDevPhotos);
        btnDevDeletePhoto = findViewById(R.id.btnDevDeletePhoto);

        updatePartnerPillButtonText();

        DevPhotoPagerAdapter devAdapter = new DevPhotoPagerAdapter();
        if (viewPagerDevPhotos != null) {
            viewPagerDevPhotos.setAdapter(devAdapter);
            viewPagerDevPhotos.registerOnPageChangeCallback(new androidx.viewpager2.widget.ViewPager2.OnPageChangeCallback() {
                @Override
                public void onPageSelected(int position) {
                    super.onPageSelected(position);
                    isViewingMyPhotos = (position == 0);
                    isUpdatingViewPagerProgrammatically = true;
                    if (toggleDevPhotoStream != null) {
                        toggleDevPhotoStream.check(position == 0 ? R.id.btnDevStreamMe : R.id.btnDevStreamPartner);
                    }
                    isUpdatingViewPagerProgrammatically = false;
                    updateDevDeleteButtonText();
                }
            });
        }

        if (toggleDevPhotoStream != null) {
            toggleDevPhotoStream.check(R.id.btnDevStreamMe);
            toggleDevPhotoStream.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
                if (!isChecked || isUpdatingViewPagerProgrammatically) return;
                int page = (checkedId == R.id.btnDevStreamMe) ? 0 : 1;
                isViewingMyPhotos = (page == 0);
                if (viewPagerDevPhotos != null) {
                    viewPagerDevPhotos.setCurrentItem(page, true);
                }
                updateDevDeleteButtonText();
            });
        }

        if (btnDevDeletePhoto != null) {
            btnDevDeletePhoto.setBackgroundTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#FF3B30")));
            btnDevDeletePhoto.setTextColor(android.graphics.Color.WHITE);
            btnDevDeletePhoto.setOnClickListener(v -> {
                boolean isMyPage = isViewingMyPhotos;
                java.util.Set<Integer> activeSlots = isMyPage ? selectedMySlots : selectedPartnerSlots;
                List<PhotoItem> photos = isMyPage ? myPhotosList : partnerPhotosList;

                if (activeSlots.isEmpty()) {
                    android.widget.Toast.makeText(this, "No photos selected to delete.", android.widget.Toast.LENGTH_SHORT).show();
                    return;
                }

                int count = activeSlots.size();
                new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                        .setTitle("Delete " + count + " Photo" + (count > 1 ? "s" : "") + "?")
                        .setMessage("Are you sure you want to delete " + count + " selected photo(s) permanently? This action cannot be undone.")
                        .setPositiveButton("Delete", (dialog, which) -> {
                            String targetUserId = isMyPage ? UserManager.getUserId(this) : UserManager.getPartnerId(this);
                            java.util.List<PhotoItem> targets = new java.util.ArrayList<>();
                            for (int slotIdx : activeSlots) {
                                if (slotIdx < photos.size()) {
                                    targets.add(photos.get(slotIdx));
                                }
                            }
                            activeSlots.clear();
                            updateDevDeleteButtonText();

                            if (targets.isEmpty()) {
                                loadDevPhotoStream();
                                return;
                            }

                            final int total = targets.size();
                            final int[] deletedCount = new int[]{0};

                            for (PhotoItem target : targets) {
                                PhotoCycleManager.deletePhoto(this, targetUserId, target.photoId, () -> {
                                    deletedCount[0]++;
                                    if (deletedCount[0] >= total) {
                                        android.widget.Toast.makeText(this, "Deleted " + total + " photo(s)!", android.widget.Toast.LENGTH_SHORT).show();
                                        loadDevPhotoStream();
                                    }
                                });
                            }
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
            });
        }

        loadDevPhotoStream();
    }

    private void updatePartnerPillButtonText() {
        Button btnPartner = findViewById(R.id.btnDevStreamPartner);
        if (btnPartner == null) return;

        String partnerId = UserManager.getPartnerId(this);
        if (partnerId.isEmpty()) {
            btnPartner.setText("Partner's Photos");
            return;
        }

        com.google.firebase.database.FirebaseDatabase.getInstance("https://i-must-finish-this-in-2026-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("profiles").child(partnerId).child("name").get().addOnSuccessListener(snapshot -> {
            String name = snapshot.getValue(String.class);
            if (name != null && !name.trim().isEmpty()) {
                btnPartner.setText(name.trim() + "'s Photos");
            } else {
                btnPartner.setText("Partner's Photos");
            }
        }).addOnFailureListener(e -> btnPartner.setText("Partner's Photos"));
    }

    private android.graphics.Bitmap createBlurredBitmap(android.graphics.Bitmap original, int radius) {
        if (original == null) return null;
        try {
            android.graphics.Bitmap input = android.graphics.Bitmap.createScaledBitmap(original, Math.max(1, original.getWidth() / 4), Math.max(1, original.getHeight() / 4), false);
            android.graphics.Bitmap output = android.graphics.Bitmap.createBitmap(input.getWidth(), input.getHeight(), android.graphics.Bitmap.Config.ARGB_8888);

            android.renderscript.RenderScript rs = android.renderscript.RenderScript.create(this);
            android.renderscript.ScriptIntrinsicBlur script = android.renderscript.ScriptIntrinsicBlur.create(rs, android.renderscript.Element.U8_4(rs));
            android.renderscript.Allocation allocIn = android.renderscript.Allocation.createFromBitmap(rs, input);
            android.renderscript.Allocation allocOut = android.renderscript.Allocation.createFromBitmap(rs, output);

            script.setRadius(Math.min(25, Math.max(1, radius)));
            script.setInput(allocIn);
            script.forEach(allocOut);
            allocOut.copyTo(output);
            rs.destroy();
            return output;
        } catch (Exception e) {
            return original;
        }
    }

    private void showFullPhotoDialog(android.graphics.Bitmap photoBitmap) {
        if (photoBitmap == null) return;
        View view = android.view.LayoutInflater.from(this).inflate(R.layout.dialog_view_full_image, null);
        android.widget.ImageView ivBlurBg = view.findViewById(R.id.ivBlurBg);
        android.widget.ImageView ivFull = view.findViewById(R.id.ivFullImage);
        View cardHolder = view.findViewById(R.id.cardImageHolder);

        android.graphics.Bitmap blurSrc = null;
        try {
            View rootView = getWindow().getDecorView().getRootView();
            rootView.setDrawingCacheEnabled(true);
            android.graphics.Bitmap cache = rootView.getDrawingCache();
            if (cache != null) {
                blurSrc = android.graphics.Bitmap.createBitmap(cache);
            }
            rootView.setDrawingCacheEnabled(false);
        } catch (Exception ignored) {}

        if (blurSrc == null) blurSrc = photoBitmap;

        android.graphics.Bitmap blurred = createBlurredBitmap(blurSrc, 25);
        if (blurred != null && ivBlurBg != null) {
            ivBlurBg.setImageBitmap(blurred);
        }

        if (photoBitmap != null && ivFull != null) {
            ivFull.setImageBitmap(photoBitmap);
        }

        androidx.appcompat.app.AlertDialog dialog = new com.google.android.material.dialog.MaterialAlertDialogBuilder(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
                .setView(view)
                .create();

        view.setOnClickListener(v -> dialog.dismiss());
        if (cardHolder != null) {
            cardHolder.setOnClickListener(v -> {});
        }

        dialog.show();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
            dialog.getWindow().setLayout(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.MATCH_PARENT
            );
        }
    }

    private void loadDevPhotoStream() {
        String myUserId = UserManager.getUserId(this);
        String partnerId = UserManager.getPartnerId(this);

        if (!myUserId.isEmpty()) {
            PhotoCycleManager.listenActivePhotos(this, myUserId, photos -> {
                myPhotosList = (photos != null) ? photos : new java.util.ArrayList<>();
                if (viewPagerDevPhotos != null && viewPagerDevPhotos.getAdapter() != null) {
                    viewPagerDevPhotos.getAdapter().notifyDataSetChanged();
                }
            });
        }

        if (!partnerId.isEmpty()) {
            PhotoCycleManager.listenActivePhotos(this, partnerId, photos -> {
                partnerPhotosList = (photos != null) ? photos : new java.util.ArrayList<>();
                if (viewPagerDevPhotos != null && viewPagerDevPhotos.getAdapter() != null) {
                    viewPagerDevPhotos.getAdapter().notifyDataSetChanged();
                }
            });
        }
    }

    private class DevPhotoPagerAdapter extends androidx.recyclerview.widget.RecyclerView.Adapter<DevPhotoPagerAdapter.PhotoViewHolder> {

        @androidx.annotation.NonNull
        @Override
        public PhotoViewHolder onCreateViewHolder(@androidx.annotation.NonNull android.view.ViewGroup parent, int viewType) {
            View v = android.view.LayoutInflater.from(parent.getContext()).inflate(R.layout.item_dev_photo_grid, parent, false);
            return new PhotoViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@androidx.annotation.NonNull PhotoViewHolder holder, int position) {
            boolean isMyPage = (position == 0);
            List<PhotoItem> photos = isMyPage ? myPhotosList : partnerPhotosList;
            java.util.Set<Integer> activeSlots = isMyPage ? selectedMySlots : selectedPartnerSlots;
            int accentColor = ThemeUtils.getAccentColor(DeveloperActivity.this);

            com.google.android.material.card.MaterialCardView[] cards = new com.google.android.material.card.MaterialCardView[]{
                holder.card1, holder.card2, holder.card3, holder.card4
            };
            android.widget.ImageView[] ivs = new android.widget.ImageView[]{
                holder.iv1, holder.iv2, holder.iv3, holder.iv4
            };
            android.widget.TextView[] tvTimes = new android.widget.TextView[]{
                holder.tvTime1, holder.tvTime2, holder.tvTime3, holder.tvTime4
            };

            for (int i = 0; i < 4; i++) {
                final int slotIndex = i;
                if (i < photos.size()) {
                    PhotoItem item = photos.get(i);
                    try {
                        String clean = item.photoBase64.contains(",") ? item.photoBase64.split(",")[1] : item.photoBase64;
                        byte[] bytes = android.util.Base64.decode(clean, android.util.Base64.DEFAULT);
                        android.graphics.Bitmap bmp = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                        if (ivs[i] != null) ivs[i].setImageBitmap(bmp);
                    } catch (Exception e) {
                        if (ivs[i] != null) ivs[i].setImageBitmap(null);
                    }
                } else {
                    if (ivs[i] != null) ivs[i].setImageBitmap(null);
                }

                if (cards[i] != null) {
                    if (activeSlots.contains(slotIndex) && slotIndex < photos.size()) {
                        cards[i].setStrokeColor(accentColor);
                        cards[i].setStrokeWidth((int) (2 * getResources().getDisplayMetrics().density));
                    } else {
                        cards[i].setStrokeWidth(0);
                    }

                    cards[i].setOnClickListener(v -> {
                        if (slotIndex < photos.size()) {
                            if (activeSlots.contains(slotIndex)) {
                                activeSlots.remove(slotIndex);
                            } else {
                                activeSlots.add(slotIndex);
                            }
                            notifyDataSetChanged();
                            updateDevDeleteButtonText();
                        }
                    });

                    cards[i].setOnLongClickListener(null);
                }

                if (tvTimes[i] != null) {
                    if (slotIndex < photos.size()) {
                        PhotoItem item = photos.get(slotIndex);
                        long now = System.currentTimeMillis();
                        long diff = PhotoCycleManager.EXPIRY_MILLIS - (now - item.timestamp);
                        if (diff <= 0) {
                            tvTimes[i].setText("Expired");
                            tvTimes[i].setTextColor(android.graphics.Color.parseColor("#FF3B30"));
                        } else {
                            long hours = diff / (3600 * 1000L);
                            long mins = (diff % (3600 * 1000L)) / (60 * 1000L);
                            if (hours > 0 && mins > 0) {
                                tvTimes[i].setText(hours + "h " + mins + "m left");
                            } else if (hours > 0) {
                                tvTimes[i].setText(hours + "h left");
                            } else {
                                tvTimes[i].setText(Math.max(1, mins) + "m left");
                            }
                            tvTimes[i].setTextColor(android.graphics.Color.parseColor("#00E676"));
                        }
                    } else {
                        tvTimes[i].setText("N/A");
                        tvTimes[i].setTextColor(android.graphics.Color.parseColor("#888888"));
                    }
                }
            }
        }

        @Override
        public int getItemCount() {
            return 2;
        }

        class PhotoViewHolder extends androidx.recyclerview.widget.RecyclerView.ViewHolder {
            com.google.android.material.card.MaterialCardView card1, card2, card3, card4;
            android.widget.ImageView iv1, iv2, iv3, iv4;
            android.widget.TextView tvTime1, tvTime2, tvTime3, tvTime4;

            PhotoViewHolder(View v) {
                super(v);
                card1 = v.findViewById(R.id.cardPageThumb1);
                card2 = v.findViewById(R.id.cardPageThumb2);
                card3 = v.findViewById(R.id.cardPageThumb3);
                card4 = v.findViewById(R.id.cardPageThumb4);
                iv1 = v.findViewById(R.id.ivPageThumb1);
                iv2 = v.findViewById(R.id.ivPageThumb2);
                iv3 = v.findViewById(R.id.ivPageThumb3);
                iv4 = v.findViewById(R.id.ivPageThumb4);
                tvTime1 = v.findViewById(R.id.tvDevPhotoTime1);
                tvTime2 = v.findViewById(R.id.tvDevPhotoTime2);
                tvTime3 = v.findViewById(R.id.tvDevPhotoTime3);
                tvTime4 = v.findViewById(R.id.tvDevPhotoTime4);
            }
        }
    }

    private void setupSubscriptionSwitches() {
        int mode = SubscriptionDialogHelper.getSubscriptionMode(this);

        isProgrammaticSwitching = true;
        if (switchMonthlyDemo != null) switchMonthlyDemo.setChecked(mode == SubscriptionDialogHelper.MODE_MONTHLY);
        if (switchLifetimeDemo != null) switchLifetimeDemo.setChecked(mode == SubscriptionDialogHelper.MODE_LIFETIME);
        isProgrammaticSwitching = false;

        updateMonthlyExpiryUi();

        if (switchMonthlyDemo != null) {
            switchMonthlyDemo.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isProgrammaticSwitching) return;
                if (isChecked) {
                    isProgrammaticSwitching = true;
                    if (switchLifetimeDemo != null) switchLifetimeDemo.setChecked(false);
                    isProgrammaticSwitching = false;
                    SubscriptionDialogHelper.setSubscriptionMode(this, SubscriptionDialogHelper.MODE_MONTHLY);
                } else {
                    if (switchLifetimeDemo != null && !switchLifetimeDemo.isChecked()) {
                        SubscriptionDialogHelper.setSubscriptionMode(this, SubscriptionDialogHelper.MODE_FREE);
                    }
                }
                updateMonthlyExpiryUi();
            });
        }

        if (switchLifetimeDemo != null) {
            switchLifetimeDemo.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isProgrammaticSwitching) return;
                if (isChecked) {
                    isProgrammaticSwitching = true;
                    if (switchMonthlyDemo != null) switchMonthlyDemo.setChecked(false);
                    isProgrammaticSwitching = false;
                    SubscriptionDialogHelper.setSubscriptionMode(this, SubscriptionDialogHelper.MODE_LIFETIME);
                } else {
                    if (switchMonthlyDemo != null && !switchMonthlyDemo.isChecked()) {
                        SubscriptionDialogHelper.setSubscriptionMode(this, SubscriptionDialogHelper.MODE_FREE);
                    }
                }
                updateMonthlyExpiryUi();
            });
        }
    }

    private void setupMonthlyDatePicker() {
        View btnSetExpiry = findViewById(R.id.btnSetMonthlyExpiry);
        View layoutExpiry = findViewById(R.id.layoutMonthlyExpiryDate);

        View.OnClickListener pickerListener = v -> {
            java.util.Calendar cal = java.util.Calendar.getInstance();
            long currentExpiry = SubscriptionDialogHelper.getMonthlyExpiryMillis(this);
            if (currentExpiry > 0) cal.setTimeInMillis(currentExpiry);

            android.app.DatePickerDialog datePicker = new android.app.DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    java.util.Calendar selectedCal = java.util.Calendar.getInstance();
                    selectedCal.set(year, month, dayOfMonth, 23, 59, 59);
                    long selectedMs = selectedCal.getTimeInMillis();

                    isProgrammaticSwitching = true;
                    if (switchLifetimeDemo != null) switchLifetimeDemo.setChecked(false);
                    if (switchMonthlyDemo != null) switchMonthlyDemo.setChecked(true);
                    isProgrammaticSwitching = false;

                    SharedPreferences prefs = getSharedPreferences("prefs", MODE_PRIVATE);
                    prefs.edit()
                            .putInt("premium_subscription_mode", SubscriptionDialogHelper.MODE_MONTHLY)
                            .putBoolean("is_premium_unlocked", true)
                            .putLong("monthly_expiry_millis", selectedMs)
                            .apply();

                    String userId = UserManager.getUserId(this);
                    if (!userId.isEmpty()) {
                        com.google.firebase.database.DatabaseReference userRef = com.google.firebase.database.FirebaseDatabase.getInstance("https://i-must-finish-this-in-2026-default-rtdb.asia-southeast1.firebasedatabase.app/")
                                .getReference("profiles").child(userId);
                        userRef.child("isPremium").setValue(true);
                        userRef.child("subscriptionMode").setValue(SubscriptionDialogHelper.MODE_MONTHLY);
                        userRef.child("monthlyExpiryMillis").setValue(selectedMs);
                    }

                    updateMonthlyExpiryUi();
                },
                cal.get(java.util.Calendar.YEAR),
                cal.get(java.util.Calendar.MONTH),
                cal.get(java.util.Calendar.DAY_OF_MONTH)
            );
            datePicker.show();
        };

        if (btnSetExpiry != null) btnSetExpiry.setOnClickListener(pickerListener);
        if (layoutExpiry != null) layoutExpiry.setOnClickListener(pickerListener);
    }

    private void updateMonthlyExpiryUi() {
        android.widget.TextView tvExpiry = findViewById(R.id.tvMonthlyExpiryDate);
        View layoutExpiry = findViewById(R.id.layoutMonthlyExpiryDate);
        View btnSetExpiry = findViewById(R.id.btnSetMonthlyExpiry);

        boolean isMonthly = switchMonthlyDemo != null && switchMonthlyDemo.isChecked();
        if (layoutExpiry != null) {
            layoutExpiry.setEnabled(isMonthly);
            layoutExpiry.setAlpha(isMonthly ? 1.0f : 0.4f);
        }
        if (btnSetExpiry != null) {
            btnSetExpiry.setEnabled(isMonthly);
            btnSetExpiry.setAlpha(isMonthly ? 1.0f : 0.4f);
        }

        if (tvExpiry != null) {
            if (isMonthly) {
                String expiryStr = SubscriptionDialogHelper.getFormattedMonthlyExpiryDate(this);
                tvExpiry.setText(expiryStr.isEmpty() ? "Not set (30 days default)" : "Expires " + expiryStr);
            } else {
                tvExpiry.setText("Disabled (Monthly inactive)");
            }
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Developer Debug Alerts",
                    NotificationManager.IMPORTANCE_HIGH
            );
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) {
                nm.createNotificationChannel(channel);
            }
        }
    }

    private void postSystemNotification(String title, String message) {
        String userId = UserManager.getUserId(this);
        String prefsName = "notification_settings_" + (userId.isEmpty() ? "local" : userId);
        SharedPreferences prefs = getSharedPreferences(prefsName, MODE_PRIVATE);

        boolean soundEnabled = prefs.getBoolean("sound_enabled", true);
        boolean vibrationEnabled = prefs.getBoolean("vibration_enabled", true);
        int vibrationIndex = prefs.getInt(NotificationSettingsActivity.KEY_VIBRATION_PATTERN_INDEX, 0);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(IconManager.getNotificationSmallIcon())
                .setContentTitle(title)
                .setContentText(message)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true);

        if (soundEnabled) {
            String soundUriStr = prefs.getString(NotificationSettingsActivity.KEY_CUSTOM_SOUND_URI, "");
            if (soundUriStr != null && !soundUriStr.isEmpty()) {
                builder.setSound(android.net.Uri.parse(soundUriStr));
            } else {
                builder.setSound(android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION));
            }
        } else {
            builder.setSound(null);
        }

        if (vibrationEnabled) {
            if (vibrationIndex >= 0 && vibrationIndex < VIBRATION_PATTERNS.length) {
                builder.setVibrate(VIBRATION_PATTERNS[vibrationIndex]);
            }
        } else {
            builder.setVibrate(new long[]{0L});
        }

        try {
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                nm.notify((int) System.currentTimeMillis(), builder.build());
            }
        } catch (Exception ignored) {}
    }

    private void triggerCurrentVibration() {
        String userId = UserManager.getUserId(this);
        String prefsName = "notification_settings_" + (userId.isEmpty() ? "local" : userId);
        SharedPreferences prefs = getSharedPreferences(prefsName, MODE_PRIVATE);
        int vibrationIndex = prefs.getInt(NotificationSettingsActivity.KEY_VIBRATION_PATTERN_INDEX, 0);

        if (vibrationIndex < 0 || vibrationIndex >= VIBRATION_PATTERNS.length) vibrationIndex = 0;
        long[] pattern = VIBRATION_PATTERNS[vibrationIndex];

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                android.os.VibratorManager vm = (android.os.VibratorManager) getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
                if (vm != null) {
                    vm.getDefaultVibrator().vibrate(android.os.VibrationEffect.createWaveform(pattern, -1));
                }
            } else {
                android.os.Vibrator v = (android.os.Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
                if (v != null) {
                    v.vibrate(pattern, -1);
                }
            }
        } catch (Exception ignored) {}
    }

    private void setupTimezoneSimulationControls() {
        com.google.android.material.button.MaterialButtonToggleGroup toggleTz = findViewById(R.id.toggleDevTimezone);
        if (toggleTz == null) return;

        String partnerId = UserManager.getPartnerId(this);
        if (partnerId.isEmpty()) return;

        // Check current partner timezone from Firebase
        com.google.firebase.database.FirebaseDatabase.getInstance("https://i-must-finish-this-in-2026-default-rtdb.asia-southeast1.firebasedatabase.app/")
                .getReference("profiles").child(partnerId).child("timeZone").get().addOnSuccessListener(snapshot -> {
            String tz = snapshot.getValue(String.class);
            if (tz == null) tz = "";
            if (tz.contains("London")) {
                toggleTz.check(R.id.btnTzLondon);
            } else if (tz.contains("New_York") || tz.contains("NewYork")) {
                toggleTz.check(R.id.btnTzNy);
            } else if (tz.contains("Kuching")) {
                toggleTz.check(R.id.btnTzSame);
            } else {
                toggleTz.check(R.id.btnTzAuto);
            }
        });

        toggleTz.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            String newTz = "";
            String label = "Auto (Real Partner Device Location/Timezone)";

            if (checkedId == R.id.btnTzSame) {
                newTz = "Asia/Kuching";
                label = "Same Timezone (Asia/Kuching GMT+8)";
            } else if (checkedId == R.id.btnTzLondon) {
                newTz = "Europe/London";
                label = "London Timezone (Europe/London GMT+0)";
            } else if (checkedId == R.id.btnTzNy) {
                newTz = "America/New_York";
                label = "New York Timezone (America/New_York GMT-5)";
            }

            com.google.firebase.database.FirebaseDatabase.getInstance("https://i-must-finish-this-in-2026-default-rtdb.asia-southeast1.firebasedatabase.app/")
                    .getReference("profiles").child(partnerId).child("timeZone").setValue(newTz);

            android.widget.Toast.makeText(this, "Partner Timezone set to " + label, android.widget.Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        ThemeUtils.applyAccentToActivity(this);
        applySwitchAccentTints();
        enforceRedDeleteButtonTint();
        updateMonthlyExpiryUi();
    }

    private void enforceRedDeleteButtonTint() {
        if (btnDevDeletePhoto != null) {
            btnDevDeletePhoto.setBackgroundTintList(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#FF3B30")));
            btnDevDeletePhoto.setTextColor(android.graphics.Color.WHITE);
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
