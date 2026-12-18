package com.localpages.shelf;
import android.app.*;
import android.os.*;
import android.content.*;
public class Launch extends Activity{
 @Override public void onCreate(Bundle b){super.onCreate(b);String t=getIntent().getStringExtra("pin");if(t!=null&&t.matches("[a-f0-9-]{36}")&&Shelf.prefs.contains("pin."+t))startActivity(new Intent(this,Main.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra("pin",t));finish();}
}
