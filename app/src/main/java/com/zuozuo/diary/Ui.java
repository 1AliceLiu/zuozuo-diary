package com.zuozuo.diary;

import android.app.*;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.time.*;

public final class Ui {
    public static boolean dark(Context c) { return (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES; }
    public static int bg(Context c) { return Color.parseColor(dark(c)?"#151C18":"#F7F6F0"); }
    public static int surface(Context c) { return Color.parseColor(dark(c)?"#222D26":"#FFFFFF"); }
    public static int ink(Context c) { return Color.parseColor(dark(c)?"#F1F5EF":"#20372B"); }
    public static int muted(Context c) { return Color.parseColor(dark(c)?"#BCC9BF":"#647267"); }
    public static int green(Context c) { return Color.parseColor(dark(c)?"#A2D4B9":"#27634E"); }
    public static int dp(Context c,float n) { return (int)(c.getResources().getDisplayMetrics().density*n+.5f); }
    public static void theme(Activity a) { a.setTheme(dark(a)?R.style.AppThemeDark:R.style.AppTheme); }
    public static LinearLayout column(Context c) { LinearLayout l=new LinearLayout(c); l.setOrientation(LinearLayout.VERTICAL); return l; }
    public static LinearLayout row(Context c) { LinearLayout l=new LinearLayout(c); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
    public static void gap(LinearLayout l,int height) { View v=new View(l.getContext()); l.addView(v,new LinearLayout.LayoutParams(1,dp(l.getContext(),height))); }
    public static TextView text(Context c,String text,int sp,int color) {
        TextView t=new TextView(c); t.setText(text); t.setTextSize(sp); t.setTextColor(color); t.setLineSpacing(dp(c,3),1); return t;
    }
    public static void label(LinearLayout l,String text) { TextView t=text(l.getContext(),text,14,muted(l.getContext())); t.setPadding(0,dp(l.getContext(),12),0,dp(l.getContext(),4)); l.addView(t); }
    public static TextView heading(LinearLayout l,String text) { TextView t=text(l.getContext(),text,21,ink(l.getContext())); t.setTypeface(null,Typeface.BOLD); t.setPadding(0,dp(l.getContext(),16),0,dp(l.getContext(),10)); if(Build.VERSION.SDK_INT>=28)t.setAccessibilityHeading(true); l.addView(t); return t; }
    public static GradientDrawable shape(Context c,int color,int radius) { GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(c,radius)); return d; }
    public static LinearLayout card(LinearLayout parent) {
        Context c=parent.getContext(); LinearLayout l=column(c); int pad=dp(c,16); l.setPadding(pad,pad,pad,pad); l.setBackground(shape(c,surface(c),16));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.bottomMargin=dp(c,12); parent.addView(l,p); return l;
    }
    public static Button button(Context c,String title,boolean primary,Runnable action) {
        Button b=new Button(c); b.setText(title); b.setAllCaps(false); b.setTextSize(15); b.setMinHeight(dp(c,48)); b.setMinimumHeight(dp(c,48));
        b.setTextColor(primary?(dark(c)?Color.parseColor("#173324"):Color.WHITE):green(c));
        int color=primary?green(c):(dark(c)?Color.parseColor("#304237"):Color.parseColor("#EAF1E9"));
        b.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(Color.parseColor("#33777777")),shape(c,color,12),null));
        b.setPadding(dp(c,12),dp(c,10),dp(c,12),dp(c,10)); b.setOnClickListener(v->action.run()); return b;
    }
    public static void action(LinearLayout l,String title,boolean primary,Runnable action) {
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2); p.topMargin=dp(l.getContext(),8); l.addView(button(l.getContext(),title,primary,action),p);
    }
    public static int recordIcon(String type) {
        int index=java.util.Arrays.asList(Models.TYPES).indexOf(type); Models.require(index>=0,"不支持的记录类型");
        return new int[]{R.drawable.ic_record_food,R.drawable.ic_record_deworm,R.drawable.ic_record_vet,R.drawable.ic_record_medicine,R.drawable.ic_record_weight,R.drawable.ic_record_status}[index];
    }
    public static Button iconButton(Context c,String title,int drawable,boolean primary,Runnable action) {
        Button button=button(c,title,primary,action); Drawable icon=c.getDrawable(drawable).mutate(); icon.setTint(button.getCurrentTextColor()); icon.setBounds(0,0,dp(c,20),dp(c,20));
        boolean prefix=title.startsWith("＋ "); android.text.SpannableString label=new android.text.SpannableString(prefix?title:title+"  ");int start=prefix?0:label.length()-1;
        label.setSpan(new android.text.style.ImageSpan(icon,android.text.style.ImageSpan.ALIGN_BOTTOM),start,start+1,android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);button.setText(label);button.setContentDescription(prefix?title.substring(2):title);return button;
    }
    public static LinearLayout navigationItem(Context c,String title,int drawable,boolean active,Runnable action) {
        LinearLayout item=column(c);item.setGravity(Gravity.CENTER);item.setMinimumHeight(dp(c,64));item.setPadding(0,dp(c,4),0,dp(c,4));
        ImageView icon=new ImageView(c);icon.setImageResource(drawable);icon.setColorFilter(active?green(c):muted(c));icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);icon.setPadding(dp(c,16),dp(c,4),dp(c,16),dp(c,4));icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        if(active)icon.setBackground(shape(c,Color.parseColor(dark(c)?"#304237":"#E3EEE5"),16));item.addView(icon,new LinearLayout.LayoutParams(dp(c,64),dp(c,32)));
        gap(item,2);TextView label=text(c,title,12,active?ink(c):muted(c));label.setGravity(Gravity.CENTER);label.setTypeface(null,active?Typeface.BOLD:Typeface.NORMAL);label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);item.addView(label);
        item.setContentDescription(title);item.setSelected(active);item.setFocusable(true);item.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x22777777),null,shape(c,Color.WHITE,24)));item.setOnClickListener(v->action.run());return item;
    }
    public static LinearLayout settingsGroup(LinearLayout parent) {
        LinearLayout group=card(parent);group.setPadding(0,0,0,0);group.setClipToOutline(true);return group;
    }
    public static void settingsHeading(LinearLayout parent,String label) {
        Context c=parent.getContext();TextView heading=heading(parent,label);heading.setTextSize(14);heading.setTextColor(green(c));heading.setPadding(0,dp(c,12),0,dp(c,6));
    }
    public static void settingsItem(LinearLayout group,String title,String summary,Runnable action) {
        Context c=group.getContext();
        if(group.getChildCount()>0){View divider=new View(c);divider.setBackgroundColor(bg(c));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(c,1));p.setMargins(dp(c,16),0,dp(c,16),0);group.addView(divider,p);}
        LinearLayout row=row(c);row.setMinimumHeight(dp(c,summary.isEmpty()?56:68));row.setPadding(dp(c,16),dp(c,10),dp(c,16),dp(c,10));
        LinearLayout labels=column(c);labels.addView(text(c,title,16,ink(c)));if(!summary.isEmpty())labels.addView(text(c,summary,13,muted(c)));row.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
        TextView arrow=text(c,"›",24,muted(c));arrow.setPadding(dp(c,12),0,0,0);arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);row.addView(arrow);
        row.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x22777777),null,shape(c,Color.WHITE,0)));row.setOnClickListener(v->action.run());row.setFocusable(true);
        group.addView(row,new LinearLayout.LayoutParams(-1,-2));
    }
    public static EditText input(LinearLayout l,String label,String value,boolean numeric) {
        Context c=l.getContext(); label(l,label); EditText e=new EditText(c); e.setSingleLine(); e.setTextSize(16); e.setText(value); e.setHint(label); e.setMinHeight(dp(c,48));
        if(numeric) e.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        else e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(numeric?20:200)}); e.setSelectAllOnFocus(false); e.setId(View.generateViewId()); l.addView(e,new LinearLayout.LayoutParams(-1,-2)); return e;
    }
    public static EditText note(LinearLayout l,String label,String value) { EditText e=input(l,label,value,false); e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(10000)}); e.setText(value); e.setSingleLine(false); e.setMinLines(2); e.setGravity(Gravity.TOP); e.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE); return e; }
    public static Spinner select(LinearLayout l,String label,String[] options,String selected) {
        label(l,label); Spinner s=new Spinner(l.getContext()); ArrayAdapter<String> adapter=new ArrayAdapter<>(l.getContext(),android.R.layout.simple_spinner_item,options); adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item); s.setAdapter(adapter); s.setMinimumHeight(dp(l.getContext(),48)); s.setContentDescription(label);
        for(int i=0;i<options.length;i++) if(options[i].equals(selected)) s.setSelection(i); l.addView(s,new LinearLayout.LayoutParams(-1,-2)); return s;
    }
    public static String selected(Spinner s) { return String.valueOf(s.getSelectedItem()); }
    public static String value(EditText e) { return e.getText().toString().trim(); }
    public static LinearLayout shell(Activity a) {
        LinearLayout root=column(a); root.setBackgroundColor(bg(a));
        root.setOnApplyWindowInsetsListener((v,insets)-> { v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom()); return insets.consumeSystemWindowInsets(); });
        a.setContentView(root); return root;
    }
    public static LinearLayout scroll(LinearLayout root,boolean weighted) {
        ScrollView scroll=new ScrollView(root.getContext()); scroll.setFillViewport(true); LinearLayout content=column(root.getContext()); int p=dp(root.getContext(),20); content.setPadding(p,dp(root.getContext(),8),p,dp(root.getContext(),24)); scroll.addView(content);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,weighted?0:-1,weighted?1:0)); return content;
    }
    public static void error(Context c,Exception e) { new AlertDialog.Builder(c).setTitle("没有完成操作").setMessage(e.getMessage()==null?"请稍后再试，已有记录不会被清空。":e.getMessage()).setPositiveButton("知道了",null).show(); }
    public static void toast(Context c,String text) { Toast.makeText(c,text,Toast.LENGTH_SHORT).show(); }
    public interface TimeResult { void set(String at); }
    public static void dateTime(Context c,String at,TimeResult result) {
        LocalDateTime d; try { d=LocalDateTime.parse(at); } catch(Exception e) { d=LocalDateTime.now(); }
        final LocalDateTime initial=d;
        new DatePickerDialog(c,(view,y,m,day)->new TimePickerDialog(c,(v,h,min)->result.set(LocalDateTime.of(y,m+1,day,h,min).toString()),initial.getHour(),initial.getMinute(),true).show(),d.getYear(),d.getMonthValue()-1,d.getDayOfMonth()).show();
    }
    public static void date(Context c,String date,TimeResult result) {
        LocalDate d; try { d=LocalDate.parse(date); } catch(Exception e) { d=LocalDate.now(); }
        new DatePickerDialog(c,(view,y,m,day)->result.set(LocalDate.of(y,m+1,day).toString()),d.getYear(),d.getMonthValue()-1,d.getDayOfMonth()).show();
    }
}
