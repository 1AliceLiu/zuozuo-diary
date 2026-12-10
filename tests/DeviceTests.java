package com.zuozuo.diary;

import android.app.Instrumentation;
import android.content.Context;
import android.os.Bundle;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.zip.*;

public final class DeviceTests extends Instrumentation {
    int count;
    void check(boolean ok,String name){count++;if(!ok)throw new AssertionError(name);}
    @Override public void onCreate(Bundle args){super.onCreate(args);start();}
    @Override public void onStart(){Bundle result=new Bundle();try{runTests();result.putString("stream","PASS "+count+" Android integration assertions\n");finish(-1,result);}catch(Throwable e){result.putString("stream","FAIL "+e+"\n"+android.util.Log.getStackTraceString(e));finish(0,result);}}
    void runTests() throws Exception {
        Context c=new android.content.ContextWrapper(getTargetContext()){
            File directory(String name){File f=new File(super.getFilesDir(),"integration-tests/"+name);f.mkdirs();return f;}
            @Override public File getFilesDir(){return directory("files");}
            @Override public File getCacheDir(){return directory("cache");}
            @Override public File getExternalFilesDir(String type){File f=new File(super.getExternalFilesDir(type),"integration-tests");f.mkdirs();return f;}
        };Models.Data d=new Models.Data();Models.Pet p=new Models.Pet();p.name="测试宠物";d.pets.add(p);Models.Entry e=new Models.Entry();e.petId=p.id;e.type="就医";e.details.put("就诊原因","食欲下降");e.details.put("费用","12.30");e.note="中文备注";d.entries.add(e);
        Store.save(c,d);Models.Data read=Store.load(c);check(read.entries.get(0).note.equals("中文备注"),"Unicode round trip");
        String before=Store.encode(read);read.entries.get(0).petId="missing";boolean rejected=false;try{Store.save(c,read);}catch(IllegalArgumentException expected){rejected=true;}check(rejected,"invalid save rejected");check(Store.encode(Store.load(c)).equals(before),"failed save leaves data intact");
        android.graphics.Bitmap image=android.graphics.Bitmap.createBitmap(8,8,android.graphics.Bitmap.Config.ARGB_8888);File photo=new File(Store.media(c),"test-photo.jpg");try(FileOutputStream out=new FileOutputStream(photo)){image.compress(android.graphics.Bitmap.CompressFormat.JPEG,85,out);}image.recycle();d.entries.get(0).photos.add(photo.getName());Store.save(c,d);
        ByteArrayOutputStream zip=new ByteArrayOutputStream();Backup.write(c,zip);check(zip.size()>100,"backup generated");
        Backup.Prepared prepared=Backup.prepare(c,new ByteArrayInputStream(zip.toByteArray()));check(prepared.data.entries.size()==1,"backup parsed");Store.save(c,new Models.Data());Backup.restore(c,prepared);prepared.close();read=Store.load(c);check(read.pets.get(0).name.equals("测试宠物"),"restore pets");check(new File(Store.media(c),read.entries.get(0).photos.get(0)).isFile(),"restore photo");
        before=Store.encode(read);for(String path:new String[]{"../escape.txt","photos/../../escape.jpg","diary.json"}){
            ByteArrayOutputStream malicious=new ByteArrayOutputStream();try(ZipOutputStream out=new ZipOutputStream(malicious)){out.putNextEntry(new ZipEntry(path));out.write("invalid".getBytes(StandardCharsets.UTF_8));out.closeEntry();}
            rejected=false;try{Backup.Prepared bad=Backup.prepare(c,new ByteArrayInputStream(malicious.toByteArray()));bad.close();}catch(Exception expected){rejected=true;}check(rejected,"malformed backup rejected");check(Store.encode(Store.load(c)).equals(before),"malformed backup keeps records");
        }
        List<String> lines=new ArrayList<>();for(int i=0;i<300;i++)lines.add("左左日记 中文 PDF 换行测试 第 "+i+" 行，体重 4.5 kg");ByteArrayOutputStream pdf=new ByteArrayOutputStream();PdfExport.write(lines,pdf);check(new String(pdf.toByteArray(),0,4,StandardCharsets.US_ASCII).equals("%PDF"),"PDF header");check(pdf.size()>2000,"PDF content");
        File exported=new File(c.getExternalFilesDir(null),"report-test.pdf");try(FileOutputStream out=new FileOutputStream(exported)){out.write(pdf.toByteArray());}
        String[] permissions=getTargetContext().getPackageManager().getPackageInfo(getTargetContext().getPackageName(),android.content.pm.PackageManager.GET_PERMISSIONS).requestedPermissions;
        check(permissions==null||!Arrays.asList(permissions).contains("android.permission.INTERNET"),"offline package");
        Models.Reminder reminder=new Models.Reminder();reminder.petId=p.id;reminder.title="Integration reminder";reminder.due=java.time.LocalDateTime.now().minusMinutes(1).withSecond(0).withNano(0).toString();d.reminders.add(reminder);Store.save(c,d);
        check(Reminders.enabled(c),"notification permission enabled for native test");new Reminders().onReceive(c,new android.content.Intent("com.zuozuo.diary.DUE"));Models.Data notified=Store.load(c);check(notified.reminders.get(0).lastNotified.equals(reminder.due),"due notification persisted");check(notified.entries.size()==1,"notification alone does not complete care");boolean posted=false;for(int attempt=0;attempt<30&&!posted;attempt++){for(android.service.notification.StatusBarNotification n:((android.app.NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE)).getActiveNotifications())if(n.getId()==reminder.id.hashCode())posted=true;if(!posted)Thread.sleep(100);}check(posted,"Android notification posted");((android.app.NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE)).cancel(reminder.id.hashCode());Reminders.schedule(getTargetContext());
        Models.Data huge=Store.decode(Store.encode(d));String longNote=String.join("",Collections.nCopies(10000,"猫"));for(int i=0;i<600;i++){Models.Entry item=new Models.Entry();item.petId=p.id;item.type="状态";item.note=longNote;huge.entries.add(item);}
        before=Store.encode(Store.load(c));rejected=false;try{Store.save(c,huge);}catch(IllegalArgumentException expected){rejected=true;}check(rejected,"UTF-8 byte size checked before save");check(Store.encode(Store.load(c)).equals(before),"oversize save preserves original database");
        calorieTests(c);
        weeklyEnergyTests(c);
        reportChartTests(c);
    }
    void reportChartTests(Context c) throws Exception {
        java.time.LocalDate start=java.time.LocalDate.parse("2028-02-01"),end=start.withDayOfMonth(29);
        Reports.WeightSeries series=new Reports.WeightSeries(start,end);
        for(String[] weights:new String[][]{new String[]{},new String[]{"3"},new String[]{"3","3"},new String[]{"3","3.2","2.8"}}){
            series.entries.clear();for(int i=0;i<weights.length;i++){Models.Entry e=new Models.Entry();e.at=start.plusDays(i*7).atTime(9,0).toString();e.details.put("体重(kg)",weights[i]);series.entries.add(e);}
            android.graphics.Bitmap bitmap=android.graphics.Bitmap.createBitmap(360,180,android.graphics.Bitmap.Config.ARGB_8888);android.graphics.Canvas canvas=new android.graphics.Canvas(bitmap);canvas.drawColor(android.graphics.Color.WHITE);
            ReportView.WeightChart.drawPlot(canvas,360,180,series,0xff647267,0xff27634e);int green=0;for(int y=0;y<180;y++)for(int x=0;x<360;x++)if(bitmap.getPixel(x,y)==0xff27634e)green++;
            check(weights.length==0?green==0:green>0,"weight plot renders empty, single, flat or varying samples correctly");bitmap.recycle();
        }
        Reports.WeightSeries year=new Reports.WeightSeries(java.time.LocalDate.parse("2028-01-01"),java.time.LocalDate.parse("2028-12-31"));year.entries.addAll(series.entries);
        File file=new File(c.getCacheDir(),"weight-charts.pdf");try(OutputStream out=new FileOutputStream(file)){PdfExport.write(Arrays.asList("体重图表测试"),out,Arrays.asList(series,year));}
        try(android.os.ParcelFileDescriptor fd=android.os.ParcelFileDescriptor.open(file,android.os.ParcelFileDescriptor.MODE_READ_ONLY);android.graphics.pdf.PdfRenderer renderer=new android.graphics.pdf.PdfRenderer(fd)){
            check(renderer.getPageCount()==2,"PDF includes the monthly and annual weight chart page");
            try(android.graphics.pdf.PdfRenderer.Page page=renderer.openPage(1)){android.graphics.Bitmap image=android.graphics.Bitmap.createBitmap(595,842,android.graphics.Bitmap.Config.ARGB_8888);page.render(image,null,null,android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);check(image.getWidth()==595,"PDF chart page renders for preview");image.recycle();}
        }
    }
    void calorieTests(Context c) throws Exception {
        Models.Data d=new Models.Data();Models.Pet p=new Models.Pet();p.name="热量测试";d.pets.add(p);
        Models.Entry e=new Models.Entry();e.petId=p.id;e.at="2026-11-16T08:30";
        Models.Food f=new Models.Food();f.name="主粮";f.amount="50";f.leftover="10";f.energy="100";f.energyUnit="kcal/份";f.portionGrams="25";e.foods.add(f);d.entries.add(e);
        Models.Preset preset=new Models.Preset();preset.petId=p.id;Models.copyFood(f,preset);preset.leftover="";d.presets.add(preset);
        Store.save(c,d);Models.Data read=Store.load(c);check(read.entries.get(0).at.equals(e.at),"placement time persisted");
        check(Models.kcal(Models.calories(read.entries.get(0).foods.get(0),true)).equals("160"),"calorie snapshot persisted");
        check(read.presets.get(0).portionGrams.equals("25")&&read.presets.get(0).energyUnit.equals("kcal/份"),"common food energy persisted");
        org.json.JSONObject legacy=new org.json.JSONObject(Store.encode(d));
        for(org.json.JSONObject item:new org.json.JSONObject[]{legacy.getJSONArray("entries").getJSONObject(0).getJSONArray("foods").getJSONObject(0),legacy.getJSONArray("presets").getJSONObject(0)})for(String key:new String[]{"energy","energyUnit","portionGrams"})item.remove(key);
        Models.Data old=Store.decode(legacy.toString());check(old.entries.get(0).foods.get(0).energy.isEmpty(),"old records remain unknown calories");check(old.presets.get(0).energyUnit.equals("kcal/kg"),"old common foods readable");check(old.entries.get(0).at.equals(e.at),"old record timestamp unchanged");
        ByteArrayOutputStream legacyZip=new ByteArrayOutputStream();try(ZipOutputStream out=new ZipOutputStream(legacyZip)){out.putNextEntry(new ZipEntry("diary.json"));out.write(legacy.toString().getBytes(StandardCharsets.UTF_8));out.closeEntry();}
        Backup.Prepared oldBackup=Backup.prepare(c,new ByteArrayInputStream(legacyZip.toByteArray()));Backup.restore(c,oldBackup);oldBackup.close();check(Store.load(c).entries.get(0).foods.get(0).energy.isEmpty(),"version 1.0 backup restored");
        Store.save(c,d);ByteArrayOutputStream zipped=new ByteArrayOutputStream();Backup.write(c,zipped);Backup.Prepared backup=Backup.prepare(c,new ByteArrayInputStream(zipped.toByteArray()));Store.save(c,new Models.Data());Backup.restore(c,backup);backup.close();
        read=Store.load(c);check(Models.kcal(Models.calories(read.entries.get(0).foods.get(0),true)).equals("160"),"new backup retains calories");
        Store.edit(c,data->data.presets.get(0).energy="200");check(Store.load(c).entries.get(0).foods.get(0).energy.equals("100"),"editing preset does not change history");
        String before=Store.encode(Store.load(c));read.entries.get(0).foods.get(0).energy="999999";boolean rejected=false;try{Store.save(c,read);}catch(IllegalArgumentException expected){rejected=true;}check(rejected&&Store.encode(Store.load(c)).equals(before),"bad energy keeps saved data intact");
        java.time.LocalDate date=java.time.LocalDate.parse("2026-11-16");List<String> lines=Reports.lines(Reports.summarize(Store.load(c),p.id,date,false,date),true,true);ByteArrayOutputStream pdf=new ByteArrayOutputStream();PdfExport.write(lines,pdf);try(FileOutputStream out=new FileOutputStream(new File(c.getExternalFilesDir(null),"calorie-test.pdf"))){out.write(pdf.toByteArray());}
        check(lines.toString().contains("160 kcal")&&lines.toString().contains("投放时间 2026-11-16 08:30"),"PDF lines include intake and placement time");
    }
    void weeklyEnergyTests(Context c) throws Exception {
        Models.Data d=new Models.Data();Models.Pet p=new Models.Pet();p.name="周称重热量测试";p.birthday="2026-03-17";p.neutered="已绝育";p.dailyKcal="260";d.pets.add(p);
        Models.Reminder r=Models.weeklyWeight(p.id,"2026-11-10T10:00");d.reminders.add(r);Store.save(c,d);
        Models.Data read=Store.load(c);check(read.pets.get(0).neutered.equals("已绝育")&&read.pets.get(0).dailyKcal.equals("260"),"energy profile persisted");
        check(read.reminders.get(0).type.equals("体重")&&read.reminders.get(0).repeat.equals("每周"),"weekly weight reminder persisted");
        org.json.JSONObject legacy=new org.json.JSONObject(Store.encode(d));org.json.JSONObject pet=legacy.getJSONArray("pets").getJSONObject(0);pet.remove("neutered");pet.remove("dailyKcal");
        Models.Data old=Store.decode(legacy.toString());check(old.pets.get(0).neutered.equals("未设置")&&old.pets.get(0).dailyKcal.isEmpty(),"old profile does not invent targets or neuter status");
        String due=r.due;
        Store.edit(c,data->Models.completeWeight(data,data.reminders.get(0),due,"2026-11-17T10:00","3.5"));
        read=Store.load(c);check(read.entries.get(0).get("体重(kg)").equals("3.5")&&read.reminders.get(0).due.equals("2026-11-24T09:00"),"weight save and recurrence are atomic");
        String before=Store.encode(read);boolean failed=false;try{Store.edit(c,data->Models.completeWeight(data,data.reminders.get(0),"2026-11-24T09:00","2026-11-24T10:00","bad"));}catch(IllegalArgumentException expected){failed=true;}
        check(failed&&Store.encode(Store.load(c)).equals(before),"invalid weigh-in preserves record and reminder");
        ByteArrayOutputStream zipped=new ByteArrayOutputStream();Backup.write(c,zipped);Backup.Prepared prepared=Backup.prepare(c,new ByteArrayInputStream(zipped.toByteArray()));Store.save(c,new Models.Data());Backup.restore(c,prepared);prepared.close();
        read=Store.load(c);check(read.pets.get(0).dailyKcal.equals("260")&&read.reminders.get(0).repeat.equals("每周"),"new fields survive backup restore");
        java.time.LocalDate day=java.time.LocalDate.parse("2026-11-17");check(Reports.dailyEnergy(read,p.id,day).target.intValue()==260,"target uses restored profile");
        check(!Reports.lines(Reports.summarize(read,p.id,day,false,day),true,true).toString().contains("热量差额"),"report omits removed daily target and gap");
        // Exercise delivery of the new reminder type without touching the normal app database.
        Store.edit(c,data->{data.reminders.get(0).due=java.time.LocalDateTime.now().minusMinutes(1).toString();data.reminders.get(0).lastNotified="";});
        new Reminders().onReceive(c,new android.content.Intent("com.zuozuo.diary.DUE"));read=Store.load(c);
        check(read.reminders.get(0).lastNotified.equals(read.reminders.get(0).due)&&read.entries.size()==1,"weight notification does not invent a weigh-in");
        ((android.app.NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE)).cancel(r.id.hashCode());Reminders.schedule(getTargetContext());
    }
}
