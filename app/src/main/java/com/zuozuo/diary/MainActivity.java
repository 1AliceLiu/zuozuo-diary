package com.zuozuo.diary;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.*;
import android.provider.Settings;
import android.widget.*;
import java.io.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Consumer;

public final class MainActivity extends LockedActivity {
    static final String SOURCE_URL="https://github.com/1AliceLiu";
    Models.Data data=new Models.Data(); String selectedPet="", filterType="全部", query="", from="", to="";
    int tab=0,limit=100; boolean ready,monthly,filtersExpanded; LocalDate reportDate=LocalDate.now(); YearMonth weightMonth=YearMonth.now(); int weightYear=LocalDate.now().getYear(); LinearLayout content;
    String pendingPdfFile=""; FileTask fileTask; ProgressDialog progress; AlertDialog restoreDialog; boolean active;
    Bundle formDraft; Runnable captureForm; AlertDialog formDialog;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state); selectedPet=getSharedPreferences("settings",0).getString("pet","");
        if(state!=null) { tab=state.getInt("tab"); filterType=state.getString("type","全部"); query=state.getString("query",""); from=state.getString("from",""); to=state.getString("to",""); monthly=state.getBoolean("monthly"); reportDate=LocalDate.parse(state.getString("reportDate",LocalDate.now().toString())); pendingPdfFile=state.getString("pdf",""); formDraft=state.getBundle("form"); }
        fileTask=(FileTask)getFragmentManager().findFragmentByTag("file-task");if(fileTask==null){fileTask=new FileTask();getFragmentManager().beginTransaction().add(fileTask,"file-task").commit();getFragmentManager().executePendingTransactions();}
        filtersExpanded=state!=null&&state.getBoolean("filtersExpanded");
        if(state!=null){weightMonth=YearMonth.parse(state.getString("weightMonth",YearMonth.now().toString()));weightYear=state.getInt("weightYear",LocalDate.now().getYear());}
        reload(); render();
        if(formDraft!=null){Bundle draft=formDraft;new Handler().post(()->{if(isDestroyed()||isFinishing())return;if(draft.getString("kind","").equals("pet"))PetForm.restore(this,draft);else if(draft.getString("kind","").equals("weigh"))ReminderForm.restoreWeight(this,draft);else ReminderForm.restore(this,draft);});}
    }
    @Override public void onResume() { super.onResume(); active=true; reload(); render(); if(ready) Reminders.schedule(this); fileStateChanged(); }
    @Override public void onPause(){active=false;super.onPause();}
    @Override public void onDestroy(){if(progress!=null)progress.dismiss();if(restoreDialog!=null)restoreDialog.dismiss();if(formDialog!=null)formDialog.dismiss();super.onDestroy();}
    void reload() {
        try { data=Store.load(this); ready=true; if(data.pet(selectedPet)==null) selectedPet=data.pets.isEmpty()?"":data.pets.get(0).id; }
        catch(Exception e) { ready=false; }
    }
    void saveSelected() { getSharedPreferences("settings",0).edit().putString("pet",selectedPet).apply(); }
    boolean mutate(Consumer<Models.Data> fn) {
        try { data=Store.edit(this,fn); ready=true; saveSelected(); Reminders.schedule(this); render(); return true; }
        catch(Exception e) { Ui.error(this,e); return false; }
    }
    void render() {
        LinearLayout root=Ui.shell(this); content=Ui.scroll(root,true);
        if(!ready) {
            Ui.heading(content,"记录暂时无法读取"); content.addView(Ui.text(this,"没有清空或覆盖原数据。你可以重新打开应用，或从之前保存的备份恢复。",16,Ui.ink(this))); Ui.action(content,"恢复备份",true,()->pickRestore()); return;
        }
        LinearLayout brandRow=Ui.row(this);ImageView avatar=new ImageView(this);avatar.setImageResource(R.drawable.ic_launcher);avatar.setContentDescription("左左的漫画头像");brandRow.addView(avatar,new LinearLayout.LayoutParams(Ui.dp(this,44),Ui.dp(this,44)));
        TextView brand=Ui.text(this,"左左日记",16,Ui.green(this));brand.setPadding(Ui.dp(this,10),0,0,0);brand.setTypeface(null,android.graphics.Typeface.BOLD);brandRow.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        TextView source=Ui.text(this,"1AliceLiu · GitHub\n官方免费下载",12,Ui.green(this));source.setGravity(android.view.Gravity.END|android.view.Gravity.CENTER_VERTICAL);source.setMinHeight(Ui.dp(this,48));source.setMinWidth(Ui.dp(this,112));source.setPadding(Ui.dp(this,8),0,0,0);source.setContentDescription("1AliceLiu 的 GitHub，官方免费下载");source.setFocusable(true);source.setOnClickListener(v->openSource());brandRow.addView(source);content.addView(brandRow);
        if(!data.pets.isEmpty()) {
            String[] names=new String[data.pets.size()]; int selected=0; for(int i=0;i<names.length;i++){ names[i]=data.pets.get(i).name+" · "+data.pets.get(i).species; if(data.pets.get(i).id.equals(selectedPet))selected=i; }
            Spinner picker=Ui.select(content,"当前宠物",names,names[selected]); picker.setSelection(selected);
            picker.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> p){} public void onItemSelected(android.widget.AdapterView<?> p,android.view.View v,int pos,long id){String next=data.pets.get(pos).id;if(!next.equals(selectedPet)){selectedPet=next;saveSelected();render();}}});
        }
        if(data.pets.isEmpty() && tab!=3) {
            Ui.heading(content,"从认识它开始"); LinearLayout card=Ui.card(content); card.addView(Ui.text(this,"每一餐，每一次照顾\n都值得好好记下。",24,Ui.ink(this))); Ui.gap(card,12);card.addView(Ui.text(this,"先添加宠物，就能开始记录饮食、驱虫和就医，并查看周报、月报。",16,Ui.muted(this))); Ui.action(card,"＋ 添加第一只宠物",true,()->PetForm.show(this,null));
        } else if(tab==0) today(); else if(tab==1) records(); else if(tab==2) ReportView.render(this,content); else profile();
        LinearLayout nav=Ui.row(this);nav.setPadding(Ui.dp(this,8),Ui.dp(this,6),Ui.dp(this,8),Ui.dp(this,6));nav.setBackgroundColor(Ui.surface(this));String[] titles={"今天","记录","报告","宠物"};int[] icons={R.drawable.ic_nav_today,R.drawable.ic_nav_records,R.drawable.ic_nav_reports,R.drawable.ic_nav_pets};
        for(int i=0;i<titles.length;i++){final int page=i;nav.addView(Ui.navigationItem(this,titles[i],icons[i],tab==i,()->{tab=page;render();}),new LinearLayout.LayoutParams(0,-2,1));}root.addView(nav);
    }
    List<Models.Entry> selectedEntries() { List<Models.Entry> list=new ArrayList<>(); for(Models.Entry e:data.entries)if(e.petId.equals(selectedPet))list.add(e); list.sort((a,b)->b.at.compareTo(a.at));return list; }
    List<Models.Reminder> pending() { List<Models.Reminder> list=new ArrayList<>();for(Models.Reminder r:data.reminders)if(r.petId.equals(selectedPet)&&r.status.equals("待办"))list.add(r);list.sort((a,b)->a.due.compareTo(b.due));return list; }
    void today() {
        Ui.heading(content,"今天，也好好照顾它"); content.addView(Ui.text(this,LocalDate.now().format(DateTimeFormatter.ofPattern("M 月 d 日 · EEEE",Locale.CHINA)),14,Ui.muted(this)));Ui.gap(content,16);
        List<Models.Entry> today=new ArrayList<>();int meals=0;for(Models.Entry e:selectedEntries())if(e.at.startsWith(LocalDate.now().toString())){today.add(e);if(e.type.equals("饮食"))meals++;}
        LinearLayout card=Ui.card(content);card.addView(Ui.text(this,"今日饮食记录",14,Ui.muted(this))); TextView count=Ui.text(this,meals+" 餐",32,Ui.green(this));count.setTypeface(null,android.graphics.Typeface.BOLD);card.addView(count);
        Reports.DailyEnergy energy=Reports.dailyEnergy(data,selectedPet,LocalDate.now());
        String offered=energy.offeredItems==0?"暂无可计算数据":Models.kcal(energy.offered)+" kcal"+(energy.offeredItems<energy.items?"（部分食物）":"");
        card.addView(Ui.text(this,"已记录投喂："+offered,16,Ui.ink(this)));
        for(int row=0;row<3;row++) {LinearLayout line=Ui.row(this);for(int col=0;col<2;col++){final String type=Models.TYPES[row*2+col];Button b=Ui.button(this,"＋ 记"+type,type.equals("饮食"),()->newEntry(type,null));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.setMargins(Ui.dp(this,3),Ui.dp(this,4),Ui.dp(this,3),Ui.dp(this,4));line.addView(b,p);}content.addView(line);}
        Models.Entry last=null;for(Models.Entry e:selectedEntries())if(e.type.equals("饮食")){last=e;break;}if(last!=null){Models.Entry copy=last;Ui.action(content,"沿用上次饮食",false,()->newEntry("饮食",copy));}
        Ui.heading(content,"今天的记录");for(Models.Entry e:today)entryCard(content,e);if(today.isEmpty())content.addView(Ui.text(this,"未记录不代表没有喂食或照护。",14,Ui.muted(this)));
    }
    void newEntry(String type,Models.Entry copy) {
        if(selectedPet.isEmpty()){PetForm.show(this,null);return;}
        try { Intent i=new Intent(this,EntryForm.class).putExtra("pet",selectedPet).putExtra("type",type);if(copy!=null)i.putExtra("copy",Store.entryJson(copy).toString());startActivity(i); }catch(Exception e){Ui.error(this,e);}
    }
    void records() {
        Ui.heading(content,"每一次照顾，都在这里");
        LinearLayout searchRow=Ui.row(this);EditText search=new EditText(this);search.setSingleLine();search.setTextSize(16);search.setMinHeight(Ui.dp(this,48));search.setHint("搜索食物、医院、备注…");search.setContentDescription("搜索食物、医院、备注…");search.setText(query);
        search.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(200)});search.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        searchRow.addView(search,new LinearLayout.LayoutParams(0,-2,1));
        Runnable runSearch=()->{query=Ui.value(search);limit=100;((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(search.getWindowToken(),0);render();};
        search.setOnEditorActionListener((v,action,event)->{if(action==android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH){runSearch.run();return true;}return false;});
        searchRow.addView(Ui.button(this,"搜索",false,runSearch));content.addView(searchRow);Ui.gap(content,8);
        LinearLayout actions=Ui.row(this);int filters=(filterType.equals("全部")?0:1)+(from.isEmpty()?0:1)+(to.isEmpty()?0:1);
        Button toggle=Ui.button(this,(filtersExpanded?"收起筛选":"筛选")+(filters==0?"":"（"+filters+"）"),false,()->{query=Ui.value(search);filtersExpanded=!filtersExpanded;render();});
        LinearLayout.LayoutParams left=new LinearLayout.LayoutParams(0,-2,1);left.rightMargin=Ui.dp(this,8);actions.addView(toggle,left);
        actions.addView(Ui.button(this,"＋ 新增记录",true,()->new AlertDialog.Builder(this).setTitle("记录什么？").setItems(Models.TYPES,(d,i)->newEntry(Models.TYPES[i],null)).show()),new LinearLayout.LayoutParams(0,-2,1));content.addView(actions);
        if(filtersExpanded){
            String[] types={"全部","饮食","驱虫","就医","用药","体重","状态"};Spinner type=Ui.select(content,"记录类型",types,filterType);
            type.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(android.widget.AdapterView<?> p){}public void onItemSelected(android.widget.AdapterView<?> p,android.view.View v,int pos,long id){if(!filterType.equals(types[pos])){query=Ui.value(search);filterType=types[pos];limit=100;render();}}});
            LinearLayout dates=Ui.row(this);LinearLayout.LayoutParams startDate=new LinearLayout.LayoutParams(0,-2,1);startDate.rightMargin=Ui.dp(this,8);
            dates.addView(Ui.button(this,from.isEmpty()?"起始日期：不限":"从 "+from,false,()->{query=Ui.value(search);Ui.date(this,from,s->{from=s;if(!to.isEmpty()&&to.compareTo(from)<0)to=from;limit=100;render();});}),startDate);
            dates.addView(Ui.button(this,to.isEmpty()?"结束日期：不限":"至 "+to,false,()->{query=Ui.value(search);Ui.date(this,to,s->{to=s;if(!from.isEmpty()&&from.compareTo(to)>0)from=to;limit=100;render();});}),new LinearLayout.LayoutParams(0,-2,1));content.addView(dates);
            Ui.action(content,"清除筛选",false,()->{from="";to="";query="";filterType="全部";limit=100;render();});
        }
        if(filters>0){TextView summary=Ui.text(this,filterType+" · "+(from.isEmpty()?"不限起始":from)+" — "+(to.isEmpty()?"不限结束":to),13,Ui.muted(this));summary.setSingleLine();summary.setEllipsize(android.text.TextUtils.TruncateAt.END);content.addView(summary);}
        Ui.gap(content,12);
        int total=0;for(Models.Entry e:selectedEntries()){
            String day=e.at.substring(0,10);if(!filterType.equals("全部")&&!e.type.equals(filterType))continue;if(!from.isEmpty()&&day.compareTo(from)<0)continue;if(!to.isEmpty()&&day.compareTo(to)>0)continue;
            if(!query.isEmpty()&&!(Reports.title(e)+e.note+e.details.toString()).toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)))continue;
            total++;if(total<=limit)entryCard(content,e);
        }
        if(total==0)content.addView(Ui.text(this,"没有找到符合条件的记录。",16,Ui.muted(this)));if(total>limit)Ui.action(content,"继续显示（共 "+total+" 条）",false,()->{limit+=100;render();});
    }
    void entryCard(LinearLayout parent,Models.Entry e) {
        LinearLayout row=Ui.row(this);row.setMinimumHeight(Ui.dp(this,88));
        android.view.View rail=new android.view.View(this){
            final android.graphics.Paint paint=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(android.graphics.Canvas canvas){
                float x=getWidth()/2f,y=Ui.dp(getContext(),28);
                paint.setColor(Ui.green(getContext()));paint.setStrokeWidth(Ui.dp(getContext(),2));
                canvas.drawLine(x,0,x,getHeight(),paint);
                canvas.drawCircle(x,y,Ui.dp(getContext(),5),paint);
                paint.setColor(Ui.bg(getContext()));canvas.drawCircle(x,y,Ui.dp(getContext(),3),paint);
            }
        };
        rail.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(rail,new LinearLayout.LayoutParams(Ui.dp(this,24),-1));
        LinearLayout body=Ui.column(this);body.setPadding(Ui.dp(this,12),Ui.dp(this,16),Ui.dp(this,8),Ui.dp(this,16));
        String type=e.type.equals("饮食")?"喂食":e.type.equals("体重")?"称重":e.type;
        String date=LocalDateTime.parse(e.at).format(DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm"));
        body.addView(Ui.text(this,date,13,Ui.muted(this)));
        body.addView(Ui.text(this,type+"："+Reports.title(e),18,Ui.ink(this)));
        if(!e.note.isEmpty()){TextView note=Ui.text(this,e.note,14,Ui.muted(this));note.setMaxLines(2);body.addView(note);}
        if(!e.photos.isEmpty())body.addView(Ui.text(this,"附有 "+e.photos.size()+" 张照片",13,Ui.muted(this)));
        body.addView(Ui.text(this,"查看详情",13,Ui.green(this)));
        row.addView(body,new LinearLayout.LayoutParams(0,-2,1));
        row.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x22777777),Ui.shape(this,Ui.bg(this),0),null));
        row.setOnClickListener(v->detail(e));row.setContentDescription(date+"，"+type+"："+Reports.title(e)+"，查看详情");
        parent.addView(row,new LinearLayout.LayoutParams(-1,-2));
    }
    void detail(Models.Entry e) {
        LinearLayout body=Ui.column(this);body.setPadding(Ui.dp(this,20),0,Ui.dp(this,20),Ui.dp(this,20));ScrollView scroll=new ScrollView(this);scroll.addView(body);
        body.addView(Ui.text(this,(e.type.equals("饮食")?"投放时间 ":"")+e.at.replace('T',' '),14,Ui.muted(this)));
        if(e.type.equals("饮食"))for(Models.Food f:e.foods)body.addView(Ui.text(this,f.category+" · "+f.name+"\n投喂 "+f.amount+f.unit+(f.leftover.isEmpty()?" · 剩余量未记录":" · 剩余 "+f.leftover+f.unit)+"\n"+Models.energyLabel(f)+"\n"+Models.calorieText(f),16,Ui.ink(this)));
        for(Map.Entry<String,String> v:e.details.entrySet())if(!v.getValue().isEmpty())body.addView(Ui.text(this,v.getKey()+"："+v.getValue(),16,Ui.ink(this)));
        if(!e.note.isEmpty())body.addView(Ui.text(this,"备注："+e.note,16,Ui.ink(this)));for(String photo:e.photos)Ui.action(body,"查看附件照片",false,()->EntryForm.showPhoto(this,photo));
        AlertDialog d=new AlertDialog.Builder(this).setTitle(e.type+"记录").setView(scroll).setNegativeButton("关闭",null).setPositiveButton("编辑",(v,w)->{try{startActivity(new Intent(this,EntryForm.class).putExtra("entry",Store.entryJson(e).toString()));}catch(Exception err){Ui.error(this,err);}}).setNeutralButton("删除",(v,w)->new AlertDialog.Builder(this).setTitle("删除这条记录？").setMessage("删除后周报和月报也会更新，此操作不可撤销。").setNegativeButton("取消",null).setPositiveButton("删除",(x,y)->mutate(data->data.entries.removeIf(item->item.id.equals(e.id)))).show()).create();d.show();
    }
    void reminderCard(LinearLayout parent,Models.Reminder r) {
        LinearLayout card=Ui.card(parent);boolean overdue=LocalDateTime.parse(r.due).isBefore(LocalDateTime.now());card.addView(Ui.text(this,(overdue?"待确认 · ":"")+r.title,17,Ui.ink(this)));card.addView(Ui.text(this,r.due.replace('T',' ')+" · "+r.repeat,14,Ui.muted(this)));Ui.action(card,"处理提醒",false,()->ReminderForm.actions(this,r));
    }
    void allReminders() {LinearLayout body=Ui.column(this);ScrollView scroll=new ScrollView(this);scroll.addView(body);for(Models.Reminder r:pending())reminderCard(body,r);new AlertDialog.Builder(this).setTitle("全部待办提醒").setView(scroll).setPositiveButton("关闭",(d,w)->render()).show();}
    void profile() {
        Ui.heading(content,"宠物与设置");Models.Pet p=data.pet(selectedPet);
        if(p!=null){
            LinearLayout card=Ui.card(content);LinearLayout header=Ui.row(this);
            TextView badge=Ui.text(this,p.species,18,Ui.green(this));badge.setGravity(android.view.Gravity.CENTER);badge.setBackground(Ui.shape(this,Ui.bg(this),28));header.addView(badge,new LinearLayout.LayoutParams(Ui.dp(this,52),Ui.dp(this,52)));
            LinearLayout identity=Ui.column(this);identity.setPadding(Ui.dp(this,12),0,Ui.dp(this,8),0);TextView name=Ui.text(this,p.name,24,Ui.ink(this));name.setTypeface(null,android.graphics.Typeface.BOLD);identity.addView(name);identity.addView(Ui.text(this,p.species+" · "+p.sex+(p.breed.isEmpty()?"":" · "+p.breed),14,Ui.muted(this)));header.addView(identity,new LinearLayout.LayoutParams(0,-2,1));
            TextView edit=Ui.text(this,"编辑档案",14,Ui.green(this));header.addView(edit);card.addView(header);
            if(!p.birthday.isEmpty())card.addView(Ui.text(this,"生日 "+p.birthday,13,Ui.muted(this)));if(!p.adopted.isEmpty())card.addView(Ui.text(this,"到家 "+p.adopted+" · 陪伴 "+Math.max(0,java.time.temporal.ChronoUnit.DAYS.between(LocalDate.parse(p.adopted),LocalDate.now()))+" 天",13,Ui.muted(this)));
            card.setMinimumHeight(Ui.dp(this,84));card.setForeground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x22777777),null,Ui.shape(this,android.graphics.Color.WHITE,16)));card.setOnClickListener(v->PetForm.show(this,p));card.setFocusable(true);
        }
        Ui.settingsHeading(content,"宠物管理");LinearLayout pets=Ui.settingsGroup(content);
        if(p!=null){Ui.settingsItem(pets,"常用食物","",()->presets());Ui.settingsItem(pets,"全部待办提醒","",()->allReminders());Ui.settingsItem(pets,"查看健康记录","回看就医记录",()->{tab=1;filterType="就医";from="";to="";query="";render();});}
        Ui.settingsItem(pets,p==null?"＋ 添加第一只宠物":"＋ 添加另一只宠物","",()->PetForm.show(this,null));
        Ui.settingsHeading(content,"备份与恢复");LinearLayout backup=Ui.settingsGroup(content);String last=getSharedPreferences("settings",0).getString("backup","");
        Ui.settingsItem(backup,"导出完整备份（含照片）",last.isEmpty()?"尚未备份，换机或卸载前请先保存":"上次导出："+last,()->createDocument("application/zip","左左日记-备份-"+LocalDate.now()+".zip",201));
        Ui.settingsItem(backup,"从备份恢复","选择备份文件，确认后替换本机记录",()->pickRestore());
        Ui.settingsHeading(content,"通知与隐私");LinearLayout privacy=Ui.settingsGroup(content);
        Ui.settingsItem(privacy,"开启 / 检查通知",Reminders.enabled(this)?"通知已开启":"通知未开启，提醒保留在待办列表",()->askNotifications());
        Ui.settingsItem(privacy,"发送测试提醒","",()->{if(Reminders.enabled(this)){Reminders.notify(this,88,"左左日记 · 测试提醒","看到这条通知，说明当前通知权限正常。锁屏后的提醒仍需实际测试。");Ui.toast(this,"已发送测试通知");}else askNotifications();});
        Switch lock=new Switch(this);lock.setText("打开时验证手机锁屏密码");lock.setTextSize(15);lock.setPadding(Ui.dp(this,16),Ui.dp(this,12),Ui.dp(this,16),Ui.dp(this,12));lock.setMinHeight(Ui.dp(this,64));lock.setChecked(getSharedPreferences("settings",0).getBoolean("lock",false));lock.setOnCheckedChangeListener((b,checked)->{if(checked&&!((KeyguardManager)getSystemService(KEYGUARD_SERVICE)).isDeviceSecure()){lock.setChecked(false);Ui.toast(this,"请先设置手机锁屏密码");return;}getSharedPreferences("settings",0).edit().putBoolean("lock",checked).apply();});privacy.addView(lock,new LinearLayout.LayoutParams(-1,-2));
        Ui.settingsHeading(content,"应用");LinearLayout app=Ui.settingsGroup(content);
        Ui.settingsItem(app,"添加到手机桌面","",()->{android.content.pm.ShortcutManager manager=getSystemService(android.content.pm.ShortcutManager.class);if(manager.isRequestPinShortcutSupported()){android.content.pm.ShortcutInfo shortcut=new android.content.pm.ShortcutInfo.Builder(this,"open-diary").setShortLabel("左左日记").setLongLabel("左左日记").setIcon(android.graphics.drawable.Icon.createWithResource(this,R.drawable.ic_launcher)).setIntent(new Intent(Intent.ACTION_MAIN).setClass(this,MainActivity.class)).build();manager.requestPinShortcut(shortcut,null);}else Ui.toast(this,"请在手机应用列表中长按左左日记，将图标拖到桌面");});
        Ui.settingsItem(app,"官方 GitHub · 免费下载","github.com/1AliceLiu",()->openSource());
        content.addView(Ui.text(this,"左左日记 1.3.1 · 外观跟随系统\n记录仅保存在本机，不上传服务器。\n备份含私人记录，请妥善保管。",12,Ui.muted(this)));
    }
    void presets() {
        List<Models.Preset> list=new ArrayList<>();for(Models.Preset p:data.presets)if(p.petId.equals(selectedPet))list.add(p);
        if(list.isEmpty()){Ui.toast(this,"记录饮食时勾选“保存为常用食物”即可添加");return;}
        String[] names=new String[list.size()];for(int i=0;i<names.length;i++)names[i]=list.get(i).name+" · "+list.get(i).amount+list.get(i).unit+"\n"+Models.energyLabel(list.get(i));
        new AlertDialog.Builder(this).setTitle("常用食物 · 点击管理").setItems(names,(d,i)->new AlertDialog.Builder(this).setTitle(names[i]).setMessage("可在下一次饮食记录中修改分量、包装热量，再勾选保存为常用食物。更新或移除常用食物不会改变历史记录。").setNegativeButton("取消",null).setPositiveButton("移除常用",(x,y)->mutate(data->data.presets.removeIf(p->p.id.equals(list.get(i).id)))).show()).show();
    }
    void openSource() {
        try{startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(SOURCE_URL)));}
        catch(ActivityNotFoundException e){Ui.toast(this,"请访问 "+SOURCE_URL+" 免费下载安装包");}
    }
    void askNotifications() {
        if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},10);
        else startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()));
    }
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results) {super.onRequestPermissionsResult(request,permissions,results);Reminders.schedule(this);render();}
    void createDocument(String mime,String name,int request) {Intent i=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(mime).putExtra(Intent.EXTRA_TITLE,name);startActivityForResult(i,request);}
    void pickRestore() {startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),202);}
    void fileStateChanged(){
        if(!active||isDestroyed()||isFinishing()||fileTask==null)return;
        if(fileTask.busy){if(progress==null)progress=ProgressDialog.show(this,"","正在处理文件，请稍候…",true,false);return;}
        if(progress!=null){progress.dismiss();progress=null;}
        if(fileTask.error!=null){Exception error=fileTask.error;fileTask.error=null;Ui.error(this,error);}
        if(!fileTask.message.isEmpty()){Ui.toast(this,fileTask.message);fileTask.message="";reload();render();}
        if(fileTask.prepared!=null&&restoreDialog==null){
            Backup.Prepared prepared=fileTask.prepared;
            restoreDialog=new AlertDialog.Builder(this).setTitle("恢复这个备份？").setMessage("备份包含 "+prepared.data.pets.size()+" 只宠物、"+prepared.data.entries.size()+" 条记录。\n\n恢复将替换本机记录。建议先导出当前备份。").setNegativeButton("取消",(d,w)->fileTask.cancelRestore()).setOnCancelListener(d->fileTask.cancelRestore()).setPositiveButton("替换并恢复",(d,w)->fileTask.start(204,null,null)).create();restoreDialog.setOnDismissListener(d->restoreDialog=null);restoreDialog.show();
        }
    }
    @Override protected void onActivityResult(int request,int result,Intent intent) {
        super.onActivityResult(request,result,intent);if(result!=RESULT_OK||intent==null||intent.getData()==null)return;android.net.Uri uri=intent.getData();
        if(request>=201&&request<=203){try{int flags=intent.getFlags()&(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION);if(flags!=0)getContentResolver().takePersistableUriPermission(uri,flags);}catch(SecurityException ignored){}fileTask.start(request,uri,pendingPdfFile);}
    }
    @Override public void onSaveInstanceState(Bundle state) {state.putString("weightMonth",weightMonth.toString());state.putInt("weightYear",weightYear);state.putBoolean("filtersExpanded",filtersExpanded);state.putInt("tab",tab);state.putString("type",filterType);state.putString("query",query);state.putString("from",from);state.putString("to",to);state.putBoolean("monthly",monthly);state.putString("reportDate",reportDate.toString());state.putString("pdf",pendingPdfFile);if(captureForm!=null)captureForm.run();if(formDraft!=null)state.putBundle("form",formDraft);super.onSaveInstanceState(state);}
}
