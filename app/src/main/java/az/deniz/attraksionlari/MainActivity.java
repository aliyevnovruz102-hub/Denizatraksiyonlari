package az.deniz.attraksionlari;

import android.app.*;
import android.os.Bundle;
import android.content.*;
import android.database.Cursor;
import android.database.sqlite.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    private SharedPreferences prefs;
    private Store store;
    private LinearLayout root, history;
    private boolean dayOpen;
    private final String[] names={"Döşəmə","Dəniz bananı","Hidrosikl","Kater – 15 dəqiqə"};
    private final String[] icons={"🛟","🍌","🚤","🛥️"};
    private final int[] defaults={15,10,30,100};
    private int[] prices=new int[4];

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(0xff173b55);
        getWindow().setNavigationBarColor(0xff102d43);
        prefs=getSharedPreferences("deniz_settings",MODE_PRIVATE);
        store=new Store(this);
        dayOpen=prefs.getBoolean("day_open",false);
        for(int i=0;i<4;i++) prices[i]=prefs.getInt("price_"+i,defaults[i]);
        if(!prefs.getBoolean("pin_initialized",false))
            prefs.edit().putString("pin","0969").putBoolean("pin_initialized",true).apply();
        showPin();
    }

    private int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+0.5f);}
    private GradientDrawable shape(int color,int radius,int stroke){
        GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius));
        if(stroke!=0)d.setStroke(dp(1),stroke); return d;
    }
    private TextView text(String value,int size,int color,boolean bold){
        TextView t=new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD); return t;
    }
    private Button button(String value,boolean primary){
        Button b=new Button(this); b.setText(value); b.setTextSize(14); b.setAllCaps(false);
        b.setTextColor(primary?Color.WHITE:0xff173b55);
        b.setBackground(shape(primary?0xff0879df:0xfff8fbff,16,primary?0:0xffd5e5ef));
        return b;
    }
    private void showPin(){
        LinearLayout page=new LinearLayout(this); page.setOrientation(LinearLayout.VERTICAL);
        page.setGravity(Gravity.CENTER); page.setPadding(dp(26),dp(30),dp(26),dp(30));
        page.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{0xff6d91aa,0xff244b68,0xff102d43}));
        TextView logo=text("🚤",48,Color.WHITE,true); logo.setGravity(Gravity.CENTER); page.addView(logo);
        TextView title=text("Deniz Attraksionları",26,Color.WHITE,true);
        title.setGravity(Gravity.CENTER); page.addView(title);
        TextView sub=text("İdarəetmə sisteminə giriş",15,0xffe0edf5,false);
        sub.setGravity(Gravity.CENTER); LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,-2);
        sp.topMargin=dp(8);page.addView(sub,sp);
        EditText pin=new EditText(this); pin.setSingleLine(true); pin.setGravity(Gravity.CENTER);
        pin.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        pin.setHint("PIN kodu"); pin.setTextSize(20); pin.setBackground(shape(Color.WHITE,14,0));
        LinearLayout.LayoutParams ep=new LinearLayout.LayoutParams(-1,dp(56));ep.setMargins(0,dp(28),0,dp(12));page.addView(pin,ep);
        Button enter=button("Daxil ol",true);page.addView(enter,new LinearLayout.LayoutParams(-1,dp(52)));
        enter.setOnClickListener(v->{
            String saved=prefs.getString("pin","0969");
            if(pin.getText().toString().equals(saved)){try{showHome();}catch(RuntimeException e){
                new AlertDialog.Builder(this).setTitle("Əsas səhifə xətası")
                    .setMessage(e.getClass().getSimpleName()+": "+String.valueOf(e.getMessage()))
                    .setPositiveButton("Bağla",null).show();
            }}
            else Toast.makeText(this,"PIN kodu yanlışdır",Toast.LENGTH_SHORT).show();
        });
        setContentView(page);
    }

    private void showHome(){
        ScrollView scroll=new ScrollView(this);
        scroll.setFillViewport(true);
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16),dp(14),dp(16),dp(28));
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{0xff7895aa,0xff41677f,0xff1d435d,0xff6c8290}));
        scroll.addView(root);setContentView(scroll);

        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand=text("🚤  Deniz Attraksionları",22,Color.WHITE,true);
        header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        Button exit=button("Çıxış",false);header.addView(exit);exit.setOnClickListener(v->showPin());
        root.addView(header);

        LinearLayout day=new LinearLayout(this);day.setGravity(Gravity.CENTER_VERTICAL);
        day.setPadding(dp(14),dp(14),dp(12),dp(14));day.setBackground(shape(0xe6193c55,18,0xff7799ad));
        LinearLayout.LayoutParams dl=new LinearLayout.LayoutParams(-1,-2);dl.setMargins(0,dp(20),0,dp(16));root.addView(day,dl);
        LinearLayout info=new LinearLayout(this);info.setOrientation(LinearLayout.VERTICAL);
        info.addView(text(dayOpen?"İş günü açıqdır":"İş günü bağlıdır",18,Color.WHITE,true));
        info.addView(text(dayOpen?"Satışları qeyd edə bilərsiniz":"Satış yazmaq üçün əvvəlcə günü açın",13,0xffe0edf5,false));
        day.addView(info,new LinearLayout.LayoutParams(0,-2,1));
        Button toggle=button(dayOpen?"Günü bağla":"Günü aç",true);day.addView(toggle);
        toggle.setOnClickListener(v->{dayOpen=!dayOpen;prefs.edit().putBoolean("day_open",dayOpen).apply();showHome();});

        String[][] menu={{"🛒 Yeni satış","☷ Satış tarixçəsi","▥ Günlük / Aylıq hesabat"},
                         {"▣ Bağlanmış günlər","☷ Xərclər","＋ Attraksion əlavə et"},
                         {"⚙ Admin idarəetməsi"}};
        for(String[] row:menu){
            LinearLayout line=new LinearLayout(this);line.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams ll=new LinearLayout.LayoutParams(-1,-2);ll.bottomMargin=dp(5);root.addView(line,ll);
            for(String item:row){Button b=button(item,item.contains("Yeni satış"));LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,dp(46),1);
                bp.setMargins(dp(2),dp(2),dp(3),dp(2));line.addView(b,bp);
                b.setOnClickListener(v->menuAction(item));
            }
        }
        TextView heading=text("⚑  Attraksion seçin",21,Color.WHITE,true);
        LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2);hp.setMargins(0,dp(18),0,dp(10));root.addView(heading,hp);
        for(int r=0;r<2;r++){
            LinearLayout line=new LinearLayout(this);line.setOrientation(LinearLayout.HORIZONTAL);
            root.addView(line,new LinearLayout.LayoutParams(-1,-2));
            for(int c=0;c<2;c++){
                final int k=r*2+c;
                LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);
                card.setPadding(dp(12),dp(12),dp(12),dp(10));card.setBackground(shape(0xffedf6fc,20,0xffd4e8f4));
                LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(0,dp(180),1);
                cp.setMargins(dp(3),dp(4),dp(5),dp(7));line.addView(card,cp);
                TextView symbol=text(icons[k],30,0xff173b55,true);symbol.setGravity(Gravity.CENTER);
                symbol.setBackground(shape(0xffd9edf7,14,0));card.addView(symbol,new LinearLayout.LayoutParams(dp(52),dp(48)));
                TextView name=text(names[k],17,0xff102f49,true);LinearLayout.LayoutParams np=new LinearLayout.LayoutParams(-1,-2);np.topMargin=dp(8);card.addView(name,np);
                String suffix=k==0?" · nəfər":k==1?" · 1":k==2?" · sürüş":" · 15 dəqiqə";
                TextView price=text(String.format(Locale.US,"%.2f AZN",(double)prices[k])+suffix,14,0xff41637a,false);
                LinearLayout.LayoutParams pr=new LinearLayout.LayoutParams(-1,0,1);pr.topMargin=dp(4);card.addView(price,pr);
                Button sell=button("Satış pəncərəsini aç  ›",false);sell.setTextColor(0xff075c9e);
                card.addView(sell,new LinearLayout.LayoutParams(-1,dp(42)));
                sell.setOnClickListener(v->openSale(k));card.setOnClickListener(v->openSale(k));
            }
        }
        TextView h=text("Satış tarixçəsi",19,Color.WHITE,true);
        LinearLayout.LayoutParams hl=new LinearLayout.LayoutParams(-1,-2);hl.setMargins(0,dp(16),0,dp(8));root.addView(h,hl);
        history=new LinearLayout(this);history.setOrientation(LinearLayout.VERTICAL);root.addView(history);refreshHistory();
    }

    private void menuAction(String item){
        if(item.contains("Yeni satış")){if(!dayOpen)Toast.makeText(this,"Əvvəlcə günü açın",Toast.LENGTH_SHORT).show();else openSale(0);return;}
        if(item.contains("Satış tarixçəsi")){refreshHistory();return;}
        new AlertDialog.Builder(this).setTitle(item).setMessage("Bu bölmə növbəti yeniləmədə əlavə ediləcək.")
            .setPositiveButton("Bağla",null).show();
    }
    private void openSale(int index){
        if(!dayOpen){Toast.makeText(this,"Əvvəlcə günü açın",Toast.LENGTH_SHORT).show();return;}
        LinearLayout form=new LinearLayout(this);form.setOrientation(LinearLayout.VERTICAL);form.setPadding(dp(8),dp(8),dp(8),dp(4));
        EditText amount=new EditText(this);amount.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
        amount.setHint("Ödəniş (AZN)");amount.setText(String.valueOf(prices[index]));form.addView(amount);
        EditText note=new EditText(this);note.setHint("Qeyd");form.addView(note);
        new AlertDialog.Builder(this).setTitle(names[index]+" — satış").setView(form)
            .setNegativeButton("Ləğv et",null).setPositiveButton("Yadda saxla",(d,w)->{
                try{double value=Double.parseDouble(amount.getText().toString().replace(',','.'));
                    if(value<=0)throw new NumberFormatException();
                    ContentValues cv=new ContentValues();cv.put("attraction",names[index]);cv.put("amount",value);
                    cv.put("created_at",new SimpleDateFormat("dd.MM.yyyy HH:mm",Locale.getDefault()).format(new Date()));
                    cv.put("note",note.getText().toString());store.getWritableDatabase().insertOrThrow("sales",null,cv);refreshHistory();
                }catch(Exception ex){Toast.makeText(this,"Məbləği düzgün daxil edin",Toast.LENGTH_SHORT).show();}
            }).show();
    }
    private void refreshHistory(){
        if(history==null)return;history.removeAllViews();Cursor cur=null;
        try{cur=store.getReadableDatabase().rawQuery("SELECT attraction,amount,created_at FROM sales ORDER BY id DESC LIMIT 30",null);
            if(!cur.moveToFirst()){history.addView(text("Hələ satış qeydə alınmayıb.",14,Color.WHITE,false));return;}
            do{TextView item=text(cur.getString(0)+" — "+cur.getDouble(1)+" AZN\n"+cur.getString(2),14,0xff173b55,false);
                item.setPadding(dp(12),dp(10),dp(12),dp(10));item.setBackground(shape(0xffedf6fc,12,0));
                LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(5);history.addView(item,p);
            }while(cur.moveToNext());
        }catch(Exception ex){history.addView(text("Satış tarixçəsi açıla bilmədi.",14,Color.WHITE,false));}
        finally{if(cur!=null)cur.close();}
    }
    private static class Store extends SQLiteOpenHelper{
        Store(Context c){super(c,"deniz_local.db",null,2);}
        public void onCreate(SQLiteDatabase db){db.execSQL("CREATE TABLE sales(id INTEGER PRIMARY KEY AUTOINCREMENT, attraction TEXT NOT NULL, amount REAL NOT NULL, created_at TEXT NOT NULL, note TEXT)");}
        public void onUpgrade(SQLiteDatabase db,int oldVersion,int newVersion){
            if(oldVersion<2)db.execSQL("ALTER TABLE sales RENAME TO sales_old");
            db.execSQL("CREATE TABLE IF NOT EXISTS sales(id INTEGER PRIMARY KEY AUTOINCREMENT, attraction TEXT NOT NULL, amount REAL NOT NULL, created_at TEXT NOT NULL, note TEXT)");
            if(oldVersion<2){db.execSQL("INSERT INTO sales(id,attraction,amount,created_at,note) SELECT id,attraction,amount,created_at,note FROM sales_old");db.execSQL("DROP TABLE sales_old");}
        }
    }
}