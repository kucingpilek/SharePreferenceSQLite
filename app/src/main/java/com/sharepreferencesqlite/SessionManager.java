package com.sharepreferencesqlite;
import android.content.*;
public class SessionManager {
    private final SharedPreferences pref;
    public SessionManager(Context c) {
        pref=c.getSharedPreferences("UserSession",Context.MODE_PRIVATE
        ); }
    public void login(long id) {
        pref.edit().putLong("user_id",id).putBoolean("is_login",true).
                apply(); }
    public long id() { return
            pref.getBoolean("is_login",false)?pref.getLong("user_id",-1):-
                    1; }
    public void logout() { pref.edit().clear().apply(); }
}