package az.deniz.attraksionlari;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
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
    private LinearLayout root, cards, history;
    private final String[] names = {"Skuter", "Kater", "Döşək", "Banana"};
    private final int[] prices = {30, 100, 15, 0};
    private final int[] durations = {60, 15, 0, 0};

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        store = new Store(this);
        buildScreen();
    }

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }
    private TextView text(String value, int size, boolean bold) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size);
        t.setTextColor(0xff17324d); if (bold) t.setTypeface(null, Typeface.BOLD);
        return t;
    }
    private void buildScreen() {
        ScrollView scroll = new ScrollView(this);
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(20), dp(18), dp(24)); root.setBackgroundColor(0xfff3f7fb);
        scroll.addView(root); setContentView(scroll);
        TextView heading = text("DENİZ ATTRAKSİONLARI", 23, true);
        root.addView(heading);
        TextView sub = text("Offline satış qeydiyyatı", 14, false);
        sub.setPadding(0, dp(5), 0, dp(18)); root.addView(sub);
        TextView section = text("Attraksionlar", 19, true); root.addView(section);
        cards = new LinearLayout(this); cards.setOrientation(LinearLayout.VERTICAL);
        root.addView(cards);
        TextView h = text("Satış tarixçəsi", 19, true);
        h.setPadding(0, dp(22), 0, dp(8)); root.addView(h);
        history = new LinearLayout(this); history.setOrientation(LinearLayout.VERTICAL); root.addView(history);
        refresh();
    }
    private void refresh() {
        cards.removeAllViews();
        for (int i=0;i<names.length;i++) {
            final int index=i;
            LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(14), dp(12), dp(14), dp(12)); card.setBackgroundColor(0xffffffff);
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2); cp.bottomMargin=dp(10); cards.addView(card,cp);
            TextView name=text(names[i],18,true); card.addView(name);
            String p = prices[i] > 0 ? prices[i] + " AZN" : "Qiyməti daxil edin";
            TextView price=text(p,15,false); price.setPadding(0,dp(5),0,dp(8)); card.addView(price);
            Button add=new Button(this); add.setText("Satış əlavə et"); add.setOnClickListener(v -> sale(index)); card.addView(add);
        }
        history.removeAllViews();
        Cursor c=store.db().rawQuery("SELECT attraction, amount, created_at FROM sales ORDER BY id DESC LIMIT 30",null);
        if (!c.moveToFirst()) history.addView(text("Hələ satış qeydə alınmayıb.",14,false));
        else do {
            TextView row=text(c.getString(0)+" — "+c.getInt(1)+" AZN\n"+c.getString(2),14,false);
            row.setPadding(dp(10),dp(9),dp(10),dp(9)); row.setBackgroundColor(0xffffffff);
            LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2); rp.bottomMargin=dp(6); history.addView(row,rp);
        } while(c.moveToNext());
        c.close();
    }
    private void sale(int index) {
        LinearLayout form=new LinearLayout(this); form.setOrientation(LinearLayout.VERTICAL); form.setPadding(dp(8),dp(4),dp(8),0);
        EditText amount=new EditText(this); amount.setSingleLine(true); amount.setInputType(2);
        amount.setHint("Ödəniş məbləği (AZN)"); if(prices[index]>0) amount.setText(String.valueOf(prices[index]));
        form.addView(amount);
        EditText note=new EditText(this); note.setSingleLine(true); note.setHint("Qeyd (istəyə görə)"); form.addView(note);
        new AlertDialog.Builder(this).setTitle(names[index]+" — satış").setView(form)
          .setNegativeButton("Ləğv et",null).setPositiveButton("Yadda saxla",(d,w)->{
            String raw=amount.getText().toString().trim();
            if(raw.isEmpty()){Toast.makeText(this,"Məbləği daxil edin",Toast.LENGTH_SHORT).show();return;}
            try {
              int value=Integer.parseInt(raw); if(value<0) throw new NumberFormatException();
              ContentValues cv=new ContentValues(); cv.put("attraction",names[index]); cv.put("amount",value);
              cv.put("created_at",new SimpleDateFormat("dd.MM.yyyy HH:mm",Locale.getDefault()).format(new Date()));
              cv.put("note",note.getText().toString()); store.db().insertOrThrow("sales",null,cv);
              Toast.makeText(this,"Satış yadda saxlanıldı",Toast.LENGTH_SHORT).show(); refresh();
            } catch(Exception e){Toast.makeText(this,"Məbləğ düzgün deyil",Toast.LENGTH_SHORT).show();}
          }).show();
    }
    private static class Store extends SQLiteOpenHelper {
        Store(Activity a){super(a,"deniz_local.db",null,1);}
        public void onCreate(SQLiteDatabase db){db.execSQL("CREATE TABLE sales(id INTEGER PRIMARY KEY AUTOINCREMENT, attraction TEXT NOT NULL, amount INTEGER NOT NULL, created_at TEXT NOT NULL, note TEXT)");}
        public void onUpgrade(SQLiteDatabase db,int oldV,int newV){}
        SQLiteDatabase db(){return getWritableDatabase();}
    }
}
