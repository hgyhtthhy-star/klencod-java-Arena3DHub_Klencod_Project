package com.arena3d.hub;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Random;

public class SocialStore {

    private static final String PREFS_NAME = "arena_3d_social_prefs";
    private static final String KEY_PROFILE = "current_profile";
    private static final String KEY_USERS = "registered_users";
    private static final String KEY_FRIENDS = "friends_list";
    private static final String KEY_INCOMING_REQ = "incoming_requests";
    private static final String KEY_OUTGOING_REQ = "outgoing_requests";
    private static final String KEY_MESSAGES = "chat_messages";

    private final SharedPreferences prefs;

    public SocialStore(Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        ensureDefaultDirectory();
    }

    private void ensureDefaultDirectory() {
        try {
            JSONObject users = getUsersMap();
            if (!users.has("ID-1001")) {
                users.put("ID-1001", makeBotUser("ID-1001", "كرار_3D", "ركض 3D", true));
            }
            if (!users.has("ID-1002")) {
                users.put("ID-1002", makeBotUser("ID-1002", "نور_البطل", "مشاركة جماعية", true));
            }
            if (!users.has("ID-1003")) {
                users.put("ID-1003", makeBotUser("ID-1003", "سيف_العراق", "ركض 3D", false));
            }
            if (!users.has("ID-1004")) {
                users.put("ID-1004", makeBotUser("ID-1004", "مريم_ميدان", "مشاركة جماعية", true));
            }
            prefs.edit().putString(KEY_USERS, users.toString()).apply();

            if (!prefs.contains(KEY_INCOMING_REQ)) {
                JSONArray inc = new JSONArray();
                inc.put(new JSONObject()
                        .put("fromId", "ID-1002")
                        .put("fromName", "نور_البطل")
                        .put("status", "pending"));
                prefs.edit().putString(KEY_INCOMING_REQ, inc.toString()).apply();
            }
            if (!prefs.contains(KEY_OUTGOING_REQ)) {
                prefs.edit().putString(KEY_OUTGOING_REQ, new JSONArray().toString()).apply();
            }
            if (!prefs.contains(KEY_FRIENDS)) {
                JSONArray fr = new JSONArray();
                fr.put("ID-1001");
                prefs.edit().putString(KEY_FRIENDS, fr.toString()).apply();
            }
            if (!prefs.contains(KEY_MESSAGES)) {
                JSONObject msgs = new JSONObject();
                JSONArray convo = new JSONArray();
                convo.put(new JSONObject()
                        .put("senderId", "ID-1001")
                        .put("senderName", "كرار_3D")
                        .put("text", "هلا بيك! جاهز لتحدي الركض الثلاثي الأبعاد؟")
                        .put("time", nowTime()));
                msgs.put("ID-1001", convo);
                prefs.edit().putString(KEY_MESSAGES, msgs.toString()).apply();
            }
        } catch (Exception ignored) {
        }
    }

    private JSONObject makeBotUser(String id, String username, String game, boolean activeNow) throws Exception {
        JSONObject u = new JSONObject();
        u.put("userId", id);
        u.put("username", username);
        u.put("currentGame", game);
        u.put("isVirtual", true);
        u.put("lastSeenMillis", activeNow ? System.currentTimeMillis() : (System.currentTimeMillis() - 180000L));
        return u;
    }

    public String nowTime() {
        return new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
    }

    public boolean isLoggedIn() {
        JSONObject p = getCurrentProfile();
        return p != null && p.optString("userId", "").length() > 0;
    }

    public JSONObject getCurrentProfile() {
        String raw = prefs.getString(KEY_PROFILE, "");
        if (raw.isEmpty()) return null;
        try {
            return new JSONObject(raw);
        } catch (Exception e) {
            return null;
        }
    }

