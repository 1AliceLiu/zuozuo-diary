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
        foodFormTests(c);
    }
    void foodFormTests(Context isolated) throws Exception {
        Models.Data original=Store.load(getTargetContext());String before=Store.encode(original);
        check(!original.pets.isEmpty(),"food form test requires an existing emulator pet");
        Models.Data demo=new Models.Data();Models.Pet pet=new Models.Pet();pet.name="表单测试";demo.pets.add(pet);
        Models.Entry entry=new Models.Entry();entry.petId=pet.id;Models.Food food=new Models.Food();food.name="主粮";food.amount="50";food.leftover="10";food.energy="100";food.energyUnit="kcal/份";food.portionGrams="25";entry.foods.add(food);demo.entries.add(entry);
        EntryForm form=(EntryForm)startActivitySync(new android.content.Intent(getTargetContext(),EntryForm.class).putExtra("entry",Store.entryJson(entry).toString()).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK));
        try {
            runOnMainSync(()->{form.data=demo;form.render();});waitForIdleSync();
            EntryForm.FoodRow row=form.foodRows.get(0);
            android.widget.LinearLayout card=(android.widget.LinearLayout)row.name.getParent();
            android.view.View choose=findFormView(form.content,"选择常用食物"),add=findFormView(form.content,"＋ 添加食物");
            android.widget.LinearLayout module=(android.widget.LinearLayout)card.getParent();
            android.widget.LinearLayout actions=(android.widget.LinearLayout)choose.getParent();
            check(actions.getParent()==module&&add.getParent()==actions&&actions.indexOfChild(choose)<actions.indexOfChild(add),"common food precedes add inside the food module");
            check(actions.getOrientation()==android.widget.LinearLayout.HORIZONTAL&&choose.getTop()==add.getTop(),"common and add buttons share one row");
            android.view.View eaten=findFormView(card,"全部吃完"),remove=findFormView(card,"移除此食物");
            check(eaten.getParent()==remove.getParent()&&eaten.getTop()==remove.getTop(),"all-eaten and remove buttons share one row");
            check(form.note.getHint().length()==0&&findFormView(form.content,"备注（可选）").getLabelFor()==form.note.getId(),"note has one accessible label without a repeated hint");
            for(String removed:new String[]{"包装热量（可选）","热量单位","每份净重（克）","填写投喂量后显示已吃量与卡路里"})check(findFormView(form.content,removed)==null,"removed food control: "+removed);
            android.widget.TextView label=(android.widget.TextView)card.getChildAt(card.indexOfChild(row.name)-1);
            check(label.getTextSize()<row.name.getTextSize()&&label.getTypeface().isBold(),"food labels are smaller and bold");
            check(row.name.getBackground().isStateful()&&label.getLabelFor()==row.name.getId(),"outlined food input retains focus and accessible label");
            check(((android.widget.TextView)row.unit.getSelectedView()).getTextSize()==row.amount.getTextSize(),"spinner and typed values share the larger size");
            runOnMainSync(()->{row.amount.setText("60");findFormView(form.content,"全部吃完").performClick();form.capture();form.render();});waitForIdleSync();
            food=form.entry.foods.get(0);check(food.amount.equals("60")&&food.leftover.equals("0"),"quantity and all-eaten survive rerender");
            check(food.energy.equals("100")&&food.energyUnit.equals("kcal/份")&&food.portionGrams.equals("25"),"editing retains hidden legacy energy");
            runOnMainSync(()->findFormView(form.content,"＋ 添加食物").performClick());waitForIdleSync();
            check(form.foodRows.size()==2&&form.entry.foods.get(1).energy.isEmpty(),"adding another food does not invent energy");
            EntryForm.FoodRow second=form.foodRows.get(1);
            runOnMainSync(()->{second.name.setText("湿粮");second.amount.setText("20");findFormView((android.view.View)second.name.getParent(),"移除此食物").performClick();});waitForIdleSync();
            check(form.foodRows.size()==1&&form.entry.foods.get(0).amount.equals("60"),"removing another food keeps the first draft");
            android.os.Bundle state=new android.os.Bundle();runOnMainSync(()->form.onSaveInstanceState(state));
            Models.Entry restored=Store.readEntry(new org.json.JSONObject(state.getString("draft")));
            check(restored.foods.get(0).energy.equals("100")&&restored.foods.get(0).amount.equals("60"),"saved activity state retains quantity and legacy energy");
            demo.entries.set(0,restored);Store.save(isolated,demo);
            check(Models.kcal(Models.calories(Store.load(isolated).entries.get(0).foods.get(0),true)).equals("240"),"edited legacy calories survive storage");
            restored.foods.get(0).leftover="61";boolean rejected=false;try{Store.save(isolated,demo);}catch(IllegalArgumentException expected){rejected=true;}
            check(rejected&&Store.load(isolated).entries.get(0).foods.get(0).leftover.equals("0"),"invalid leftover still rejects save without losing data");
            File previews=new File(isolated.getExternalFilesDir(null),"record-forms");check(previews.isDirectory()||previews.mkdirs(),"record form preview directory");
            for(int index=0;index<Models.TYPES.length;index++){
                String type=Models.TYPES[index];
                runOnMainSync(()->{
                    form.entry=new Models.Entry();form.entry.type=type;form.entry.petId=pet.id;
                    if(type.equals("饮食")){Models.Food item=new Models.Food();item.name="日常主粮";item.amount="50";form.entry.foods.add(item);}
                    form.editing=false;form.nextDate="";form.nextButton=null;form.remember=null;form.render();
                    for(Map.Entry<String,android.widget.EditText> field:form.fields.entrySet())field.getValue().setText(field.getKey().equals("费用")?"12.30":field.getKey().equals("体重(kg)")?"4.2":"测试内容");
                    form.note.setText("测试备注\n第二行内容");form.capture();form.render();
                });waitForIdleSync();
                List<android.widget.EditText> inputs=new ArrayList<>(form.fields.values());inputs.add(form.note);
                for(android.widget.EditText input:inputs){
                    android.widget.LinearLayout parent=(android.widget.LinearLayout)input.getParent();android.widget.TextView labelView=(android.widget.TextView)parent.getChildAt(parent.indexOfChild(input)-1);
                    check(labelView.getTextSize()<input.getTextSize()&&labelView.getTypeface().isBold()&&labelView.getLabelFor()==input.getId(),type+" input has smaller linked label");
                    check(input.getBackground().isStateful(),type+" input has focus styling");
                }
                List<android.widget.Spinner> spinners=new ArrayList<>(form.choices.values());spinners.add(form.pets);
                for(android.widget.Spinner spinner:spinners){
                    android.view.View box=(android.view.View)spinner.getParent();android.widget.LinearLayout parent=(android.widget.LinearLayout)box.getParent();android.widget.TextView labelView=(android.widget.TextView)parent.getChildAt(parent.indexOfChild(box)-1);
                    check(((android.widget.TextView)spinner.getSelectedView()).getTextSize()==form.note.getTextSize()&&labelView.getTextSize()<form.note.getTextSize()&&labelView.getLabelFor()==spinner.getId(),type+" selection uses the larger value size");
                }
                android.view.View back=findFormView(form.content,"‹ 返回");android.widget.TextView heading=(android.widget.TextView)findFormView(form.content,"记录"+type);
                check(back.getParent()==heading.getParent()&&back.getWidth()<form.content.getWidth()/2,type+" back button shares the heading row");
                check(heading.getCompoundDrawablesRelative()[2]!=null,type+" heading includes its trailing icon");
                android.widget.TextView timeLabel=(android.widget.TextView)findFormView(form.content,type.equals("饮食")?"投放时间":"记录时间");
                android.widget.TextView time=(android.widget.TextView)findFormView(form.content,form.entry.at.replace('T',' '));
                check(timeLabel.getTextSize()<time.getTextSize()&&timeLabel.getLabelFor()==time.getId(),type+" date label differs from value size");
                android.view.View photoButton=findFormView(form.content,"＋ 添加照片 / 检查单");
                check(photoButton.getWidth()<form.content.getWidth()&&photoButton.getHeight()>=Ui.dp(form,48),type+" photo action is compact and tappable");
                if(type.equals("驱虫")||type.equals("就医")){
                    runOnMainSync(()->{form.nextDate=java.time.LocalDate.now().plusDays(1).atTime(9,0).toString();form.render();});waitForIdleSync();
                    android.view.View clear=findFormView(form.content,"清除");
                    check(clear.getParent()==form.nextButton.getParent()&&clear.getTop()==form.nextButton.getTop(),type+" reminder controls share a row");
                    runOnMainSync(clear::performClick);check(form.nextDate.isEmpty()&&form.nextButton.getText().toString().equals("选择时间"),type+" clear reminder still works");
                }
                android.os.Bundle draft=new android.os.Bundle();runOnMainSync(()->form.onSaveInstanceState(draft));Models.Entry restoredForm=Store.readEntry(new org.json.JSONObject(draft.getString("draft")));
                check(restoredForm.note.equals("测试备注\n第二行内容")&&restoredForm.details.equals(form.entry.details),type+" multiline input and fields survive saved state");
                waitForIdleSync();Thread.sleep(200);android.graphics.Bitmap screenshot=getUiAutomation().takeScreenshot();check(screenshot!=null,type+" screenshot available");
                try(OutputStream out=new FileOutputStream(new File(previews,"form-"+index+".png"))){screenshot.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);}finally{screenshot.recycle();}
            }
        } finally { runOnMainSync(form::finish); }
        check(Store.encode(Store.load(getTargetContext())).equals(before),"form tests leave user diary untouched");
    }
    android.view.View findFormView(android.view.View view,String text) {
        if(view instanceof android.widget.TextView&&((android.widget.TextView)view).getText().toString().equals(text))return view;
        if(view instanceof android.view.ViewGroup){android.view.ViewGroup group=(android.view.ViewGroup)view;for(int i=0;i<group.getChildCount();i++){android.view.View found=findFormView(group.getChildAt(i),text);if(found!=null)return found;}}return null;
    }
    void reportChartTests(Context c) throws Exception {
        java.time.LocalDate start=java.time.LocalDate.parse("2028-01-01"),end=java.time.LocalDate.parse("2028-12-31");
        Reports.WeightSeries series=new Reports.WeightSeries(start,end);
        for(String[] weights:new String[][]{new String[]{},new String[]{"3"},new String[]{"3","3"},new String[]{"3","3.2","2.8"}}){
            series.entries.clear();for(int i=0;i<weights.length;i++){Models.Entry e=new Models.Entry();e.at=start.plusDays(i*7).atTime(9,0).toString();e.details.put("体重(kg)",weights[i]);series.entries.add(e);}
            android.graphics.Bitmap bitmap=android.graphics.Bitmap.createBitmap(360,180,android.graphics.Bitmap.Config.ARGB_8888);android.graphics.Canvas canvas=new android.graphics.Canvas(bitmap);canvas.drawColor(android.graphics.Color.WHITE);
            ReportView.WeightChart.drawPlot(canvas,360,180,series,0xff647267,0xff27634e);int green=0;for(int y=0;y<180;y++)for(int x=0;x<360;x++)if(bitmap.getPixel(x,y)==0xff27634e)green++;
            check(weights.length==0?green==0:green>0,"weight plot renders empty, single, flat or varying samples correctly");bitmap.recycle();
            runOnMainSync(()->{
                android.widget.TextView detail=new android.widget.TextView(getTargetContext());detail.setVisibility(android.view.View.GONE);
                ReportView.WeightChart chart=new ReportView.WeightChart(getTargetContext(),series,detail);float density=chart.getResources().getDisplayMetrics().density;chart.layout(0,0,Ui.dp(c,360),Ui.dp(c,180));
                check(chart.selected==-1&&detail.getVisibility()==android.view.View.GONE,"chart starts with no selected detail");
                if(weights.length==0){check(chart.hitPoint(0,0)==-1&&!chart.performClick(),"empty chart has no selectable points");return;}
                ReportView.WeightChart.Plot plot=new ReportView.WeightChart.Plot(chart.getWidth()/density,chart.getHeight()/density,series);
                float x=plot.points[0].x*density,y=plot.points[0].y*density;
                check(chart.hitPoint(x,y)==0&&chart.hitPoint(0,0)==-1,"hit testing uses screen density and ignores empty space");
                chartTouch(chart,android.view.MotionEvent.ACTION_DOWN,x,y);chartTouch(chart,android.view.MotionEvent.ACTION_UP,x,y);
                check(chart.selected==0&&detail.getVisibility()==android.view.View.VISIBLE&&detail.getText().toString().equals("称重时间：2028-01-01 09:00\n重量：3 kg"),"point tap reveals exact weighing time and weight");
                if(weights.length>1){
                    chart.performAccessibilityAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_SCROLL_FORWARD,null);
                    check(chart.selected==1&&chart.getContentDescription().toString().contains(series.entries.get(1).at.replace('T',' ')),"accessible next point updates selection and description");
                    chartTouch(chart,android.view.MotionEvent.ACTION_DOWN,x,y);chartTouch(chart,android.view.MotionEvent.ACTION_MOVE,x,y+Ui.dp(c,60));chartTouch(chart,android.view.MotionEvent.ACTION_UP,x,y+Ui.dp(c,60));
                    check(chart.selected==1,"scroll gesture does not change selected point");
                }
            });
        }
        android.graphics.Bitmap plain=android.graphics.Bitmap.createBitmap(360,180,android.graphics.Bitmap.Config.ARGB_8888),selected=android.graphics.Bitmap.createBitmap(360,180,android.graphics.Bitmap.Config.ARGB_8888);
        ReportView.WeightChart.drawPlot(new android.graphics.Canvas(plain),360,180,series,0xff647267,0xff27634e);
        ReportView.WeightChart.drawPlot(new android.graphics.Canvas(selected),360,180,series,0xff647267,0xff27634e,1);
        int enlarged=0;for(int y=0;y<180;y++)for(int x=0;x<360;x++)if(selected.getPixel(x,y)==0xff27634e&&plain.getPixel(x,y)!=0xff27634e)enlarged++;
        check(enlarged>50,"selected chart point is visibly enlarged");plain.recycle();selected.recycle();
        Models.Entry duplicate=new Models.Entry();duplicate.at=series.entries.get(0).at;duplicate.details.put("体重(kg)","3");series.entries.add(duplicate);
        runOnMainSync(()->{
            ReportView.WeightChart chart=new ReportView.WeightChart(getTargetContext(),series,new android.widget.TextView(getTargetContext()));chart.layout(0,0,Ui.dp(c,360),Ui.dp(c,180));float density=chart.getResources().getDisplayMetrics().density;
            android.graphics.PointF point=new ReportView.WeightChart.Plot(chart.getWidth()/density,chart.getHeight()/density,series).points[0];chart.selectPoint(0);
            check(chart.hitPoint(point.x*density,point.y*density)==3,"overlapping records can be selected by repeated taps");
        });
        Reports.WeightSeries year=new Reports.WeightSeries(java.time.LocalDate.parse("2028-01-01"),java.time.LocalDate.parse("2028-12-31"));year.entries.addAll(series.entries);
        File file=new File(c.getCacheDir(),"weight-charts.pdf");try(OutputStream out=new FileOutputStream(file)){PdfExport.write(Arrays.asList("体重图表测试"),out,Collections.singletonList(year));}
        try(android.os.ParcelFileDescriptor fd=android.os.ParcelFileDescriptor.open(file,android.os.ParcelFileDescriptor.MODE_READ_ONLY);android.graphics.pdf.PdfRenderer renderer=new android.graphics.pdf.PdfRenderer(fd)){
            check(renderer.getPageCount()==2,"PDF includes one annual weight chart page");
            try(android.graphics.pdf.PdfRenderer.Page page=renderer.openPage(1)){android.graphics.Bitmap image=android.graphics.Bitmap.createBitmap(595,842,android.graphics.Bitmap.Config.ARGB_8888);page.render(image,null,null,android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);check(image.getWidth()==595,"PDF chart page renders for preview");image.recycle();}
        }
    }
    void chartTouch(ReportView.WeightChart chart,int action,float x,float y){android.view.MotionEvent event=android.view.MotionEvent.obtain(0,10,action,x,y,0);try{chart.onTouchEvent(event);}finally{event.recycle();}}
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
