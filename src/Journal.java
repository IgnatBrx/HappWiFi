package local.home.happwifi;
import android.app.*;
import android.content.*;
import android.os.PowerManager;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.text.SimpleDateFormat;

final class Journal {
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences("history",0);}
    static void log(Context c,String event){
        if(!c.getSharedPreferences("home",0).getBoolean("logging",true))return;
        SharedPreferences p=prefs(c);
        boolean awake=c.getSystemService(PowerManager.class).isInteractive();
        boolean locked=c.getSystemService(KeyguardManager.class).isDeviceLocked();
        String time=new SimpleDateFormat("dd.MM  HH:mm:ss",Locale.ROOT).format(new Date());
        String value=History.add(p.getString("log",""),time,awake,locked,event);
        p.edit().putString("log",value).apply();
    }
    static void show(Activity a){
        SharedPreferences p=prefs(a);
        ListView list=new ListView(a);
        list.setDividerHeight(1);
        ArrayAdapter<String> rows=new ArrayAdapter<String>(a,android.R.layout.simple_list_item_1){
            public View getView(int i,View recycled,ViewGroup parent){
                TextView t=(TextView)super.getView(i,recycled,parent);
                t.setSingleLine(false);t.setMaxLines(12);t.setEllipsize(null);
                t.setTextSize(15);t.setTextColor(0xffe6f4f9);
                t.setLayoutParams(new AbsListView.LayoutParams(-1,-2));
                int pad=(int)(a.getResources().getDisplayMetrics().density*12);
                t.setPadding(2*pad,pad,2*pad,pad);
                String s=getItem(i);
                t.setText(s.replace("   |   ","\n"));return t;
            }
        };
        list.setBackgroundColor(0xff101c28);list.setAdapter(rows);
        AlertDialog d=new AlertDialog.Builder(a).setTitle("Журнал событий").setView(list)
            .setPositiveButton("Закрыть",null).setNeutralButton("Копировать",null).setNegativeButton("Очистить",null).create();
        Runnable update=()->{
            String log=p.getString("log","");
            rows.setNotifyOnChange(false);rows.clear();
            if(log.isEmpty())rows.add("Пока нет событий. Включи автоматику, чтобы начать запись.");
            else rows.addAll(log.split("\n"));
            rows.notifyDataSetChanged();
            d.getButton(-3).setEnabled(!log.isEmpty());d.getButton(-2).setEnabled(!log.isEmpty());
        };
        SharedPreferences.OnSharedPreferenceChangeListener listener=(sp,key)->update.run();
        d.setOnDismissListener(x->p.unregisterOnSharedPreferenceChangeListener(listener));
        d.show();
        d.getButton(-3).setOnClickListener(v->{
            a.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("HappWiFi",p.getString("log","")));
            Toast.makeText(a,"Журнал скопирован",Toast.LENGTH_SHORT).show();
        });
        d.getButton(-2).setOnClickListener(v->new AlertDialog.Builder(a).setMessage("Удалить все записи журнала?")
            .setNegativeButton("Отмена",null).setPositiveButton("Удалить",(x,w)->p.edit().remove("log").apply()).show());
        p.registerOnSharedPreferenceChangeListener(listener);update.run();
    }
}

