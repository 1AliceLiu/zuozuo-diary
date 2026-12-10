package com.zuozuo.diary;

import android.app.Fragment;
import android.content.Context;
import android.net.Uri;
import android.os.*;
import org.json.JSONArray;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.util.*;

/** Holds file work across Activity recreation without keeping an old window alive. */
public final class FileTask extends Fragment {
    int operation; String uri="",reportFile="",message="",restoredDirectory="";
    volatile boolean busy; boolean started; Exception error; Backup.Prepared prepared;
    @Override public void onCreate(Bundle state){super.onCreate(state);setRetainInstance(true);if(state!=null){operation=state.getInt("operation");uri=state.getString("uri","");reportFile=state.getString("report","");restoredDirectory=state.getString("staging","");message=state.getString("message","");}}
    @Override public void onResume(){super.onResume();if(!started&&(operation!=0||!restoredDirectory.isEmpty()))begin();notifyUi();}
    public void start(int op,Uri location,String pdf){if(busy)throw new IllegalStateException("还有文件操作正在进行");operation=op;uri=location==null?"":location.toString();reportFile=pdf==null?"":pdf;error=null;message="";started=false;begin();}
    void begin(){
        if(started||getActivity()==null)return;started=true;busy=true;Context app=getActivity().getApplicationContext();final int op=operation;
        new Thread(()->{
            try{
                if(!restoredDirectory.isEmpty()){
                    File dir=new File(app.getCacheDir(),restoredDirectory);Models.require(dir.getName().matches("restore-[A-Za-z0-9-]+"),"恢复目录无效");
                    if(dir.isDirectory())prepared=new Backup.Prepared(Store.decode(new String(Files.readAllBytes(new File(dir,"diary.json").toPath()),StandardCharsets.UTF_8)),dir);
                    restoredDirectory="";
                }
                if(op==201){try(OutputStream out=app.getContentResolver().openOutputStream(Uri.parse(uri),"wt")){if(out==null)throw new IOException("无法打开目标文件");Backup.write(app,out);}app.getSharedPreferences("settings",0).edit().putString("backup",LocalDateTime.now().withSecond(0).withNano(0).toString().replace('T',' ')).apply();message="备份已导出，请妥善保存";}
                else if(op==202){try(InputStream in=app.getContentResolver().openInputStream(Uri.parse(uri))){prepared=Backup.prepare(app,in);}}
                else if(op==203){File file=new File(app.getCacheDir(),reportFile);if(reportFile.endsWith(".pdf")){Models.require(file.getName().matches("report-[A-Za-z0-9-]+\\.pdf"),"报告文件无效");try(OutputStream out=app.getContentResolver().openOutputStream(Uri.parse(uri),"wt")){if(out==null)throw new IOException("无法打开目标文件");Files.copy(file.toPath(),out);}}else{Models.require(file.getName().matches("report-[A-Za-z0-9-]+\\.json"),"报告文件无效");JSONArray array=new JSONArray(new String(Files.readAllBytes(file.toPath()),StandardCharsets.UTF_8));List<String> lines=new ArrayList<>();for(int i=0;i<array.length();i++)lines.add(array.getString(i));try(OutputStream out=app.getContentResolver().openOutputStream(Uri.parse(uri),"wt")){PdfExport.write(lines,out);}file.delete();}message="报告 PDF 已保存";}
                else if(op==204){if(prepared==null)throw new IOException("恢复准备已中断，请重新选择备份");try{Backup.restore(app,prepared);}finally{prepared.close();prepared=null;}Reminders.schedule(app);message="记录与照片已恢复";}
            }catch(Exception e){error=e;}finally{operation=0;busy=false;new Handler(Looper.getMainLooper()).post(this::notifyUi);}
        },"diary-files").start();notifyUi();
    }
    void notifyUi(){if(getActivity() instanceof MainActivity)((MainActivity)getActivity()).fileStateChanged();}
    void cancelRestore(){if(prepared!=null)prepared.close();prepared=null;}
    @Override public void onSaveInstanceState(Bundle state){super.onSaveInstanceState(state);state.putInt("operation",operation);state.putString("uri",uri);state.putString("report",reportFile);state.putString("message",message);if(prepared!=null)state.putString("staging",prepared.staging.getName());}
}
