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


    Button toggle;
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
    TextView badge,networks;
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
        if(id==null||id.contains("\n")||id.contains("\r")){alert(getString(R.string.no_ssid));return;}
        new AlertDialog.Builder(this).setTitle(getString(R.string.add_network)).setMessage(id+"\n\n"+getString(R.string.trust))
        .setNegativeButton(getString(R.string.cancel),null).setPositiveButton(getString(R.string.add),(d,w)->save(Watch.homes(this)+"\n"+id)).show();
    }
    void save(String value){
        if(Watch.running)return;
        java.util.Set<String> set=new java.util.LinkedHashSet<>();
        for(String id:value.split("\n"))if(!id.trim().isEmpty())set.add(id);
        prefs.edit().putString("homes",android.text.TextUtils.join("\n",set)).apply();
        redraw();
    }
    void editHomes(){
        if(Watch.running){alert(getString(R.string.stop_edit));return;}
        LinearLayout box=panel();
        TextView help=new TextView(this);help.setText(getString(R.string.help));box.addView(help);
        EditText input=new EditText(this);input.setHint(getString(R.string.hint));input.setText(Watch.homes(this));
        input.setMinLines(2);input.setMaxLines(6);input.setInputType(1|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        box.addView(input);
        new AlertDialog.Builder(this).setTitle(getString(R.string.homes)).setView(box).setNegativeButton(getString(R.string.cancel),null)
           .setNeutralButton(getString(R.string.current),(d,w)->{save(input.getText().toString());addCurrent();})
           .setPositiveButton(getString(R.string.save),(d,w)->save(input.getText().toString())).show();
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
        TextView small=new TextView(this);small.setText(getString(R.string.vpn_status));small.setLetterSpacing(.14f);small.setTextSize(12);small.setTextColor(DIM);front.addView(small);
        status=new TextView(this);status.setTypeface(Typeface.DEFAULT_BOLD);status.setTextSize(28);status.setTextColor(Color.WHITE);front.addView(status);
        detail=new TextView(this);detail.setTextColor(MINT);detail.setTextSize(15);detail.setMaxWidth(dp(190));front.addView(detail,-2,-2);
        toggle=button(getString(R.string.enable),MINT);
        text(getString(R.string.rules),12,MINT).setLetterSpacing(.13f);
        networks=row(getString(R.string.homes),this::editHomes);
        hero.setOnLongClickListener(v->{Journal.show(this);return true;});
        toggle.setOnClickListener(v->toggleService());
    }
    void testCommand(){

            if(Watch.running){alert(getString(R.string.stop_test));return;}
            if(Watch.testing){alert(getString(R.string.wait_test));return;}

            if(!Watch.active(this)){alert(getString(R.string.connect_first));return;}
            final String target=Watch.pkg(this);
            final String first=Watch.preferred(this);
            new AlertDialog.Builder(this).setTitle(getString(R.string.test_title))
              .setMessage(getString(R.string.warning))
              .setNegativeButton(getString(R.string.cancel),null)
            .setPositiveButton(getString(R.string.disconnect),(d,w)->{
                final String prefix=first;
                if(Watch.running||Watch.testing||!target.equals(Watch.pkg(this))||!Watch.send(this,true,prefix)){Journal.log(this,getString(R.string.test_skipped));alert(getString(R.string.send_failed));return;}
                Journal.log(this,getString(R.string.test_sent));Watch.testing=true;
                Toast.makeText(this,getString(R.string.wait_sent),Toast.LENGTH_LONG).show();
                Context app=getApplicationContext();
                new Handler(Looper.getMainLooper()).postDelayed(()->{
                    boolean ok=!Watch.active(app);
                    app.getSharedPreferences("home",0).edit().putString("verified-"+target,ok?prefix:"").apply();
                    Watch.testing=false;
                    int result=ok?R.string.test_ok:R.string.test_failed;
                    Journal.log(app,app.getString(result));
                    if(!isFinishing()&&!isDestroyed()&&hasWindowFocus())alert(getString(result));
                },10000);
            }).show();
    }
    void toggleService(){
            if(Watch.running){stopService(new Intent(this,Watch.class));alert(getString(R.string.stopped));return;}
            if(Watch.testing){alert(getString(R.string.wait_happ));return;}

            if(!Watch.installed(this)){alert(getString(R.string.install));return;}
            if(Watch.homes(this).trim().isEmpty()){editHomes();return;}
            if(Watch.saved(this).isEmpty()){testCommand();return;}
            if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){
                
                requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION,Manifest.permission.ACCESS_FINE_LOCATION},1);return;
            }
            if(!getSystemService(LocationManager.class).isLocationEnabled()){
                alert(getString(R.string.location));return;
            }

            try{
                startForegroundService(new Intent(this,Watch.class));
                Toast.makeText(this,getString(R.string.starting),Toast.LENGTH_LONG).show();
            }catch(RuntimeException e){alert(getString(R.string.failed)+" "+e.getClass().getSimpleName());}
    }
    void alert(String s){
        new AlertDialog.Builder(this).setTitle("HappWiFi").setMessage(s).setPositiveButton(android.R.string.ok,null).show();
    }
    public void onRequestPermissionsResult(int code,String[] perms,int[] result){
        super.onRequestPermissionsResult(code,perms,result);
        if(code==2){if(fine())addCurrent();else alert(getString(R.string.manual));return;}
        if(code==1)alert(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED?
          getString(R.string.granted):getString(R.string.permission));
    }
    void redraw(){
        boolean run=Watch.running;
        String homes=Watch.homes(this);
        String saved=Watch.saved(this);
        String title=Watch.active(this)?getString(R.string.connected):getString(R.string.disconnected);
        if(!title.contentEquals(status.getText()))status.setText(title);
        String note=Watch.testing?getString(R.string.testing):run?Watch.networkText(this):
            homes.isEmpty()?getString(R.string.need_home):Watch.failure!=0?getString(Watch.failure):
            saved.isEmpty()?getString(R.string.need_test):getString(R.string.ready);
        if(!note.contentEquals(detail.getText()))detail.setText(note);
        badge.setText(run?getString(R.string.on_badge):getString(R.string.off_badge));badge.setTextColor(run?MINT:DIM);art.light(run);
        networks.setText(homes.isEmpty()?getString(R.string.add_wifi):homes.replace("\n","   ·   "));
        String label=run?getString(R.string.disable):getString(R.string.enable);
        if(!label.contentEquals(toggle.getText())){toggle.setText(label);style(toggle,run?0xff295060:MINT);}
    }
    final Runnable refresh=new Runnable(){public void run(){
        redraw();timer.postDelayed(this,1500);
    }};
    protected void onResume(){super.onResume();timer.post(refresh);}
    protected void onPause(){timer.removeCallbacks(refresh);super.onPause();}
}
