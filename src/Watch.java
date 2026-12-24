package local.home.happwifi;
import android.app.*;
import android.content.*;
import android.net.*;
import android.net.wifi.*;
import android.location.LocationManager;
import android.os.*;
import static android.net.NetworkCapabilities.*;

public class Watch extends Service {
    static final String GH="su.happ.proxyutility", GP="com.happproxy";
    static boolean has(Context c,String pkg){
        try{return c.getPackageManager().getApplicationInfo(pkg,0).enabled;}
        catch(Exception ex){return false;}
    }
    static String pkg(Context c){return has(c,GH)?GH:GP;}
    static String action(String prefix){return prefix+".action.widget.click";}
    static int receivers(Context c,String prefix){
        int count=0;
        Intent i=new Intent(action(prefix)).setPackage(pkg(c));
        for(android.content.pm.ResolveInfo ri:c.getPackageManager().queryBroadcastReceivers(i,0)){
            if(ri.activityInfo!=null && ri.activityInfo.exported && ri.activityInfo.permission==null) count++;
        }
        return count;
    }
    static String preferred(Context c){
        if(!pkg(c).equals(GH))return GP;
        return receivers(c,GP)>0 && receivers(c,GH)==0 ? GP : GH;
    }
    static String saved(Context c){
        String p=c.getSharedPreferences("home",0).getString("verified-"+pkg(c),"");
        return p.equals(GP)||(p.equals(GH)&&pkg(c).equals(GH))?p:"";
    }
    static volatile boolean running,testing;
    static String message="Слежение выключено";
    static String state="Ожидание сети";
    final Handler handler=new Handler(Looper.getMainLooper());
    final Rule rule=new Rule();
    ConnectivityManager cm;
    ConnectivityManager.NetworkCallback callback;
    long verifyAt;
    boolean expected;
    Boolean previousVpn;
    String networkName, previousNetwork;
    long sentAt;
    void record(String event){Journal.log(this,event);}
    static String homes(Context c){
        SharedPreferences p=c.getSharedPreferences("home",0);
        return p.getString("homes",p.getString("ssid",""));
    }
    static String current(Context ctx){
        if(!ctx.getSystemService(LocationManager.class).isLocationEnabled())return null;
        WifiInfo info=ctx.getApplicationContext().getSystemService(WifiManager.class).getConnectionInfo();
        String id=info==null?null:info.getSSID();
        if(id==null || id.length()<=2 || id.charAt(0)!=34 || id.charAt(id.length()-1)!=34)return null;
        return id.substring(1,id.length()-1);
    }
    static boolean installed(Context c){
        return has(c,GH)||has(c,GP);
    }
    static boolean active(Context c){
        ConnectivityManager manager=c.getSystemService(ConnectivityManager.class);
        for(Network n:manager.getAllNetworks()){
            NetworkCapabilities cap=manager.getNetworkCapabilities(n);
            if(cap!=null&&cap.hasTransport(TRANSPORT_VPN))return true;
        }
        return false;
    }
    static boolean send(Context c,boolean was){return send(c,was,saved(c));}
    static boolean send(Context c,boolean was,String prefix){
        if(!GP.equals(prefix)&&!GH.equals(prefix))return false;
        if(!installed(c)||active(c)!=was)return false;
        try{
            c.sendBroadcast(new Intent(action(prefix)).setPackage(pkg(c)).addFlags(Intent.FLAG_RECEIVER_FOREGROUND));
            return true;
        }catch(SecurityException ex){return false;}
    }
    public IBinder onBind(Intent intent){return null;}
    public void onCreate(){
        super.onCreate();
        NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("watch","Состояние",NotificationManager.IMPORTANCE_LOW));
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE);
        startForeground(1,new Notification.Builder(this,"watch").setSmallIcon(android.R.drawable.ic_menu_mylocation)
          .setContentTitle("HappWiFi").setContentText("Контроль сети включён").setOngoing(true).setContentIntent(open).build());
        SharedPreferences opts=getSharedPreferences("home",0);
        rule.delays(opts.getInt("enter",2500),opts.getInt("leave",5000));
        running=true;record("Автоматика включена");
        message="Наблюдаю за сетью";
        cm=getSystemService(ConnectivityManager.class);
        callback=new ConnectivityManager.NetworkCallback(){
            public void onAvailable(Network n){wake();}
            public void onLost(Network n){wake();}
            public void onCapabilitiesChanged(Network n, NetworkCapabilities c){wake();}
            void wake(){handler.removeCallbacks(tick);handler.post(tick);}
        };
        cm.registerNetworkCallback(new NetworkRequest.Builder().clearCapabilities().addCapability(NET_CAPABILITY_INTERNET).build(),callback,handler);
        handler.post(tick);
    }
    public int onStartCommand(Intent i,int flags,int id){return START_NOT_STICKY;}
    int zone(){
        boolean wifi=false,mobile=false;
        for(Network n:cm.getAllNetworks()){
            NetworkCapabilities c=cm.getNetworkCapabilities(n);
            if(c==null||c.hasTransport(TRANSPORT_VPN)||!c.hasCapability(NET_CAPABILITY_INTERNET))continue;
            wifi|=c.hasTransport(TRANSPORT_WIFI);
            mobile|=c.hasTransport(TRANSPORT_CELLULAR);
        }
        String ssid=wifi?current(this):null;
        int z=Rule.network(wifi,mobile,ssid,homes(this));
        networkName=History.network(z,wifi,ssid);
        return z;
    }
    final Runnable tick=new Runnable(){
        public void run(){
            if(!running)return;
            try{
                long now=SystemClock.elapsedRealtime();
                int z=zone();
                boolean vpn=active(Watch.this);
                state=networkName;
                if(!networkName.equals(previousNetwork)){
                    record(networkName);previousNetwork=networkName;
                }
                if(previousVpn==null)record(vpn?"При запуске VPN включён":"При запуске VPN выключен");
                else if(previousVpn!=vpn && verifyAt==0) record(vpn?"VPN включён без команды автоматики":"VPN отключён без команды автоматики");
                previousVpn=vpn;
                if(verifyAt>0){
                    if(vpn==expected){message=vpn?"VPN включён":"VPN отключён";record(message+" · через "+((now-sentAt)/1000.0)+" с после команды");verifyAt=0;}
                    else if(now>=verifyAt){message="HAPP не подтвердил переключение. Контроль остановлен.";record(message);stopSelf();return;}
                }
                if(verifyAt==0 && rule.command(z,vpn,now)){
                    if(z!=zone() || !send(Watch.this,vpn)){message="Состояние изменилось или HAPP недоступен. Контроль остановлен.";record(message);stopSelf();return;}
                    sentAt=now;expected=!vpn;verifyAt=now+12000;
                    record(expected?"HAPP · отправлена команда включения VPN":"HAPP · отправлена команда отключения VPN");message="Проверяю состояние VPN…";
                }
                handler.postDelayed(this,verifyAt>0?800:rule.settling()?500:15000);
            }catch(SecurityException e){message="Проверь доступ к геопозиции";record(message);stopSelf();}
        }
    };
    public void onDestroy(){
        record("Автоматика остановлена");running=false;state="Контроль остановлен";
        if(callback!=null)cm.unregisterNetworkCallback(callback);
        handler.removeCallbacksAndMessages(null);super.onDestroy();
    }
}

