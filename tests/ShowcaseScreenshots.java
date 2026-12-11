package com.zuozuo.diary;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.time.*;

/** Public showcase data exists only in memory and is never saved to Store. */
public final class ShowcaseScreenshots extends Instrumentation {
    @Override public void onCreate(Bundle args){super.onCreate(args);start();}
    @Override public void onStart(){
        Bundle result=new Bundle();MainActivity a=null;Models.Data original=null;String selected="",filter="",query="",from="",to="";int tab=0,limit=100;boolean monthly=false;LocalDate reportDate=null;int weightYear=0;
        try{
            a=(MainActivity)startActivitySync(new Intent(getTargetContext(),MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));waitForIdleSync();
            MainActivity activity=a;original=a.data;selected=a.selectedPet;tab=a.tab;monthly=a.monthly;reportDate=a.reportDate;weightYear=a.weightYear;
            filter=a.filterType;query=a.query;from=a.from;to=a.to;limit=a.limit;
            Models.Data demo=demo();String[] names={"today","records","reports","pets"};
            runOnMainSync(()->activity.getWindow().addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE));
            for(int page=0;page<4;page++){
                final int current=page;runOnMainSync(()->{activity.data=demo;activity.selectedPet="showcase";activity.tab=current;activity.filterType="全部";activity.query="";activity.from="";activity.to="";activity.limit=100;activity.monthly=true;activity.reportDate=LocalDate.now();activity.weightYear=LocalDate.now().getYear();activity.render();});
                capture(names[page]);
                if(page==2){
                    runOnMainSync(()->{
                        ReportView.WeightChart chart=findChart(activity.content);float density=chart.getResources().getDisplayMetrics().density;int index=chart.series.entries.size()/2;
                        PointF point=new ReportView.WeightChart.Plot(chart.getWidth()/density,chart.getHeight()/density,chart.series).points[index];long now=android.os.SystemClock.uptimeMillis();
                        for(int action:new int[]{MotionEvent.ACTION_DOWN,MotionEvent.ACTION_UP}){MotionEvent event=MotionEvent.obtain(now,now+20,action,point.x*density,point.y*density,0);try{chart.dispatchTouchEvent(event);}finally{event.recycle();}}
                        Models.require(chart.selected==index&&chart.detail.getVisibility()==View.VISIBLE,"Weight point tap did not display its detail");
                    });capture("reports-selected");
                }
            }
            runOnMainSync(()->{activity.tab=2;activity.render();});waitForIdleSync();
            runOnMainSync(()->{ScrollView scroll=(ScrollView)activity.content.getParent();View toggle=find(activity.content,"每周报告");Rect rect=new Rect(0,0,toggle.getWidth(),toggle.getHeight());scroll.offsetDescendantRectToMyCoords(toggle,rect);scroll.scrollTo(0,Math.max(0,rect.top-Ui.dp(activity,16)));});capture("insights");
            IntentFilter linkFilter=new IntentFilter(Intent.ACTION_VIEW);linkFilter.addDataScheme("https");linkFilter.addDataAuthority("github.com",null);
            ActivityMonitor monitor=addMonitor(linkFilter,new ActivityResult(Activity.RESULT_CANCELED,null),true);runOnMainSync(activity::openSource);Models.require(monitor.getHits()==1,"GitHub link did not open an HTTPS browser intent");removeMonitor(monitor);
            Models.require(Store.encode(Store.load(getTargetContext())).equals(Store.encode(original)),"Showcase changed diary storage");
            result.putString("stream","PASS 6 demo screenshots, yearly point tap and GitHub intent; diary storage untouched\n");
        }catch(Throwable e){result.putString("stream","FAIL "+android.util.Log.getStackTraceString(e));}
        finally{
            if(a!=null&&original!=null){MainActivity activity=a;Models.Data data=original;String pet=selected,type=filter,search=query,start=from,end=to;int page=tab,year=weightYear,count=limit;boolean month=monthly;LocalDate date=reportDate;
                runOnMainSync(()->{activity.data=data;activity.selectedPet=pet;activity.tab=page;activity.filterType=type;activity.query=search;activity.from=start;activity.to=end;activity.limit=count;activity.monthly=month;activity.reportDate=date;activity.weightYear=year;activity.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);activity.render();});}
        }
        finish(result.getString("stream","").startsWith("PASS")?-1:0,result);
    }
    View find(View view,String text){if(view instanceof TextView&&((TextView)view).getText().toString().equals(text))return view;if(view instanceof ViewGroup)for(int i=0;i<((ViewGroup)view).getChildCount();i++){View found=find(((ViewGroup)view).getChildAt(i),text);if(found!=null)return found;}return null;}
    ReportView.WeightChart findChart(View view){if(view instanceof ReportView.WeightChart)return (ReportView.WeightChart)view;if(view instanceof ViewGroup)for(int i=0;i<((ViewGroup)view).getChildCount();i++){ReportView.WeightChart chart=findChart(((ViewGroup)view).getChildAt(i));if(chart!=null)return chart;}return null;}
    void capture(String name)throws Exception{waitForIdleSync();Thread.sleep(300);Bitmap screenshot=getUiAutomation().takeScreenshot();Models.require(screenshot!=null,"Screenshot unavailable");File dir=new File(getTargetContext().getExternalFilesDir(null),"showcase");Models.require(dir.isDirectory()||dir.mkdirs(),"Cannot create showcase directory");try(OutputStream out=new FileOutputStream(new File(dir,name+".png"))){screenshot.compress(Bitmap.CompressFormat.PNG,100,out);}finally{screenshot.recycle();}}
    Models.Data demo(){
        Models.Data data=new Models.Data();Models.Pet pet=new Models.Pet();pet.id="showcase";pet.name="左左";pet.sex="公";pet.breed="中华田园猫";pet.birthday=LocalDate.now().minusMonths(8).toString();pet.adopted=LocalDate.now().minusMonths(7).toString();data.pets.add(pet);LocalDate today=LocalDate.now();
        meal(data,today.atTime(8,0),"日常主粮","主粮","35","5","4000");meal(data,today.atTime(11,30),"鸡肉湿粮","湿粮","45","0","1000");
        for(int i=0;i<4;i++){int day=1+(today.getDayOfMonth()-1)*i/3;weigh(data,today.withDayOfMonth(day).atTime(9,0),new String[]{"3.1","3.18","3.25","3.3"}[i]);}
        for(int i=1;i<6;i++)weigh(data,today.withDayOfMonth(1).minusMonths(i).atTime(9,0),new String[]{"3.0","2.8","2.5","2.2","1.9"}[i-1]);
        Models.Entry status=new Models.Entry();status.petId=pet.id;status.type="状态";status.at=today.atTime(9,15).toString();status.details.put("食欲","正常");status.note="精神不错，喜欢追逗猫棒。";data.entries.add(status);
        return data;
    }
    void meal(Models.Data data,LocalDateTime at,String name,String category,String amount,String leftover,String energy){Models.Entry e=new Models.Entry();e.petId="showcase";e.at=at.toString();Models.Food food=new Models.Food();food.name=name;food.category=category;food.amount=amount;food.leftover=leftover;food.energy=energy;e.foods.add(food);data.entries.add(e);}
    void weigh(Models.Data data,LocalDateTime at,String kg){Models.Entry e=new Models.Entry();e.petId="showcase";e.type="体重";e.at=at.toString();e.details.put("体重(kg)",kg);data.entries.add(e);}
}
