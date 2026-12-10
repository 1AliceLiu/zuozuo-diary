package com.zuozuo.diary;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.*;
import android.view.View;
import android.widget.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

public final class ReportView {
    public static void render(MainActivity a,LinearLayout body) {
        Ui.heading(body,"体重变化");weightPanel(a,Ui.card(body),false);weightPanel(a,Ui.card(body),true);
        Ui.gap(body,8);LinearLayout summaries=Ui.column(a);body.addView(summaries);periodContent(a,summaries);
        body.setFocusableInTouchMode(true);body.requestFocus();
    }
    static void periodContent(MainActivity a,LinearLayout body) {
        body.removeAllViews();
        LinearLayout module=Ui.card(body);
        LinearLayout toggle=Ui.row(a);toggle.addView(Ui.button(a,"每周报告",!a.monthly,()->{a.monthly=false;periodContent(a,body);}),new LinearLayout.LayoutParams(0,-2,1));toggle.addView(Ui.button(a,"每月报告",a.monthly,()->{a.monthly=true;periodContent(a,body);}),new LinearLayout.LayoutParams(0,-2,1));module.addView(toggle);Ui.gap(module,8);
        Reports.Summary s=Reports.summarize(a.data,a.selectedPet,a.reportDate,a.monthly,LocalDate.now());
        LinearLayout period=Ui.row(a);period.addView(Ui.button(a,"上一期",false,()->{a.reportDate=a.monthly?s.start.minusMonths(1):s.start.minusWeeks(1);periodContent(a,body);}),new LinearLayout.LayoutParams(0,-2,1));period.addView(Ui.button(a,"选择日期",false,()->Ui.date(a,a.reportDate.toString(),date->{a.reportDate=LocalDate.parse(date);periodContent(a,body);})),new LinearLayout.LayoutParams(0,-2,1));period.addView(Ui.button(a,"下一期",false,()->{LocalDate next=a.monthly?s.start.plusMonths(1):s.start.plusWeeks(1);if(next.isAfter(LocalDate.now()))Ui.toast(a,"已经是当前周期");else{a.reportDate=next;periodContent(a,body);}}),new LinearLayout.LayoutParams(0,-2,1));module.addView(period);
        Ui.label(module,s.start+" — "+s.end+(s.end.isAfter(LocalDate.now())?" · 截至今天":""));
        Ui.heading(module,"饮食汇总");LinearLayout food=Ui.column(a);module.addView(food);
        if(s.offered.isEmpty())food.addView(Ui.text(a,"这个周期还没有饮食记录。",16,Ui.muted(a)));
        for(Map.Entry<String,BigDecimal> v:Reports.foodTotals(s).entrySet())food.addView(Ui.text(a,v.getKey()+"   "+Models.fmt(v.getValue()),16,Ui.ink(a)));
        food.addView(Ui.text(a,"以上为投喂量；罐、袋、毫升等分别汇总。",13,Ui.muted(a)));
        if(!s.knownIntake.isEmpty()){Ui.label(food,"已知摄入（仅含填写剩余量的食物）");for(Map.Entry<String,BigDecimal> v:s.knownIntake.entrySet())food.addView(Ui.text(a,v.getKey()+"   "+Models.fmt(v.getValue()),16,Ui.ink(a)));}
        Ui.action(food,"查看这些饮食记录",false,()->drill(a,s,"饮食"));
        Ui.heading(module,"照护与健康");LinearLayout care=Ui.column(a);module.addView(care);
        LinearLayout careRow=Ui.row(a);for(String type:new String[]{"驱虫","就医","用药","状态"}){int count=0;for(Models.Entry e:s.entries)if(e.type.equals(type))count++;final String selectedType=type;Button button=Ui.button(a,type+"\n"+count+" 条",false,()->drill(a,s,selectedType));button.setTextSize(14);button.setPadding(Ui.dp(a,4),Ui.dp(a,6),Ui.dp(a,4),Ui.dp(a,6));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(Ui.dp(a,2),0,Ui.dp(a,2),0);careRow.addView(button,p);}care.addView(careRow);
        Set<String> appetite=new HashSet<>();for(Models.Entry e:s.entries)if(e.type.equals("状态")&&(e.get("食欲").equals("减少")||e.get("食欲").equals("不进食")))appetite.add(e.at.substring(0,10));if(!appetite.isEmpty())care.addView(Ui.text(a,"有 "+appetite.size()+" 天记录了食欲减少或不进食，可回看当日观察。",14,Ui.muted(a)));
        Ui.gap(care,8);care.addView(Ui.text(a,"已填写医疗费用  ¥ "+s.expense.setScale(2).toPlainString(),15,Ui.ink(a)));care.addView(Ui.text(a,"仅含就医、用药中已填写的费用",12,Ui.muted(a)));
        Ui.heading(body,"健康事件时间线");int shown=0;for(Models.Entry e:s.entries)if(!e.type.equals("饮食")&&shown++<30)a.entryCard(body,e);if(shown==0)body.addView(Ui.text(a,"这个周期没有健康事件记录。",15,Ui.muted(a)));if(shown>30)Ui.action(body,"查看完整周期记录",false,()->drill(a,s,"全部"));
        Ui.heading(body,"接下来的提醒");List<Models.Reminder> pending=a.pending();if(pending.isEmpty())body.addView(Ui.text(a,"没有待办事项。",15,Ui.muted(a)));for(int i=0;i<Math.min(5,pending.size());i++)a.reminderCard(body,pending.get(i));
        Ui.action(body,"预览本期报告",true,()->preview(a,s));
    }
    static Reports.WeightSeries selectedWeights(MainActivity a,boolean annual){LocalDate start=annual?LocalDate.of(a.weightYear,1,1):a.weightMonth.atDay(1);LocalDate end=annual?start.withMonth(12).withDayOfMonth(31):a.weightMonth.atEndOfMonth();return Reports.weightSeries(a.data,a.selectedPet,start,end);}
    static void weightPanel(MainActivity a,LinearLayout panel,boolean annual){
        panel.removeAllViews();Reports.WeightSeries series=selectedWeights(a,annual);
        Ui.action(panel,(annual?"选择年份："+a.weightYear+" 年":"选择月份："+a.weightMonth.getYear()+" 年 "+a.weightMonth.getMonthValue()+" 月"),false,()->{
            LinearLayout pickers=Ui.row(a);NumberPicker year=new NumberPicker(a);year.setMinValue(1);year.setMaxValue(9999);year.setValue(annual?a.weightYear:a.weightMonth.getYear());year.setWrapSelectorWheel(false);year.setContentDescription("年份");pickers.addView(year,new LinearLayout.LayoutParams(0,-2,1));
            NumberPicker month=new NumberPicker(a);if(!annual){month.setMinValue(1);month.setMaxValue(12);month.setValue(a.weightMonth.getMonthValue());month.setContentDescription("月份");pickers.addView(month,new LinearLayout.LayoutParams(0,-2,1));}
            new AlertDialog.Builder(a).setTitle(annual?"选择年份":"选择月份").setView(pickers).setNegativeButton("取消",null).setPositiveButton("确定",(d,w)->{pickers.clearFocus();if(annual)a.weightYear=year.getValue();else a.weightMonth=YearMonth.of(year.getValue(),month.getValue());weightPanel(a,panel,annual);}).show();
        });
        panel.addView(new WeightChart(a,series),new LinearLayout.LayoutParams(-1,Ui.dp(a,160)));
        if(!series.entries.isEmpty())Ui.action(panel,annual?"查看全年称重记录":"查看本月称重记录",false,()->{a.tab=1;a.from=series.start.toString();a.to=series.end.toString();a.filterType="体重";a.query="";a.limit=100;a.render();});
    }
    static void drill(MainActivity a,Reports.Summary s,String type){a.tab=1;a.from=s.start.toString();a.to=s.end.toString();a.filterType=type;a.query="";a.limit=100;a.render();}
    static void preview(MainActivity a,Reports.Summary s){
        boolean[] choices={true,true};new AlertDialog.Builder(a).setTitle("报告包含哪些内容？").setMultiChoiceItems(new String[]{"费用","个人备注"},choices,(d,i,v)->choices[i]=v).setNegativeButton("取消",null).setPositiveButton("预览报告",(d,w)->{
            try{List<String> lines=new ArrayList<>();lines.add("左左日记 · "+a.data.pet(a.selectedPet).name+"的"+(a.monthly?"月报":"周报"));lines.addAll(Reports.lines(s,choices[0],choices[1]));lines.add("【待办提醒（导出时）】");for(Models.Reminder r:a.pending())lines.add(r.due.replace('T',' ')+"  "+r.title);lines.add("本报告依据手动记录整理，不包含自动诊断。生成日期："+LocalDate.now());
            org.json.JSONArray charts=new org.json.JSONArray();for(boolean annual:new boolean[]{false,true}){Reports.WeightSeries series=selectedWeights(a,annual);org.json.JSONArray points=new org.json.JSONArray();for(Models.Entry e:series.entries)points.put(new org.json.JSONObject().put("at",e.at).put("kg",e.get("体重(kg)")));charts.put(new org.json.JSONObject().put("start",series.start).put("end",series.end).put("points",points));}
            String file="report-"+Models.id()+".json";byte[] snapshot=new org.json.JSONObject().put("lines",new org.json.JSONArray(lines)).put("charts",charts).toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);Models.require(snapshot.length<=Store.MAX_BYTES,"报告内容过大，请缩小日期范围");java.nio.file.Files.write(new java.io.File(a.getCacheDir(),file).toPath(),snapshot);ReportPreview.show(a,file,"左左日记-"+s.start+(a.monthly?"-月报":"-周报")+".pdf");}catch(Exception error){Ui.error(a,error);}
        }).show();
    }
    static final class WeightChart extends View {
        final Reports.WeightSeries series;
        WeightChart(Context c,Reports.WeightSeries series){super(c);this.series=series;StringBuilder description=new StringBuilder(series.title());for(Models.Entry e:series.entries)description.append("，").append(e.at.replace('T',' ')).append("：").append(e.get("体重(kg)")).append(" kg");if(series.entries.isEmpty())description.append("，暂无称重记录");setContentDescription(description);}
        @Override protected void onDraw(Canvas c){super.onDraw(c);c.save();float scale=getResources().getDisplayMetrics().density;c.scale(scale,scale);drawPlot(c,getWidth()/scale,getHeight()/scale,series,Ui.muted(getContext()),Ui.green(getContext()));c.restore();}
        static void drawPlot(Canvas c,float width,float height,Reports.WeightSeries series,int muted,int green){
            Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setTextSize(11);p.setColor(muted);float left=48,right=width-16,top=20,bottom=height-30;
            c.drawText("kg",4,14,p);c.drawLine(left,top,left,bottom,p);c.drawLine(left,bottom,right,bottom,p);
            boolean annual=series.start.getMonthValue()!=series.end.getMonthValue();
            c.drawText(annual?"1月":"1日",left,bottom+18,p);p.setTextAlign(Paint.Align.RIGHT);c.drawText(annual?"12月":series.end.getDayOfMonth()+"日",right,bottom+18,p);p.setTextAlign(Paint.Align.CENTER);c.drawText(annual?"6月":(series.end.getDayOfMonth()+1)/2+"日",(left+right)/2,bottom+18,p);p.setTextAlign(Paint.Align.LEFT);
            if(series.entries.isEmpty()){c.drawText("暂无称重记录",left+12,(top+bottom)/2,p);return;}
            double min=Double.MAX_VALUE,max=-Double.MAX_VALUE;for(Models.Entry e:series.entries){double kg=Double.parseDouble(e.get("体重(kg)"));min=Math.min(min,kg);max=Math.max(max,kg);}double padding=Math.max(.1,max-min)*.15;min=Math.max(0,min-padding);max+=padding;double range=max-min;
            for(int tick=0;tick<3;tick++){float y=bottom-(bottom-top)*tick/2;p.setColor(muted);p.setTextAlign(Paint.Align.RIGHT);c.drawText(String.format(Locale.ROOT,"%.2f",min+range*tick/2),left-5,y+4,p);p.setTextAlign(Paint.Align.LEFT);p.setAlpha(40);c.drawLine(left,y,right,y,p);p.setAlpha(255);}
            long first=series.start.atStartOfDay().toEpochSecond(ZoneOffset.UTC),last=series.end.plusDays(1).atStartOfDay().toEpochSecond(ZoneOffset.UTC);float lastX=0,lastY=0;p.setColor(green);p.setStrokeWidth(2);
            for(int i=0;i<series.entries.size();i++){Models.Entry e=series.entries.get(i);long time=LocalDateTime.parse(e.at).toEpochSecond(ZoneOffset.UTC);float x=left+(right-left)*(time-first)/(float)(last-first),y=bottom-(float)((Double.parseDouble(e.get("体重(kg)"))-min)/range)*(bottom-top);if(i>0)c.drawLine(lastX,lastY,x,y,p);c.drawCircle(x,y,3,p);lastX=x;lastY=y;}
        }
    }
}
