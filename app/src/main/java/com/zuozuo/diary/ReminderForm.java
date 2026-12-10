package com.zuozuo.diary;

import android.app.*;
import android.widget.*;
import java.time.*;
import android.os.Bundle;

public final class ReminderForm {
    public static void weeklyWeight(MainActivity a) {
        for(Models.Reminder r:a.pending())if(r.type.equals("体重") && r.repeat.equals("每周")){show(a,r);return;}
        show(a,Models.weeklyWeight(a.selectedPet,LocalDateTime.now().toString()));
    }
    public static void show(MainActivity a,Models.Reminder old) {
        show(a,old,null);
    }
    public static void restore(MainActivity a,Bundle draft){Models.Reminder old=null;for(Models.Reminder r:a.data.reminders)if(r.id.equals(draft.getString("id")))old=r;show(a,old,draft);}
    static void show(MainActivity a,Models.Reminder old,Bundle draft) {
        if(a.selectedPet.isEmpty()) { PetForm.show(a,null); return; }
        LinearLayout body=Ui.column(a); int pad=Ui.dp(a,20); body.setPadding(pad,0,pad,pad); ScrollView scroll=new ScrollView(a); scroll.addView(body);
        Spinner type=Ui.select(body,"事项类型",Models.REMINDER_TYPES,old==null?"驱虫":old.type);
        EditText title=Ui.input(body,"提醒事项 / 产品名称",old==null?"":old.title,false);
        String[] due={old==null?LocalDate.now().plusDays(1).atTime(9,0).toString():old.due};
        Button date=Ui.button(a,due[0].replace('T',' '),false,()->{}); date.setOnClickListener(v->Ui.dateTime(a,due[0],s->{due[0]=s;date.setText(s.replace('T',' '));})); Ui.label(body,"提醒时间"); body.addView(date);
        Spinner repeat=Ui.select(body,"重复",Models.REPEATS,old==null?"不重复":old.repeat);
        EditText note=Ui.note(body,"备注 / 医嘱（可选）",old==null?"":old.note);
        if(draft!=null){title.setText(draft.getString("title"));note.setText(draft.getString("note"));due[0]=draft.getString("due");date.setText(due[0].replace('T',' '));type.setSelection(draft.getInt("type"));repeat.setSelection(draft.getInt("repeat"));}
        body.addView(Ui.text(a,"按你或兽医安排的时间提醒。到期不会自动生成已完成记录。",14,Ui.muted(a)));
        boolean editing=old!=null && a.data.reminders.stream().anyMatch(r->r.id.equals(old.id));
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle(editing?"编辑提醒":"添加提醒").setView(scroll).setNegativeButton("取消",null).setPositiveButton("保存",null).create();
        a.captureForm=()->{Bundle state=new Bundle();state.putString("kind","reminder");state.putString("id",old==null?"":old.id);state.putString("title",Ui.value(title));state.putString("note",Ui.value(note));state.putString("due",due[0]);state.putInt("type",type.getSelectedItemPosition());state.putInt("repeat",repeat.getSelectedItemPosition());a.formDraft=state;};
        a.formDialog=dialog;dialog.setOnDismissListener(d->{a.captureForm=null;a.formDraft=null;a.formDialog=null;});
        dialog.setOnShowListener(v->dialog.getButton(-1).setOnClickListener(b->{
            try {
                Models.require(LocalDateTime.parse(due[0]).isAfter(LocalDateTime.now()),"请选择未来的提醒时间");
                Models.Reminder r=new Models.Reminder(); if(old!=null) r.id=old.id; r.petId=old==null?a.selectedPet:old.petId; r.type=Ui.selected(type); r.title=Ui.value(title); r.due=due[0]; r.repeat=Ui.selected(repeat); r.note=Ui.value(note);
                if(a.mutate(d->{ if(old!=null) d.reminders.removeIf(x->x.id.equals(old.id)); d.reminders.add(r); })) {dialog.dismiss(); if(!Reminders.enabled(a))a.askNotifications();}
            } catch(Exception e) { Ui.error(a,e); }
        })); dialog.show();
    }
    public static void actions(MainActivity a,Models.Reminder r) {
        String expected=r.due;
        new AlertDialog.Builder(a).setTitle(r.title).setItems(new String[]{r.type.equals("体重")?"填写体重并完成":"确认已完成", "稍后 1 小时", "跳过这次", "编辑提醒", "删除提醒"},(dialog,index)->{
            if(index==3) { show(a,r); return; }
            if(index==4) { new AlertDialog.Builder(a).setTitle("删除这条提醒？").setMessage("已有照护记录会保留。").setNegativeButton("取消",null).setPositiveButton("删除",(d,w)->a.mutate(data->data.reminders.removeIf(x->x.id.equals(r.id)))).show(); return; }
            if(index==0 && LocalDateTime.parse(r.due).isAfter(LocalDateTime.now())) {Ui.toast(a,"还未到提醒时间；提前完成可直接添加一条记录");return;}
            if(index==0 && r.type.equals("体重")){completeWeight(a,r,expected);return;}
            a.mutate(data->{
                for(Models.Reminder x:data.reminders) if(x.id.equals(r.id) && x.status.equals("待办") && x.due.equals(expected)) {
                    String now=LocalDateTime.now().withSecond(0).withNano(0).toString();
                    if(index==0) Models.complete(data,x,now);
                    else if(index==1) {x.due=LocalDateTime.now().plusHours(1).withSecond(0).withNano(0).toString();x.lastNotified="";}
                    else Models.advance(x,now,"已跳过");
                }
            });
        }).show();
    }
    static void completeWeight(MainActivity a,Models.Reminder reminder,String expected) {
        completeWeight(a,reminder,expected,"");
    }
    public static void restoreWeight(MainActivity a,Bundle draft) {
        for(Models.Reminder r:a.data.reminders)if(r.id.equals(draft.getString("id"))){completeWeight(a,r,draft.getString("due"),draft.getString("weight",""));return;}
        Ui.toast(a,"称重提醒已删除，原有记录仍保留");
    }
    static void completeWeight(MainActivity a,Models.Reminder reminder,String expected,String initial) {
        LinearLayout body=Ui.column(a);int pad=Ui.dp(a,20);body.setPadding(pad,0,pad,pad);
        EditText weight=Ui.input(body,"这次实际体重（kg）",initial,true);
        body.addView(Ui.text(a,"保存后记录本次体重，并安排下一次提醒。取消不会完成提醒。",14,Ui.muted(a)));
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle("完成称重").setView(body).setNegativeButton("取消",null).setPositiveButton("保存并完成",null).create();
        a.captureForm=()->{Bundle state=new Bundle();state.putString("kind","weigh");state.putString("id",reminder.id);state.putString("due",expected);state.putString("weight",Ui.value(weight));a.formDraft=state;};
        a.formDialog=dialog;dialog.setOnDismissListener(d->{a.captureForm=null;a.formDraft=null;a.formDialog=null;});
        dialog.setOnShowListener(v->dialog.getButton(-1).setOnClickListener(b->{
            if(a.mutate(data->{
                Models.Reminder current=null;for(Models.Reminder r:data.reminders)if(r.id.equals(reminder.id))current=r;
                Models.require(current!=null,"提醒已删除，请直接添加称重记录");
                Models.require(Models.completeWeight(data,current,expected,LocalDateTime.now().withSecond(0).withNano(0).toString(),Ui.value(weight))!=null,"这次提醒已处理或时间发生变化，请重新打开");
            }))dialog.dismiss();
        }));dialog.show();
    }
}
