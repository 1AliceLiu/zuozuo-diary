package com.zuozuo.diary;

import android.app.*;
import android.content.*;
import android.os.Bundle;
import android.view.WindowManager;

public class LockedActivity extends Activity {
    private boolean authenticated, asking;
    @Override public void onCreate(Bundle state) { Ui.theme(this); super.onCreate(state); }
    @Override public void onResume() {
        super.onResume();
        if(getSharedPreferences("settings",0).getBoolean("lock",false)) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
            if(!authenticated && !asking) {
                KeyguardManager km=(KeyguardManager)getSystemService(KEYGUARD_SERVICE);
                Intent intent=km.createConfirmDeviceCredentialIntent("解锁左左日记","使用手机的锁屏密码或设备认证继续");
                if(intent!=null) { asking=true; startActivityForResult(intent,900); }
                else { Ui.toast(this,"请先在系统中设置锁屏密码"); finish(); }
            }
        } else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
    }
    @Override public void onStop() { super.onStop(); if(!asking) authenticated=false; }
    @Override protected void onActivityResult(int request,int result,Intent data) {
        super.onActivityResult(request,result,data);
        if(request==900) { asking=false; authenticated=result==RESULT_OK; if(!authenticated) finish(); }
    }
}
