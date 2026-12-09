package com.arena3d.hub;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.opengl.GLSurfaceView;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Iterator;

public class MainActivity extends Activity {

    private SocialStore store;
    private GLSurfaceView glSurfaceView;
    private Game3DRenderer renderer;

    private LinearLayout rootLayout;
    private LinearLayout authCard;
    private LinearLayout mainHubArea;
    private LinearLayout playTabView;
    private LinearLayout socialTabView;
    private LinearLayout chatTabView;

    private EditText etUsername;
    private EditText etCustomId;
    private TextView tvMyIdBadge;
    private TextView tvGameStatus;
    private TextView tvScoreBadge;

    private EditText etSearchId;
    private TextView tvSearchResult;
    private LinearLayout friendsContainer;
    private LinearLayout requestsContainer;

    private TextView tvChatHeader;
    private TextView tvChatHistory;
    private EditText etChatInput;
    private String selectedChatPeerId = "ID-1001";

    private final Handler heartbeatHandler = new Handler(Looper.getMainLooper());
    private final Runnable heartbeatRunnable = new Runnable() {
        @Override
        public void run() {
            if (store != null && store.isLoggedIn()) {
                store.heartbeat(renderer != null ? renderer.getActiveMode() : "ركض 3D");
                refreshSocialAndChat(false);
            }
            heartbeatHandler.postDelayed(this, 5000L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        store = new SocialStore(this);

        rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        rootLayout.setBackgroundColor(Color.parseColor("#0B1220"));
        setContentView(rootLayout);

        buildTopBar();
        buildAuthSection();
        buildMainHub();

        updateAuthVisibility();
        heartbeatHandler.postDelayed(heartbeatRunnable, 2000L);
    }

    private void buildTopBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(28, 22, 28, 22);
        bar.setBackgroundColor(Color.parseColor("#111C33"));

        TextView title = new TextView(this);
        title.setText("Arena 3D Hub");
        title.setTextColor(Color.WHITE);
        title.setTextSize(18f);

        View spacer = new View(this);
        LinearLayout.LayoutParams spParams = new LinearLayout.LayoutParams(0, 1, 1f);
        spacer.setLayoutParams(spParams);

        tvMyIdBadge = new TextView(this);
        tvMyIdBadge.setText("غير مسجل");
        tvMyIdBadge.setTextColor(Color.parseColor("#38BDF8"));
        tvMyIdBadge.setTextSize(13f);
        tvMyIdBadge.setPadding(16, 8, 16, 8);
        tvMyIdBadge.setBackground(pillBg("#1E293B", "#38BDF8"));

        bar.addView(title);
        bar.addView(spacer);
        bar.addView(tvMyIdBadge);
        rootLayout.addView(bar);
    }

    private void buildAuthSection() {
        authCard = new LinearLayout(this);
        authCard.setOrientation(LinearLayout.VERTICAL);
        authCard.setPadding(32, 32, 32, 32);
        authCard.setBackground(cardBg("#13203A", "#1E3A5F"));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(24, 24, 24, 24);
        authCard.setLayoutParams(lp);

        TextView heading = new TextView(this);
        heading.setText("تسجيل الدخول وإنشاء ID خاص بك");
        heading.setTextColor(Color.WHITE);
        heading.setTextSize(17f);
        heading.setPadding(0, 0, 0, 16);

        etUsername = new EditText(this);
        etUsername.setHint("اسم المستخدم (مثال: أحمد_3D)");
        etUsername.setTextColor(Color.WHITE);
        etUsername.setHintTextColor(Color.parseColor("#94A3B8"));
        etUsername.setBackground(inputBg());
        etUsername.setPadding(20, 18, 20, 18);

        etCustomId = new EditText(this);
        etCustomId.setHint("ID خاص بك (اختياري، مثال: ID-5050)");
        etCustomId.setTextColor(Color.WHITE);
        etCustomId.setHintTextColor(Color.parseColor("#94A3B8"));
        etCustomId.setBackground(inputBg());
        etCustomId.setPadding(20, 18, 20, 18);
        LinearLayout.LayoutParams idLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        idLp.topMargin = 14;
        etCustomId.setLayoutParams(idLp);

        Button btnLogin = new Button(this);
        btnLogin.setText("دخول وتفعيل الحساب");
        btnLogin.setTextColor(Color.WHITE);
        btnLogin.setBackground(pillBg("#0284C7", "#38BDF8"));
        LinearLayout.LayoutParams btnLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        btnLp.topMargin = 20;
        btnLogin.setLayoutParams(btnLp);
        btnLogin.setOnClickListener(v -> {
            JSONObject created = store.loginOrRegister(
                    etUsername.getText().toString(),
                    etCustomId.getText().toString()
            );
            String uid = created.optString("userId", "");
            Toast.makeText(this, "تم تسجيل الدخول - ID الخاص بك: " + uid, Toast.LENGTH_LONG).show();
            updateAuthVisibility();
            refreshSocialAndChat(true);
        });

        authCard.addView(heading);
        authCard.addView(etUsername);
        authCard.addView(etCustomId);
        authCard.addView(btnLogin);
        rootLayout.addView(authCard);
    }

    private void buildMainHub() {
        mainHubArea = new LinearLayout(this);
        mainHubArea.setOrientation(LinearLayout.VERTICAL);
        mainHubArea.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        // Navigation tabs: 3D Games | ID & Friends | Chat
        LinearLayout tabsRow = new LinearLayout(this);
        tabsRow.setOrientation(LinearLayout.HORIZONTAL);
        tabsRow.setPadding(16, 12, 16, 12);
        tabsRow.setBackgroundColor(Color.parseColor("#0F172A"));

        Button tabPlay = makeTabButton("ألعاب 3D");
        Button tabSocial = makeTabButton("الأصدقاء والـ ID");
        Button tabChat = makeTabButton("المراسلة");

        tabsRow.addView(tabPlay);
        tabsRow.addView(tabSocial);
        tabsRow.addView(tabChat);
        mainHubArea.addView(tabsRow);

        LinearLayout contentContainer = new LinearLayout(this);
        contentContainer.setOrientation(LinearLayout.VERTICAL);
        contentContainer.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        playTabView = buildPlayTab();
        socialTabView = buildSocialTab();
        chatTabView = buildChatTab();

        contentContainer.addView(playTabView);
        contentContainer.addView(socialTabView);
        contentContainer.addView(chatTabView);
        mainHubArea.addView(contentContainer);

        tabPlay.setOnClickListener(v -> showHubTab("play"));
        tabSocial.setOnClickListener(v -> {
            showHubTab("social");
            refreshSocialAndChat(true);
        });
        tabChat.setOnClickListener(v -> {
            showHubTab("chat");
            refreshSocialAndChat(true);
        });

        showHubTab("play");
        rootLayout.addView(mainHubArea);
    }

    private Button makeTabButton(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(Color.WHITE);
        b.setTextSize(13f);
        b.setBackground(pillBg("#1E293B", "#334155"));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(6, 0, 6, 0);
        b.setLayoutParams(lp);
        return b;
    }

    private LinearLayout buildPlayTab() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));

        LinearLayout modeBar = new LinearLayout(this);
        modeBar.setOrientation(LinearLayout.HORIZONTAL);
        modeBar.setPadding(16, 10, 16, 10);
        modeBar.setGravity(Gravity.CENTER_VERTICAL);

        Button btnRun3D = new Button(this);
        btnRun3D.setText("ركض 3D");
        btnRun3D.setTextColor(Color.WHITE);
        btnRun3D.setBackground(pillBg("#059669", "#10B981"));
        btnRun3D.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Button btnGroup3D = new Button(this);
        btnGroup3D.setText("مشاركة جماعية");
        btnGroup3D.setTextColor(Color.WHITE);
        btnGroup3D.setBackground(pillBg("#7C3AED", "#A78BFA"));
        LinearLayout.LayoutParams gLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        gLp.leftMargin = 10;
        btnGroup3D.setLayoutParams(gLp);

        tvScoreBadge = new TextView(this);
        tvScoreBadge.setText("النقاط: 0");
        tvScoreBadge.setTextColor(Color.parseColor("#FBBF24"));
        tvScoreBadge.setPadding(16, 0, 8, 0);

        modeBar.addView(btnRun3D);
        modeBar.addView(btnGroup3D);
        modeBar.addView(tvScoreBadge);
        box.addView(modeBar);

        tvGameStatus = new TextView(this);
        tvGameStatus.setText("وضع الركض 3D جاهز - تحكم بالمسارات والقفز");
        tvGameStatus.setTextColor(Color.parseColor("#CBD5E1"));
        tvGameStatus.setTextSize(12.5f);
        tvGameStatus.setPadding(20, 4, 20, 8);
        box.addView(tvGameStatus);

        renderer = new Game3DRenderer((newScore, statusText) -> runOnUiThread(() -> {
            tvScoreBadge.setText("النقاط: " + newScore);
            tvGameStatus.setText(statusText);
        }));

        glSurfaceView = new GLSurfaceView(this);
        glSurfaceView.setEGLContextClientVersion(2);
        glSurfaceView.setRenderer(renderer);
        glSurfaceView.setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
        glSurfaceView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        box.addView(glSurfaceView);

        btnRun3D.setOnClickListener(v -> {
            renderer.setMode("ركض 3D");
            store.heartbeat("ركض 3D");
            tvGameStatus.setText("تم تفعيل لعبة الركض 3D مع لاعبين افتراضيين في المسار");
        });
        btnGroup3D.setOnClickListener(v -> {
            renderer.setMode("مشاركة جماعية");
            store.heartbeat("مشاركة جماعية");
            tvGameStatus.setText("تم دخول ساحة المشاركة الجماعية 3D مع الأصدقاء واللاعبين النشطين");
        });

        LinearLayout controlsRow = new LinearLayout(this);
        controlsRow.setOrientation(LinearLayout.HORIZONTAL);
        controlsRow.setPadding(16, 12, 16, 16);
        controlsRow.setBackgroundColor(Color.parseColor("#0F172A"));

        Button btnLeft = new Button(this);
        btnLeft.setText("◀ يسار");
        btnLeft.setTextColor(Color.WHITE);
        btnLeft.setBackground(pillBg("#1E293B", "#475569"));
        btnLeft.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        btnLeft.setOnClickListener(v -> renderer.moveLane(-1));

        Button btnJump = new Button(this);
        btnJump.setText("▲ قفز");
        btnJump.setTextColor(Color.WHITE);
        btnJump.setBackground(pillBg("#0284C7", "#38BDF8"));
        LinearLayout.LayoutParams jLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        jLp.leftMargin = 8;
        jLp.rightMargin = 8;
        btnJump.setLayoutParams(jLp);
        btnJump.setOnClickListener(v -> renderer.jump());

        Button btnRight = new Button(this);
        btnRight.setText("يمين ▶");
        btnRight.setTextColor(Color.WHITE);
        btnRight.setBackground(pillBg("#1E293B", "#475569"));
        btnRight.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        btnRight.setOnClickListener(v -> renderer.moveLane(1));

        controlsRow.addView(btnLeft);
        controlsRow.addView(btnJump);
        controlsRow.addView(btnRight);
        box.addView(controlsRow);

        return box;
    }

    private LinearLayout buildSocialTab() {
        ScrollView sv = new ScrollView(this);
        sv.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(24, 18, 24, 28);

        TextView lblSearch = new TextView(this);
        lblSearch.setText("بحث عن مستخدم بالـ ID أو الاسم وإرسال طلب صداقة");
        lblSearch.setTextColor(Color.WHITE);
        lblSearch.setTextSize(15f);

        etSearchId = new EditText(this);
        etSearchId.setHint("أدخل ID مثل: ID-1002 أو اسم اللاعب");
        etSearchId.setTextColor(Color.WHITE);
        etSearchId.setHintTextColor(Color.parseColor("#94A3B8"));
        etSearchId.setBackground(inputBg());
        etSearchId.setPadding(20, 16, 20, 16);
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sLp.topMargin = 10;
        etSearchId.setLayoutParams(sLp);

        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        actionRow.setPadding(0, 10, 0, 8);

        Button btnSearch = new Button(this);
        btnSearch.setText("بحث عن ID");
        btnSearch.setTextColor(Color.WHITE);
        btnSearch.setBackground(pillBg("#1E293B", "#38BDF8"));
        btnSearch.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        btnSearch.setOnClickListener(v -> {
            JSONObject found = store.findUserByIdOrName(etSearchId.getText().toString());
            if (found != null) {
                boolean active = store.isUserActive(found);
                tvSearchResult.setText("النتيجة: " + found.optString("username") +
                        " | " + found.optString("userId") +
                        " | الحالة: " + (active ? "نشط الآن" : "غير نشط") +
                        " | اللعبة: " + found.optString("currentGame"));
            } else {
                tvSearchResult.setText("لم يتم العثور على مستخدم مطابق؛ يمكنك إرسال طلب صداقة مباشرة إلى الـ ID المكتوب.");
            }
        });

        Button btnSendReq = new Button(this);
        btnSendReq.setText("إرسال طلب صداقة");
        btnSendReq.setTextColor(Color.WHITE);
        btnSendReq.setBackground(pillBg("#059669", "#10B981"));
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        rLp.leftMargin = 10;
        btnSendReq.setLayoutParams(rLp);
        btnSendReq.setOnClickListener(v -> {
            String target = etSearchId.getText().toString().trim();
            if (target.isEmpty()) {
                Toast.makeText(this, "أدخل ID الشخص أولاً", Toast.LENGTH_SHORT).show();
                return;
            }
            String msg = store.sendFriendRequest(target);
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
            refreshSocialAndChat(true);
        });

        actionRow.addView(btnSearch);
        actionRow.addView(btnSendReq);

        tvSearchResult = new TextView(this);
        tvSearchResult.setText("ابحث برقم ID أو أرسل طلب صداقة مباشرة.");
        tvSearchResult.setTextColor(Color.parseColor("#CBD5E1"));
        tvSearchResult.setTextSize(12.5f);
        tvSearchResult.setPadding(8, 6, 8, 14);

        TextView lblReq = new TextView(this);
        lblReq.setText("طلبات الصداقة الواردة");
        lblReq.setTextColor(Color.parseColor("#FBBF24"));
        lblReq.setTextSize(14f);

        requestsContainer = new LinearLayout(this);
        requestsContainer.setOrientation(LinearLayout.VERTICAL);
        requestsContainer.setPadding(0, 8, 0, 14);

        TextView lblFriends = new TextView(this);
        lblFriends.setText("الأصدقاء واللاعبون (حالة النشاط المباشرة)");
        lblFriends.setTextColor(Color.parseColor("#38BDF8"));
        lblFriends.setTextSize(14f);

        friendsContainer = new LinearLayout(this);
        friendsContainer.setOrientation(LinearLayout.VERTICAL);
        friendsContainer.setPadding(0, 8, 0, 14);

        Button btnLogout = new Button(this);
        btnLogout.setText("تسجيل الخروج");
        btnLogout.setTextColor(Color.WHITE);
        btnLogout.setBackground(pillBg("#991B1B", "#EF4444"));
        btnLogout.setOnClickListener(v -> {
            store.logout();
            updateAuthVisibility();
        });

        box.addView(lblSearch);
        box.addView(etSearchId);
        box.addView(actionRow);
        box.addView(tvSearchResult);
        box.addView(lblReq);
        box.addView(requestsContainer);
        box.addView(lblFriends);
        box.addView(friendsContainer);
        box.addView(btnLogout);

        sv.addView(box);
        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));
        wrapper.addView(sv);
        return wrapper;
    }

    private LinearLayout buildChatTab() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(24, 18, 24, 18);
        box.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));

        tvChatHeader = new TextView(this);
        tvChatHeader.setText("المراسلة مع: ID-1001");
        tvChatHeader.setTextColor(Color.WHITE);
        tvChatHeader.setTextSize(15f);
        tvChatHeader.setPadding(0, 0, 0, 10);

        ScrollView msgScroll = new ScrollView(this);
        msgScroll.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        msgScroll.setBackground(cardBg("#111C33", "#1E293B"));
        msgScroll.setPadding(16, 16, 16, 16);

        tvChatHistory = new TextView(this);
        tvChatHistory.setTextColor(Color.parseColor("#E2E8F0"));
        tvChatHistory.setTextSize(13.5f);
        msgScroll.addView(tvChatHistory);

        LinearLayout sendRow = new LinearLayout(this);
        sendRow.setOrientation(LinearLayout.HORIZONTAL);
        sendRow.setPadding(0, 12, 0, 0);

        etChatInput = new EditText(this);
        etChatInput.setHint("اكتب رسالتك هنا...");
        etChatInput.setTextColor(Color.WHITE);
        etChatInput.setHintTextColor(Color.parseColor("#94A3B8"));
        etChatInput.setBackground(inputBg());
        etChatInput.setPadding(18, 16, 18, 16);
        etChatInput.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Button btnSend = new Button(this);
        btnSend.setText("إرسال");
        btnSend.setTextColor(Color.WHITE);
        btnSend.setBackground(pillBg("#0284C7", "#38BDF8"));
        LinearLayout.LayoutParams sBtnLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        sBtnLp.leftMargin = 10;
        btnSend.setLayoutParams(sBtnLp);
        btnSend.setOnClickListener(v -> {
            String txt = etChatInput.getText().toString().trim();
            if (txt.isEmpty()) return;
            store.sendMessageTo(selectedChatPeerId, txt);
            etChatInput.setText("");
            refreshSocialAndChat(true);
        });

        sendRow.addView(etChatInput);
        sendRow.addView(btnSend);

        box.addView(tvChatHeader);
        box.addView(msgScroll);
        box.addView(sendRow);
        return box;
    }

    private void showHubTab(String tab) {
        playTabView.setVisibility("play".equals(tab) ? View.VISIBLE : View.GONE);
        socialTabView.setVisibility("social".equals(tab) ? View.VISIBLE : View.GONE);
        chatTabView.setVisibility("chat".equals(tab) ? View.VISIBLE : View.GONE);
    }

    private void updateAuthVisibility() {
        boolean loggedIn = store.isLoggedIn();
        authCard.setVisibility(loggedIn ? View.GONE : View.VISIBLE);
        mainHubArea.setVisibility(loggedIn ? View.VISIBLE : View.GONE);

        JSONObject p = store.getCurrentProfile();
        if (loggedIn && p != null) {
            tvMyIdBadge.setText(p.optString("username", "لاعب") + " | " + p.optString("userId", ""));
            store.heartbeat(renderer != null ? renderer.getActiveMode() : "ركض 3D");
        } else {
            tvMyIdBadge.setText("غير مسجل");
        }
    }

    private void refreshSocialAndChat(boolean updateChat) {
        if (!store.isLoggedIn()) return;

        // 1. Incoming friend requests
        requestsContainer.removeAllViews();
        JSONArray inc = store.getIncomingRequests();
        if (inc.length() == 0) {
            TextView none = new TextView(this);
            none.setText("لا توجد طلبات صداقة معلقة.");
            none.setTextColor(Color.parseColor("#94A3B8"));
            none.setTextSize(12.5f);
            requestsContainer.addView(none);
        } else {
            for (int i = 0; i < inc.length(); i++) {
                JSONObject r = inc.optJSONObject(i);
                if (r == null) continue;
                String fromId = r.optString("fromId", "");
                String fromName = r.optString("fromName", fromId);

                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(16, 12, 16, 12);
                row.setBackground(cardBg("#111C33", "#1E293B"));
                LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                rLp.bottomMargin = 8;
                row.setLayoutParams(rLp);

                TextView tvInfo = new TextView(this);
                tvInfo.setText(fromName + " (" + fromId + ")");
                tvInfo.setTextColor(Color.WHITE);
                tvInfo.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

                Button btnAccept = new Button(this);
                btnAccept.setText("قبول");
                btnAccept.setTextColor(Color.WHITE);
                btnAccept.setBackground(pillBg("#059669", "#10B981"));
                btnAccept.setOnClickListener(v -> {
                    store.acceptIncomingRequest(fromId);
                    refreshSocialAndChat(true);
                });

                row.addView(tvInfo);
                row.addView(btnAccept);
                requestsContainer.addView(row);
            }
        }

        // 2. Friends & Active Presence list
        friendsContainer.removeAllViews();
        JSONArray friends = store.getFriendsList();
        JSONObject users = store.getUsersMap();
        JSONObject me = store.getCurrentProfile();
        String myId = me != null ? me.optString("userId", "") : "";

        for (int i = 0; i < friends.length(); i++) {
            String fid = friends.optString(i, "");
            if (fid.isEmpty() || fid.equalsIgnoreCase(myId)) continue;
            JSONObject u = users.optJSONObject(fid);
            String uname = u != null ? u.optString("username", fid) : fid;
            String game = u != null ? u.optString("currentGame", "ركض 3D") : "ركض 3D";
            boolean active = (u != null) && store.isUserActive(u);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(16, 14, 16, 14);
            row.setBackground(cardBg("#111C33", "#1E293B"));
            LinearLayout.LayoutParams fLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            fLp.bottomMargin = 8;
            row.setLayoutParams(fLp);

            TextView tvFriend = new TextView(this);
            String presenceText = active ? "● نشط الآن" : "○ غير نشط";
            tvFriend.setText(uname + " (" + fid + ")\n" + presenceText + " - " + game);
            tvFriend.setTextColor(active ? Color.parseColor("#34D399") : Color.parseColor("#94A3B8"));
            tvFriend.setTextSize(13f);
            tvFriend.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            Button btnMsg = new Button(this);
            btnMsg.setText("مراسلة");
            btnMsg.setTextColor(Color.WHITE);
            btnMsg.setBackground(pillBg("#0284C7", "#38BDF8"));
            btnMsg.setOnClickListener(v -> {
                selectedChatPeerId = fid;
                showHubTab("chat");
                refreshSocialAndChat(true);
            });

            row.addView(tvFriend);
            row.addView(btnMsg);
            friendsContainer.addView(row);
        }

        // Also show other known users in directory so user can inspect online status or add by ID
        Iterator<String> keys = users.keys();
        while (keys.hasNext()) {
            String uid = keys.next();
            if (uid.equalsIgnoreCase(myId) || store.isFriend(uid)) continue;
            JSONObject u = users.optJSONObject(uid);
            if (u == null) continue;
            boolean active = store.isUserActive(u);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(16, 12, 16, 12);
            row.setBackground(cardBg("#0F172A", "#1E293B"));
            LinearLayout.LayoutParams oLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            oLp.bottomMargin = 8;
            row.setLayoutParams(oLp);

            TextView tvOther = new TextView(this);
            tvOther.setText(u.optString("username", uid) + " (" + uid + ") - " +
                    (active ? "نشط" : "غير نشط"));
            tvOther.setTextColor(active ? Color.parseColor("#38BDF8") : Color.parseColor("#94A3B8"));
            tvOther.setTextSize(12.5f);
            tvOther.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            Button btnAdd = new Button(this);
            btnAdd.setText("+ إضافة");
            btnAdd.setTextColor(Color.WHITE);
            btnAdd.setBackground(pillBg("#334155", "#64748B"));
            btnAdd.setOnClickListener(v -> {
                String resMsg = store.sendFriendRequest(uid);
                Toast.makeText(this, resMsg, Toast.LENGTH_SHORT).show();
                refreshSocialAndChat(true);
            });

            row.addView(tvOther);
            row.addView(btnAdd);
            friendsContainer.addView(row);
        }

        if (updateChat) {
            JSONObject peer = users.optJSONObject(selectedChatPeerId);
            boolean peerActive = peer != null && store.isUserActive(peer);
            String peerName = peer != null ? peer.optString("username", selectedChatPeerId) : selectedChatPeerId;
            tvChatHeader.setText(peerName + " (" + selectedChatPeerId + ") - " +
                    (peerActive ? "نشط الآن" : "غير نشط"));

            JSONArray msgs = store.getMessagesWith(selectedChatPeerId);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < msgs.length(); i++) {
                JSONObject m = msgs.optJSONObject(i);
                if (m == null) continue;
                sb.append("[").append(m.optString("time", "")).append("] ")
                        .append(m.optString("senderName", "")).append(": ")
                        .append(m.optString("text", "")).append("\n\n");
            }
            if (sb.length() == 0) {
                sb.append("لا توجد رسائل بعد. ابدأ المراسلة الآن.");
            }
            tvChatHistory.setText(sb.toString().trim());
        }
    }

    private GradientDrawable pillBg(String fillHex, String strokeHex) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(Color.parseColor(fillHex));
        gd.setCornerRadius(24f);
        gd.setStroke(2, Color.parseColor(strokeHex));
        return gd;
    }

    private GradientDrawable cardBg(String fillHex, String strokeHex) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(Color.parseColor(fillHex));
        gd.setCornerRadius(28f);
        gd.setStroke(2, Color.parseColor(strokeHex));
        return gd;
    }

    private GradientDrawable inputBg() {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(Color.parseColor("#0F172A"));
        gd.setCornerRadius(20f);
        gd.setStroke(2, Color.parseColor("#334155"));
        return gd;
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (glSurfaceView != null) {
            glSurfaceView.onPause();
        }
        heartbeatHandler.removeCallbacks(heartbeatRunnable);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (glSurfaceView != null) {
            glSurfaceView.onResume();
        }
        if (store != null && store.isLoggedIn()) {
            store.heartbeat(renderer != null ? renderer.getActiveMode() : "ركض 3D");
        }
        heartbeatHandler.postDelayed(heartbeatRunnable, 2000L);
    }
}