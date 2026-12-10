package com.zuozuo.diary;

import android.app.*;
import android.widget.*;
import android.os.Bundle;

public final class PetForm {
    public static void show(MainActivity a,Models.Pet pet) {
        show(a,pet,null);
    }
    public static void restore(MainActivity a,Bundle draft){show(a,a.data.pet(draft.getString("id")),draft);}
    static void show(MainActivity a,Models.Pet pet,Bundle draft) {
        boolean editing=draft==null?pet!=null:draft.getBoolean("editing"); Models.Pet p=new Models.Pet();
        if(pet!=null){p.id=pet.id;p.name=pet.name;p.species=pet.species;p.breed=pet.breed;p.sex=pet.sex;p.birthday=pet.birthday;p.adopted=pet.adopted;}
        if(draft!=null){p.id=draft.getString("id");p.name=draft.getString("name");p.species=draft.getString("species");p.breed=draft.getString("breed");p.sex=draft.getString("sex");p.birthday=draft.getString("birthday");p.adopted=draft.getString("adopted");}
        if(pet!=null){p.neutered=pet.neutered;p.dailyKcal=pet.dailyKcal;}
        if(draft!=null){p.neutered=draft.getString("neutered",p.neutered);p.dailyKcal=draft.getString("dailyKcal",p.dailyKcal);}
        LinearLayout body=Ui.column(a); int pad=Ui.dp(a,20); body.setPadding(pad,0,pad,pad); ScrollView scroll=new ScrollView(a); scroll.addView(body);
        EditText name=Ui.input(body,"宠物名字",p.name,false);
        Spinner species=Ui.select(body,"种类",new String[]{"猫","狗","兔","鸟","其他"},p.species);
        EditText breed=Ui.input(body,"品种（可选）",p.breed,false);
        Spinner sex=Ui.select(body,"性别",new String[]{"未知","公","母"},p.sex);
        EditText birthday=Ui.input(body,"生日 YYYY-MM-DD（可留空）",p.birthday,false); Ui.action(body,"选择生日",false,()->Ui.date(a,Ui.value(birthday),birthday::setText));
        EditText adopted=Ui.input(body,"到家日期 YYYY-MM-DD（可留空）",p.adopted,false); Ui.action(body,"选择到家日期",false,()->Ui.date(a,Ui.value(adopted),adopted::setText));
        Ui.label(body,"猫咪每日热量目标");
        body.addView(Ui.text(a,"年龄按生日自动更新，不确定时可填估计生日；体重取最近的称重记录。幼猫按生长期估算，不因绝育自动套用成猫系数。",14,Ui.muted(a)));
        Spinner neutered=Ui.select(body,"绝育状态",Models.NEUTERED,p.neutered);
        EditText dailyKcal=Ui.input(body,"兽医确定的每日目标（kcal，可留空）",p.dailyKcal,true);
        body.addView(Ui.text(a,"留空按年龄和体重估算参考目标；填写后优先采用这个数值。每周称重后可复核更新。",13,Ui.muted(a)));
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle(editing?"编辑宠物":"添加宠物").setView(scroll).setNegativeButton("取消",null).setPositiveButton("保存",null).create();
        a.captureForm=()->{Bundle state=new Bundle();state.putString("kind","pet");state.putBoolean("editing",editing);state.putString("id",p.id);state.putString("name",Ui.value(name));state.putString("species",Ui.selected(species));state.putString("breed",Ui.value(breed));state.putString("sex",Ui.selected(sex));state.putString("birthday",Ui.value(birthday));state.putString("adopted",Ui.value(adopted));state.putString("neutered",Ui.selected(neutered));state.putString("dailyKcal",Ui.value(dailyKcal));a.formDraft=state;};
        a.formDialog=dialog;dialog.setOnDismissListener(d->{a.captureForm=null;a.formDraft=null;a.formDialog=null;});
        dialog.setOnShowListener(v->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b->{
            Models.Pet fresh=new Models.Pet(); fresh.id=p.id; fresh.name=Ui.value(name); fresh.species=Ui.selected(species); fresh.breed=Ui.value(breed); fresh.sex=Ui.selected(sex); fresh.birthday=Ui.value(birthday); fresh.adopted=Ui.value(adopted);
            fresh.neutered=Ui.selected(neutered);fresh.dailyKcal=Ui.value(dailyKcal);
            if(a.mutate(d->{ if(editing) d.pets.removeIf(x->x.id.equals(p.id)); d.pets.add(fresh); })) { a.selectedPet=fresh.id; a.saveSelected(); dialog.dismiss(); a.render(); }
        })); dialog.show();
    }
}
