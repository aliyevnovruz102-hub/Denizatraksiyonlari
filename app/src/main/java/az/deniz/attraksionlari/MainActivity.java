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
    private final android.os.Handler historyTimerHandler=new android.os.Handler();
    private Runnable historyTimerTask;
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
        if(!prefs.contains("entry_pin")) prefs.edit().putString("entry_pin","0102").apply();
        if(!prefs.getBoolean("admin_pin_initialized",false))
            prefs.edit().putString("admin_pin","6705").putBoolean("admin_pin_initialized",true).apply();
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
            String saved=prefs.getString("entry_pin","0102");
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
        toggle.setOnClickListener(v->{if(dayOpen){EditText a=new EditText(this);a.setHint("Kassada faktiki AZN");a.setInputType(8194);new AlertDialog.Builder(this).setTitle("Günü bağla").setView(a).setNegativeButton("Ləğv et",null).setPositiveButton("Bağla",(d,w)->{try{double actual=Double.parseDouble(a.getText().toString().replace(',','.'));Cursor c=store.getReadableDatabase().rawQuery("SELECT COALESCE(SUM(amount),0) FROM sales WHERE created_at LIKE ?",new String[]{new SimpleDateFormat("dd.MM.yyyy",Locale.getDefault()).format(new Date())+"%"});double total=0;try{if(c.moveToFirst())total=c.getDouble(0);}finally{c.close();}ContentValues cv=new ContentValues();cv.put("day",new SimpleDateFormat("dd.MM.yyyy",Locale.getDefault()).format(new Date()));cv.put("total",total);cv.put("actual",actual);store.getWritableDatabase().insertOrThrow("closed_days",null,cv);dayOpen=false;prefs.edit().putBoolean("day_open",false).apply();showHome();}catch(Exception e){Toast.makeText(this,"Məbləği yoxlayın",0).show();}}).show();}else{dayOpen=true;prefs.edit().putBoolean("day_open",true).apply();showHome();}});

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
        if(item.contains("Satış tarixçəsi")){showSales();return;}
        if(item.contains("Günlük / Aylıq")){showReports();return;}
        if(item.contains("Bağlanmış günlər")){showClosedDays();return;}
        if(item.contains("Xərclər")){showExpenses();return;}
        if(item.contains("Attraksion əlavə")){addAttraction();return;}
        if(item.contains("Admin idarəetməsi")){adminGate();return;}
    }
    private void adminGate(){
        EditText pin=new EditText(this);pin.setHint("Admin PIN");pin.setInputType(18);
        new AlertDialog.Builder(this).setTitle("Admin təsdiqi").setView(pin).setNegativeButton("Ləğv et",null).setPositiveButton("Daxil ol",(d,w)->{
            if(pin.getText().toString().equals(prefs.getString("admin_pin","6705")))showAdmin();else Toast.makeText(this,"PIN yanlışdır",0).show();
        }).show();
    }
    private void showAdmin(){
        String[] a={"Attraksion qiymətləri","Admin PIN dəyiş","Xərclər","Səhv xərci sil","Hesabatlar","Bağlanmış günlər","Səhv bağlanmış günü arxivdən sil","Səhv satışı sil"};
        new AlertDialog.Builder(this).setTitle("Admin paneli").setItems(a,(d,n)->{switch(n){case 0:editPrices();break;case 1:changePin();break;case 2:showExpenses();break;case 3:deleteExpense();break;case 4:showReports();break;case 5:showClosedDays();break;case 6:deleteClosedDay();break;case 7:deleteSale();break;}}).show();
    }
    private void editPrices(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(1);EditText[] f=new EditText[4];
        for(int i=0;i<4;i++){f[i]=new EditText(this);f[i].setHint(names[i]);f[i].setText(""+prices[i]);f[i].setInputType(2|8192);box.addView(f[i]);}
        new AlertDialog.Builder(this).setTitle("Qiymətləri dəyiş").setView(box).setNegativeButton("Ləğv et",null).setPositiveButton("Yadda saxla",(d,w)->{try{for(int i=0;i<4;i++){int v=Integer.parseInt(f[i].getText().toString());if(v<1)throw new Exception();prices[i]=v;prefs.edit().putInt("price_"+i,v).apply();}showHome();}catch(Exception e){Toast.makeText(this,"Qiymətləri yoxlayın",0).show();}}).show();
    }
    private void addWorker(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(1);EditText n=new EditText(this);n.setHint("Ad, soyad");box.addView(n);EditText l=new EditText(this);l.setHint("Login");box.addView(l);EditText p=new EditText(this);p.setHint("PIN");p.setInputType(18);box.addView(p);
        new AlertDialog.Builder(this).setTitle("İşçi qeydiyyatı").setView(box).setNegativeButton("Ləğv et",null).setPositiveButton("Yarat",(d,w)->{if(n.length()==0||l.length()==0||p.length()==0){Toast.makeText(this,"Bütün xanaları doldurun",0).show();return;}ContentValues v=new ContentValues();v.put("name",n.getText().toString());v.put("login",l.getText().toString());v.put("pin",p.getText().toString());try{store.getWritableDatabase().insertOrThrow("workers",null,v);Toast.makeText(this,"İşçi yaradıldı",0).show();}catch(Exception e){Toast.makeText(this,"Login təkrarlanır",0).show();}}).show();
    }
    private void changePin(){
        EditText p=new EditText(this);p.setHint("Yeni PIN (4+ rəqəm)");p.setInputType(18);
        new AlertDialog.Builder(this).setTitle("PIN dəyiş").setView(p).setNegativeButton("Ləğv et",null).setPositiveButton("Yadda saxla",(d,w)->{String v=p.getText().toString();if(v.length()<4)Toast.makeText(this,"PIN qısadır",0).show();else{prefs.edit().putString("admin_pin",v).apply();Toast.makeText(this,"Admin PIN dəyişdirildi",0).show();}}).show();
    }
    private void showExpenses(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(1);EditText a=new EditText(this);a.setHint("Məbləğ AZN");a.setInputType(8194);box.addView(a);EditText note=new EditText(this);note.setHint("Xərcin izahı");box.addView(note);
        Cursor c=store.getReadableDatabase().rawQuery("SELECT amount,note,created_at FROM expenses ORDER BY id DESC LIMIT 15",null);try{while(c.moveToNext())box.addView(text(c.getDouble(0)+" AZN · "+c.getString(1)+" · "+c.getString(2),13,0xff173b55,false));}finally{c.close();}
        new AlertDialog.Builder(this).setTitle("Xərclər").setView(box).setNegativeButton("Bağla",null).setPositiveButton("Xərc əlavə et",(d,w)->{try{double v=Double.parseDouble(a.getText().toString().replace(',','.'));if(v<=0)throw new Exception();ContentValues cv=new ContentValues();cv.put("amount",v);cv.put("note",note.getText().toString());cv.put("created_at",stamp());store.getWritableDatabase().insertOrThrow("expenses",null,cv);Toast.makeText(this,"Xərc saxlandı",0).show();}catch(Exception e){Toast.makeText(this,"Məbləği yoxlayın",0).show();}}).show();
    }
    private void deleteExpense(){
        Cursor c=store.getReadableDatabase().rawQuery("SELECT id,amount,note,created_at FROM expenses ORDER BY id DESC",null);
        java.util.ArrayList<Long> ids=new java.util.ArrayList<>();
        java.util.ArrayList<String> labels=new java.util.ArrayList<>();
        try{while(c.moveToNext()){ids.add(c.getLong(0));labels.add(c.getDouble(1)+" AZN · "+c.getString(2)+" · "+c.getString(3));}}finally{c.close();}
        if(ids.isEmpty()){new AlertDialog.Builder(this).setTitle("Xərci sil").setMessage("Saxlanmış xərc yoxdur.").setPositiveButton("Bağla",null).show();return;}
        new AlertDialog.Builder(this).setTitle("Silinəcək səhv xərci seçin").setItems(labels.toArray(new String[0]),(dialog,which)->{
            long id=ids.get(which);
            new AlertDialog.Builder(this).setTitle("Xərci silmək?")
                .setMessage("Yalnız seçilmiş xərc silinəcək. Bu əməliyyat geri qaytarılmır.")
                .setNegativeButton("Ləğv et",null)
                .setPositiveButton("Sil",(d,w)->{store.getWritableDatabase().delete("expenses","id=?",new String[]{String.valueOf(id)});Toast.makeText(this,"Xərc silindi",Toast.LENGTH_SHORT).show();})
                .show();
        }).show();
    }
    private String stamp(){return new SimpleDateFormat("dd.MM.yyyy HH:mm",Locale.getDefault()).format(new Date());}
    private void showReports(){
        Cursor c=store.getReadableDatabase().rawQuery("SELECT COUNT(*),COALESCE(SUM(amount),0) FROM sales",null);int count=0;double total=0;try{if(c.moveToFirst()){count=c.getInt(0);total=c.getDouble(1);}}finally{c.close();}
        Cursor e=store.getReadableDatabase().rawQuery("SELECT COALESCE(SUM(amount),0) FROM expenses",null);double costs=0;try{if(e.moveToFirst())costs=e.getDouble(0);}finally{e.close();}
        new AlertDialog.Builder(this).setTitle("Hesabat").setMessage("Satış sayı: "+count+"\nSatış: "+total+" AZN\nXərclər: "+costs+" AZN\nQalıq: "+(total-costs)+" AZN").setPositiveButton("Bağla",null).show();
    }
    private void showClosedDays(){
        Cursor c=store.getReadableDatabase().rawQuery("SELECT day,total,actual FROM closed_days ORDER BY id DESC",null);StringBuilder b=new StringBuilder();try{while(c.moveToNext())b.append(c.getString(0)+" · satış "+c.getDouble(1)+" · faktiki "+c.getDouble(2)+" AZN\n");}finally{c.close();}
        new AlertDialog.Builder(this).setTitle("Bağlanmış günlər").setMessage(b.length()==0?"Arxiv boşdur":b.toString()).setPositiveButton("Bağla",null).show();
    }
    private void deleteSale(){
        Cursor c=store.getReadableDatabase().rawQuery("SELECT id,attraction,amount,created_at FROM sales ORDER BY id DESC",null);
        java.util.ArrayList<Long> ids=new java.util.ArrayList<>();
        java.util.ArrayList<String> labels=new java.util.ArrayList<>();
        try{while(c.moveToNext()){ids.add(c.getLong(0));labels.add(c.getString(1)+" · "+c.getDouble(2)+" AZN · "+c.getString(3));}}finally{c.close();}
        if(ids.isEmpty()){new AlertDialog.Builder(this).setTitle("Səhv satışı sil").setMessage("Satış yoxdur.").setPositiveButton("Bağla",null).show();return;}
        new AlertDialog.Builder(this).setTitle("Silinəcək səhv satışı seçin").setItems(labels.toArray(new String[0]),(dialog,which)->{
            long id=ids.get(which);
            new AlertDialog.Builder(this).setTitle("Satışı silmək?")
                .setMessage("Yalnız seçilmiş satış qeydi silinəcək. Bu əməliyyat geri qaytarılmır.")
                .setNegativeButton("Ləğv et",null)
                .setPositiveButton("Sil",(d,w)->{store.getWritableDatabase().delete("sales","id=?",new String[]{String.valueOf(id)});refreshHistory();Toast.makeText(this,"Səhv satış silindi",Toast.LENGTH_SHORT).show();})
                .show();
        }).show();
    }
    private void deleteClosedDay(){
        Cursor c=store.getReadableDatabase().rawQuery("SELECT id,day,total,actual FROM closed_days ORDER BY id DESC",null);
        java.util.ArrayList<Long> ids=new java.util.ArrayList<>();
        java.util.ArrayList<String> labels=new java.util.ArrayList<>();
        try{while(c.moveToNext()){ids.add(c.getLong(0));labels.add(c.getString(1)+" · satış "+c.getDouble(2)+" AZN · faktiki "+c.getDouble(3)+" AZN");}}finally{c.close();}
        if(ids.isEmpty()){new AlertDialog.Builder(this).setTitle("Arxivdən sil").setMessage("Bağlanmış gün yoxdur.").setPositiveButton("Bağla",null).show();return;}
        new AlertDialog.Builder(this).setTitle("Silinəcək günü seçin").setItems(labels.toArray(new String[0]),(dialog,which)->{
            long id=ids.get(which);
            new AlertDialog.Builder(this).setTitle("Arxiv qeydini silmək?")
                .setMessage("Yalnız seçilmiş bağlanmış gün qeydi silinəcək. Satışlar və xərclər saxlanacaq.")
                .setNegativeButton("Ləğv et",null)
                .setPositiveButton("Sil",(d,w)->{store.getWritableDatabase().delete("closed_days","id=?",new String[]{String.valueOf(id)});Toast.makeText(this,"Arxiv qeydi silindi",Toast.LENGTH_SHORT).show();})
                .show();
        }).show();
    }
    private void addAttraction(){
        LinearLayout box=new LinearLayout(this);box.setOrientation(1);EditText n=new EditText(this);n.setHint("Attraksion adı");box.addView(n);EditText p=new EditText(this);p.setHint("Qiymət");p.setInputType(2);box.addView(p);
        new AlertDialog.Builder(this).setTitle("Attraksion əlavə et").setView(box).setNegativeButton("Ləğv et",null).setPositiveButton("Əlavə et",(d,w)->{try{int v=Integer.parseInt(p.getText().toString());if(n.length()==0||v<1)throw new Exception();ContentValues cv=new ContentValues();cv.put("name",n.getText().toString());cv.put("price",v);store.getWritableDatabase().insertOrThrow("attractions",null,cv);Toast.makeText(this,"Attraksion saxlandı",0).show();}catch(Exception e){Toast.makeText(this,"Məlumatları yoxlayın",0).show();}}).show();
    }
    private void showSales(){
        Cursor c=store.getReadableDatabase().rawQuery("SELECT attraction,amount,created_at FROM sales ORDER BY id DESC LIMIT 100",null);StringBuilder b=new StringBuilder();try{while(c.moveToNext())b.append(c.getString(0)+" — "+c.getDouble(1)+" AZN\n"+c.getString(2)+"\n");}finally{c.close();}
        new AlertDialog.Builder(this).setTitle("Satış tarixçəsi").setMessage(b.length()==0?"Satış yoxdur":b.toString()).setPositiveButton("Bağla",null).show();
    }
    private void openSale(int index){
        if(!dayOpen){Toast.makeText(this,"Əvvəlcə günü açın",Toast.LENGTH_SHORT).show();return;}
        LinearLayout form=new LinearLayout(this);form.setOrientation(LinearLayout.VERTICAL);form.setPadding(dp(8),dp(8),dp(8),dp(4));
        EditText amount=new EditText(this);amount.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);amount.setHint("Ödəniş (AZN)");amount.setText(String.valueOf(prices[index]));form.addView(amount);
        EditText note=new EditText(this);note.setHint("Qeyd");form.addView(note);
        new AlertDialog.Builder(this).setTitle(names[index]+" — ödəniş").setView(form).setNegativeButton("Ləğv et",null).setPositiveButton("Ödənişi yadda saxla",(d,w)->{
            try{double value=Double.parseDouble(amount.getText().toString().replace(',','.'));if(value<=0)throw new Exception();
                ContentValues cv=new ContentValues();cv.put("attraction",names[index]);cv.put("amount",value);cv.put("created_at",stamp());cv.put("note",note.getText().toString());cv.put("status","pending");
                store.getWritableDatabase().insertOrThrow("sales",null,cv);refreshHistory();
            }catch(Exception ex){Toast.makeText(this,"Məbləği düzgün daxil edin",Toast.LENGTH_SHORT).show();}
        }).show();
    }
    private void startSale(long id){ContentValues cv=new ContentValues();cv.put("started_at",new SimpleDateFormat("dd.MM.yyyy HH:mm:ss",Locale.getDefault()).format(new Date()));cv.put("status","running");store.getWritableDatabase().update("sales",cv,"id=?",new String[]{String.valueOf(id)});refreshHistory();}
    private void stopSale(long id,String startedAt){
        long seconds=0;try{java.text.SimpleDateFormat f=new SimpleDateFormat("dd.MM.yyyy HH:mm:ss",Locale.getDefault());seconds=Math.max(0,(System.currentTimeMillis()-f.parse(startedAt).getTime())/1000);}catch(Exception ignored){}
        ContentValues cv=new ContentValues();cv.put("ended_at",new SimpleDateFormat("dd.MM.yyyy HH:mm:ss",Locale.getDefault()).format(new Date()));cv.put("status","finished");cv.put("duration_seconds",seconds);store.getWritableDatabase().update("sales",cv,"id=?",new String[]{String.valueOf(id)});refreshHistory();
    }
    private void refreshHistory(){
        if(history==null)return;if(historyTimerTask!=null)historyTimerHandler.removeCallbacks(historyTimerTask);history.removeAllViews();Cursor cur=null;
        try{cur=store.getReadableDatabase().rawQuery("SELECT id,attraction,amount,created_at,started_at,ended_at,status FROM sales ORDER BY id DESC LIMIT 30",null);
            if(!cur.moveToFirst()){history.addView(text("Hələ satış qeydə alınmayıb.",14,Color.WHITE,false));return;}
            do{long id=cur.getLong(0);String started=cur.getString(4),status=cur.getString(6);boolean finished="finished".equals(status);
                LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(12),dp(8),dp(8),dp(8));row.setBackground(shape(finished?0xffd8f3dc:0xffedf6fc,12,0));
                LinearLayout details=new LinearLayout(this);details.setOrientation(LinearLayout.VERTICAL);
                details.addView(text(cur.getString(1)+" — "+cur.getDouble(2)+" AZN",14,0xff173b55,true));
                details.addView(text("Ödəniş: "+cur.getString(3),12,0xff41637a,false));
                details.addView(text("START: "+(started==null?"—":started),12,0xff41637a,false));
                String ended=cur.getString(5);details.addView(text("STOP: "+(ended==null?"—":ended),12,0xff41637a,false));
                if("running".equals(status)){TextView elapsed=text("İstifadə vaxtı: 00:00",13,0xff075c9e,true);details.addView(elapsed);final String startValue=started;historyTimerTask=new Runnable(){public void run(){try{SimpleDateFormat f=new SimpleDateFormat("dd.MM.yyyy HH:mm:ss",Locale.getDefault());long sec=Math.max(0,(System.currentTimeMillis()-f.parse(startValue).getTime())/1000);elapsed.setText(String.format(Locale.US,"İstifadə vaxtı: %02d dəq %02d san",sec/60,sec%60));historyTimerHandler.postDelayed(this,1000);}catch(Exception e){elapsed.setText("İstifadə vaxtı hesablanmadı");}}};historyTimerHandler.post(historyTimerTask);}
                row.addView(details,new LinearLayout.LayoutParams(0,-2,1));
                if("pending".equals(status)){Button start=button("▶ START",true);row.addView(start);start.setOnClickListener(v->startSale(id));}
                else if("running".equals(status)){Button stop=button("■ STOP",false);row.addView(stop);stop.setOnClickListener(v->stopSale(id,started));}
                else if(finished)row.addView(text("Tamamlandı",12,0xff18743a,true));
                LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(5);history.addView(row,p);
            }while(cur.moveToNext());
        }catch(Exception ex){history.addView(text("Satış tarixçəsi açıla bilmədi: "+ex.getMessage(),14,Color.WHITE,false));}
        finally{if(cur!=null)cur.close();}
    }
    private static class Store extends SQLiteOpenHelper{
        Store(Context c){super(c,"deniz_local.db",null,5);}
        public void onCreate(SQLiteDatabase db){db.execSQL("CREATE TABLE sales(id INTEGER PRIMARY KEY AUTOINCREMENT, attraction TEXT NOT NULL, amount REAL NOT NULL, created_at TEXT NOT NULL, note TEXT, ended_at TEXT, status TEXT, duration_seconds INTEGER DEFAULT 0, started_at TEXT)");createExtra(db);}
        private void createExtra(SQLiteDatabase db){db.execSQL("CREATE TABLE IF NOT EXISTS workers(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,login TEXT NOT NULL UNIQUE,pin TEXT NOT NULL)");db.execSQL("CREATE TABLE IF NOT EXISTS expenses(id INTEGER PRIMARY KEY AUTOINCREMENT,amount REAL NOT NULL,note TEXT,created_at TEXT NOT NULL)");db.execSQL("CREATE TABLE IF NOT EXISTS closed_days(id INTEGER PRIMARY KEY AUTOINCREMENT,day TEXT NOT NULL,total REAL NOT NULL,actual REAL NOT NULL)");db.execSQL("CREATE TABLE IF NOT EXISTS attractions(id INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,price REAL NOT NULL)");}
        public void onUpgrade(SQLiteDatabase db,int oldVersion,int newVersion){
            if(oldVersion<2)db.execSQL("ALTER TABLE sales RENAME TO sales_old");
            db.execSQL("CREATE TABLE IF NOT EXISTS sales(id INTEGER PRIMARY KEY AUTOINCREMENT, attraction TEXT NOT NULL, amount REAL NOT NULL, created_at TEXT NOT NULL, note TEXT, ended_at TEXT, status TEXT, duration_seconds INTEGER DEFAULT 0)");
            if(oldVersion<2){db.execSQL("INSERT INTO sales(id,attraction,amount,created_at,note) SELECT id,attraction,amount,created_at,note FROM sales_old");db.execSQL("DROP TABLE sales_old");}
            if(oldVersion>=2 && oldVersion<4){db.execSQL("ALTER TABLE sales ADD COLUMN ended_at TEXT");db.execSQL("ALTER TABLE sales ADD COLUMN status TEXT DEFAULT 'finished'");db.execSQL("ALTER TABLE sales ADD COLUMN duration_seconds INTEGER DEFAULT 0");}
            createExtra(db);
        }
    }
}