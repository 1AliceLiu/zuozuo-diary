package com.zuozuo.diary;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.Bundle;
import android.widget.*;
import org.json.JSONObject;
import java.io.*;
import java.time.*;
import java.util.*;

public final class EntryForm extends LockedActivity {
    Models.Entry entry; Models.Data data; LinearLayout content; EditText note; Spinner pets;
    final Map<String,EditText> fields=new LinkedHashMap<>(); final Map<String,Spinner> choices=new LinkedHashMap<>();
    final List<FoodRow> foodRows=new ArrayList<>(); CheckBox remember; boolean editing, returningPicker;
    String nextDate=""; Button nextButton; boolean rememberFood;
    static class FoodRow { EditText name,amount,leftover,energy,portion; Spinner category,unit,energyUnit; TextView calories; LinearLayout portionBox; }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            data=Store.load(this); editing=getIntent().hasExtra("entry");
            if(state!=null && state.containsKey("draft")) { entry=Store.readEntry(new JSONObject(state.getString("draft"))); nextDate=state.getString("nextDate",""); rememberFood=state.getBoolean("rememberFood"); }
            else if(editing) entry=Store.readEntry(new JSONObject(getIntent().getStringExtra("entry")));
            else {
                entry=new Models.Entry(); entry.petId=getIntent().getStringExtra("pet"); entry.type=getIntent().getStringExtra("type");
                if(getIntent().hasExtra("copy")) { Models.Entry old=Store.readEntry(new JSONObject(getIntent().getStringExtra("copy"))); entry.foods=old.foods; for(Models.Food f:entry.foods) f.leftover=""; }
            }
            if(data.pets.isEmpty()) { finish(); return; }
            if(entry.type.equals("饮食") && entry.foods.isEmpty()) entry.foods.add(new Models.Food());
            render();
        } catch(Exception e) { Ui.error(this,e); }
    }
    void render() {
        fields.clear(); choices.clear(); foodRows.clear(); LinearLayout root=Ui.shell(this); content=Ui.scroll(root,true);
        Ui.action(content,"‹ 返回",false,()->confirmExit()); Ui.heading(content,(editing?"编辑":"记录")+entry.type);
        String[] names=new String[data.pets.size()]; String chosen=""; for(int i=0;i<names.length;i++) { names[i]=data.pets.get(i).name; if(data.pets.get(i).id.equals(entry.petId)) chosen=names[i]; }
        pets=Ui.select(content,"记录属于哪只宠物",names,chosen); for(int i=0;i<data.pets.size();i++) if(data.pets.get(i).id.equals(entry.petId)) pets.setSelection(i);
        Button time=Ui.button(this,(entry.type.equals("饮食")?"投放时间  ":"记录时间  ")+entry.at.replace('T',' '),false,()->Ui.dateTime(this,entry.at,value->{entry.at=value; capture(); render();})); content.addView(time); Ui.gap(content,8);
        if(entry.type.equals("饮食")) {
            content.addView(Ui.text(this,"同一餐的食物共用上方投放时间；不同时投放请分条记录。已吃量＝投喂量－剩余量，热量按实际吃下的克数计算。",14,Ui.muted(this)));
            for(Models.Food f:entry.foods) addFoodRow(f);
            Ui.action(content,"＋ 添加一种食物",false,()->{capture(); entry.foods.add(new Models.Food()); render();});
            Ui.action(content,"从常用食物选择",false,()->choosePreset());
            remember=new CheckBox(this); remember.setText("保存为这只宠物的常用食物"); remember.setChecked(rememberFood); content.addView(remember);
        } else if(entry.type.equals("驱虫")) {
            select("驱虫类型",new String[]{"体内", "体外", "内外同驱"},"体外"); input("产品",false); input("使用情况",false); nextReminder("下次驱虫提醒（可选）");
        } else if(entry.type.equals("就医")) {
            input("就诊原因",false); input("医院",false); multiline("诊断"); multiline("医嘱"); input("费用",true); nextReminder("复诊提醒（可选）");
        } else if(entry.type.equals("用药")) {
            input("药品",false); input("用量（按医嘱）",false); input("费用",true);
            content.addView(Ui.text(this,"这里记录已经完成的用药。未来用药请添加提醒。",14,Ui.muted(this)));
        } else if(entry.type.equals("体重")) input("体重(kg)",true);
        else {
            select("食欲",new String[]{"未观察","正常","减少","增加","不进食"},"未观察");
            select("精神",new String[]{"未观察","正常","活跃","没精神"},"未观察");
            select("排便",new String[]{"未观察","正常","偏软","稀便","偏硬","其他"},"未观察");
        }
        note=Ui.note(content,"备注（可选）",entry.note); Ui.heading(content,"照片与检查单");
        for(String name:new ArrayList<>(entry.photos)) {
            LinearLayout row=Ui.row(this); ImageView thumb=new ImageView(this); Bitmap bitmap=thumbnail(new File(Store.media(this),name),240); thumb.setImageBitmap(bitmap); thumb.setScaleType(ImageView.ScaleType.CENTER_CROP); thumb.setContentDescription("查看附件照片"); thumb.setOnClickListener(v->showPhoto(this,name)); row.addView(thumb,new LinearLayout.LayoutParams(Ui.dp(this,76),Ui.dp(this,76)));
            Button remove=Ui.button(this,"移除照片",false,()->{capture(); entry.photos.remove(name); render();}); row.addView(remove); content.addView(row); Ui.gap(content,8);
        }
        Ui.action(content,"＋ 选择照片 / 检查单图片",false,()->{capture(); if(entry.photos.size()>=12) {Ui.toast(this,"每条记录最多 12 张照片");return;} Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE); returningPicker=true; startActivityForResult(i,100);});
        LinearLayout footer=Ui.column(this); footer.setPadding(Ui.dp(this,20),Ui.dp(this,8),Ui.dp(this,20),Ui.dp(this,12)); Ui.action(footer,"保存记录",true,()->save()); root.addView(footer);
    }
    void input(String key,boolean numeric) { fields.put(key,Ui.input(content,key+((key.equals("费用")||key.equals("医院"))?"（可选）":""),entry.get(key),numeric)); }
    void multiline(String key) { fields.put(key,Ui.note(content,key+"（可选）",entry.get(key))); }
    void select(String key,String[] values,String fallback) { choices.put(key,Ui.select(content,key,values,entry.get(key).isEmpty()?fallback:entry.get(key))); }
    void nextReminder(String text) {
        nextButton=Ui.button(this,nextDate.isEmpty()?text:nextDate.replace('T',' '),false,()->Ui.dateTime(this,nextDate.isEmpty()?LocalDate.now().plusMonths(1).atTime(9,0).toString():nextDate,v->{nextDate=v; nextButton.setText(v.replace('T',' '));}));
        content.addView(nextButton); Ui.action(content,"清除本次新增提醒",false,()->{nextDate=""; nextButton.setText(text);});
    }
    void addFoodRow(Models.Food f) {
        LinearLayout card=Ui.card(content); Ui.label(card,"食物 "+(foodRows.size()+1)); FoodRow r=new FoodRow();
        r.name=Ui.input(card,"食物名称 / 品牌",f.name,false); r.category=Ui.select(card,"分类",Models.CATEGORIES,f.category);
        r.amount=Ui.input(card,"投喂量",f.amount,true); r.unit=Ui.select(card,"单位",Models.UNITS,f.unit); r.leftover=Ui.input(card,"剩余量（可选，同一单位）",f.leftover,true); foodRows.add(r);
        Ui.action(card,"全部吃完（剩余量填 0）",false,()->r.leftover.setText("0"));
        r.energy=Ui.input(card,"包装热量（可选）",f.energy,true); r.energyUnit=Ui.select(card,"热量单位",Models.ENERGY_UNITS,f.energyUnit);
        r.portionBox=Ui.column(this); card.addView(r.portionBox); r.portion=Ui.input(r.portionBox,"每份净重（克）",f.portionGrams,true);
        card.addView(Ui.text(this,"按手中包装的代谢能填写，注意地区和口味。每份净重仅用于包装热量换算；罐、袋等投喂量需改用实际克数。",13,Ui.muted(this)));
        r.calories=Ui.text(this,"",16,Ui.green(this)); r.calories.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);card.addView(r.calories);
        android.text.TextWatcher watcher=new android.text.TextWatcher(){public void beforeTextChanged(CharSequence s,int start,int count,int after){} public void onTextChanged(CharSequence s,int start,int before,int count){} public void afterTextChanged(android.text.Editable s){preview(r);}};
        for(EditText input:new EditText[]{r.amount,r.leftover,r.energy,r.portion})input.addTextChangedListener(watcher);
        android.widget.AdapterView.OnItemSelectedListener selected=new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> p){} public void onItemSelected(android.widget.AdapterView<?> p,android.view.View v,int pos,long id){preview(r);}};
        r.unit.setOnItemSelectedListener(selected);r.energyUnit.setOnItemSelectedListener(selected);preview(r);
        Ui.action(card,"移除此食物",false,()->{capture(); entry.foods.remove(f); render();});
    }
    Models.Food readRow(FoodRow r) {
        Models.Food f=new Models.Food();f.name=Ui.value(r.name);f.category=Ui.selected(r.category);f.unit=Ui.selected(r.unit);f.amount=Ui.value(r.amount);f.leftover=Ui.value(r.leftover);
        f.energy=Ui.value(r.energy);f.energyUnit=Ui.selected(r.energyUnit);f.portionGrams=Ui.value(r.portion);return f;
    }
    void preview(FoodRow r) {
        Models.Food f=readRow(r);r.portionBox.setVisibility(f.energyUnit.equals("kcal/份")?android.view.View.VISIBLE:android.view.View.GONE);
        try { if(f.amount.isEmpty())r.calories.setText("填写投喂量后显示已吃量与卡路里");else {if(f.name.isEmpty())f.name="食物";Models.food(f);r.calories.setText(Models.calorieText(f));} }
        catch(IllegalArgumentException e){r.calories.setText(e.getMessage());}
    }
    void capture() {
        if(remember!=null)rememberFood=remember.isChecked();
        if(pets!=null && pets.getSelectedItemPosition()>=0) entry.petId=data.pets.get(pets.getSelectedItemPosition()).id;
        if(note!=null) entry.note=Ui.value(note);
        for(Map.Entry<String,EditText> v:fields.entrySet()) entry.details.put(v.getKey(),Ui.value(v.getValue()));
        for(Map.Entry<String,Spinner> v:choices.entrySet()) entry.details.put(v.getKey(),Ui.selected(v.getValue()));
        for(int i=0;i<foodRows.size() && i<entry.foods.size();i++) Models.copyFood(readRow(foodRows.get(i)),entry.foods.get(i));
    }
    void choosePreset() {
        capture(); List<Models.Preset> options=new ArrayList<>(); for(Models.Preset p:data.presets) if(p.petId.equals(entry.petId)) options.add(p);
        if(options.isEmpty()) { Ui.toast(this,"保存饮食记录时勾选“保存为常用食物”即可添加"); return; }
        String[] names=new String[options.size()]; for(int i=0;i<names.length;i++) names[i]=options.get(i).name+" · "+options.get(i).amount+options.get(i).unit+"\n"+Models.energyLabel(options.get(i));
        new AlertDialog.Builder(this).setTitle("常用食物").setItems(names,(dialog,index)->{ Models.Preset p=options.get(index); Models.Food f=new Models.Food(); Models.copyFood(p,f);f.leftover="";
            if(entry.foods.size()==1 && entry.foods.get(0).name.isEmpty()) entry.foods.clear(); entry.foods.add(f); render(); }).show();
    }
    void save() {
        capture();
        try {
            Models.require(!LocalDateTime.parse(entry.at).isAfter(LocalDateTime.now().plusMinutes(1)),"这页记录已发生的事情，未来事项请添加提醒");
            if(entry.type.equals("驱虫")) Models.require(!entry.get("产品").isEmpty(),"请填写驱虫产品");
            if(entry.type.equals("就医")) Models.require(!entry.get("就诊原因").isEmpty(),"请填写就诊原因");
            if(entry.type.equals("用药")) Models.require(!entry.get("药品").isEmpty(),"请填写药品名称");
            if(!nextDate.isEmpty()) Models.require(LocalDateTime.parse(nextDate).isAfter(LocalDateTime.now()),"提醒时间应在未来");
            Store.edit(this,d->{
                if(editing) d.entries.removeIf(e->e.id.equals(entry.id)); d.entries.add(entry);
                if(remember!=null && remember.isChecked()) for(Models.Food f:entry.foods) {
                    d.presets.removeIf(p->p.petId.equals(entry.petId) && p.name.equals(f.name) && p.category.equals(f.category));
                    Models.Preset p=new Models.Preset(); p.petId=entry.petId; Models.copyFood(f,p);p.leftover=""; d.presets.add(p);
                }
                if(!nextDate.isEmpty()) { Models.Reminder r=new Models.Reminder(); r.petId=entry.petId; r.type=entry.type; r.title=entry.type.equals("驱虫")?entry.get("产品"):"复诊："+entry.get("就诊原因"); r.due=nextDate; d.reminders.add(r); }
            });
            Reminders.schedule(this); Ui.toast(this,"记录已保存"); finish();
        } catch(Exception e) { Ui.error(this,e); }
    }
    @Override public void onSaveInstanceState(Bundle out) { capture(); try { out.putString("draft",Store.entryJson(entry).toString()); out.putString("nextDate",nextDate); out.putBoolean("rememberFood",rememberFood); } catch(Exception ignored) { } super.onSaveInstanceState(out); }
    @Override public void onBackPressed() { confirmExit(); }
    void confirmExit() { new AlertDialog.Builder(this).setTitle("放弃本次编辑？").setMessage("尚未保存的修改将被丢弃。").setNegativeButton("继续编辑",null).setPositiveButton("放弃",(d,w)->finish()).show(); }
    @Override protected void onActivityResult(int request,int result,Intent intent) {
        super.onActivityResult(request,result,intent);
        if(request==100 && result==RESULT_OK && intent!=null) {
            try { entry.photos.add(importPhoto(intent.getData())); render(); } catch(Exception e) { Ui.error(this,e); }
        }
    }
    String importPhoto(Uri uri) throws Exception {
        byte[] bytes; try(InputStream in=getContentResolver().openInputStream(uri); ByteArrayOutputStream out=new ByteArrayOutputStream()) {
            byte[] buf=new byte[8192]; int n; while((n=in.read(buf))!=-1) { if(out.size()+n>16*1024*1024) throw new IOException("请使用小于 16 MB 的图片"); out.write(buf,0,n); } bytes=out.toByteArray();
        }
        BitmapFactory.Options bounds=new BitmapFactory.Options(); bounds.inJustDecodeBounds=true; BitmapFactory.decodeByteArray(bytes,0,bytes.length,bounds);
        Models.require(bounds.outWidth>0 && bounds.outHeight>0,"无法读取这张图片");
        BitmapFactory.Options options=new BitmapFactory.Options(); options.inSampleSize=1; while(Math.max(bounds.outWidth,bounds.outHeight)/options.inSampleSize>1800) options.inSampleSize*=2;
        Bitmap b=BitmapFactory.decodeByteArray(bytes,0,bytes.length,options); Models.require(b!=null,"图片解码失败");
        try{android.media.ExifInterface exif=new android.media.ExifInterface(new ByteArrayInputStream(bytes));int orientation=exif.getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION,1);Matrix matrix=new Matrix();
            if(orientation==2)matrix.setScale(-1,1);else if(orientation==3)matrix.setRotate(180);else if(orientation==4)matrix.setScale(1,-1);else if(orientation==5){matrix.setRotate(90);matrix.postScale(-1,1);}else if(orientation==6)matrix.setRotate(90);else if(orientation==7){matrix.setRotate(-90);matrix.postScale(-1,1);}else if(orientation==8)matrix.setRotate(-90);
            if(!matrix.isIdentity()){Bitmap rotated=Bitmap.createBitmap(b,0,0,b.getWidth(),b.getHeight(),matrix,true);if(rotated!=b){b.recycle();b=rotated;}}
        }catch(IOException ignored){}
        String name=Models.id()+".jpg"; File file=new File(Store.media(this),name);
        try(FileOutputStream out=new FileOutputStream(file)) { if(!b.compress(Bitmap.CompressFormat.JPEG,88,out)) throw new IOException("图片保存失败"); } catch(Exception e) { file.delete(); throw e; } finally { b.recycle(); }
        return name;
    }
    static Bitmap thumbnail(File file,int max) {
        BitmapFactory.Options o=new BitmapFactory.Options(); o.inJustDecodeBounds=true; BitmapFactory.decodeFile(file.getPath(),o); int size=Math.max(o.outWidth,o.outHeight); o.inSampleSize=1; while(size/o.inSampleSize>max) o.inSampleSize*=2; o.inJustDecodeBounds=false; return BitmapFactory.decodeFile(file.getPath(),o);
    }
    public static void showPhoto(Context c,String name) {
        ImageView view=new ImageView(c); view.setImageBitmap(thumbnail(new File(Store.media(c),name),1800)); view.setAdjustViewBounds(true); view.setContentDescription("记录附件照片"); new AlertDialog.Builder(c).setView(view).setPositiveButton("关闭",null).show();
    }
}