    public JSONObject loginOrRegister(String username, String customId) {
        try {
            String cleanName = username != null ? username.trim() : "";
            if (cleanName.isEmpty()) cleanName = "لاعب_3D";
            String cleanId = customId != null ? customId.trim().toUpperCase(Locale.US) : "";
            if (cleanId.isEmpty()) {
                int num = 2000 + new Random().nextInt(7999);
                cleanId = "ID-" + num;
            } else if (!cleanId.startsWith("ID-")) {
                cleanId = "ID-" + cleanId;
            }

            JSONObject profile = new JSONObject();
            profile.put("userId", cleanId);
            profile.put("username", cleanName);
            profile.put("currentGame", "ركض 3D");
            profile.put("lastSeenMillis", System.currentTimeMillis());

            prefs.edit().putString(KEY_PROFILE, profile.toString()).apply();

            JSONObject users = getUsersMap();
            JSONObject dirEntry = new JSONObject();
            dirEntry.put("userId", cleanId);
            dirEntry.put("username", cleanName);
            dirEntry.put("currentGame", "ركض 3D");
            dirEntry.put("isVirtual", false);
            dirEntry.put("lastSeenMillis", System.currentTimeMillis());
            users.put(cleanId, dirEntry);
            prefs.edit().putString(KEY_USERS, users.toString()).apply();
            return profile;
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    public void logout() {
        prefs.edit().remove(KEY_PROFILE).apply();
    }

    public void heartbeat(String currentGame) {
        try {
            long now = System.currentTimeMillis();
            JSONObject p = getCurrentProfile();
            if (p != null) {
                p.put("currentGame", currentGame != null ? currentGame : p.optString("currentGame", "ركض 3D"));
                p.put("lastSeenMillis", now);
                prefs.edit().putString(KEY_PROFILE, p.toString()).apply();

                String uid = p.optString("userId", "");
                JSONObject users = getUsersMap();
                if (users.has(uid)) {
                    JSONObject entry = users.getJSONObject(uid);
                    entry.put("currentGame", p.optString("currentGame", "ركض 3D"));
                    entry.put("lastSeenMillis", now);
                    users.put(uid, entry);
                }
            }
            // Keep sample virtual players pulsing smoothly for realistic group/presence testing
            JSONObject users = getUsersMap();
            if (users.has("ID-1001")) {
                users.getJSONObject("ID-1001").put("lastSeenMillis", now);
            }
            if (users.has("ID-1002")) {
                users.getJSONObject("ID-1002").put("lastSeenMillis", now);
            }
            prefs.edit().putString(KEY_USERS, users.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    public boolean isUserActive(JSONObject userObj) {
        long lastSeen = userObj.optLong("lastSeenMillis", 0L);
        return (System.currentTimeMillis() - lastSeen) <= 45000L;
    }

    public JSONObject getUsersMap() {
        try {
            return new JSONObject(prefs.getString(KEY_USERS, "{}"));
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    public JSONObject findUserByIdOrName(String query) {
        if (query == null) return null;
        String q = query.trim();
        if (q.isEmpty()) return null;
        JSONObject users = getUsersMap();
        String upper = q.toUpperCase(Locale.US);
        if (users.has(upper)) {
            return users.optJSONObject(upper);
        }
        if (users.has("ID-" + upper)) {
            return users.optJSONObject("ID-" + upper);
        }
        java.util.Iterator<String> keys = users.keys();
        while (keys.hasNext()) {
            String k = keys.next();
            JSONObject u = users.optJSONObject(k);
            if (u != null && u.optString("username", "").equalsIgnoreCase(q)) {
                return u;
            }
        }
        return null;
    }

    public JSONArray getFriendsList() {
        try {
            return new JSONArray(prefs.getString(KEY_FRIENDS, "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    public boolean isFriend(String targetId) {
        JSONArray fr = getFriendsList();
        for (int i = 0; i < fr.length(); i++) {
            if (targetId.equalsIgnoreCase(fr.optString(i, ""))) return true;
        }
        return false;
    }

    public JSONArray getIncomingRequests() {
        try {
            return new JSONArray(prefs.getString(KEY_INCOMING_REQ, "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    public String sendFriendRequest(String targetId) {
        try {
            JSONObject p = getCurrentProfile();
            String myId = p != null ? p.optString("userId", "ID-0000") : "ID-0000";
            String cleanTarget = targetId.trim().toUpperCase(Locale.US);
            if (!cleanTarget.startsWith("ID-")) cleanTarget = "ID-" + cleanTarget;
            if (cleanTarget.equals(myId)) return "لا يمكنك إرسال طلب صداقة إلى نفس الـ ID الخاص بك.";
            if (isFriend(cleanTarget)) return "هذا المستخدم موجود بالفعل في قائمة أصدقائك (" + cleanTarget + ").";

            JSONObject targetUser = findUserByIdOrName(cleanTarget);
            if (targetUser == null) {
                // Register discovered peer ID so local/multi-session IDs can be added seamlessly
                JSONObject users = getUsersMap();
                targetUser = makeBotUser(cleanTarget, "لاعب_" + cleanTarget.replace("ID-", ""), "ركض 3D", true);
                users.put(cleanTarget, targetUser);
                prefs.edit().putString(KEY_USERS, users.toString()).apply();
            }

            JSONArray out = new JSONArray(prefs.getString(KEY_OUTGOING_REQ, "[]"));
            for (int i = 0; i < out.length(); i++) {
                if (cleanTarget.equals(out.optString(i, ""))) {
                    return "تم إرسال طلب الصداقة إلى " + cleanTarget + " مسبقاً.";
                }
            }
            out.put(cleanTarget);
            prefs.edit().putString(KEY_OUTGOING_REQ, out.toString()).apply();

            // Auto-add to friends for immediate chat & group play testing while recording request
            JSONArray fr = getFriendsList();
            fr.put(cleanTarget);
            prefs.edit().putString(KEY_FRIENDS, fr.toString()).apply();

            return "تم إرسال طلب الصداقة وإضافة " + targetUser.optString("username", cleanTarget) + " (" + cleanTarget + ") إلى قائمة الأصدقاء.";
        } catch (Exception e) {
            return "تعذر إرسال طلب الصداقة.";
        }
    }

    public void acceptIncomingRequest(String fromId) {
        try {
            JSONArray inc = getIncomingRequests();
            JSONArray nextInc = new JSONArray();
            for (int i = 0; i < inc.length(); i++) {
                JSONObject item = inc.optJSONObject(i);
                if (item != null && !fromId.equalsIgnoreCase(item.optString("fromId", ""))) {
                    nextInc.put(item);
                }
            }
            prefs.edit().putString(KEY_INCOMING_REQ, nextInc.toString()).apply();
            if (!isFriend(fromId)) {
                JSONArray fr = getFriendsList();
                fr.put(fromId);
                prefs.edit().putString(KEY_FRIENDS, fr.toString()).apply();
            }
        } catch (Exception ignored) {
        }
    }

    public JSONArray getMessagesWith(String peerId) {
        try {
            JSONObject root = new JSONObject(prefs.getString(KEY_MESSAGES, "{}"));
            return root.optJSONArray(peerId) != null ? root.optJSONArray(peerId) : new JSONArray();
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    public void sendMessageTo(String peerId, String text) {
        if (peerId == null || peerId.isEmpty() || text == null || text.trim().isEmpty()) return;
        try {
            JSONObject p = getCurrentProfile();
            String myId = p != null ? p.optString("userId", "ME") : "ME";
            String myName = p != null ? p.optString("username", "أنا") : "أنا";

            JSONObject root = new JSONObject(prefs.getString(KEY_MESSAGES, "{}"));
            JSONArray arr = root.optJSONArray(peerId);
            if (arr == null) arr = new JSONArray();

            arr.put(new JSONObject()
                    .put("senderId", myId)
                    .put("senderName", myName)
                    .put("text", text.trim())
                    .put("time", nowTime()));

            root.put(peerId, arr);
            prefs.edit().putString(KEY_MESSAGES, root.toString()).apply();
        } catch (Exception ignored) {
        }
    }
}
