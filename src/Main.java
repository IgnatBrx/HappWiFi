package local.home.happwifi;
import android.app.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.graphics.*;
import android.location.LocationManager;
import android.content.pm.PackageManager;
import android.Manifest;

public class Main extends Activity {
    LinearLayout page;
    TextView status,detail;
    CheckBox only;

    Button toggle,test;
    final Handler timer=new Handler(Looper.getMainLooper());
    int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
    <T extends View> T add(T v,int gap){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(gap);
        page.addView(v,lp);return v;
    }
    TextView text(String s,int size,int color){
        TextView t=add(new TextView(this),12);t.setText(s);t.setTextSize(size);t.setTextColor(color);return t;
    }
    static final int MINT=0xff87f1cd, INK=0xff0a131e, TILE=0xff182738, DIM=0xffb0c2d5;
    TextView badge,networks,delays;
    Horizon art;
    SharedPreferences prefs;
    boolean fine(){return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED;}
    android.graphics.drawable.GradientDrawable pill(int color,int r){
        android.graphics.drawable.GradientDrawable g=new android.graphics.drawable.GradientDrawable();
        g.setColor(color);g.setCornerRadius(dp(r));return g;
    }
    void style(Button b,int color){
        b.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x33ffffff),pill(color,17),null));
        b.setTextColor(color==MINT?INK:Color.WHITE);
    }
    Button button(String s,int color){
        Button b=add(new Button(this),10);b.setAllCaps(false);b.setText(s);style(b,color);
        b.setPadding(dp(15),dp(10),dp(15),dp(10));b.setTextSize(16);b.setMinHeight(dp(52));return b;
    }
    TextView row(String title,Runnable action){
        LinearLayout row=add(new LinearLayout(this),8);row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(17),dp(13),dp(17),dp(13));
        row.setBackground(new android.graphics.drawable.RippleDrawable(
            android.content.res.ColorStateList.valueOf(0x33ffffff),pill(TILE,17),null));
        LinearLayout content=new LinearLayout(this);content.setOrientation(LinearLayout.VERTICAL);
        row.addView(content,new LinearLayout.LayoutParams(0,-2,1));
        TextView t=new TextView(this);t.setText(title);t.setTextColor(Color.WHITE);
        t.setTextSize(16);t.setTypeface(Typeface.DEFAULT_BOLD);content.addView(t);
        TextView sub=new TextView(this);sub.setTextSize(14);sub.setTextColor(DIM);
        sub.setPadding(0,dp(3),dp(6),0);content.addView(sub);
        TextView arrow=new TextView(this);arrow.setText("›");arrow.setTextSize(26);arrow.setTextColor(MINT);row.addView(arrow);
        row.setOnClickListener(v->action.run());return sub;
    }
    LinearLayout panel(){
        LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(dp(23),dp(12),dp(23),0);return l;
    }
    void addCurrent(){
        if(!fine()){
            requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION,Manifest.permission.ACCESS_FINE_LOCATION},2);return;
        }
        String id=Watch.current(this);
        if(id==null||id.contains("\n")||id.contains("\r")){alert("Имя сети недоступно. Проверь Wi-Fi и геолокацию или введи имя вручную.");return;}
        new AlertDialog.Builder(this).setTitle("Добавить домашнюю сеть?").setMessage(id+"\n\nПри совпадении имени VPN будет отключаться. Добавляй только свои сети.")
        .setNegativeButton("Отмена",null).setPositiveButton("Добавить",(d,w)->save(Watch.homes(this)+"\n"+id)).show();
    }
    void save(String value){
        if(Watch.running)return;
        java.util.Set<String> set=new java.util.LinkedHashSet<>();
        for(String id:value.split("\n"))if(!id.trim().isEmpty())set.add(id);
        prefs.edit().putString("homes",android.text.TextUtils.join("\n",set)).apply();
        redraw();
    }
    void editHomes(){
        if(Watch.running){alert("Для изменения списка останови автоматику.");return;}
        LinearLayout box=panel();
        TextView help=new TextView(this);help.setText("По одному имени на строку. Учитывается регистр. VPN отключится в любой сети с таким же именем.");box.addView(help);
        EditText input=new EditText(this);input.setHint("Название Wi-Fi");input.setText(Watch.homes(this));
        input.setMinLines(2);input.setMaxLines(6);input.setInputType(1|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        box.addView(input);
        new AlertDialog.Builder(this).setTitle("Домашние сети").setView(box).setNegativeButton("Отмена",null)
           .setNeutralButton("+ Текущая",(d,w)->{save(input.getText().toString());addCurrent();})
           .setPositiveButton("Сохранить",(d,w)->save(input.getText().toString())).show();
    }
    String seconds(int ms){return (ms%1000==0?String.valueOf(ms/1000):String.valueOf(ms/1000f).replace('.',','))+" с";}
    SeekBar slider(LinearLayout box,String title,int ms){
        TextView label=new TextView(this);box.addView(label);label.setText(title+"   "+seconds(ms));
        SeekBar bar=new SeekBar(this);bar.setMin(2);bar.setMax(60);bar.setProgress(ms/500);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar b,int v,boolean user){label.setText(title+"   "+seconds(v*500));}
            public void onStartTrackingTouch(SeekBar b){}
            public void onStopTrackingTouch(SeekBar b){}
        });box.addView(bar,-1,dp(52));return bar;
    }
    void timings(){
        if(Watch.running){alert("Для изменения задержек останови автоматику.");return;}
        LinearLayout box=panel();
        SeekBar enter=slider(box,"Отключить дома",prefs.getInt("enter",2500));
        SeekBar leave=slider(box,"Включить вне дома",prefs.getInt("leave",5000));
        new AlertDialog.Builder(this).setTitle("Задержки").setView(box).setNegativeButton("Отмена",null)
            .setPositiveButton("Сохранить",(d,w)->{prefs.edit().putInt("enter",enter.getProgress()*500).putInt("leave",leave.getProgress()*500).apply();redraw();}).show();
    }
    void diagnostics(){
        new AlertDialog.Builder(this).setTitle("Подключение HAPP").setMessage(diagnosis())
           .setPositiveButton("Закрыть",null).setNeutralButton("Повторить тест",(d,w)->test.performClick()).show();
    }
    protected void onCreate(Bundle bundle){
        super.onCreate(bundle);
        prefs=getSharedPreferences("home",0);
        ScrollView root=new ScrollView(this);root.setBackgroundColor(INK);
        page=new LinearLayout(this);page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20),dp(16),dp(20),dp(32));root.addView(page);setContentView(root);
        root.setOnApplyWindowInsetsListener((v,i)->{
            Insets in=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            v.setPadding(in.left,in.top,in.right,in.bottom);return i;
        });
        LinearLayout header=add(new LinearLayout(this),4);header.setGravity(Gravity.CENTER_VERTICAL);
        ImageView logo=new ImageView(this);logo.setImageResource(getApplicationInfo().icon);header.addView(logo,dp(38),dp(38));
        TextView brand=new TextView(this);brand.setText("  HappWiFi");brand.setTextColor(Color.WHITE);
        brand.setTextSize(21);brand.setTypeface(Typeface.DEFAULT_BOLD);header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        badge=new TextView(this);badge.setTextSize(12);badge.setBackground(pill(TILE,20));badge.setPadding(dp(12),dp(7),dp(12),dp(7));header.addView(badge);
        FrameLayout hero=add(new FrameLayout(this),20);hero.setBackground(pill(TILE,24));hero.setClipToOutline(true);
        art=new Horizon(this);hero.addView(art,-1,-1);
        LinearLayout front=panel();front.setMinimumHeight(dp(180));front.setPadding(dp(19),dp(21),dp(10),dp(72));
        hero.addView(front,-1,-2);
        TextView small=new TextView(this);small.setText("СТАТУС VPN");small.setLetterSpacing(.14f);small.setTextSize(12);small.setTextColor(DIM);front.addView(small);
        status=new TextView(this);status.setTypeface(Typeface.DEFAULT_BOLD);status.setTextSize(28);status.setTextColor(Color.WHITE);front.addView(status);
        detail=new TextView(this);detail.setTextColor(MINT);detail.setTextSize(15);detail.setMaxWidth(dp(190));front.addView(detail,-2,-2);
        toggle=button("Включить автоматику",MINT);
        only=add(new CheckBox(this),6);only.setText("На телефоне использую только HAPP для VPN");only.setTextSize(14);only.setTextColor(DIM);
        only.setChecked(Watch.running||prefs.getBoolean("only",false));
        only.setOnCheckedChangeListener((b,on)->prefs.edit().putBoolean("only",on).apply());
        test=button("Проверить отключение HAPP",TILE);
        text("ПРАВИЛА",12,MINT).setLetterSpacing(.13f);
        networks=row("Домашние сети",this::editHomes);
        delays=row("Задержки переключения",this::timings);
        text("СЕРВИС",12,MINT).setLetterSpacing(.13f);
        row("Журнал событий",()->Journal.show(this)).setText("Последние 200 событий на устройстве");
        row("Диагностика HAPP",this::diagnostics).setText("Версия, разрешения и проверка команды");
        Switch logging=add(new Switch(this),16);logging.setText("Записывать события");logging.setMinHeight(dp(48));logging.setChecked(prefs.getBoolean("logging",true));
        logging.setOnCheckedChangeListener((v,on)->prefs.edit().putBoolean("logging",on).apply());
        text("Android использует разрешение геолокации для чтения имени сети. После перезагрузки включи автоматику снова.",13,DIM);
        text("HappWiFi  1.0   ·   Независимый проект",12,0xff94a9be);

        test.setOnClickListener(v->{
            if(Watch.running){alert("Перед тестом останови автоматику.");return;}
            if(Watch.testing){alert("Тест уже идёт. Подожди 10 секунд.");return;}
            if(!ready())return;
            if(!Watch.active(this)){alert("Сначала подключи VPN вручную в HAPP. Если он уже работает, проверь, что HappWiFi входит в список приложений VPN.");return;}
            final String target=Watch.pkg(this);
            final String first=Watch.preferred(this);
            final String[] choices=target.equals(Watch.GH)?new String[]{first,first.equals(Watch.GH)?Watch.GP:Watch.GH}:new String[]{Watch.GP};
            final int[] pick={Watch.saved(this).equals(choices[choices.length-1])?choices.length-1:0};
            new AlertDialog.Builder(this).setTitle("Отключить VPN для проверки дома?")
              .setSingleChoiceItems(choices,pick[0],(dialog,index)->pick[0]=index)
              .setNegativeButton("Отмена",null)
            .setPositiveButton("Отключить",(d,w)->{
                final String prefix=choices[pick[0]];
                if(Watch.running||Watch.testing||!target.equals(Watch.pkg(this))||!Watch.send(this,true,prefix)){Journal.log(this,"Тест · команда не отправлена");alert("Команда не отправлена. Проверь состояние HAPP.");return;}
                Journal.log(this,"Тест · отправлена команда отключения HAPP");Watch.testing=true;Watch.message="Жду отключения VPN…";
                Toast.makeText(this,"Команда отправлена. Проверка займёт 10 секунд.",Toast.LENGTH_LONG).show();
                Context app=getApplicationContext();
                new Handler(Looper.getMainLooper()).postDelayed(()->{
                    boolean ok=!Watch.active(app);
                    app.getSharedPreferences("home",0).edit().putString("verified-"+target,ok?prefix:"").apply();
                    Journal.log(app,ok?"Тест · VPN отключён":"Тест · VPN остался включён");Watch.testing=false;Watch.message=ok?"VPN отключён. Можно включить автоматику.":"VPN остался активен. Команда "+prefix+" не подтверждена. Если доступен второй вариант, проверь его отдельно.";
                if(!isFinishing()&&!isDestroyed()&&hasWindowFocus())dialog("Результат проверки",Watch.message+"\n\n"+diagnosis());
                },10000);
            }).show();
        });
        toggle.setOnClickListener(v->{
            if(Watch.running){stopService(new Intent(this,Watch.class));alert("Автоматика выключена. VPN оставлен в текущем состоянии.");return;}
            if(Watch.testing){alert("Идёт проверка HAPP. Подожди 10 секунд.");return;}
            if(!ready())return;
            if(Watch.saved(this).isEmpty()){alert("Сначала нажми «Проверить отключение HAPP» и дождись успешного результата.");return;}
            String s=Watch.homes(this);
            if(s.trim().isEmpty()){alert("Введи хотя бы одно имя сети.");return;}
            if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){
                Watch.message="Разреши точное местоположение и нажми ещё раз";
                requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION,Manifest.permission.ACCESS_FINE_LOCATION},1);return;
            }
            if(!getSystemService(LocationManager.class).isLocationEnabled()){
                alert("Включи геолокацию для чтения имени сети.");return;
            }
            getSharedPreferences("home",0).edit().putString("homes",s).apply();
            try{
                startForegroundService(new Intent(this,Watch.class));
                Toast.makeText(this,"Включаю контроль домашних сетей",Toast.LENGTH_LONG).show();
            }catch(RuntimeException e){alert("Не удалось запустить службу. "+e.getClass().getSimpleName());}
        });
    }
    void dialog(String title,String message){
        new AlertDialog.Builder(this).setTitle(title).setMessage(message).setPositiveButton("ОК",null).show();
    }
    void alert(String s){Watch.message=s;dialog("HappWiFi",s);}
    String diagnosis(){
        PackageManager pm=getPackageManager();
        StringBuilder d=new StringBuilder();
        try{
            android.content.pm.PackageInfo p=pm.getPackageInfo(Watch.pkg(this),0);
            d.append("HAPP ").append(p.versionName).append(" · ").append(p.applicationInfo.enabled?"доступен":"отключён").append("\n").append(Watch.pkg(this));
            d.append("\nПриёмники GH: ").append(Watch.receivers(this,Watch.GH));
            d.append(" · GP: ").append(Watch.receivers(this,Watch.GP));
            String chosen=Watch.saved(this);
            d.append("\nПроверенная команда: ").append(chosen.isEmpty()?"нет":chosen);
            d.append("\nНоль приёмников не исключает регистрацию во время работы HAPP.");
        }catch(PackageManager.NameNotFoundException e){
            d.append("HAPP не найден");
        }
        d.append("\nVPN: ").append(Watch.active(this)?"включён":"выключен");
        d.append("\nТочная геолокация: ").append(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED?"разрешена":"нет доступа");
        d.append("\nАвтоматика: ").append(Watch.running?Watch.state:"выключена");
        return d.toString();
    }
    public void onRequestPermissionsResult(int code,String[] perms,int[] result){
        super.onRequestPermissionsResult(code,perms,result);
        if(code==2){if(fine())addCurrent();else alert("Нужна точная геолокация. Сеть можно ввести вручную.");return;}
        if(code==1)alert(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED?
          "Доступ получен. Нажми «Включить автоматику» ещё раз.":"Для определения сети разреши точное местоположение в настройках приложения.");
    }
    boolean ready(){
        if(!Watch.installed(this)){alert("Не найден активный пакет HAPP.\n\n"+diagnosis());return false;}
        if(!only.isChecked()){alert("Подтверди, что используешь только HAPP.");return false;}
        return true;
    }
    boolean updating;
    void redraw(){
        boolean run=Watch.running;
        String homes=Watch.homes(this);
        String saved=Watch.saved(this);
        String title=Watch.active(this)?"Включён":"Выключен";
        if(!title.contentEquals(status.getText()))status.setText(title);
        String note=Watch.testing?"Проверяю HAPP…":run?Watch.state:
            homes.isEmpty()?"Добавь домашний Wi-Fi":saved.isEmpty()?"Нужна проверка HAPP":
            Watch.message.contains("остановлен")?Watch.message:"Готово к запуску";
        if(!note.contentEquals(detail.getText()))detail.setText(note);
        badge.setText(run?"● Авто":"Пауза");badge.setTextColor(run?MINT:DIM);art.light(run);
        networks.setText(homes.isEmpty()?"+ Добавить Wi-Fi":homes.replace("\n","   ·   "));
        delays.setText("Дома "+seconds(prefs.getInt("enter",2500))+"   /   Вне дома "+seconds(prefs.getInt("leave",5000)));
        only.setVisibility(run?View.GONE:View.VISIBLE);
        test.setVisibility(!run && saved.isEmpty()?View.VISIBLE:View.GONE);
        test.setText(Watch.testing?"Проверка…":"Проверить отключение HAPP");
        String label=run?"Остановить автоматику":"Включить автоматику";
        if(!label.contentEquals(toggle.getText())){toggle.setText(label);style(toggle,run?0xff295060:MINT);}
    }
    final Runnable refresh=new Runnable(){public void run(){
        redraw();timer.postDelayed(this,1500);
    }};
    protected void onResume(){super.onResume();timer.post(refresh);}
    protected void onPause(){timer.removeCallbacks(refresh);super.onPause();}
}
