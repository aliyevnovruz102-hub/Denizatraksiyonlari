package az.deniz.attraksionlari;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    private Store store;
    private SharedPreferences prefs;
    private LinearLayout root, cards, history;
    private final String[] names = {"Döşəmə", "Dəniz bananı", "Hidrosikl", "Kater – 15 dəqiqə"};
    private final int[] defaultPrices = {15, 10, 30, 100};
    private int[] prices = new int[4];

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("deniz_settings", MODE_PRIVATE);
        store = new Store(this);
        for (int i=0;i<4;i++) prices[i] = prefs.getInt("price_"+i, defaultPrices[i]);
        if (!prefs.getBoolean("pin_initialized", false)) {
            prefs.edit().putString("pin", "0969").putBoolean("pin_initialized", true).apply();
        }
        showPinScreen(false);
    }

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }
    private TextView text(String value, int size, boolean bold) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size);
        t.setTextColor(0xff17324d); if (bold) t.setTypeface(null, Typeface.BOLD);
        return t;
    }
    private void showPinScreen(boolean changing) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL); box.setPadding(dp(24),dp(40),dp(24),dp(24));
        box.setBackgroundColor(0xfff3f7fb);
        TextView title=text(changing ? "PIN kodunu dəyiş" : "DENİZ ATTRAKSİONLARI",24,true);
        box.addView(title);
        TextView hint=text(changing ? "Əvvəlcə hazırkı PIN kodunu daxil et" : "Davam etmək üçün PIN kodunu daxil et",15,false);
        hint.setPadding(0,dp(12),0,dp(12)); box.addView(hint);
        EditText pin=new EditText(this); pin.setSingleLine(true); pin.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_VARIATION_PASSWORD); pin.setHint(changing?"Hazırkı PIN":"PIN kodu"); box.addView(pin);
        if (!changing) {
            Button enter=new Button(this); enter.setText("Daxil ol"); box.addView(enter);
            enter.setOnClickListener(v -> {
                if (pin.getText().toString().equals(prefs.getString("pin","0969"))) buildScreen();
                else Toast.makeText(this,"PIN kodu yanlışdır",Toast.LENGTH_SHORT).show();
            });
        } else {
            Button next=new Button(this); next.setText("Davam et"); box.addView(next);
            next.setOnClickListener(v -> {
                if (!pin.getText().toString().equals(prefs.getString("pin","0969"))) {
                    Toast.makeText(this,"Hazırkı PIN yanlışdır",Toast.LENGTH_SHORT).show(); return;
                }
                askNewPin();
            });
            Button cancel=new Button(this); cancel.setText("Geri"); box.addView(cancel);
            cancel.setOnClickListener(v -> buildScreen());
        }
        setContentView(box);
    }
    private void askNewPin() {
        LinearLayout form=new LinearLayout(this); form.setOrientation(LinearLayout.VERTICAL);
        EditText first=new EditText(this); first.setSingleLine(true); first.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_VARIATION_PASSWORD); first.setHint("Yeni 4 rəqəmli PIN"); form.addView(first);
        EditText second=new EditText(this); second.setSingleLine(true); second.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_VARIATION_PASSWORD); second.setHint("Yeni PIN-i təkrar yaz"); form.addView(second);
        new AlertDialog.Builder(this).setTitle("Yeni PIN").setView(form).setNegativeButton("Ləğv et",null).setPositiveButton("Yadda saxla",(d,w)->{
            String a=first.getText().toString(), b=second.getText().toString();
            if(a.matches("[0-9]{4}") && a.equals(b)) {
                prefs.edit().putString("pin",a).apply();
                Toast.makeText(this,"PIN dəyişdirildi",Toast.LENGTH_SHORT).show(); buildScreen();
            } else Toast.makeText(this,"Eyni 4 rəqəmli PIN-i iki dəfə daxil et",Toast.LENGTH_LONG).show();
        }).show();
    }
    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(20), dp(18), dp(24)); root.setBackgroundColor(0xffdce8ed);
        scroll.addView(root); setContentView(scroll);
        root.addView(text("DENİZ ATTRAKSİONLARI",23,true));
        TextView sub=text("İnternetsiz satış qeydiyyatı",14,false); sub.setPadding(0,dp(5),0,dp(8)); root.addView(sub);
        Button change=new Button(this); change.setText("PIN kodunu dəyiş"); change.setOnClickListener(v -> showPinScreen(true)); root.addView(change);
        TextView section=text("Attraksion seçin",19,true); section.setPadding(0,dp(12),0,dp(6)); root.addView(section);
        cards = new LinearLayout(this); cards.setOrientation(LinearLayout.VERTICAL); root.addView(cards);
        TextView h=text("Satış tarixçəsi",19,true); h.setPadding(0,dp(22),0,dp(8)); root.addView(h);
        history=new LinearLayout(this); history.setOrientation(LinearLayout.VERTICAL); root.addView(history);
        refresh();
    }
    private void refresh() {
        cards.removeAllViews();
        for (int i=0;i<names.length;i++) {
            final int index=i;
            LinearLayout card=new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(18),dp(16),dp(18),dp(16)); card.setBackgroundColor(0xfff3f8fa);
            LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2); cp.bottomMargin=dp(10); cards.addView(card,cp);
            card.addView(text(names[i],18,true));
            TextView price=text(prices[i]>0?prices[i]+" AZN":"Qiyməti daxil edin",15,false); price.setPadding(0,dp(5),0,dp(4)); card.addView(price);
            Button add=new Button(this); add.setText("Satış pəncərəsini aç"); add.setOnClickListener(v -> sale(index)); card.addView(add);
            Button edit=new Button(this); edit.setText("Qiyməti dəyiş (admin)"); edit.setOnClickListener(v -> editPrice(index)); card.addView(edit);
        }
        history.removeAllViews();
        Cursor c=store.db().rawQuery("SELECT attraction, amount, created_at FROM sales ORDER BY id DESC LIMIT 100",null);
        if(!c.moveToFirst()) history.addView(text("Hələ satış qeydə alınmayıb.",14,false));
        else do {
            TextView row=text(c.getString(0)+" — "+c.getInt(1)+" AZN\n"+c.getString(2),14,false);
            row.setPadding(dp(10),dp(9),dp(10),dp(9)); row.setBackgroundColor(0xffffffff);
            LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2); rp.bottomMargin=dp(6); history.addView(row,rp);
        } while(c.moveToNext());
        c.close();
    }
    private void editPrice(int index) {
        EditText input=new EditText(this); input.setInputType(InputType.TYPE_CLASS_NUMBER); input.setHint("Qiymət (AZN)"); input.setText(String.valueOf(prices[index]));
        new AlertDialog.Builder(this).setTitle(names[index]+" qiyməti").setView(input).setNegativeButton("Ləğv et",null).setPositiveButton("Yadda saxla",(d,w)->{
            try { int p=Integer.parseInt(input.getText().toString()); if(p<0) throw new NumberFormatException(); prices[index]=p; prefs.edit().putInt("price_"+index,p).apply(); refresh(); }
            catch(Exception e){Toast.makeText(this,"Qiyməti düzgün daxil et",Toast.LENGTH_SHORT).show();}
        }).show();
    }
    private void sale(int index) {
        LinearLayout form=new LinearLayout(this); form.setOrientation(LinearLayout.VERTICAL); form.setPadding(dp(8),dp(4),dp(8),0);
        EditText amount=new EditText(this); amount.setSingleLine(true); amount.setInputType(InputType.TYPE_CLASS_NUMBER); amount.setHint("Ödəniş məbləği (AZN)"); if(prices[index]>0) amount.setText(String.valueOf(prices[index])); form.addView(amount);
        EditText note=new EditText(this); note.setSingleLine(true); note.setHint("Qeyd (istəyə görə)"); form.addView(note);
        new AlertDialog.Builder(this).setTitle(names[index]+" — satış").setView(form).setNegativeButton("Ləğv et",null).setPositiveButton("Yadda saxla",(d,w)->{
            String raw=amount.getText().toString().trim();
            try {
                int value=Integer.parseInt(raw); if(value<0) throw new NumberFormatException();
                ContentValues cv=new ContentValues(); cv.put("attraction",names[index]); cv.put("amount",value);
                cv.put("created_at",new SimpleDateFormat("dd.MM.yyyy HH:mm",Locale.getDefault()).format(new Date()));
                cv.put("note",note.getText().toString()); store.db().insertOrThrow("sales",null,cv);
                Toast.makeText(this,"Satış yadda saxlanıldı",Toast.LENGTH_SHORT).show(); refresh();
            } catch(Exception e){Toast.makeText(this,"Məbləği düzgün daxil et",Toast.LENGTH_SHORT).show();}
        }).show();
    }
    private static class Store extends SQLiteOpenHelper {
        Store(Activity a){super(a,"deniz_local.db",null,1);}
        public void onCreate(SQLiteDatabase db){db.execSQL("CREATE TABLE sales(id INTEGER PRIMARY KEY AUTOINCREMENT, attraction TEXT NOT NULL, amount INTEGER NOT NULL, created_at TEXT NOT NULL, note TEXT)");}
        public void onUpgrade(SQLiteDatabase db,int oldV,int newV){}
        SQLiteDatabase db(){return getWritableDatabase();}
    }
}