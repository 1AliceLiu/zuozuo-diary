package com.zuozuo.diary;

import android.app.*;
import android.graphics.*;
import android.graphics.pdf.PdfRenderer;
import android.os.*;
import android.view.WindowManager;
import android.widget.*;
import org.json.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import java.util.*;

/** Preview and download the same cached PDF, including the selected weight charts. */
public final class ReportPreview extends DialogFragment {
    int page,request;
    ImageView image;
    ScrollView scroll;
    TextView status;
    Button previous,next,download;
    static void show(MainActivity a,String snapshot,String name){
        Bundle args=new Bundle();args.putString("snapshot",snapshot);args.putString("name",name);
        ReportPreview preview=new ReportPreview();preview.setArguments(args);preview.show(a.getFragmentManager(),"report-preview");
    }
    @Override public void onCreate(Bundle state){super.onCreate(state);if(state!=null)page=state.getInt("page");}
    @Override public Dialog onCreateDialog(Bundle state){
        MainActivity a=(MainActivity)getActivity();Dialog dialog=new Dialog(a,Ui.dark(a)?R.style.AppThemeDark:R.style.AppTheme);
        if(a.getSharedPreferences("settings",0).getBoolean("lock",false))dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        LinearLayout root=Ui.column(a);root.setBackgroundColor(Ui.bg(a));int pad=Ui.dp(a,16);root.setPadding(pad,pad,pad,pad);
        root.setOnApplyWindowInsetsListener((v,insets)->{v.setPadding(pad+insets.getSystemWindowInsetLeft(),pad+insets.getSystemWindowInsetTop(),pad+insets.getSystemWindowInsetRight(),pad+insets.getSystemWindowInsetBottom());return insets.consumeSystemWindowInsets();});
        Ui.heading(root,"本期报告预览");
        LinearLayout navigation=Ui.row(a);previous=Ui.button(a,"上一页",false,()->render(page-1));next=Ui.button(a,"下一页",false,()->render(page+1));status=Ui.text(a,"正在生成…",14,Ui.muted(a));status.setGravity(android.view.Gravity.CENTER);
        navigation.addView(previous);navigation.addView(status,new LinearLayout.LayoutParams(0,-2,1));navigation.addView(next);root.addView(navigation);
        scroll=new ScrollView(a);image=new ImageView(a);image.setAdjustViewBounds(true);image.setScaleType(ImageView.ScaleType.FIT_CENTER);scroll.addView(image,new ScrollView.LayoutParams(-1,-2));root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        download=Ui.button(a,"下载 PDF",true,()->{a.pendingPdfFile=getArguments().getString("snapshot").replace(".json",".pdf");a.createDocument("application/pdf",getArguments().getString("name"),203);});root.addView(download,new LinearLayout.LayoutParams(-1,-2));Ui.action(root,"关闭预览",false,this::dismiss);
        dialog.setContentView(root);render(page);return dialog;
    }
    @Override public void onStart(){super.onStart();getDialog().getWindow().setLayout(-1,-1);}
    @Override public void onSaveInstanceState(Bundle state){state.putInt("page",page);super.onSaveInstanceState(state);}
    @Override public void onDestroyView(){request++;image=null;super.onDestroyView();}
    void render(int selected){
        final int token=++request;MainActivity a=(MainActivity)getActivity();File cache=a.getCacheDir();String snapshot=getArguments().getString("snapshot");int width=Math.min(1080,a.getResources().getDisplayMetrics().widthPixels);
        previous.setEnabled(false);next.setEnabled(false);download.setEnabled(false);status.setText("正在生成…");image.setImageDrawable(null);image.setContentDescription("正在载入报告页面");
        new Thread(()->{
            try{
                Models.require(snapshot.matches("report-[A-Za-z0-9-]+\\.json"),"报告文件无效");File pdf=new File(cache,snapshot.replace(".json",".pdf"));
                if(!pdf.isFile()){
                    File source=new File(cache,snapshot);Models.require(source.length()<=Store.MAX_BYTES,"报告文件过大");JSONObject doc=new JSONObject(new String(Files.readAllBytes(source.toPath()),StandardCharsets.UTF_8));List<String> lines=new ArrayList<>();JSONArray raw=doc.getJSONArray("lines");for(int i=0;i<raw.length();i++)lines.add(raw.getString(i));
                    // Older cached previews contain both monthly and annual charts.
                    List<Reports.WeightSeries> charts=new ArrayList<>();JSONArray rawCharts=doc.getJSONArray("charts");Models.require(rawCharts.length()>=1&&rawCharts.length()<=2,"体重图表无效");
                    for(int i=0;i<rawCharts.length();i++){JSONObject chart=rawCharts.getJSONObject(i);Reports.WeightSeries series=new Reports.WeightSeries(LocalDate.parse(chart.getString("start")),LocalDate.parse(chart.getString("end")));JSONArray points=chart.getJSONArray("points");for(int j=0;j<points.length();j++){JSONObject point=points.getJSONObject(j);Models.Entry e=new Models.Entry();e.at=point.getString("at");LocalDateTime.parse(e.at);String kg=point.getString("kg");Models.number(kg,true);e.details.put("体重(kg)",kg);series.entries.add(e);}charts.add(series);}
                    File temporary=File.createTempFile("report-render-",".pdf",cache);
                    try{try(OutputStream out=new FileOutputStream(temporary)){PdfExport.write(lines,out,charts);}Files.move(temporary.toPath(),pdf.toPath(),StandardCopyOption.REPLACE_EXISTING);}finally{temporary.delete();}
                }
                Bitmap bitmap;int count,display;
                try(ParcelFileDescriptor fd=ParcelFileDescriptor.open(pdf,ParcelFileDescriptor.MODE_READ_ONLY);PdfRenderer renderer=new PdfRenderer(fd)){
                    count=renderer.getPageCount();display=Math.max(0,Math.min(selected,count-1));
                    try(PdfRenderer.Page sheet=renderer.openPage(display)){bitmap=Bitmap.createBitmap(width,Math.round(width*sheet.getHeight()/(float)sheet.getWidth()),Bitmap.Config.ARGB_8888);bitmap.eraseColor(Color.WHITE);sheet.render(bitmap,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);}
                }
                final int total=count,current=display;new Handler(Looper.getMainLooper()).post(()->{
                    if(!isAdded()||image==null||token!=request){bitmap.recycle();return;}page=current;image.setImageBitmap(bitmap);scroll.scrollTo(0,0);image.setContentDescription("报告 PDF 第 "+(page+1)+" / "+total+" 页");status.setText((page+1)+" / "+total);previous.setEnabled(page>0);next.setEnabled(page+1<total);download.setEnabled(true);
                });
            }catch(Exception error){new Handler(Looper.getMainLooper()).post(()->{if(isAdded()&&image!=null&&token==request){status.setText("预览未完成");Ui.error(getActivity(),error);}});}
        },"report-preview").start();
    }
}
