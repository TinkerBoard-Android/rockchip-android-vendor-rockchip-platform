package com.rockchip.server;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import android.text.TextUtils;
import android.util.Slog;

public class ActionMapper{
    private final static String TAG = ActionMapper.class.getSimpleName();

    static class ActionPaser{
        String name;
        public ActionPaser(String name){
            this.name = name;
        }

        public String getActionInfo(String data) {
            Slog.i(TAG, "getActionInfo:" +name);
            return null;
        }
    }

    static class ActionPaserJsonImpl extends ActionPaser{
        JSONObject  json;
        public ActionPaserJsonImpl(String name,JSONObject json){
            super(name);
            this.json = json;
        }
        @Override
        public String getActionInfo(String data){
            if (TextUtils.isEmpty(data)) {
                return null;
            }
            Slog.i(TAG, "getActionInfo:"+name +json.toString());
            try {
                String defaultAction = null;
                String matchAction = null;
                String action = json.getString("name");
                String arrayName = "process_list";
                if (action.equals("POWER_BOOST")) {
                    arrayName = "boost_list";
                }else if(action.equals("PROCESS_SCHED")){
                    arrayName = "process_list";
                }
                JSONArray array = json.getJSONArray(arrayName);
                if(array == null){
                    return null;
                }
                for(int i = 0; i < array.length(); i++){
                    try{
                        JSONObject jo = array.getJSONObject(i);
                        String packageStr = jo.getString("package");
                        if(packageStr.startsWith("*")){
                            if (TextUtils.isEmpty(defaultAction)) {
                                jo.put("data",data);
                                defaultAction = jo.toString() ;
                                Slog.i(TAG, "defaultAction:" +defaultAction);
                            }
                        } else{
                            if (packageStr.contains(data)) {
                                jo.put("data",data);
                                matchAction = jo.toString();
                                Slog.i(TAG, "matchAction:" +matchAction);
                                break;
                            }else if (TextUtils.isEmpty(matchAction)) {
                                String[] tmp = packageStr.split("[,|]");
                                if (tmp != null && tmp.length > 0 && data.contains(tmp[0])) {
                                    jo.put("data",data);
                                    matchAction = jo.toString();
                                    Slog.i(TAG, "matchAction:" +matchAction);
                                }
                            }
                        }
                    } catch(JSONException e){
                        Slog.e(TAG, "json error " , e);
                    }
                }
                return TextUtils.isEmpty(matchAction) ? defaultAction : matchAction;
            }catch (Exception exception){
                return null;
            }
        }
    }
    ActionPaser  mActionPaser;
    public ActionMapper(String actionName,JSONObject json){
        mActionPaser = contructPaser(actionName,json);
    }

    private ActionPaser contructPaser(String actionName, JSONObject json){
        Action action;
        try {
            action = Action.valueOf(actionName);
        } catch (Exception e) {
            Slog.e(TAG, "Do not support this action : " + actionName);
            return new ActionPaser(actionName);
        }
        ActionPaser actionPasser;
        switch (action) {
            case POWER_BOOST:
            case PROCESS_SCHED:
                actionPasser = new ActionPaserJsonImpl(actionName, json);
                break;
            case STOP_POWER_BOOST:
            case STOP_PROCESS_SCHED:
            default:
                actionPasser = new ActionPaser(actionName);
                break;
        }
        return actionPasser;
    }

    public String getActionInfo(String data) {
        return mActionPaser.getActionInfo(data);
    }
}