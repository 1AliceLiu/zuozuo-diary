package com.zuozuo.diary;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

public final class ReportView {
    public static void render(MainActivity a,LinearLayout body) {
        Ui.heading(body,"体重变化");weightPanel(a,Ui.card(body));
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
        if(s.offered.isEmpty())food.addView(Ui.text(a,"暂无饮食记录",16,Ui.muted(a)));
        for(Map.Entry<String,BigDecimal> v:Reports.foodTotals(s).entrySet())food.addView(Ui.text(a,v.getKey()+"   "+Models.fmt(v.getValue()),16,Ui.ink(a)));
        if(!s.knownIntake.isEmpty()){Ui.label(food,"已知摄入（仅含填写剩余量的食物）");for(Map.Entry<String,BigDecimal> v:s.knownIntake.entrySet())food.addView(Ui.text(a,v.getKey()+"   "+Models.fmt(v.getValue()),16,Ui.ink(a)));}
        Ui.action(food,"查看这些饮食记录",false,()->drill(a,s,"饮食"));
        Ui.heading(module,"照护与健康");LinearLayout care=Ui.column(a);module.addView(care);
        LinearLayout careRow=Ui.row(a);for(String type:new String[]{"驱虫","就医","用药","状态"}){int count=0;for(Models.Entry e:s.entries)if(e.type.equals(type))count++;final String selectedType=type;Button button=Ui.button(a,type+"\n"+count+" 条",false,()->drill(a,s,selectedType));button.setTextSize(14);button.setPadding(Ui.dp(a,4),Ui.dp(a,6),Ui.dp(a,4),Ui.dp(a,6));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(Ui.dp(a,2),0,Ui.dp(a,2),0);careRow.addView(button,p);}care.addView(careRow);
        Set<String> appetite=new HashSet<>();for(Models.Entry e:s.entries)if(e.type.equals("状态")&&(e.get("食欲").equals("减少")||e.get("食欲").equals("不进食")))appetite.add(e.at.substring(0,10));if(!appetite.isEmpty())care.addView(Ui.text(a,"有 "+appetite.size()+" 天记录了食欲减少或不进食，可回看当日观察。",14,Ui.muted(a)));
        Ui.heading(module,"医疗费用");module.addView(Ui.text(a,"¥ "+s.expense.setScale(2).toPlainString(),22,Ui.ink(a)));
        Ui.heading(body,"健康事件时间线");int shown=0;for(Models.Entry e:s.entries)if(!e.type.equals("饮食")&&shown++<30)a.entryCard(body,e);if(shown==0)body.addView(Ui.text(a,"这个周期没有健康事件记录。",15,Ui.muted(a)));if(shown>30)Ui.action(body,"查看完整周期记录",false,()->drill(a,s,"全部"));
        Ui.heading(body,"接下来的提醒");List<Models.Reminder> pending=a.pending();if(pending.isEmpty())body.addView(Ui.text(a,"没有待办事项。",15,Ui.muted(a)));for(int i=0;i<Math.min(5,pending.size());i++)a.reminderCard(body,pending.get(i));
        Ui.action(body,"预览本期报告",true,()->preview(a,s));
    }
    static Reports.WeightSeries selectedWeights(MainActivity a){LocalDate start=LocalDate.of(a.weightYear,1,1);return Reports.weightSeries(a.data,a.selectedPet,start,start.withMonth(12).withDayOfMonth(31));}
    static void weightPanel(MainActivity a,LinearLayout panel){
        panel.removeAllViews();Reports.WeightSeries series=selectedWeights(a);
        Ui.action(panel,"选择年份："+a.weightYear+" 年",false,()->{
            NumberPicker year=new NumberPicker(a);year.setMinValue(1);year.setMaxValue(9999);year.setValue(a.weightYear);year.setWrapSelectorWheel(false);year.setContentDescription("年份");
            new AlertDialog.Builder(a).setTitle("选择年份").setView(year).setNegativeButton("取消",null).setPositiveButton("确定",(d,w)->{year.clearFocus();a.weightYear=year.getValue();weightPanel(a,panel);}).show();
        });
        TextView detail=Ui.text(a,"",16,Ui.ink(a));detail.setVisibility(View.GONE);detail.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);detail.setLineSpacing(Ui.dp(a,4),1);
        panel.addView(new WeightChart(a,series,detail),new LinearLayout.LayoutParams(-1,Ui.dp(a,180)));panel.addView(detail);
        if(!series.entries.isEmpty())Ui.action(panel,"查看全年称重记录",false,()->{a.tab=1;a.from=series.start.toString();a.to=series.end.toString();a.filterType="体重";a.query="";a.limit=100;a.render();});
    }
    static void drill(MainActivity a,Reports.Summary s,String type){a.tab=1;a.from=s.start.toString();a.to=s.end.toString();a.filterType=type;a.query="";a.limit=100;a.render();}
    static void preview(MainActivity a,Reports.Summary s){
        boolean[] choices={true,true};new AlertDialog.Builder(a).setTitle("报告包含哪些内容？").setMultiChoiceItems(new String[]{"费用","个人备注"},choices,(d,i,v)->choices[i]=v).setNegativeButton("取消",null).setPositiveButton("预览报告",(d,w)->{
            try{List<String> lines=new ArrayList<>();lines.add("左左日记 · "+a.data.pet(a.selectedPet).name+"的"+(a.monthly?"月报":"周报"));lines.addAll(Reports.lines(s,choices[0],choices[1]));lines.add("【待办提醒（导出时）】");for(Models.Reminder r:a.pending())lines.add(r.due.replace('T',' ')+"  "+r.title);lines.add("本报告依据手动记录整理，不包含自动诊断。生成日期："+LocalDate.now());
            Reports.WeightSeries series=selectedWeights(a);org.json.JSONArray points=new org.json.JSONArray();for(Models.Entry e:series.entries)points.put(new org.json.JSONObject().put("at",e.at).put("kg",e.get("体重(kg)")));org.json.JSONArray charts=new org.json.JSONArray().put(new org.json.JSONObject().put("start",series.start).put("end",series.end).put("points",points));
            String file="report-"+Models.id()+".json";byte[] snapshot=new org.json.JSONObject().put("lines",new org.json.JSONArray(lines)).put("charts",charts).toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);Models.require(snapshot.length<=Store.MAX_BYTES,"报告内容过大，请缩小日期范围");java.nio.file.Files.write(new java.io.File(a.getCacheDir(),file).toPath(),snapshot);ReportPreview.show(a,file,"左左日记-"+s.start+(a.monthly?"-月报":"-周报")+".pdf");}catch(Exception error){Ui.error(a,error);}
        }).show();
    }
    static final class WeightChart extends View {
        final Reports.WeightSeries series;
        final TextView detail;
        int selected=-1,pending=-1;
        float downX,downY;
        WeightChart(Context c,Reports.WeightSeries series,TextView detail){super(c);this.series=series;this.detail=detail;setFocusable(!series.entries.isEmpty());setClickable(!series.entries.isEmpty());setContentDescription(series.title()+(series.entries.isEmpty()?"，暂无称重记录":"，"+series.entries.size()+" 次称重，点按查看记录"));}
        void selectPoint(int index){
            if(index<0||index>=series.entries.size())return;selected=index;Models.Entry e=series.entries.get(index);String info="称重时间："+e.at.replace('T',' ')+"\n重量："+e.get("体重(kg)")+" kg";
            detail.setText(info);detail.setVisibility(View.VISIBLE);setContentDescription(series.title()+"，第 "+(index+1)+" / "+series.entries.size()+" 次，"+info.replace('\n','，'));invalidate();
        }
        int hitPoint(float x,float y){
            float density=getResources().getDisplayMetrics().density;Plot plot=new Plot(getWidth()/density,getHeight()/density,series);float nearest=24*24;int hit=-1;
            // Repeated taps can reach records whose plotted positions overlap.
            for(int step=1;step<=plot.points.length;step++){int i=(selected+step)%plot.points.length;PointF point=plot.points[i];float dx=x/density-point.x,dy=y/density-point.y,distance=dx*dx+dy*dy;if(distance<nearest-.01f){nearest=distance;hit=i;}}
            return hit;
        }
        @Override public boolean onTouchEvent(MotionEvent event){
            switch(event.getActionMasked()){
                case MotionEvent.ACTION_DOWN:pending=hitPoint(event.getX(),event.getY());downX=event.getX();downY=event.getY();return pending>=0;
                case MotionEvent.ACTION_MOVE:if(Math.hypot(event.getX()-downX,event.getY()-downY)>ViewConfiguration.get(getContext()).getScaledTouchSlop())pending=-1;return true;
                case MotionEvent.ACTION_UP:if(pending>=0)performClick();pending=-1;return true;
                case MotionEvent.ACTION_CANCEL:pending=-1;return true;
                default:return super.onTouchEvent(event);
            }
        }
        @Override public boolean performClick(){super.performClick();if(series.entries.isEmpty())return false;selectPoint(pending>=0?pending:(selected+1)%series.entries.size());return true;}
        @Override public boolean onKeyDown(int key,KeyEvent event){if(!series.entries.isEmpty()&&(key==KeyEvent.KEYCODE_DPAD_LEFT||key==KeyEvent.KEYCODE_DPAD_RIGHT))return performAccessibilityAction(key==KeyEvent.KEYCODE_DPAD_LEFT?AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD:AccessibilityNodeInfo.ACTION_SCROLL_FORWARD,null);return super.onKeyDown(key,event);}
        @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){super.onInitializeAccessibilityNodeInfo(info);if(!series.entries.isEmpty()){info.addAction(new AccessibilityNodeInfo.AccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD,"下一次称重"));info.addAction(new AccessibilityNodeInfo.AccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD,"上一次称重"));}}
        @Override public boolean performAccessibilityAction(int action,android.os.Bundle args){if(!series.entries.isEmpty()&&(action==AccessibilityNodeInfo.ACTION_SCROLL_FORWARD||action==AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)){boolean forward=action==AccessibilityNodeInfo.ACTION_SCROLL_FORWARD;selectPoint(Math.floorMod((selected<0&&!forward?0:selected)+(forward?1:-1),series.entries.size()));return true;}return super.performAccessibilityAction(action,args);}
        @Override protected void onDraw(Canvas c){super.onDraw(c);c.save();float scale=getResources().getDisplayMetrics().density;c.scale(scale,scale);drawPlot(c,getWidth()/scale,getHeight()/scale,series,Ui.muted(getContext()),Ui.green(getContext()),selected);c.restore();}
        static final class Plot {
            final float left=48,right,top=20,bottom;
            final PointF[] points;
            double min,range;
            Plot(float width,float height,Reports.WeightSeries series){
                right=width-16;bottom=height-30;points=new PointF[series.entries.size()];if(points.length==0)return;
                min=Double.MAX_VALUE;double max=-Double.MAX_VALUE;for(Models.Entry e:series.entries){double kg=Double.parseDouble(e.get("体重(kg)"));min=Math.min(min,kg);max=Math.max(max,kg);}double padding=Math.max(.1,max-min)*.15;min=Math.max(0,min-padding);max+=padding;range=max-min;
                long first=series.start.atStartOfDay().toEpochSecond(ZoneOffset.UTC),last=series.end.plusDays(1).atStartOfDay().toEpochSecond(ZoneOffset.UTC);
                for(int i=0;i<points.length;i++){Models.Entry e=series.entries.get(i);long time=LocalDateTime.parse(e.at).toEpochSecond(ZoneOffset.UTC);points[i]=new PointF(left+(right-left)*(time-first)/(float)(last-first),bottom-(float)((Double.parseDouble(e.get("体重(kg)"))-min)/range)*(bottom-top));}
            }
        }
        static void drawPlot(Canvas c,float width,float height,Reports.WeightSeries series,int muted,int green){
            drawPlot(c,width,height,series,muted,green,-1);
        }
        static void drawPlot(Canvas c,float width,float height,Reports.WeightSeries series,int muted,int green,int selected){
            Plot plot=new Plot(width,height,series);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setTextSize(11);p.setColor(muted);float left=plot.left,right=plot.right,top=plot.top,bottom=plot.bottom;
            c.drawText("kg",4,14,p);c.drawLine(left,top,left,bottom,p);c.drawLine(left,bottom,right,bottom,p);
            boolean annual=series.start.getMonthValue()!=series.end.getMonthValue();
            c.drawText(annual?"1月":"1日",left,bottom+18,p);p.setTextAlign(Paint.Align.RIGHT);c.drawText(annual?"12月":series.end.getDayOfMonth()+"日",right,bottom+18,p);p.setTextAlign(Paint.Align.CENTER);c.drawText(annual?"7月":(series.end.getDayOfMonth()+1)/2+"日",(left+right)/2,bottom+18,p);p.setTextAlign(Paint.Align.LEFT);
            if(series.entries.isEmpty()){c.drawText("暂无称重记录",left+12,(top+bottom)/2,p);return;}
            for(int tick=0;tick<3;tick++){float y=bottom-(bottom-top)*tick/2;p.setColor(muted);p.setTextAlign(Paint.Align.RIGHT);c.drawText(String.format(Locale.ROOT,"%.2f",plot.min+plot.range*tick/2),left-5,y+4,p);p.setTextAlign(Paint.Align.LEFT);p.setAlpha(40);c.drawLine(left,y,right,y,p);p.setAlpha(255);}
            p.setColor(green);p.setStrokeWidth(2);
            for(int i=0;i<plot.points.length;i++){PointF point=plot.points[i];if(i>0)c.drawLine(plot.points[i-1].x,plot.points[i-1].y,point.x,point.y,p);c.drawCircle(point.x,point.y,3,p);}
            if(selected>=0&&selected<plot.points.length){PointF point=plot.points[selected];p.setAlpha(40);c.drawCircle(point.x,point.y,11,p);p.setAlpha(255);c.drawCircle(point.x,point.y,7,p);}
        }
    }
}
