package az.deniz.attraksionlari;

import android.app.*;
import android.os.Bundle;
import android.content.*;
import android.database.*;
import android.database.sqlite.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class MainActivity extends Activity {
 private Store store; private SharedPreferences prefs;
 private LinearLayout root, history;
 private final String[] names={"Döşəmə","Dəniz bananı","Hidrosikl","Kater – 15 dəqiqə"};
 private final String[] details={"15.00 AZN · nəfər","10.00 AZN · 1","30.00 AZN · sürüş","100.00 AZN · 15 dəqiqə"};
 private final String[] icons={"🛟","🍌","🚤","🛥️"};
 private final int[] defaults={15,10,30,100}; private int[] prices=new int[4];
 private boolean dayOpen=false;

 public void onCreate(Bundle b){super.onCreate(b); getWindow().setStatusBarColor(0xff24435a); getWindow().setNavigationBarColor(0xff183247);
 prefs=getSharedPreferences("deniz_settings",0); store=new Store(this);
 for(int i=0;i<4;i++) prices[i]=prefs.getInt("price_"+i,defaults[i]);
 if(!prefs.getBoolean("pin_initialized",false)) prefs.edit().putString("pin","0969").putBoolean("pin_initialized",true).apply();
 showPin();
 }
 int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
 GradientDrawable bg(int color,int radius,int stroke){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(stroke!=0)d.setStroke(dp(1),stroke);return d;}
 TextView label(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(null,Typeface.BOLD);return t;}
 void showPin(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setGravity(Gravity.CENTER);l.setPadding(dp(28),dp(30),dp(28),dp(30));l.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff42647b,0xff102d43}));
 TextView title=label("🌊  DENİZ ATTRAKSİONLARI",25,Color.WHITE,true);l.addView(title);EditText p=new EditText(this);p.setSingleLine(true);p.setGravity(Gravity.CENTER);p.setInputType(18);p.setHint("PIN kodu");p.setBackground(bg(Color.WHITE,14,0));LinearLayout.LayoutParams ep=new LinearLayout.LayoutParams(-1,dp(54));ep.setMargins(0,dp(24),0,dp(12));l.addView(p,ep);
 Button go=button("Daxil ol",true);l.addView(go);go.setOnClickListener(v->{if(p.getText().toString().equals(prefs.getString("pin","0969")))home();else Toast.makeText(this,"PIN kodu yanlışdır",0).show();});setContentView(l);}
 Button button(String s,boolean blue){Button b=new Button(this);b.setText(s);b.setTextSize(14);b.setAllCaps(false);b.setTextColor(blue?Color.WHITE:0xff18364e);b.setBackground(bg(blue?0xff1876df:0xfff8fbfd,12,blue?0:0xffd9e4ec));return b;}
 void home(){
 ScrollView sc=new ScrollView(this);root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(18),dp(16),dp(18),dp(28));
 root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff71899b,0xff35566d,0xff18364a,0xff536b79}));sc.addView(root);setContentView(sc);
 LinearLayout top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);TextView brand=label("🌊  DENİZ ATTRAKSİONLARI",21,Color.WHITE,true);top.addView(brand,new LinearLayout.LayoutParams(0,-2,1));Button exit=button("Çıxış",false);top.addView(exit);exit.setOnClickListener(v->showPin());root.addView(top);
 LinearLayout day=new LinearLayout(this);day.setGravity(Gravity.CENTER_VERTICAL);day.setPadding(dp(16),dp(14),dp(12),dp(14));day.setBackground(bg(0xe7193447,18,0xff668294));LinearLayout.LayoutParams dlp=new LinearLayout.LayoutParams(-1,-2);dlp.setMargins(0,dp(22),0,dp(16));root.addView(day,dlp);
 LinearLayout words=new LinearLayout(this);words.setOrientation(1);words.addView(label(dayOpen?"İş günü açıqdır":"İş günü bağlıdır",17,Color.WHITE,true));words.addView(label(dayOpen?"Satışları qeyd edə bilərsiniz":"Satış yazmaq üçün əvvəlcə günü açın",13,0xffd0dce5,false));day.addView(words,new LinearLayout.LayoutParams(0,-2,1));
 Button open=button(dayOpen?"Günü bağla":"Günü aç",true);day.addView(open);open.setOnClickListener(v->{dayOpen=!dayOpen;home();});
 LinearLayout nav=new LinearLayout(this);nav.setOrientation(1);root.addView(nav);
 String[][] navs={{"Yeni satış","Satış tarixçəsi","Günlük / Aylıq hesabat","Bağlanmış günlər","Xərclər"},{"Attraksion əlavə et","Admin idarəetməsi"}};
 for(String[] row:navs){LinearLayout line=new LinearLayout(this);line.setOrientation(0);nav.addView(line);for(String item:row){Button b=button(item,item.equals("Yeni satış"));LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-2,dp(43));bp.setMargins(0,dp(3),dp(7),dp(5));line.addView(b,bp);b.setOnClickListener(v->navAction(item));}}
 TextView heading=label("⚑  Attraksion seçin",20,Color.WHITE,true);LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2);hp.setMargins(0,dp(14),0,dp(10));root.addView(heading,hp);
 LinearLayout grid=new LinearLayout(this);grid.setOrientation(1);root.addView(grid);
 for(int row=0;row<2;row++){LinearLayout line=new LinearLayout(this);line.setOrientation(0);grid.addView(line,new LinearLayout.LayoutParams(-1,-2));
  for(int col=0;col<2;col++){final int k=row*2+col;LinearLayout card=new LinearLayout(this);card.setOrientation(1);card.setPadding(dp(14),dp(14),dp(14),dp(12));card.setBackground(bg(0xffedf6fa,22,0xffd9eaf2));LinearLayout.LayoutParams gp=new LinearLayout.LayoutParams(0,dp(178),1f);gp.setMargins(dp(3),dp(4),dp(7),dp(8));line.addView(card,gp);
   TextView emoji=label(icons[k],25,0xff18364e,true);emoji.setGravity(Gravity.CENTER);emoji.setBackground(bg(0xffd8edf3,12,0));card.addView(emoji,new LinearLayout.LayoutParams(dp(48),dp(45)));
   card.addView(label(names[k],17,0xff173b55,true));TextView price=label(String.format(Locale.US,"%.2f AZN",prices[k])+details[k].substring(details[k].indexOf("·")),13,0xff557286,false);LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,0,1);pp.topMargin=dp(5);card.addView(price,pp);
   Button sell=button("Satış pəncərəsini aç  ↗",false);sell.setTextColor(0xff08769a);card.addView(sell,new LinearLayout.LayoutParams(-1,dp(40)));sell.setOnClickListener(v->{if(dayOpen)sale(k);else Toast.makeText(this,"Əvvəlcə günü açın",0).show();});card.setOnClickListener(v->{if(dayOpen)sale(k);else Toast.makeText(this,"Əvvəlcə günü açın",0).show();});
  }
 }
 TextView hist=label("Satış tarixçəsi",19,Color.WHITE,true);LinearLayout.LayoutParams hh=new LinearLayout.LayoutParams(-1,-2);hh.setMargins(0,dp(18),0,dp(8));root.addView(hist,hh);history=new LinearLayout(this);history.setOrientation(1);root.addView(history);refreshHistory();
 }
 void navAction(String item){if(item.equals("Yeni satış")){if(!dayOpen)Toast.makeText(this,"Əvvəlcə günü açın",0).show();return;}if(item.equals("Satış tarixçəsi")){refreshHistory();return;}new AlertDialog.Builder(this).setTitle(item).setMessage("Bu bölmə növbəti yeniləmədə tam funksional olacaq.").setPositiveButton("Bağla",null).show();}
 void refreshHistory(){history.removeAllViews();Cursor c=store.db().rawQuery("SELECT attraction,amount,created_at FROM sales ORDER BY id DESC LIMIT 50",null);if(!c.moveToFirst())history.addView(label("Hələ satış qeydə alınmayıb.",14,Color.WHITE,false));else do{TextView t=label(c.getString(0)+" — "+c.getInt(1)+" AZN\n"+c.getString(2),14,0xff17364d,false);t.setPadding(dp(12),dp(10),dp(12),dp(10));t.setBackground(bg(0xffedf6fa,12,0));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(5);history.addView(t,lp);}while(c.moveToNext());c.close();}
 void sale(int i){LinearLayout f=new LinearLayout(this);f.setOrientation(1);EditText a=new EditText(this);a.setInputType(2);a.setHint("Ödəniş (AZN)");a.setText(""+prices[i]);f.addView(a);EditText note=new EditText(this);note.setHint("Qeyd");f.addView(note);new AlertDialog.Builder(this).setTitle(names[i]+" — satış").setView(f).setNegativeButton("Ləğv et",null).setPositiveButton("Yadda saxla",(d,w)->{try{int amount=Integer.parseInt(a.getText().toString());ContentValues cv=new ContentValues();cv.put("attraction",names[i]);cv.put("amount",amount);cv.put("created_at",new SimpleDateFormat("dd.MM.yyyy HH:mm",Locale.getDefault()).format(new Date()));cv.put("note",note.getText().toString());store.db().insertOrThrow("sales",null,cv);refreshHistory();}catch(Exception e){Toast.makeText(this,"Məbləği düzgün daxil edin",0).show();}}).show();}
 static class Store extends SQLiteOpenHelper{Store(Context c){super(c,"deniz_local.db",null,1);}public void onCreate(SQLiteDatabase d){d.execSQL("CREATE TABLE sales(id INTEGER PRIMARY KEY AUTOINCREMENT, attraction TEXT NOT NULL, amount INTEGER NOT NULL, created_at TEXT NOT NULL, note TEXT)");}public void onUpgrade(SQLiteDatabase d,int o,int n){}SQLiteDatabase db(){return getWritableDatabase();}}
}