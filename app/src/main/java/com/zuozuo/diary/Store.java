package com.zuozuo.diary;

import android.content.Context;
import android.util.AtomicFile;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Consumer;

public final class Store {
    public static final Object LOCK = new Object();
    public static final int MAX_BYTES = 16 * 1024 * 1024;
    public static byte[] bytes(Models.Data data) throws Exception {
        Models.validate(data); byte[] bytes=encode(data).getBytes(StandardCharsets.UTF_8);
        Models.require(bytes.length<=MAX_BYTES,"记录数据已达到 16 MB 上限。本次未保存，原有记录仍保留；请先导出备份。"); return bytes;
    }
    public static File media(Context c) {
        File dir = new File(c.getFilesDir(), "photos");
        if (!dir.isDirectory() && !dir.mkdirs()) throw new IllegalStateException("无法创建照片目录");
        return dir;
    }
    public static Models.Data load(Context c) throws Exception {
        synchronized (LOCK) {
            AtomicFile f = new AtomicFile(new File(c.getFilesDir(), "diary.json"));
            if (!f.getBaseFile().exists() && !new File(f.getBaseFile() + ".bak").exists()) return new Models.Data();
            return decode(new String(f.readFully(), StandardCharsets.UTF_8));
        }
    }
    public static void save(Context c, Models.Data data) throws Exception {
        synchronized (LOCK) {
            byte[] bytes=bytes(data);
            AtomicFile f = new AtomicFile(new File(c.getFilesDir(), "diary.json"));
            FileOutputStream out = null;
            try { out = f.startWrite(); out.write(bytes); f.finishWrite(out); }
            catch (Exception e) { if (out != null) f.failWrite(out); throw e; }
        }
    }
    public static Models.Data edit(Context c, Consumer<Models.Data> change) throws Exception {
        synchronized (LOCK) { Models.Data d = load(c); change.accept(d); save(c, d); return d; }
    }
    static JSONObject obj(String... pairs) throws JSONException {
        JSONObject o = new JSONObject(); for (int i = 0; i < pairs.length; i += 2) o.put(pairs[i], pairs[i + 1]); return o;
    }
    static JSONObject food(Models.Food f) throws JSONException { return obj("name",f.name,"category",f.category,"unit",f.unit,"amount",f.amount,"leftover",f.leftover,"energy",f.energy,"energyUnit",f.energyUnit,"portionGrams",f.portionGrams); }
    static void readFood(JSONObject o, Models.Food f) throws JSONException {
        f.name=o.getString("name"); f.category=o.getString("category"); f.unit=o.getString("unit"); f.amount=o.getString("amount"); f.leftover=o.getString("leftover");
        f.energy=o.has("energy")?o.getString("energy"):""; f.energyUnit=o.has("energyUnit")?o.getString("energyUnit"):"kcal/kg"; f.portionGrams=o.has("portionGrams")?o.getString("portionGrams"):"";
    }
    public static String encode(Models.Data d) throws JSONException {
        JSONObject root = new JSONObject(); root.put("format", "zuozuo-diary"); root.put("version", 1);
        JSONArray pets=new JSONArray(), entries=new JSONArray(), reminders=new JSONArray(), presets=new JSONArray();
        for (Models.Pet p : d.pets) pets.put(obj("id",p.id,"name",p.name,"species",p.species,"breed",p.breed,"sex",p.sex,"birthday",p.birthday,"adopted",p.adopted,"neutered",p.neutered,"dailyKcal",p.dailyKcal));
        for (Models.Entry e : d.entries) entries.put(entryJson(e));
        for (Models.Reminder r : d.reminders) reminders.put(obj("id",r.id,"petId",r.petId,"type",r.type,"title",r.title,"due",r.due,"repeat",r.repeat,"status",r.status,"note",r.note,"lastNotified",r.lastNotified));
        for (Models.Preset p : d.presets) { JSONObject o=food(p); o.put("id",p.id); o.put("petId",p.petId); presets.put(o); }
        root.put("pets",pets); root.put("entries",entries); root.put("reminders",reminders); root.put("presets",presets);
        return root.toString();
    }
    public static JSONObject entryJson(Models.Entry e) throws JSONException {
        JSONObject o=obj("id",e.id,"petId",e.petId,"type",e.type,"at",e.at,"note",e.note,"reminderId",e.reminderId);
        o.put("details",new JSONObject(e.details)); o.put("photos",new JSONArray(e.photos));
        JSONArray foods=new JSONArray(); for (Models.Food f:e.foods) foods.put(food(f)); o.put("foods",foods); return o;
    }
    public static Models.Entry readEntry(JSONObject o) throws JSONException {
        Models.Entry e=new Models.Entry(); e.id=o.getString("id"); e.petId=o.getString("petId"); e.type=o.getString("type"); e.at=o.getString("at"); e.note=o.getString("note"); e.reminderId=o.getString("reminderId");
        JSONObject details=o.getJSONObject("details"); Iterator<String> keys=details.keys(); while(keys.hasNext()) { String k=keys.next(); e.details.put(k,details.getString(k)); }
        JSONArray photos=o.getJSONArray("photos"); for(int i=0;i<photos.length();i++) e.photos.add(photos.getString(i));
        JSONArray foods=o.getJSONArray("foods"); for(int i=0;i<foods.length();i++) { Models.Food f=new Models.Food(); readFood(foods.getJSONObject(i),f); e.foods.add(f); }
        return e;
    }
    public static Models.Data decode(String json) throws Exception {
        Models.require(json.getBytes(StandardCharsets.UTF_8).length <= MAX_BYTES, "备份数据文件过大");
        JSONObject root=new JSONObject(json);
        Models.require(root.getString("format").equals("zuozuo-diary") && root.getInt("version")==1, "不是受支持的左左日记备份");
        Models.Data d=new Models.Data();
        JSONArray pets=root.getJSONArray("pets"), entries=root.getJSONArray("entries"), reminders=root.getJSONArray("reminders"), presets=root.getJSONArray("presets");
        for(int i=0;i<pets.length();i++) {
            JSONObject o=pets.getJSONObject(i); Models.Pet p=new Models.Pet(); p.id=o.getString("id"); p.name=o.getString("name"); p.species=o.getString("species"); p.breed=o.getString("breed"); p.sex=o.getString("sex"); p.birthday=o.getString("birthday"); p.adopted=o.getString("adopted");
            p.neutered=o.has("neutered")?o.getString("neutered"):"未设置";p.dailyKcal=o.has("dailyKcal")?o.getString("dailyKcal"):"";d.pets.add(p);
        }
        for(int i=0;i<entries.length();i++) d.entries.add(readEntry(entries.getJSONObject(i)));
        for(int i=0;i<reminders.length();i++) {
            JSONObject o=reminders.getJSONObject(i); Models.Reminder r=new Models.Reminder(); r.id=o.getString("id"); r.petId=o.getString("petId"); r.type=o.getString("type"); r.title=o.getString("title"); r.due=o.getString("due"); r.repeat=o.getString("repeat"); r.status=o.getString("status"); r.note=o.getString("note"); r.lastNotified=o.getString("lastNotified"); d.reminders.add(r);
        }
        for(int i=0;i<presets.length();i++) { JSONObject o=presets.getJSONObject(i); Models.Preset p=new Models.Preset(); readFood(o,p); p.id=o.getString("id"); p.petId=o.getString("petId"); d.presets.add(p); }
        Models.validate(d); return d;
    }
}
