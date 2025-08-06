package com.rockchip.policy;

import java.util.ArrayList;
import java.util.HashSet;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import android.util.Slog;

public class PolicyInfo {
    private static final String TAG = PolicyInfo.class.getSimpleName();
    public static final int DEFAULT_PRIORITY = 99;
    public int id;
    public final String name;
    public String classname;
    public String dexpath;
    public boolean enabled;
    public int priority = DEFAULT_PRIORITY;
    public final HashSet<String> events = new HashSet<>();
    JSONObject json;
    public PolicyInfo(String policyName){
        this.name = policyName;
    }
    public PolicyInfo(String policyName,JSONObject json){
        this.name = policyName;
        this.json = json;
        if(json != null){
             try {
                this.id = json.getInt("id");
                this.classname = json.getString("classname");
                this.dexpath = json.getString("dexpath");
                this.enabled = json.getBoolean("enable");
                JSONArray array = json.getJSONArray("platform_events");
                for(int i = 0; i < array.length(); i++){
                    addEvent(array.getString(i));
                }
                //this.priority = json.getInt("priority");
             } catch (JSONException e){
                Slog.e(TAG, "json error " , e);
             }
        }
    }
    public void updateEvents(ArrayList<String> eventlist) {
        if (eventlist != null) {
            this.events.clear();
            this.events.addAll(eventlist);
        } else {
            Slog.i(TAG, " updateEvents the eventlist is null.");
        }
    }
    public void addEvent(String event) {
        if (!events.contains(event)) {
            events.add(event);
             Slog.i(TAG, event + " registered in Policy : " + name);
        } else {
            Slog.i(TAG, event + " already registered in Policy : " + name);
        }
    }
    public void removeEvent(String event) {
        if (events.contains(event)) {
            events.remove(event);
        } else {
            Slog.i(TAG, event + " no need unregister in Policy : " + name);
        }
    }

    public JSONArray getActionMapper(String eventName){
        JSONArray actionsArray  = null;
        try{
            JSONArray array = json.getJSONArray("action_mapper");
            
            for(int i = 0; i < array.length(); i++){
                JSONObject jo = array.getJSONObject(i);
                if(eventName.equals(jo.getString("event"))){
                    actionsArray = jo.getJSONArray("actions");
                    return actionsArray;
                }
            }
        } catch (JSONException e){
            Slog.e(TAG, "json error " , e);
        }
        return actionsArray;
    }

    @Override
    public String toString() {
        return "PolicyInfo{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", classname='" + classname + '\'' +
                ", enabled=" + enabled +
                ", priority=" + priority +
                ", events=" + events.toString() +
                '}';
    }
}