package com.zuozuo.diary;

import android.app.*;
import android.content.*;
import android.os.Build;
import java.time.*;

public final class Reminders extends BroadcastReceiver {
    static final String CHANNEL="pet-care";
    static NotificationManager manager(Context c) {
        NotificationManager nm=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL,"宠物照护提醒",NotificationManager.IMPORTANCE_DEFAULT)); return nm;
    }
    public static boolean enabled(Context c) { return manager(c).areNotificationsEnabled() && manager(c).getNotificationChannel(CHANNEL).getImportance()!=NotificationManager.IMPORTANCE_NONE; }
    public static void notify(Context c,int id,String title,String body) {
        if(!enabled(c)) return;
        PendingIntent open=PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification n=new Notification.Builder(c,CHANNEL).setSmallIcon(R.drawable.ic_notification).setContentTitle(title).setContentText(body).setStyle(new Notification.BigTextStyle().bigText(body)).setContentIntent(open).setAutoCancel(true).setVisibility(Notification.VISIBILITY_PRIVATE).build();
        try { manager(c).notify(id,n); } catch(SecurityException ignored) { }
    }
    public static void schedule(Context c) {
        try {
            Models.Data d=Store.load(c); long next=Long.MAX_VALUE, now=System.currentTimeMillis();
            for(Models.Reminder r:d.reminders) if(r.status.equals("待办") && !r.lastNotified.equals(r.due)) next=Math.min(next,LocalDateTime.parse(r.due).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli());
            AlarmManager am=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
            PendingIntent pi=PendingIntent.getBroadcast(c,1,new Intent(c,Reminders.class).setAction("com.zuozuo.diary.DUE"),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
            am.cancel(pi);
            if(next!=Long.MAX_VALUE) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,Math.max(now+1500,next),pi);
        } catch(Exception e) { android.util.Log.e("Zuozuo","Unable to schedule reminders",e); }
    }
    @Override public void onReceive(Context c,Intent intent) {
        try {
            if("com.zuozuo.diary.DUE".equals(intent.getAction()) && enabled(c)) {
                Store.edit(c,d->{
                    LocalDateTime now=LocalDateTime.now();
                    for(Models.Reminder r:d.reminders) if(r.status.equals("待办") && !r.lastNotified.equals(r.due) && !LocalDateTime.parse(r.due).isAfter(now)) {
                        Models.Pet p=d.pet(r.petId); notify(c,r.id.hashCode(),(p==null?"宠物":p.name)+" · "+r.title,"计划时间 "+r.due.replace('T',' ')+"。打开左左日记确认完成、稍后或跳过。"); r.lastNotified=r.due;
                    }
                });
            }
        } catch(Exception e) { android.util.Log.e("Zuozuo","Reminder delivery failed",e); }
        if(enabled(c)) schedule(c);
    }
}
